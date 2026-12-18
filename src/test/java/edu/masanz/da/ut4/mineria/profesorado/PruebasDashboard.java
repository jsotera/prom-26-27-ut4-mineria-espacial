package edu.masanz.da.ut4.mineria.profesorado;

import javax.tools.ToolProvider;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

/** Pruebas de integración sin dependencias externas. Las clases averiadas solo existen en carpetas temporales. */
public class PruebasDashboard {
    private static int comprobaciones;
    private static void comprobar(boolean condicion, String mensaje) {
        comprobaciones++;
        if (!condicion) throw new AssertionError(mensaje);
    }
    public static void main(String[] args) throws Exception {
        Path temporal = Files.createTempDirectory("mineria-dashboard-pruebas-");
        Path fuentes = temporal.resolve("src/main/java/edu/masanz/da/ut4/mineria/simulacion");
        Files.createDirectories(fuentes); Files.createDirectories(temporal.resolve("profesorado"));
        Path archivoConfig = temporal.resolve("profesorado/dashboard.properties");
        String config = "manga=pruebas\nrepeticiones=2\ntimeout.segundos=2\nmemoria.mb=64\ncolores=false\nescenario.1=dimi-8450;20;20\npareja.1=Nombre del profesor Ñ\n";
        Files.writeString(archivoConfig, config, StandardCharsets.UTF_8);
        String cpOriginal = System.getProperty("java.class.path");
        Path clases = temporal.resolve("clases"); Files.createDirectories(clases);
        List<String> opciones = new ArrayList<>(List.of("--release", "25", "-encoding", "UTF-8", "-cp", cpOriginal, "-d", clases.toString()));
        String normal = "Asteroide base=new Asteroide(\"BASE\",0,0,0,0); Asteroide mina=new Asteroide(\"MINA\",1,1,1,0); base.conectar(1,mina,1); Nave nave=new Nave(nombre,new Bateria(100),new Bodega(capacidad),base); nave.saltar(1); nave.extraer(); nave.regresarPaso(); return nave;";
        for (int n = 1; n <= 10; n++) {
            String cuerpo = switch (n) {
                case 2 -> "if(llamadas++>0)throw new IllegalStateException(\"fallo deliberado\");" + normal;
                case 3 -> "if(llamadas++>0){while(true) { Thread.onSpinWait(); }}" + normal;
                case 4 -> "System.exit(0); return null;";
                case 5 -> "while(true) { System.out.println(\"x\".repeat(10000)); }";
                case 6 -> "return null;";
                case 8 -> "throw new AssertionError(\"Error del alumno\");";
                default -> normal;
            };
            String nombrePropio = switch (n) {
                case 1 -> "\"Javi; Aitor y Ñ\"";
                case 2 -> "\"Pareja con excepción\"";
                case 3 -> "\"Pareja con timeout\"";
                case 9 -> "\"   \"";
                case 10 -> "null";
                default -> "nombre";
            };
            String src = "package edu.masanz.da.ut4.mineria.simulacion; import edu.masanz.da.ut4.mineria.modelo.*; public class Simulador" + n
                    + " { private static int llamadas; private String nombre; private int capacidad; public Simulador" + n + "(String nombre,int capacidad){this.nombre=" + nombrePropio + ";this.capacidad=capacidad; }"
                    + " public Nave resolver(String id,int rondas){" + cuerpo + "} public int getRondasUtilizadas(){return " + (n == 7 ? "999" : "3") + ";} }";
            Path fuente = fuentes.resolve("Simulador" + n + ".java"); Files.writeString(fuente, src, StandardCharsets.UTF_8); opciones.add(fuente.toString());
        }
        comprobar(ToolProvider.getSystemJavaCompiler().run(null, null, null, opciones.toArray(String[]::new)) == 0, "Compilar fixtures temporales");
        ConfiguracionDashboard c = ConfiguracionDashboard.cargar(temporal);
        comprobar(c.partidas() == 2 && c.nombres().get(1).contains("Ñ"), "Configuración UTF-8 y número de partidas");
        Path ejecucion = c.carpetaManga().resolve("evaluaciones/primera"); Files.createDirectories(ejecucion);
        System.setProperty("java.class.path", clases + java.io.File.pathSeparator + cpOriginal);
        List<ResultadoPareja> resultados = new ArrayList<>();
        try {
            for (int n = 1; n <= 10; n++) resultados.add(Evaluador.evaluar(c, n, ejecucion));
        } finally { System.setProperty("java.class.path", cpOriginal); }
        comprobar(resultados.size() == 10, "Evaluación continúa tras los fallos");
        comprobar(resultados.get(0).nombre().equals("Javi; Aitor y Ñ") && !resultados.get(0).nombre().equals(c.nombres().get(1)), "El nombre viene de la nave, no de la configuración");
        comprobar(resultados.get(0).correcto() && resultados.get(0).media() == 1 && resultados.get(0).enBase() == 2, "Media real de mineral entregado y regresos");
        comprobar(resultados.get(1).estado().equals("ERROR") && resultados.get(1).mensaje().contains("fallo deliberado"), "Excepción identificada");
        comprobar(resultados.get(2).estado().equals("TIMEOUT"), "Bucle infinito cortado");
        comprobar(resultados.get(1).nombre().equals("Pareja con excepción"), "Nombre conservado tras una excepción posterior");
        comprobar(resultados.get(2).nombre().equals("Pareja con timeout"), "Nombre conservado tras un timeout posterior");
        comprobar(resultados.get(8).nombre().equals(c.nombres().get(9)) && resultados.get(9).nombre().equals(c.nombres().get(10)), "Nombres vacíos o nulos usan el respaldo");
        comprobar(resultados.get(3).estado().equals("ERROR"), "System.exit sin resultado identificado");
        comprobar(resultados.get(4).estado().equals("TIMEOUT"), "Bucle de salida cortado");
        comprobar(Files.size(Path.of(resultados.get(4).log())) <= 2 * 1024 * 1024, "Registro acotado a 2 MiB");
        comprobar(resultados.get(5).estado().equals("ERROR"), "Nave nula identificada");
        comprobar(resultados.get(6).estado().equals("ERROR"), "Rondas inválidas identificadas");
        comprobar(resultados.get(7).estado().equals("ERROR") && resultados.get(7).mensaje().contains("AssertionError"), "Error de Java identificado");
        comprobar(resultados.get(8).correcto() && resultados.get(9).correcto(), "Las últimas parejas se evalúan pese a los fallos anteriores");
        comprobar(!ResultadoPareja.posiciones(resultados).containsKey(2), "Errores fuera de la clasificación");
        comprobar(ResultadoPareja.posiciones(resultados).get(1) == 1 && ResultadoPareja.posiciones(resultados).get(9) == 1, "Empates comparten posición");
        List<String> detalle = Files.readAllLines(ejecucion.resolve("pareja1/partidas.csv"), StandardCharsets.UTF_8);
        comprobar(detalle.size() == 3 && detalle.get(1).contains("dimi-8450"), "Detalle de cada partida guardado");
        AlmacenResultados almacen = new AlmacenResultados(c);
        String fecha = Instant.now().toString(); almacen.guardar(resultados, fecha, "revision-a", ejecucion);
        AlmacenResultados reabierto = new AlmacenResultados(c);
        comprobar(reabierto.anteriores().equals(resultados), "Resultados sobreviven a reinicio");
        comprobar(reabierto.validos().size() == 3, "Solo los correctos son últimos válidos");
        ResultadoPareja r = resultados.get(0);
        ResultadoPareja error = new ResultadoPareja(1, r.nombre(), "ERROR", 0, 0, r.partidas(), 0, "nuevo error", "revision-b", "otra-huella", fecha, r.log());
        List<ResultadoPareja> siguientes = new ArrayList<>(resultados); siguientes.set(0, error);
        Path segunda = c.carpetaManga().resolve("evaluaciones/segunda"); Files.createDirectories(segunda);
        reabierto.guardar(siguientes, fecha, "revision-b", segunda);
        AlmacenResultados finalizado = new AlmacenResultados(c);
        comprobar(finalizado.anteriores().get(0).estado().equals("ERROR"), "Error actual conservado");
        comprobar(finalizado.validos().stream().anyMatch(x -> x.numero() == 1 && x.media() == 1), "Último válido no se pierde tras error");
        Path averiada = fuentes.resolve("Simulador1.java");
        Files.writeString(averiada, "package edu.masanz.da.ut4.mineria.simulacion; import edu.masanz.da.ut4.mineria.modelo.Nave; public class Simulador1 { public Simulador1(String n,int c){} public Nave resolver(String id,int r){throw new IllegalStateException(\"sin nave\");} public int getRondasUtilizadas(){return 0;} }", StandardCharsets.UTF_8);
        comprobar(ToolProvider.getSystemJavaCompiler().run(null, null, null, "-encoding", "UTF-8", "-cp", cpOriginal, "-d", clases.toString(), averiada.toString()) == 0, "Compilar fallo anterior a crear nave");
        System.setProperty("java.class.path", clases + java.io.File.pathSeparator + cpOriginal);
        try {
            ResultadoPareja sinNave = Evaluador.evaluar(c, 1, c.carpetaManga().resolve("evaluaciones/sin-nave"));
            comprobar(sinNave.estado().equals("ERROR") && sinNave.nombre().equals("Javi; Aitor y Ñ"), "Se recupera el último nombre válido si no se devuelve nave");
        } finally { System.setProperty("java.class.path", cpOriginal); }

        String panel = PanelConsola.renderizar(c, siguientes, resultados, finalizado.validos(), fecha, "revision-b", false);
        comprobar(panel.contains("Último válido") && panel.contains("fuera de la clasificación actual"), "Panel distingue válido anterior y error actual");
        List<String> historia = Files.readAllLines(c.carpetaManga().resolve("historial.csv"), StandardCharsets.UTF_8);
        comprobar(historia.size() == 21, "Dos actualizaciones, diez filas cada una y una cabecera");
        comprobar(historia.get(2).contains("\"ERROR\";\"\";\"\";\"2\";\"\""), "Errores sin puntuación ficticia en CSV");
        comprobar(historia.get(1).contains("\"Javi; Aitor y Ñ\""), "CSV escapa separadores y conserva nombres");
        List<ResultadoPareja> orden = new ArrayList<>();
        orden.add(cambiarMedia(resultados.get(0), 5)); orden.add(cambiarMedia(resultados.get(8), 5)); orden.add(cambiarMedia(resultados.get(9), 2));
        comprobar(ResultadoPareja.posiciones(orden).get(10) == 3, "Ranking de competición 1,1,3");
        Files.writeString(temporal.resolve("profesorado/dashboard.local.properties"), "pareja.1=Otros nombres\nintervalo.segundos=12\n", StandardCharsets.UTF_8);
        ConfiguracionDashboard nombres = ConfiguracionDashboard.cargar(temporal);
        comprobar(nombres.clave().equals(c.clave()) && nombres.intervaloSegundos() == 12, "Nombres e intervalo no cambian de manga");
        Files.writeString(temporal.resolve("profesorado/dashboard.local.properties"), "repeticiones=3\n", StandardCharsets.UTF_8);
        ConfiguracionDashboard nueva = ConfiguracionDashboard.cargar(temporal);
        comprobar(!nueva.clave().equals(c.clave()) && new AlmacenResultados(nueva).anteriores().isEmpty(), "Otra batería crea manga sin posiciones anteriores");
        Files.writeString(temporal.resolve("profesorado/dashboard.local.properties"), "escenario.1=dimi-random;20;20\n", StandardCharsets.UTF_8);
        boolean rechazado = false;
        try { ConfiguracionDashboard.cargar(temporal); } catch (IllegalArgumentException ex) { rechazado = true; }
        comprobar(rechazado, "Selectores random rechazados en batería compartida");
        System.out.println("Correctas " + comprobaciones + " comprobaciones de dashboard. Datos temporales: " + temporal);
    }
    private static ResultadoPareja cambiarMedia(ResultadoPareja r, double media) {
        return new ResultadoPareja(r.numero(), r.nombre(), r.estado(), media, r.enBase(), r.partidas(), r.cargaMedia(), r.mensaje(), r.revision(), r.huella(), r.fecha(), r.log());
    }
}
