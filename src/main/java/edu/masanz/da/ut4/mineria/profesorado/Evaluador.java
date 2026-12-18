package edu.masanz.da.ut4.mineria.profesorado;

import java.io.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Lanza una JVM por pareja. Excepciones, cierres prematuros y timeout afectan solo a esa pareja. */
public class Evaluador {
    private static volatile Process activo;

    public static ResultadoPareja evaluar(ConfiguracionDashboard c, int numero, Path ejecucion) throws InterruptedException {
        String nombre = nombreAnterior(c, numero), fecha = Instant.now().toString();
        String relativo = "src/main/java/edu/masanz/da/ut4/mineria/simulacion/Simulador" + numero + ".java";
        String revision = git(c.raiz(), "log", "-1", "--format=%h", "--", relativo), huella = "sin-fuente";
        Path carpeta = ejecucion.resolve("pareja" + numero), log = carpeta.resolve("consola.log"), resultado = carpeta.resolve("resultado.properties");
        try {
            Files.createDirectories(carpeta);
            huella = ConfiguracionDashboard.huella(Files.readAllBytes(c.raiz().resolve(relativo)));
            Properties trabajo = new Properties();
            trabajo.setProperty("pareja", "" + numero); trabajo.setProperty("nombre", nombre);
            trabajo.setProperty("repeticiones", "" + c.repeticiones()); trabajo.setProperty("escenarios", "" + c.escenarios().size());
            trabajo.setProperty("resultado", resultado.toAbsolutePath().toString());
            for (int i = 0; i < c.escenarios().size(); i++) {
                var e = c.escenarios().get(i); String k = "escenario." + (i + 1) + ".";
                trabajo.setProperty(k + "universo", e.universo()); trabajo.setProperty(k + "capacidad", "" + e.capacidad()); trabajo.setProperty(k + "rondas", "" + e.rondas());
            }
            Path archivo = carpeta.resolve("trabajo.properties"); AlmacenResultados.escribir(archivo, trabajo);
            String ejecutable = Path.of(System.getProperty("java.home"), "bin", System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();
            Process proceso = new ProcessBuilder(ejecutable, "-Xmx" + c.memoriaMb() + "m", "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                    "-Ddashboard.trabajo=" + archivo.toAbsolutePath(), "-cp", System.getProperty("java.class.path"), EjecutorPareja.class.getName())
                    .directory(c.raiz().toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
            activo = proceso; proceso.getOutputStream().close();
            if (!proceso.waitFor(c.timeoutSegundos(), TimeUnit.SECONDS)) {
                detenerActivo();
                nombre = AlmacenResultados.leer(resultado).getProperty("nombre", nombre);
                return fallo(c, numero, nombre, "TIMEOUT", "Superado el máximo de " + c.timeoutSegundos() + " s para evaluar la pareja.", revision, huella, fecha, log);
            }
            Properties p = AlmacenResultados.leer(resultado);
            nombre = p.getProperty("nombre", nombre);
            if (proceso.exitValue() != 0 || !"OK".equals(p.getProperty("estado"))) {
                return fallo(c, numero, nombre, "ERROR", p.getProperty("mensaje", "El proceso terminó sin un resultado válido (salida " + proceso.exitValue() + ")."), revision, huella, fecha, log);
            }
            double media = Double.parseDouble(p.getProperty("media")), carga = Double.parseDouble(p.getProperty("cargaMedia"));
            int partidas = Integer.parseInt(p.getProperty("partidas")), bases = Integer.parseInt(p.getProperty("enBase"));
            if (!Double.isFinite(media) || media < 0 || !Double.isFinite(carga) || carga < 0 || partidas != c.partidas() || bases < 0 || bases > partidas)
                throw new IllegalStateException("Resultado estructurado no válido.");
            return new ResultadoPareja(numero, nombre, "OK", media, bases, partidas, carga, "", revision, huella, fecha, log.toString());
        } catch (IOException | RuntimeException error) {
            return fallo(c, numero, nombre, "ERROR", error.getClass().getSimpleName() + ": " + error.getMessage(), revision, huella, fecha, log);
        } finally { detenerActivo(); }
    }
    private static ResultadoPareja fallo(ConfiguracionDashboard c, int n, String nombre, String estado, String mensaje, String revision, String huella, String fecha, Path log) {
        return new ResultadoPareja(n, nombre, estado, 0, 0, c.partidas(), 0, mensaje, revision, huella, fecha, log.toString());
    }
    private static String nombreAnterior(ConfiguracionDashboard c, int numero) {
        try {
            Properties estado = AlmacenResultados.leer(c.carpetaManga().resolve("estado.properties"));
            return estado.getProperty("valido." + numero + ".nombre", c.nombres().get(numero));
        } catch (IOException e) { return c.nombres().get(numero); }
    }
    public static void detenerActivo() {
        Process proceso = activo;
        if (proceso == null) return;
        proceso.descendants().forEach(p -> { try { p.destroyForcibly(); } catch (RuntimeException ignorado) { } });
        if (proceso.isAlive()) proceso.destroyForcibly();
        activo = null;
    }
    public static String git(Path raiz, String... argumentos) {
        List<String> comando = new ArrayList<>(List.of("git")); comando.addAll(List.of(argumentos));
        try {
            Process proceso = new ProcessBuilder(comando).directory(raiz.toFile()).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            proceso.getOutputStream().close();
            if (!proceso.waitFor(3, TimeUnit.SECONDS)) { proceso.destroyForcibly(); return "local"; }
            String texto = new String(proceso.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).trim();
            return proceso.exitValue() == 0 && !texto.isEmpty() ? texto : "local";
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); return "local"; }
        catch (IOException e) { return "local"; }
    }
}
