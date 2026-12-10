---
name: verificar-ambiente-cloud
description: "Verifica o preparo da VM das sessões cloud do Claude Code no RenanWake: hook SessionStart (.claude/hooks/session-start.sh + .claude/settings.json) que roda scripts/cloud-setup.sh (JDK 17, Android SDK 34, Gradle wrapper). Use após mudar esses arquivos, scripts/testa-cloud-setup.sh, .gitignore/.gitattributes, a versão do Gradle no wrapper, compileSdk/AGP (podem pedir outra platform ou build-tools) ou a seção 'Ambiente cloud' do CLAUDE.md."
---
# Verificar ambiente cloud

## Cobre
- Código: `scripts/cloud-setup.sh`, `scripts/testa-cloud-setup.sh`, `.claude/hooks/session-start.sh`, `.claude/settings.json` (SessionStart, matcher `startup|resume|clear|compact`, timeout 1200 s), `.gitignore` (exceções de `.claude/`), `.gitattributes` (LF em `*.sh` e `gradlew`).
- Como funciona: o setup script do ambiente "Padrão" em claude.ai/code fica vazio; o hook roda o `cloud-setup.sh` a cada sessão só com `CLAUDE_CODE_REMOTE=true`, grava em `/tmp/cloud-setup.log`, cria `/tmp/cloud-setup.done` no sucesso e nunca trava a sessão. O script instala em `~/.cloud-setup` o JDK 17 (Temurin via api.adoptium.net → GitHub) e o Android SDK (command-line tools de dl.google.com + `platforms;android-<compileSdk>`, lido de `app/build.gradle.kts`, + `build-tools;34.0.0`, padrão do AGP 8.7), grava `JAVA_HOME`, `ANDROID_HOME` e `PATH` no `$CLAUDE_ENV_FILE` (linhas marcadas `# cloud-setup`, substituídas a cada execução) e termina com `./gradlew --version`.
- Se o AGP mudar, confira o build-tools padrão dele e ajuste `SDK_PACKAGES` no script.

## Roteiro A — Linux limpo nesta máquina (sem root, sem Docker)
1. `free -m`: abaixo de ~4 GB disponíveis, pare. Precisa de ~1 GB em disco e ~500 MB de download na primeira vez.
2. Sintaxe: `bash -n scripts/cloud-setup.sh scripts/testa-cloud-setup.sh .claude/hooks/session-start.sh && python3 -m json.tool .claude/settings.json >/dev/null` → sem saída.
3. Em segundo plano (pasta com o sufixo do projeto, pois outras sessões testam ao mesmo tempo):
   `bash scripts/testa-cloud-setup.sh /tmp/cloud-renanwake-<data>`
   O roteiro copia o repo (arquivos versionados e novos não ignorados), usa HOME vazio e `env -i` com PATH mínimo, isola log e marcador do hook na própria pasta (`CLOUD_SETUP_LOG`, `CLOUD_SETUP_DONE`) e passa `-Duser.home` às JVMs (Gradle e sdkmanager usam o home do passwd, não o `$HOME`).
4. Esperado:
   - `run1 exit=0 | [cloud-setup] Pronto. JDK 17, Android SDK (platforms;android-34 build-tools;34.0.0), Gradle 8.9.`
   - `run2 exit=0 | ... Pronto. ...` e `run2 baixou de novo: 0` (idempotente)
   - `hook exit=0 | última linha: [cloud-setup] Pronto. ... | done: sim`
   - `env file após 2 hooks: 3 linhas` (resume não duplica)
   - `shell novo: openjdk version "17..."` e `ANDROID_HOME=<base>/home/.cloud-setup/android-sdk`
   - `sem CLAUDE_CODE_REMOTE exit=0 | saída: 0 bytes | env: ausente`
   - `falha forçada exit=0 | [cloud-setup] FALHOU (exit 7). ... | done: não`
   - `segredos nos logs: 0`
5. Apague a pasta de teste ao terminar (`rm -rf /tmp/cloud-renanwake-<data>`).

## Roteiro B — definitivo, numa sessão cloud nova (depois do merge na `main`)
Só a `main` vale para sessões novas (`t3_cloud_session_start` com `baseBranch: "origin/main"`, ambiente "Padrão"). Somente leitura; não rode o setup à mão. Confira:
- `/tmp/cloud-setup.done` existe e `/tmp/cloud-setup.log` termina em `[cloud-setup] Pronto.`, sem `ERRO`/`FALHOU`.
- `java -version` → 17 e `echo $ANDROID_HOME` → `~/.cloud-setup/android-sdk`, sem ajuste manual.
- Tempo do hook abaixo de 1200 s (primeira sessão baixa ~500 MB).
- Opcional, para promover à linha `Roda na VM:` do CLAUDE.md: `./gradlew testDebugUnitTest` (JVM + Robolectric; baixa ~100 MB do android-all). Nunca `assembleRelease`.

## Casos de borda
- Rede caindo no meio: o `curl --retry 3 --retry-connrefused` (e `--retry-all-errors`, se o curl tiver) tenta de novo; se falhar, o hook mostra `FALHOU` e a próxima sessão recomeça do que faltar. O temporário fica em `~/.cloud-setup/tmp.*` (mesmo disco do destino) e sai pelo `trap`; se o hook for morto no timeout, a próxima execução apaga a sobra.
- Execuções simultâneas (setup órfão após o timeout + hook novo): `flock` em `~/.cloud-setup/.lock` serializa.

## Evidência obrigatória
- Saída do roteiro A em `.verificacao/<data>-<branch>/hook.log` ou no PR.
- Relatório da sessão nova (roteiro B), quando houver.

## Limites
- APK no aparelho, alarme, notificação, câmera/ML Kit no celular e o instalador não são verificáveis na VM nem neste roteiro.
- Release, assinatura e publicação ficam só no CI (`apk.yml`, job `release`); nenhum keystore entra na VM.
