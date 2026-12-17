#!/usr/bin/env bash
# Una evaluación: compila TODO el proyecto y solo entonces actualiza la clasificación.
set -u
ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT" || exit 1
mkdir -p "$ROOT/target" "$ROOT/datos-dashboard" || exit 1
BUILD="$(mktemp -d "$ROOT/target/dashboard-XXXXXX")" || exit 1
LOG="$ROOT/datos-dashboard/compilacion-$(date -u +%Y%m%d-%H%M%S)-$$.log"

mapfile -d '' -t FUENTES < <(find src/main/java -name '*.java' -print0)
if ! javac --release 25 -encoding UTF-8 -d "$BUILD" "${FUENTES[@]}" > "$LOG" 2>&1; then
    printf '\033[H\033[2J'
    if [[ -f datos-dashboard/ultimo-panel.txt ]]; then cat datos-dashboard/ultimo-panel.txt; fi
    printf '\n\033[31mERROR DE COMPILACIÓN: clasificación SIN ACTUALIZAR.\033[0m\n'
    sed -n '1,20p' "$LOG"
    printf '\nRegistro completo: %s\n' "$LOG"
    exit 1
fi

case "$(uname -s)" in
    MINGW*|MSYS*|CYGWIN*)
        CP="$(cygpath -aw "$BUILD");$(cygpath -aw "$ROOT/src/main/resources")"
        ;;
    *) CP="$BUILD:$ROOT/src/main/resources" ;;
esac
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp "$CP" edu.masanz.da.ut4.mineria.profesorado.DashboardMain
