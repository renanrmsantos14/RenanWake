# RenanWake

Alarme para Android que só desliga depois de você fazer flexões. A câmera frontal e a detecção de pose (ML Kit, no próprio celular) contam cada repetição. Sem internet, sem gravar vídeo.

## Como funciona
1. Crie um alarme (hora, dias, som e número de flexões; o padrão é 10).
2. Quando ele tocar, coloque o celular no chão, à frente ou ao lado, e faça as flexões.
3. Se não puder fazer flexões, "Não posso fazer flexões" abre a Emergência: 5 contas de cabeça seguidas, como 17 × 6 + 28 (um erro volta à primeira). Usar a Emergência zera a sequência de dias.

## Instalar
Baixe o APK `renanwake-v<versão>.apk` na página de [Releases](../../releases). A versão aparece no canto da lista de alarmes.

## Desenvolver
Kotlin, Jetpack Compose, CameraX, ML Kit Pose Detection, AlarmManager. minSdk 26.
O build e os testes rodam no GitHub Actions (`.github/workflows/apk.yml`). Local: `./gradlew testDebugUnitTest assembleRelease`.

O release assinado precisa dos secrets `KEYSTORE_BASE64` e `KEYSTORE_PASSWORD` (PKCS12, alias `renanwake`).

## Licença
GPL-3.0, veja [LICENSE](LICENSE).
