package br.renan.renanwake.ring

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.speech.tts.TextToSpeech
import br.renan.renanwake.pose.CounterState
import java.util.Locale

/**
 * Bipes de etapa e voz da tela de flexões. Tudo no volume de alarme, para soar por cima do toque.
 * Falhas (sem mecanismo de voz, sem ToneGenerator) são ignoradas: a tela não pode cair por isso.
 * Chame [onState] a cada novo estado e [release] ao sair da tela.
 */
class Coach(context: Context) {
    private val app = context.applicationContext
    private var beep = false
    private var voice = false
    private var tone: ToneGenerator? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var previous: CounterState? = null
    private var lastSpoken: String? = null

    /** Liga ou desliga bipe e voz; o motor de voz só é iniciado na primeira vez que a voz é ligada. */
    fun configure(beep: Boolean, voice: Boolean) {
        this.beep = beep
        this.voice = voice
        if (beep && tone == null) {
            tone = runCatching { ToneGenerator(AudioManager.STREAM_ALARM, TONE_VOLUME) }.getOrNull()
        }
        if (voice && tts == null) startTts()
    }

    /** Bipa a etapa (corpo visto, desceu, contou); fala o número quando contou, senão o comando se mudou. */
    fun onState(state: CounterState) {
        val cmd = command(state)
        // Primeiro estado (ou tela recriada): só registra, sem bipar.
        val step = cue(previous, state)
        previous = state
        if (beep && step != null) runCatching { tone?.startTone(step.tone(), step.durationMs()) }
        if (step == Cue.COUNTED) {
            speak(state.reps.toString())
        } else if (cmd.spoken != lastSpoken) {
            speak(cmd.spoken)
        }
        lastSpoken = cmd.spoken
    }

    fun release() {
        runCatching { tone?.release() }
        tone = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsReady = false
    }

    private fun startTts() {
        tts = runCatching {
            TextToSpeech(app) { status ->
                val engine = tts
                if (status != TextToSpeech.SUCCESS || engine == null) return@TextToSpeech
                runCatching {
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build(),
                    )
                    val result = engine.setLanguage(Locale("pt", "BR"))
                    ttsReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
                }
            }
        }.getOrNull()
    }

    /** Sem fila: a fala nova corta a anterior. */
    private fun speak(text: String) {
        if (!voice || !ttsReady) return
        runCatching {
            val params = Bundle().apply { putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM) }
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "coach")
        }
    }

    // Ritmos diferentes para distinguir sem olhar: um toque curto, um longo, dois toques.
    private fun Cue.tone() = when (this) {
        Cue.READY -> ToneGenerator.TONE_PROP_BEEP
        Cue.DOWN_OK -> ToneGenerator.TONE_PROP_PROMPT
        Cue.COUNTED -> ToneGenerator.TONE_PROP_ACK
    }

    private fun Cue.durationMs() = when (this) {
        Cue.READY -> 120
        Cue.DOWN_OK -> 250
        Cue.COUNTED -> 350
    }

    private companion object {
        const val TONE_VOLUME = 100
    }
}
