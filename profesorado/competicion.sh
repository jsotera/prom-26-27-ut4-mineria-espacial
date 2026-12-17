#!/usr/bin/env bash
# Recoge las diez ramas y ejecuta el panel. Solo trabaja en la rama local competicion.
set -u
ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT" || exit 1
trap 'printf "\nCompetición detenida.\n"; exit 130' INT TERM

while true; do
    RAMA="$(git branch --show-current)" || exit 1
    if [[ "$RAMA" != "competicion" ]]; then
        printf 'Ejecuta este script en la rama competicion. Ahora estás en %s.\n' "$RAMA"
        exit 1
    fi
    git fetch origin || exit 1
    git merge --no-edit origin/pareja{1..10} || exit 1
    bash "$ROOT/profesorado/dashboard.sh" || exit 1

    ARCHIVOS=("$ROOT/profesorado/dashboard.properties")
    if [[ -f "$ROOT/profesorado/dashboard.local.properties" ]]; then ARCHIVOS+=("$ROOT/profesorado/dashboard.local.properties"); fi
    INTERVALO="$(sed -nE 's/^[[:space:]]*intervalo\.segundos[[:space:]]*=[[:space:]]*([0-9]+)[[:space:]]*$/\1/p' "${ARCHIVOS[@]}" | tail -n 1)"
    INTERVALO="${INTERVALO:-300}"
    sleep "$INTERVALO" || exit 1
done
