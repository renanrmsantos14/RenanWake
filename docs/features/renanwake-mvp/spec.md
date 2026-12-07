# RenanWake MVP: alarme que só desliga com flexões

## Objetivo
App Android open source (GPL-3.0) de alarme. Ao tocar, ele abre a câmera frontal e só para depois de o usuário fazer N flexões, contadas por detecção de pose no próprio celular (ML Kit), sem internet e sem gravar vídeo. Inspirado no Pushy, sem copiar nome, arte ou textos.

## Stack
Kotlin, Jetpack Compose, CameraX, ML Kit Pose Detection (modelo base, offline), AlarmManager (`setAlarmClock`), foreground service, Room ou DataStore para os alarmes. minSdk 26, targetSdk 34. Build e APK no GitHub Actions, publicado em Releases, igual ao RenanSkip. A versão `v0.0.N · dd/mm/aaaa HH:mm` aparece num canto da lista.

## Fora de escopo (v1)
Soneca, modo "celular de lado", estatísticas além da sequência de dias, contas na nuvem, widgets e Wear OS.

## Contagem de flexões (celular no chão, à frente, câmera frontal)
- Pontos usados: ombros, cotovelos, pulsos e nariz, com confiança ≥ 0,5.
- Sinal: distância vertical entre a média dos ombros e a média dos pulsos, dividida pela largura dos ombros. Em cima, o valor é alto. Embaixo, cai.
- Calibração: as primeiras 1,5 s com os braços esticados definem a linha de base.
- Histerese: a flexão conta quando o sinal cai abaixo de 55% da base ("embaixo", cotovelo < 110° quando visível) e depois volta "em cima": com cotovelos visíveis, cotovelo ≥ 140° e sinal ≥ 70% da base; sem cotovelos, sinal ≥ 85%.
- Meia-flexão (sobe sem esticar os braços) não conta. Em vídeo real, ela chega a 80–88% da base com cotovelo em 116–126°, enquanto quem para "em cima" com o braço quase esticado fica em ~80% com cotovelo ≥ 135°.
- Quadro com largura de ombros 1,6× maior ou menor que a média recente é falha do detector e conta como sem corpo.
- Sem corpo detectado: a contagem pausa e aparece "Enquadre ombros e mãos".
- A lógica fica numa classe pura (`PushupCounter`), testada por teste unitário com sequências de poses sintéticas.

## Feedback na câmera
A tela de flexões mostra, por cima da câmera, o que o detector está vendo e o resultado de cada tentativa:
- Partes vistas: Ombros, Cotovelos e Mãos (verde = vê, vermelho = "não vejo") e o ângulo do cotovelo.
- Medidor de descida: enche de 0 a 100% e fica verde ("FUNDO") quando chega na profundidade exigida.
- Aviso por tentativa, por ~2 s: "+1 Contou!" ou "Não contou" com o motivo (desça mais, o celular se mexeu, rápido demais, você saiu do quadro). A moldura pisca verde ou vermelha junto.
- Faixa de instrução: "CALIBRANDO n%" com barra, "EM CIMA", "EMBAIXO" ou "NÃO VEJO VOCÊ", mais a dica do momento.
- Esqueleto amarelo na calibração, azul em cima e verde no fundo.
- Rodapé: "Emergência libera em m:ss" até os 3 min; depois, o botão.

## Sequência de dias
- Cada alarme desligado com flexões grava dia, hora e quantidade num histórico local (até 400 registros). Emergência não entra.
- Sequência = dias seguidos com pelo menos um registro. Hoje sem flexões ainda mantém a sequência de ontem; um dia inteiro em branco zera.
- Aparece no topo da lista (chama + número, cartão com a semana de segunda a domingo) e na tela "Concluído", depois da última flexão.

## Cenários de aceite (ação → resultado)
1. Criar alarme (hora, dias, som, flexões, padrão 10) → aparece na lista e sobrevive a reiniciar o app.
2. Alarme dispara com a tela bloqueada → abre em tela cheia sobre a tela de bloqueio, com som em loop e volume de alarme no máximo.
3. Fechar o app ou apertar voltar enquanto toca → o alarme continua (foreground service) e a tela volta.
4. Fazer N flexões em frente à câmera → o contador sobe a cada flexão com "+1 Contou!", e na N-ésima o som para e aparece "Concluído" com a sequência de dias.
10. Fazer meia-flexão, mexer o celular ou sair do quadro → aparece "Não contou" com o motivo.
5. Tremer o celular ou mexer só a cabeça → nenhuma flexão conta.
6. Depois de 3 min tocando → aparece "Emergência": uma conta difícil (ex.: 37×48 − 219) que, se resolvida, desliga o alarme.
7. Reiniciar o celular → os alarmes são reagendados (BOOT_COMPLETED).
8. Alarme repetido → depois de tocar, reagenda para o próximo dia marcado.
9. Permissões (câmera, notificações, alarmes exatos, tela cheia) → o primeiro uso pede cada uma e explica o motivo.

## Irreversível
Nada. O único passo público é criar o repositório `renanrmsantos14/RenanWake` no GitHub, que dá para apagar.
