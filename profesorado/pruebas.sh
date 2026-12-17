#!/usr/bin/env bash
set -eu
ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
mkdir -p target
BUILD="$(mktemp -d "$ROOT/target/pruebas-dashboard-XXXXXX")"
mapfile -d '' -t FUENTES < <(find src/main/java src/test/java -name '*.java' -print0)
javac --release 25 -encoding UTF-8 -d "$BUILD" "${FUENTES[@]}"
case "$(uname -s)" in
    MINGW*|MSYS*|CYGWIN*) CP="$(cygpath -aw "$BUILD");$(cygpath -aw "$ROOT/src/main/resources")" ;;
    *) CP="$BUILD:$ROOT/src/main/resources" ;;
esac
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp "$CP" edu.masanz.da.ut4.mineria.profesorado.PruebasDashboard

# Fallo de compilación global: solo en una copia temporal mínima del script.
FIXTURE="$(mktemp -d "$ROOT/target/fallo-compilacion-XXXXXX")"
mkdir -p "$FIXTURE/profesorado" "$FIXTURE/src/main/java" "$FIXTURE/datos-dashboard"
cp profesorado/dashboard.sh "$FIXTURE/profesorado/dashboard.sh"
printf 'ULTIMO PANEL CONSERVADO\n' > "$FIXTURE/datos-dashboard/ultimo-panel.txt"
printf 'HISTORIAL CONSERVADO\n' > "$FIXTURE/datos-dashboard/historial.csv"
printf 'class Fallo { ESTO NO COMPILA }\n' > "$FIXTURE/src/main/java/Fallo.java"
if bash "$FIXTURE/profesorado/dashboard.sh" > "$FIXTURE/salida.txt" 2>&1; then
    printf 'ERROR: se aceptó una compilación fallida.\n'; exit 1
fi
grep -q 'ERROR DE COMPILACIÓN' "$FIXTURE/salida.txt"
grep -q 'ULTIMO PANEL CONSERVADO' "$FIXTURE/salida.txt"
[[ "$(cat "$FIXTURE/datos-dashboard/historial.csv")" == 'HISTORIAL CONSERVADO' ]]
printf 'Correcta la prueba de fallo global de compilación y conservación del panel e historial.\n'

# Ciclo periódico completo en un repositorio local aislado, sin tocar GitHub ni las ramas reales.
CICLO="$(mktemp -d "$ROOT/target/ciclo-competicion-XXXXXX")"
mkdir -p "$CICLO/src" "$CICLO/profesorado"
cp -R src/main "$CICLO/src/"
cp .gitignore .gitattributes "$CICLO/"
cp profesorado/dashboard.sh profesorado/competicion.sh profesorado/dashboard.properties "$CICLO/profesorado/"
git -C "$CICLO" init -q -b dashboard
git -C "$CICLO" config user.name 'Pruebas Dashboard'
git -C "$CICLO" config user.email 'dashboard-tests@example.com'
git -C "$CICLO" config core.autocrlf false
git -C "$CICLO" add .
git -C "$CICLO" commit -q -m 'Base temporal de pruebas'
for N in {1..10}; do git -C "$CICLO" branch "pareja$N"; done
for N in 1 2; do
    git -C "$CICLO" switch -q "pareja$N"
    FUENTE="src/main/java/edu/masanz/da/ut4/mineria/simulacion/Simulador$N.java"
    printf '\n// PRUEBA PAREJA %s\n' "$N" >> "$CICLO/$FUENTE"
    git -C "$CICLO" add "$FUENTE"
    git -C "$CICLO" commit -q -m "Avance temporal pareja $N"
done
git -C "$CICLO" switch -q dashboard
git -C "$CICLO" switch -q -c competicion
git -C "$CICLO" remote add origin "$CICLO"
printf 'repeticiones=1\nintervalo.segundos=7\n' > "$CICLO/profesorado/dashboard.local.properties"
# Un reloj de prueba registra la espera pedida y finaliza el bucle tras la primera actualización.
mkdir "$CICLO/reloj"
cat > "$CICLO/reloj/sleep" <<'RELOJ'
#!/usr/bin/env bash
printf '%s\n' "$1" > "$DASHBOARD_TEST_SLEEP_FILE"
exit 1
RELOJ
chmod +x "$CICLO/reloj/sleep"
if DASHBOARD_TEST_SLEEP_FILE="$CICLO/espera.txt" PATH="$CICLO/reloj:$PATH" bash "$CICLO/profesorado/competicion.sh" > "$CICLO/salida.txt" 2>&1; then
    printf 'ERROR: el reloj de prueba no detuvo el ciclo.\n'; exit 1
fi
[[ -f "$CICLO/espera.txt" ]] || { cat "$CICLO/salida.txt"; exit 1; }
[[ "$(cat "$CICLO/espera.txt")" == '7' ]]
grep -q 'PRUEBA PAREJA 1' "$CICLO/src/main/java/edu/masanz/da/ut4/mineria/simulacion/Simulador1.java"
grep -q 'PRUEBA PAREJA 2' "$CICLO/src/main/java/edu/masanz/da/ut4/mineria/simulacion/Simulador2.java"
grep -q 'MINERÍA ESPACIAL' "$CICLO/datos-dashboard/ultimo-panel.txt"
HISTORIAL=("$CICLO"/datos-dashboard/*/historial.csv)
[[ "$(wc -l < "${HISTORIAL[0]}")" -eq 11 ]]
printf 'Correcto el ciclo completo: fetch, merge grupal, compilación, diez evaluaciones e intervalo local.\n'
