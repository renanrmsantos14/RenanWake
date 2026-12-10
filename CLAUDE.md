# RenanWake

App Android (Kotlin, Jetpack Compose, CameraX, ML Kit), módulo único `app`, Gradle Kotlin DSL. Versões: `gradle/wrapper/gradle-wrapper.properties`, `gradle/libs.versions.toml` e `app/build.gradle.kts` (JDK 17). Build, testes e release rodam no GitHub Actions (`.github/workflows/apk.yml`): o job `test` roda em todo PR (`./gradlew testDebugUnitTest assembleRelease`); o job `release` roda só no push da `main`, assina o APK e publica no Releases.

## Ambiente cloud

- Ambiente "Padrão" de claude.ai/code, sem variável nem segredo. O hook `.claude/hooks/session-start.sh` roda `scripts/cloud-setup.sh` só na nuvem; log em `/tmp/cloud-setup.log`, sucesso marca `/tmp/cloud-setup.done`. Falha não trava a sessão: o resumo `[cloud-setup] FALHOU` entra no contexto.
- O setup instala em `~/.cloud-setup` o JDK 17 e o Android SDK mínimo (platform do `compileSdk` + build-tools) e baixa o Gradle do wrapper: ~500 MB na primeira sessão, de api.adoptium.net/GitHub, dl.google.com e services.gradle.org. Nenhum desses hosts está na lista de bloqueados conhecida da VM, mas o acesso a partir dela não foi verificado.
- Com o SDK instalado cabem na VM: ler e editar código e, em tese, os testes da JVM (`./gradlew testDebugUnitTest`, JUnit + Robolectric/Roborazzi). Enquanto não rodarem lá, a prova continua sendo o CI do PR.
- Não verificável na VM: APK no aparelho, alarme tocando, notificação, câmera e contagem de flexões com ML Kit, aviso de atualização e instalador do Android.
- Proibido na nuvem: `assembleRelease` assinado, qualquer keystore ou secret `KEYSTORE_*`, tag, release, publicar APK, push na `main`. Não crie nem commite `local.properties`: o SDK vem por `ANDROID_HOME`.
- Roda na VM: não verificado (a prova só existe depois do merge, numa sessão nova). Em Linux limpo nesta máquina (10/12/2026): JDK 17, Android SDK 34 + build-tools 34.0.0 e `./gradlew --version` (Gradle 8.9).
- Detalhes, tamanhos e roteiro: skill `verificar-ambiente-cloud`.
