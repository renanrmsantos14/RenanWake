#!/usr/bin/env bash
# Prepara a VM das sessões cloud do Claude Code para o RenanWake (app Android, Gradle Kotlin DSL).
# Quem chama é o hook SessionStart (.claude/hooks/session-start.sh), dentro da sessão.
# Instala JDK 17 (Temurin, como o CI) e o Android SDK mínimo para compilar e rodar os testes da JVM
# (platform android-34 + build-tools 34.0.0), em ~/.cloud-setup, e grava JAVA_HOME, ANDROID_HOME e
# PATH no $CLAUDE_ENV_FILE (o shell da sessão não lê ~/.bashrc). Idempotente; sem segredos.
# Não compila nem roda a suíte: termina com ./gradlew --version (leve). Nada de keystore ou release.
set -euo pipefail
log() { printf '\n[cloud-setup] %s\n' "$*"; }

ROOT="$(git rev-parse --show-toplevel 2>/dev/null || pwd)"
cd "$ROOT"

BASE="$HOME/.cloud-setup"
JDK_DIR="$BASE/jdk-17"
SDK_DIR="$BASE/android-sdk"
SDK_PACKAGES=("platforms;android-34" "build-tools;34.0.0")
CMDLINE_TOOLS_URL="https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip"
mkdir -p "$BASE"
rm -rf "$BASE"/tmp.*  # sobras de uma execução interrompida

case "$(uname -m)" in
  x86_64) ARCH=x64 ;;
  aarch64|arm64) ARCH=aarch64 ;;
  *) echo "[cloud-setup] ERRO: arquitetura $(uname -m) sem suporte." >&2; exit 1 ;;
esac

# ---------- JDK 17 ----------
java_major() { "$1/bin/java" -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -1; }
JAVA_HOME_FOUND=""
for d in "$JDK_DIR" "${JAVA_HOME:-}" /usr/lib/jvm/*17*; do
  if [ -n "$d" ] && [ -x "$d/bin/java" ] && [ -x "$d/bin/javac" ] && [ "$(java_major "$d")" = "17" ]; then
    JAVA_HOME_FOUND="$d"; break
  fi
done
if [ -z "$JAVA_HOME_FOUND" ]; then
  log "Baixando JDK 17 (Temurin, $ARCH)"
  TMP="$(mktemp -d "$BASE/tmp.XXXXXX")"  # fora do /tmp: limpezas de /tmp/tmp.* de outros processos
  curl -fsSL --retry 3 -o "$TMP/jdk.tar.gz" \
    "https://api.adoptium.net/v3/binary/latest/17/ga/linux/$ARCH/jdk/hotspot/normal/eclipse"
  mkdir -p "$TMP/x"
  tar -xzf "$TMP/jdk.tar.gz" -C "$TMP/x"
  rm -rf "$JDK_DIR"
  mv "$TMP/x"/jdk-17* "$JDK_DIR"
  rm -rf "$TMP"
  JAVA_HOME_FOUND="$JDK_DIR"
fi
export JAVA_HOME="$JAVA_HOME_FOUND"
export PATH="$JAVA_HOME/bin:$PATH"
log "Java: $(java -version 2>&1 | head -1) em $JAVA_HOME"

# ---------- Android SDK ----------
export ANDROID_HOME="$SDK_DIR" ANDROID_SDK_ROOT="$SDK_DIR"
SDKMANAGER="$SDK_DIR/cmdline-tools/latest/bin/sdkmanager"
if [ ! -x "$SDKMANAGER" ]; then
  log "Baixando Android command-line tools (dl.google.com)"
  TMP="$(mktemp -d "$BASE/tmp.XXXXXX")"  # fora do /tmp: limpezas de /tmp/tmp.* de outros processos
  curl -fsSL --retry 3 -o "$TMP/tools.zip" "$CMDLINE_TOOLS_URL"
  if command -v unzip >/dev/null; then unzip -q "$TMP/tools.zip" -d "$TMP/x"
  else python3 -c 'import sys,zipfile; zipfile.ZipFile(sys.argv[1]).extractall(sys.argv[2])' "$TMP/tools.zip" "$TMP/x"
  fi
  mkdir -p "$SDK_DIR/cmdline-tools"
  rm -rf "$SDK_DIR/cmdline-tools/latest"
  mv "$TMP/x/cmdline-tools" "$SDK_DIR/cmdline-tools/latest"
  chmod +x "$SDK_DIR/cmdline-tools/latest/bin/"*
  rm -rf "$TMP"
fi
MISSING=()
for p in "${SDK_PACKAGES[@]}"; do
  [ -d "$SDK_DIR/${p//;//}" ] || MISSING+=("$p")
done
if [ "${#MISSING[@]}" -gt 0 ]; then
  log "Instalando no SDK: ${MISSING[*]}"
  (yes 2>/dev/null || true) | "$SDKMANAGER" --sdk_root="$SDK_DIR" --licenses >/dev/null
  "$SDKMANAGER" --sdk_root="$SDK_DIR" "${MISSING[@]}" > /dev/null
fi
for p in "${SDK_PACKAGES[@]}"; do
  [ -d "$SDK_DIR/${p//;//}" ] || { echo "[cloud-setup] ERRO: $p não instalado em $SDK_DIR." >&2; exit 1; }
done
log "Android SDK em $SDK_DIR: ${SDK_PACKAGES[*]}"

# ---------- Variáveis da sessão ----------
# Substitui o bloco anterior (resume não duplica linhas).
if [ -n "${CLAUDE_ENV_FILE:-}" ]; then
  touch "$CLAUDE_ENV_FILE"
  sed -i '/# cloud-setup$/d' "$CLAUDE_ENV_FILE"
  {
    echo "export JAVA_HOME=\"$JAVA_HOME\"  # cloud-setup"
    echo "export ANDROID_HOME=\"$SDK_DIR\"  # cloud-setup"
    echo "export ANDROID_SDK_ROOT=\"$SDK_DIR\"  # cloud-setup"
    echo "export PATH=\"$JAVA_HOME/bin:\$PATH\"  # cloud-setup"
  } >> "$CLAUDE_ENV_FILE"
fi

# ---------- Checagem leve ----------
# Baixa a distribuição do Gradle do wrapper (services.gradle.org) sem compilar o projeto.
GRADLE_VERSION="$(./gradlew --version -q 2>/dev/null | sed -n 's/^Gradle \(.*\)/\1/p' | head -1)"
[ -n "$GRADLE_VERSION" ] || { echo "[cloud-setup] ERRO: ./gradlew --version falhou." >&2; ./gradlew --version >&2 || true; exit 1; }

log "Pronto. JDK 17, Android SDK 34, Gradle $GRADLE_VERSION. Testes da JVM: ./gradlew testDebugUnitTest (não verificado na VM)."
