# Dashboard del profesor

Todo está en el mismo proyecto y en la rama dashboard. No se modifica la base
de main ni las ramas de las parejas. En Windows requiere JDK 25 y Git. Se ejecuta
con archivos BAT desde PowerShell o CMD, sin Bash ni Python. También se conservan
las versiones SH para quien prefiera Bash. No usa servicios web ni dependencias Java externas.

## Probar ahora, una sola actualización

Abre PowerShell o CMD en la raíz del proyecto y ejecuta:

```powershell
.\profesorado\dashboard.bat
```

También se puede ejecutar DashboardMain desde IntelliJ con la raíz del proyecto
como directorio de trabajo. El script es el punto de entrada recomendado: compila
siempre todas las fuentes en una carpeta nueva, sin reutilizar clases antiguas.
En dashboard las diez estrategias iniciales devuelven 0, por lo que empatan.
El nombre se toma de la nave devuelta por cada simulador. Los comentarios de
presentación no se interpretan automáticamente.

## Configuración

Copia profesorado/dashboard.properties a profesorado/dashboard.local.properties
y edita la copia local. Esta no se sube a Git. Se cargan primero los valores del
archivo común y después las claves de la copia local.

```properties
manga=ut4-01
repeticiones=3
timeout.segundos=10
memoria.mb=128
intervalo.segundos=300
colores=true
escenario.1=dimi-8450;20;30
escenario.2=peque-1449;30;50
escenario.3=medio-6230;20;75
escenario.4=grande-5040;20;100
escenario.5=gigante-9296;30;100
```

La batería predeterminada utiliza cinco universos, uno de cada tamaño, con tres
partidas por universo: 15 partidas por pareja.

Cada escenario contiene ID concreto;capacidad de carga;rondas. Todas las parejas
juegan los mismos escenarios y repeticiones. No se admiten selectores random en
esta configuración: hay que elegir los ID antes de comparar estrategias. Las
extracciones mantienen su azar nuevo en cada partida.

Se puntúa la media de mineral entregado entre todas las partidas de la batería.
Los empates comparten posición (1, 1, 3). La carga pendiente no puntúa; el número
de partidas terminadas en BASE se muestra como información, sin puntos extra.
Se reevalúan las diez parejas en cada actualización, aunque no haya commits nuevos.
Por eso las puntuaciones pueden variar incluso sin cambios de código.

Cambiar manga, escenarios, repeticiones, límites de ejecución o reglas comunes
crea un historial separado automáticamente. Cambiar nombres, colores o intervalo
no reinicia la clasificación. Cambiar un SimuladorN tampoco cambia de manga.
Los indicadores de posición comparan con la actualización completa anterior de
esa misma manga; el primer resultado no muestra subida ni bajada.

## Nombre de cada pareja

Cada pareja lo define en su propia clase SimuladorN. En el constructor que recibe
String nombre e int capacidadBodega, cambia la asignación del atributo:

```java
this.nombre = "Javi y Aitor";
```

La nave que construye resolver conserva ese nombre y el dashboard lo obtiene con
nave.getNombre(). No hace falta configurar los diez nombres en el archivo del profesor.
El número de pareja sigue identificando su rama y su simulador aunque cambie el nombre.

Se utiliza el primer nombre no vacío devuelto en la batería y se conserva si una
partida posterior falla o agota el tiempo. Si no se llega a obtener una nave, se
recupera el nombre del último resultado válido; si tampoco existe, se muestra
Pareja N. Las claves opcionales pareja.N de la configuración quedan como respaldo.

## Qué ocurre si algo falla

- Error de compilación de cualquier clase: se detiene la actualización completa
  y el script periódico. Se conserva el último panel, estado e historial y se
  muestran las primeras líneas del error junto a la ruta del registro completo.
- Error de ejecución: se marca esa pareja como ERROR y se continúa con las demás.
- Timeout: se termina el proceso de esa pareja y se marca TIMEOUT. El límite es
  para la batería completa de la pareja, no para cada partida por separado.
- Un error no recibe una media parcial ni se mezcla con la clasificación actual.
  Se muestra aparte su último resultado válido, con fecha y huella de código.
- Una configuración no válida detiene la evaluación sin publicar resultados parciales.

Cada pareja se ejecuta en una JVM independiente con límite de memoria. Se invoca
resolver(id, rondas) y se consulta la Nave devuelta; nunca se ejecuta el main del
alumnado. Se crea una instancia nueva del simulador por partida. Se conservan
los mensajes en consola.log (máximo 2 MiB por pareja y actualización) y el detalle
de cada partida en partidas.csv.

## Resultados guardados

Todo queda en datos-dashboard/, ignorado por Git:

- ultimo-panel.txt: último panel completo, para recuperar tras un fallo de compilación.
- <manga>-<huella>/estado.properties: evaluación actual y últimos resultados válidos.
- <manga>-<huella>/clasificacion.csv: clasificación más reciente.
- <manga>-<huella>/historial.csv: una fila por pareja y actualización.
- <manga>-<huella>/evaluaciones/<fecha>/ : configuración, resultados y registros de
  las diez parejas de esa actualización.
- compilacion-*.log: salida del compilador, tanto correcta como fallida.

El panel y CSV identifican la versión del código con su SHA-256; también se guarda
el commit que modificó la clase por última vez y el commit global de integración.
Los resultados se escriben solo al terminar las diez parejas. Un bloqueo impide
que dos procesos Java actualicen a la vez el mismo estado. No lances dos scripts
periódicos simultáneamente.

## Crear después la rama competicion, solo en tu ordenador

La herramienta ya se puede probar en dashboard. Cuando quieras reunir las
estrategias, crea la rama local desde dashboard:

```bash
git switch dashboard
git switch -c competicion
```

Si ya tenías una rama competicion creada, incorpora el dashboard así:

```bash
git switch competicion
git merge --no-edit dashboard
```

Después inicia la actualización periódica:

```powershell
.\profesorado\competicion.bat
```

El ciclo hace fetch, merge grupal de origin/pareja1 a origin/pareja10, compilación
y evaluación. Espera el intervalo configurado (300 segundos por defecto) después
de terminar cada evaluación y vuelve a empezar. Ctrl+C lo detiene; confirma la
terminación del proceso por lotes si Windows lo pregunta.
Un conflicto de Git o un error de compilación detiene el ciclo: revisa el problema
y vuelve a lanzarlo cuando esté corregido. No se hacen push desde estos scripts.
La rama competicion permanece local. No mantengas a la vez otro script antiguo
que cambie de rama o ejecute merges sobre esta misma copia del repositorio.

Para recibir futuras mejoras del dashboard, incorpora dashboard a competicion con
un merge. Si trabajas desde otro clon, descarga antes la rama dashboard del remoto.

## Comprobar la herramienta

```powershell
.\profesorado\pruebas.bat
```

Las pruebas crean simuladores averiados en carpetas temporales: no modifican
los diez simuladores del proyecto. Comprueban excepciones, bucles, cierre prematuro,
registros acotados, persistencia, empates, CSV, mangas y fallo global de compilación.
La versión Bash de las pruebas añade un ciclo completo con ramas y commits en
un repositorio temporal local, incluido el merge grupal y el intervalo de
actualización, sin acceder a GitHub.

## Alternativa con Git Bash

Los scripts BAT no llaman a Bash. Si prefieres usar Git Bash o estás en Linux,
se conservan los mismos puntos de entrada en formato SH:

```bash
bash profesorado/dashboard.sh
bash profesorado/competicion.sh
bash profesorado/pruebas.sh
```

Ejecuta solo un ciclo periódico sobre cada copia del repositorio. Usa las
versiones BAT desde una terminal ya abierta para que los errores permanezcan visibles.
Los archivos BAT se entregan con finales de línea de Windows; los SH, con LF.
