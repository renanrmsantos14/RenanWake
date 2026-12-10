#!/usr/bin/env bash
# Testa scripts/cloud-setup.sh e o hook SessionStart num HOME e numa cópia do repo descartáveis
# (Linux, sem root, sem Docker). Uso: bash scripts/testa-cloud-setup.sh [pasta-base]
# Baixa ~500 MB (JDK, command-line tools, pacotes do SDK, Gradle) na primeira execução; não compila o app.
set -uo pipefail
SRC="$(git rev-parse --show-toplevel)"
BASE="${1:-/tmp/cloud-renanwake-$$}"
mkdir -p "$BASE/home" "$BASE/repo"
git -C "$SRC" ls-files -z --cached --others --exclude-standard | (cd "$SRC" && tar --null --ignore-failed-read -T - -cf -) | tar -xf - -C "$BASE/repo"

P=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin
# Log e marcador do hook dentro da pasta de teste: outras sessões podem testar ao mesmo tempo.
LOGF="$BASE/cloud-setup.log"; DONEF="$BASE/cloud-setup.done"
run() { (cd "$BASE/repo" && env -i HOME="$BASE/home" PATH="$P" LANG=C.UTF-8 CLOUD_SETUP_LOG="$LOGF" CLOUD_SETUP_DONE="$DONEF" JAVA_TOOL_OPTIONS="-Duser.home=$BASE/home" "$@"); }
# user.home explícito: o Java (Gradle, sdkmanager) usa o home do passwd, não o $HOME do env -i.

SECONDS=0
run bash scripts/cloud-setup.sh > "$BASE/run1.log" 2>&1
echo "run1 exit=$? em ${SECONDS} s (hook tem 600 s) | $(grep '^\[cloud-setup\]' "$BASE/run1.log" | tail -1)"
run bash scripts/cloud-setup.sh > "$BASE/run2.log" 2>&1
echo "run2 exit=$? | $(grep '^\[cloud-setup\]' "$BASE/run2.log" | tail -1)"
echo "run2 baixou de novo: $(grep -c 'Baixando\|Instalando' "$BASE/run2.log")"

run CLAUDE_CODE_REMOTE=true CLAUDE_PROJECT_DIR="$BASE/repo" CLAUDE_ENV_FILE="$BASE/env" bash .claude/hooks/session-start.sh > "$BASE/h1.out"
echo "hook exit=$? | última linha: $(tail -1 "$BASE/h1.out") | done: $(test -f "$DONEF" && echo sim || echo não)"
run CLAUDE_CODE_REMOTE=true CLAUDE_PROJECT_DIR="$BASE/repo" CLAUDE_ENV_FILE="$BASE/env" bash .claude/hooks/session-start.sh > /dev/null
echo "env file após 2 hooks: $(grep -c . "$BASE/env") linhas"
echo "shell novo: $(env -i HOME="$BASE/home" PATH="$P" bash -c ". $BASE/env; java -version 2>&1 | head -1; echo ANDROID_HOME=\$ANDROID_HOME")"

run CLAUDE_PROJECT_DIR="$BASE/repo" CLAUDE_ENV_FILE="$BASE/env-local" bash .claude/hooks/session-start.sh > "$BASE/h2.out"
echo "sem CLAUDE_CODE_REMOTE exit=$? | saída: $(wc -c < "$BASE/h2.out") bytes | env: $(test -e "$BASE/env-local" && echo criado || echo ausente)"

# Falha forçada (por último: a cópia do repo é descartável): setup quebrado não trava a sessão.
printf '#!/usr/bin/env bash\necho falha forcada >&2\nexit 7\n' > "$BASE/repo/scripts/cloud-setup.sh"
run CLAUDE_CODE_REMOTE=true CLAUDE_PROJECT_DIR="$BASE/repo" CLAUDE_ENV_FILE="$BASE/env3" bash .claude/hooks/session-start.sh > "$BASE/h3.out"
echo "falha forçada exit=$? | $(head -1 "$BASE/h3.out") | done: $(test -f "$DONEF" && echo sim || echo não)"

echo "segredos nos logs: $(cat "$BASE"/*.log "$BASE"/*.out | grep -ciE 'gh[pos]_|password|keystore_base64')"
echo "base: $BASE"
