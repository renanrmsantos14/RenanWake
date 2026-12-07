package br.renan.renanwake.ring

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import br.renan.renanwake.pose.Point
import br.renan.renanwake.pose.PoseFrame
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions

/**
 * Quadro de pose e o tamanho da imagem já girada (em pixels). Os pontos ficam em pixels, não
 * normalizados, para a geometria (razão vertical/largura dos ombros) não ser distorcida.
 */
data class PoseUi(val frame: PoseFrame, val width: Int, val height: Int)

/** ImageAnalysis -> ML Kit Pose (STREAM_MODE, modelo base) -> PoseFrame. Callback na thread principal. */
class PoseAnalyzer(private val onPose: (PoseFrame, Int, Int) -> Unit) : ImageAnalysis.Analyzer {
    private val detector by lazy {
        PoseDetection.getClient(
            PoseDetectorOptions.Builder().setDetectorMode(PoseDetectorOptions.STREAM_MODE).build(),
        )
    }
    private var closed = false

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val media = imageProxy.image
        if (media == null || closed) {
            imageProxy.close()
            return
        }
        val rotation = imageProxy.imageInfo.rotationDegrees
        // O ML Kit devolve as coordenadas na imagem já girada para ficar em pé.
        val upright = rotation % 180 == 0
        val width = if (upright) imageProxy.width else imageProxy.height
        val height = if (upright) imageProxy.height else imageProxy.width
        val timestampMs = imageProxy.imageInfo.timestamp / 1_000_000L
        detector.process(InputImage.fromMediaImage(media, rotation))
            .addOnSuccessListener { pose -> onPose(toFrame(pose, timestampMs), width, height) }
            .addOnCompleteListener { imageProxy.close() }
    }

    fun close() {
        closed = true
        detector.close()
    }

    companion object {
        fun toFrame(pose: Pose, timestampMs: Long): PoseFrame {
            fun point(type: Int): Point? = pose.getPoseLandmark(type)?.let {
                Point(it.position.x, it.position.y, it.inFrameLikelihood)
            }
            return PoseFrame(
                timestampMs = timestampMs,
                nose = point(PoseLandmark.NOSE),
                leftShoulder = point(PoseLandmark.LEFT_SHOULDER),
                rightShoulder = point(PoseLandmark.RIGHT_SHOULDER),
                leftElbow = point(PoseLandmark.LEFT_ELBOW),
                rightElbow = point(PoseLandmark.RIGHT_ELBOW),
                leftWrist = point(PoseLandmark.LEFT_WRIST),
                rightWrist = point(PoseLandmark.RIGHT_WRIST),
            )
        }
    }
}
