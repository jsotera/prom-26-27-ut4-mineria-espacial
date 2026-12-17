# Minería espacial · Comprende, decide y mejora

Actividad por parejas de unas tres horas. El juego se entrega completo.
Se entregan diez clases iguales: `Simulador1` a `Simulador10`. Cada pareja
desarrolla únicamente `elegirAccion()` de su clase y los auxiliares privados que necesite. El enunciado está en `enunciado.html`.

## Primero: juega y analiza

Abre el proyecto Maven en IntelliJ con JDK 25 y ejecuta `app.Main.main`.
No hay dependencias externas de ejecución. Prueba bien la partida manual
y lee las clases y sus Javadoc antes de programar decisiones.

El paquete es `edu.masanz.da.ut4.mineria`. La consola muestra cantidades y
colores: energía verde, bodega magenta, errores rojos y conexiones cian.
Las opciones 1–4 son conexiones locales; 5 extrae, 6 reposta, 7 regresa
**un único salto**, 8 consulta las opciones y 0 finaliza.

Intro o una entrada desconocida muestran el aviso y el menú sin gastar ronda.
Cada intento de acción 1–7 consume una ronda, aunque se rechace. El 0 y la
consulta manual de opciones no consumen ronda. Fuera de BASE, extraer de un
asteroide vacío también gasta 5 de energía.

## Configuración de la partida

Main utiliza directamente los valores escritos en `util.Conf`:

```java
public static final String NOMBRE_NAVE = "Tripulación";
public static final String UNIVERSO_PREDETERMINADO = "dimi-8450";
public static final int CAPACIDAD_BODEGA = 20;
public static final int TURNOS = 40;
```

Main inicia el juego manual. Para ejecutar la estrategia automática se inicia
el método main del simulador de la pareja: Simulador1.main, Simulador2.main, etc.
Todos utilizan los mismos valores de Conf. Para comparar partidas, cambia el
universo, la capacidad (20, 30, 50, etc.) y el límite de rondas localmente y vuelve
a ejecutar tu simulador. Los cambios de Conf no se incluyen en la entrega.
La capacidad debe ser positiva. El límite global admite cero rondas y rechaza
valores negativos. Los costes de salto y extracción son 5 y la batería admite 100.

## Después: decide y mejora

`SimuladorN.resolver(String idUniverso, int maxRondas)` ya está implementado:
crea objetos nuevos, llama una vez por ronda a `elegirAccion`, pasa el número
al motor y devuelve la nave final. En el método de decisión solo se consulta el
estado mediante getters y consultas sin efectos. No se ejecutan acciones ni
se modifican nave, batería, bodega, asteroides o motor.

Se pueden añadir métodos privados y memoria propia. Si se conserva memoria
entre decisiones, se debe gestionar también su inicio en cada partida.
No se necesitan interfaces Java ni implementar las reglas del juego.
El retorno provisional 0 termina de inmediato la simulación hasta que se
desarrolle la decisión.

También se puede probar directamente:

```java
Simulador1 simulador = new Simulador1("Equipo", 30);
Nave resultado = simulador.resolver("peque-random", 40);
```

El estado final se consulta en la Nave devuelta: mineral entregado, carga,
energía y ubicación. SimuladorN.getRondasUtilizadas() conserva las rondas usadas.
Prueba varios universos, capacidades y repeticiones; compara la media y el rango
de resultados y documenta qué cambios funcionan y por qué.

## Recursos y regreso

Los asteroides conservan reservas finitas. Cada extracción descuenta el
resultado aunque no quepa en la nave y se pierda. El rango se adapta a lo
restante. El combustible nunca supera 20 y su sobrante permanece en el nodo.
La misma referencia conserva sus recursos al visitarla por otro camino.

Al llegar a BASE se entrega toda la carga, se repone la batería y se borra el
historial. La ruta es un String de enlaces locales de regreso, no un camino
mínimo. Cada opción 7 deshace uno de esos saltos, cuesta 5 de energía y una
ronda, y permite decidir otra acción en la siguiente ronda.

## Catálogo de universos y carga

Se incluyen 100 universos guardados en `src/main/resources/universos`, 20 por
categoría: mini (2–4 asteroides), pequeño (6–12), mediano (25–60), grande
(150–300) y profundo (500–800), sin contar BASE. Los grandes tienen profundidad
mínima 110 saltos; ni ellos ni los profundos se exploran enteros en 100 rondas.
Los mini permiten una exploración completa con una planificación sencilla.

Cada ID conserva mapa, nombres y todos los recursos iniciales. Cada partida
crea objetos independientes y fuentes de azar nuevas para las extracciones:
sus cantidades pueden cambiar incluso con el mismo ID. Pueden coincidir por
casualidad; con un intervalo de un único valor coincidirán siempre.
Los nombres de asteroides no expresan orden ni distancia.

Los ID son String con prefijo de tamaño y cuatro cifras aleatorias:
`dimi-`, `peque-`, `medio-`, `grande-` y `gigante-`. Ejemplos: dimi-8450,
peque-1449, medio-6230, grande-5040 y gigante-9296.

Todos estos métodos son estáticos y devuelven un Espacio con objetos nuevos:

```java
Espacio concreto = GeneradorEspacio.cargar("dimi-8450");
Espacio diminuto = GeneradorEspacio.cargarDiminuto();
Espacio pequeno = GeneradorEspacio.cargarPequeno();
Espacio mediano = GeneradorEspacio.cargarMediano();
Espacio grande = GeneradorEspacio.cargarGrande();
Espacio gigante = GeneradorEspacio.cargarGigante();
Espacio aleatorio = GeneradorEspacio.cargarAleatorio();
```

La elección es uniforme entre los 20 candidatos del tamaño indicado o los 100
del catálogo completo. Puede repetirse un mapa. `espacio.getIdUniverso()` permite
recuperar el ID concreto elegido para cargarlo después.
`GeneradorEspacio.listarUniversos()` devuelve el catálogo para consultarlo:

```java
System.out.println(GeneradorEspacio.listarUniversos());
```

`generar(String)` también acepta los selectores `dimi-random`, `peque-random`,
`medio-random`, `grande-random`, `gigante-random` y `random`. Se pueden escribir
en `Conf.UNIVERSO_PREDETERMINADO` o pasar a `SimuladorN.resolver`.
Se elige una sola vez por partida y se muestra el ID concreto al comenzar.
`cargar(String)` exige un ID concreto. La lectura de archivos se entrega resuelta.

El diagrama está disponible en `diagrama-clases.puml`, `.svg` y `.png`.
La puntuación de mineral describe el resultado del juego; no es por sí sola
una calificación.

## Git: rama y archivo de cada pareja

Repositorio: https://github.com/jsotera/prom-26-27-ut4-mineria-espacial

Cada pareja usa parejaN y modifica únicamente
src/main/java/edu/masanz/da/ut4/mineria/simulacion/SimuladorN.java.
Las diez ramas y las diez clases parten de la misma base. El enunciado incluye
la tabla completa y los comandos explicados. Ejemplo para la pareja 1:

```sh
git clone https://github.com/jsotera/prom-26-27-ut4-mineria-espacial.git
cd prom-26-27-ut4-mineria-espacial
git switch --track origin/pareja1
git status --short --branch
```

Configura el autor una vez en este repositorio con tus datos reales:

```sh
git config user.name "Nombre Apellido"
git config user.email "tu-correo@example.com"
```

Antes de comenzar una nueva sesión, con el trabajo anterior guardado:

```sh
git pull --ff-only origin pareja1
```

Después de probar un avance:

```sh
git status --short --branch
git diff -- src/main/java/edu/masanz/da/ut4/mineria/simulacion/Simulador1.java
git add src/main/java/edu/masanz/da/ut4/mineria/simulacion/Simulador1.java
git diff --staged
git commit -m "Pareja 1: mejorar la seleccion de acciones"
git push origin pareja1
```

Para volver a una rama local ya creada: `git switch pareja1`.
Cada pareja sustituye pareja1 y Simulador1.java por su número. No se modifican
los otros simuladores ni se suben cambios de Main, Conf o los modelos.
Necesitáis permiso de escritura en GitHub. Si Git avisa de conflictos,
divergencia o rechaza un push, consultad al profesor.

Usad un ordenador por pareja y cambiad programación y revisión cada cinco minutos.
El profesorado integrará las estrategias en una rama distinta de main.
