# RenanWake

Alarme para Android que só desliga depois de você fazer flexões. A câmera frontal e a detecção de pose (ML Kit, no próprio celular) contam cada repetição. Nada sai do celular e nenhum vídeo é gravado; a internet só é usada para procurar versão nova.

## Como funciona
1. Crie um alarme (hora, dias, som e número de flexões; o padrão é 10).
2. Quando ele tocar, coloque o celular no chão, à frente ou ao lado, e faça as flexões.
3. Se não puder fazer flexões, "Não posso fazer flexões" abre a Emergência: 5 contas de cabeça seguidas, como 17 × 6 + 28 (um erro volta à primeira). Usar a Emergência zera a sequência de dias.

## Configurações
A engrenagem na lista de alarmes abre as configurações: rigor da contagem (Fácil, Normal, Rígido), bipe e voz dos comandos, volume crescente, vibração, saída de emergência (liga/desliga e número de contas), flexões padrão, backup e diagnóstico. O diagnóstico, desligado por padrão, grava só os números das poses de cada alarme (sem imagem) e só sai do celular se você compartilhar.

## Instalar
Baixe o APK `renanwake-v<versão>.apk` na página de [Releases](../../releases). A versão aparece no canto da lista de alarmes.

Depois da primeira instalação, o próprio app avisa quando sai versão nova: ao abrir, ele consulta os Releases do GitHub e mostra o botão **Atualizar**, que baixa o APK, confere o SHA-256 publicado e abre o instalador do Android. Na primeira vez o Android pede para liberar "instalar apps desconhecidos" para o RenanWake.

## Desenvolver
Kotlin, Jetpack Compose, CameraX, ML Kit Pose Detection, AlarmManager. minSdk 26.
O build e os testes rodam no GitHub Actions (`.github/workflows/apk.yml`). Local: `./gradlew testDebugUnitTest assembleRelease`.

O release assinado precisa dos secrets `KEYSTORE_BASE64` e `KEYSTORE_PASSWORD` (PKCS12, alias `renanwake`).

## Licença
GPL-3.0, veja [LICENSE](LICENSE).
