#!/usr/bin/env bash
# Prepara a VM das sessões cloud do Claude Code (chamado pelo hook .claude/hooks/session-start.sh):
# JDK 17 (Temurin, como o CI) e o Android SDK mínimo em ~/.cloud-setup, com JAVA_HOME, ANDROID_HOME
# e PATH no $CLAUDE_ENV_FILE (o shell da sessão não lê ~/.bashrc). Idempotente; sem segredos.
# Não compila: termina com ./gradlew --version. Nada de keystore, assinatura ou release.
set -euo pipefail
log() { printf '\n[cloud-setup] %s\n' "$*"; }

cd "$(dirname "$0")/.."

BASE="$HOME/.cloud-setup"
JDK_DIR="$BASE/jdk-17"
SDK_DIR="$BASE/android-sdk"
COMPILE_SDK="$(sed -n 's/^ *compileSdk *= *\([0-9]*\).*/\1/p' app/build.gradle.kts)"
[ -n "$COMPILE_SDK" ] || { echo "[cloud-setup] ERRO: compileSdk não encontrado em app/build.gradle.kts." >&2; exit 1; }
# build-tools: o padrão do AGP 8.7 (o app não fixa buildToolsVersion).
SDK_PACKAGES=("platforms;android-$COMPILE_SDK" "build-tools;34.0.0")
CMDLINE_TOOLS_URL="https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip"

mkdir -p "$BASE"
# Uma execução por vez (hook de startup/resume/clear, ou um setup órfão após o timeout do hook).
if command -v flock >/dev/null; then exec 9>"$BASE/.lock"; flock 9; fi
# Temporário no mesmo disco do destino (mv atômico), apagado ao sair. Com o lock, sobras de uma
# execução morta (SIGKILL no timeout não roda o trap) podem ser apagadas.
rm -rf "$BASE"/tmp.*
TMP="$(mktemp -d "$BASE/tmp.XXXXXX")"
trap 'rm -rf "$TMP"' EXIT

# --retry sozinho não repete queda no meio da transferência nem conexão recusada.
CURL=(curl -fsSL --retry 3 --retry-connrefused)
case "$(curl --help all 2>/dev/null)" in *--retry-all-errors*) CURL+=(--retry-all-errors) ;; esac

case "$(uname -m)" in
  x86_64) ARCH=x64 ;;
  aarch64|arm64) ARCH=aarch64 ;;
  *) echo "[cloud-setup] ERRO: arquitetura $(uname -m) sem suporte." >&2; exit 1 ;;
esac

# ---------- JDK 17 ----------
java_major() { "$1/bin/java" -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -1; }
JAVA_HOME_FOUND=""
for d in "$JDK_DIR" "${JAVA_HOME:-}" /usr/lib/jvm/*17*; do
  if [ -n "$d" ] && [ -x "$d/bin/javac" ] && [ "$(java_major "$d")" = "17" ]; then
    JAVA_HOME_FOUND="$d"; break
  fi
done
if [ -z "$JAVA_HOME_FOUND" ]; then
  log "Baixando JDK 17 (Temurin, $ARCH)"
  "${CURL[@]}" -o "$TMP/jdk.tar.gz" \
    "https://api.adoptium.net/v3/binary/latest/17/ga/linux/$ARCH/jdk/hotspot/normal/eclipse"
  mkdir -p "$TMP/jdk"
  tar -xzf "$TMP/jdk.tar.gz" -C "$TMP/jdk"
  rm -rf "$JDK_DIR"
  mv "$TMP/jdk"/jdk-17* "$JDK_DIR"
  JAVA_HOME_FOUND="$JDK_DIR"
fi
export JAVA_HOME="$JAVA_HOME_FOUND"
export PATH="$JAVA_HOME/bin:$PATH"
log "Java: $(java -version 2>&1 | grep -m1 version) em $JAVA_HOME"

# ---------- Android SDK ----------
export ANDROID_HOME="$SDK_DIR"
SDKMANAGER="$SDK_DIR/cmdline-tools/latest/bin/sdkmanager"
if [ ! -x "$SDKMANAGER" ]; then
  log "Baixando Android command-line tools (dl.google.com)"
  "${CURL[@]}" -o "$TMP/tools.zip" "$CMDLINE_TOOLS_URL"
  if command -v unzip >/dev/null; then unzip -q "$TMP/tools.zip" -d "$TMP/tools"
  else
    python3 -c 'import sys,zipfile; zipfile.ZipFile(sys.argv[1]).extractall(sys.argv[2])' "$TMP/tools.zip" "$TMP/tools"
    chmod +x "$TMP/tools/cmdline-tools/bin/"*  # zipfile não preserva permissões
  fi
  mkdir -p "$SDK_DIR/cmdline-tools"
  rm -rf "$SDK_DIR/cmdline-tools/latest"
  mv "$TMP/tools/cmdline-tools" "$SDK_DIR/cmdline-tools/latest"
fi
missing_packages() { for p in "${SDK_PACKAGES[@]}"; do [ -d "$SDK_DIR/${p//;//}" ] || echo "$p"; done; }
mapfile -t MISSING < <(missing_packages)
if [ "${#MISSING[@]}" -gt 0 ]; then
  log "Instalando no SDK: ${MISSING[*]}"
  # Saída do sdkmanager (barras de progresso) fora do log; as últimas linhas entram nele se falhar.
  (yes 2>/dev/null || true) | "$SDKMANAGER" --sdk_root="$SDK_DIR" "${MISSING[@]}" > "$TMP/sdkmanager.log" 2>&1 \
    || { tail -20 "$TMP/sdkmanager.log" | tr '\r' '\n' | tail -20 >&2; echo "[cloud-setup] ERRO: sdkmanager falhou." >&2; exit 1; }
fi
# O sdkmanager pode sair com 0 sem instalar: confere de novo.
mapfile -t MISSING < <(missing_packages)
[ "${#MISSING[@]}" -eq 0 ] || { echo "[cloud-setup] ERRO: não instalado em $SDK_DIR: ${MISSING[*]}" >&2; exit 1; }
log "Android SDK em $SDK_DIR: ${SDK_PACKAGES[*]}"

# ---------- Variáveis da sessão (substitui o bloco anterior: resume não duplica) ----------
if [ -n "${CLAUDE_ENV_FILE:-}" ]; then
  touch "$CLAUDE_ENV_FILE"
  sed -i '/# cloud-setup$/d' "$CLAUDE_ENV_FILE"
  {
    echo "export JAVA_HOME=\"$JAVA_HOME\"  # cloud-setup"
    echo "export ANDROID_HOME=\"$SDK_DIR\"  # cloud-setup"
    echo "export PATH=\"$JAVA_HOME/bin:\$PATH\"  # cloud-setup"
  } >> "$CLAUDE_ENV_FILE"
fi

# ---------- Checagem leve: baixa o Gradle do wrapper sem compilar ----------
# O wrapper não repete download que caiu (timeout de 10 s): até 3 tentativas.
for try in 1 2 3; do
  OUT="$(./gradlew --version 2>&1)" && break
  [ "$try" -lt 3 ] || { echo "$OUT" | grep -v '^\s*at ' >&2; echo "[cloud-setup] ERRO: ./gradlew --version falhou 3 vezes." >&2; exit 1; }
  log "./gradlew --version falhou (tentativa $try); tentando de novo"
done
log "Pronto. JDK 17, Android SDK (${SDK_PACKAGES[*]}), $(grep -m1 '^Gradle ' <<< "$OUT")."
