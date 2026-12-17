package edu.masanz.da.ut4.mineria.profesorado;

import java.io.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

/** Una evaluación completa por ejecución; el script Bash decide cuándo repetir. */
public class DashboardMain {
    public static void main(String[] args) {
        Runtime.getRuntime().addShutdownHook(new Thread(Evaluador::detenerActivo));
        try { ejecutar(); }
        catch (Exception error) {
            if (error instanceof InterruptedException) Thread.currentThread().interrupt();
            System.err.println("\nDASHBOARD DETENIDO: " + error.getClass().getSimpleName() + ": " + error.getMessage());
            System.err.println("No se ha publicado una clasificación parcial. Revisa la configuración o los archivos de resultados.");
            System.exit(1);
        }
    }
    private static void ejecutar() throws Exception {
        ConfiguracionDashboard c = ConfiguracionDashboard.cargar(Path.of("").toAbsolutePath().normalize());
        Files.createDirectories(c.datos());
        try (FileChannel canal = FileChannel.open(c.datos().resolve("dashboard.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             FileLock bloqueo = canal.tryLock()) {
            if (bloqueo == null) throw new IllegalStateException("Ya hay otra evaluación en marcha.");
            Path ultimoPanel = c.datos().resolve("ultimo-panel.txt");
            if (Files.exists(ultimoPanel)) PanelConsola.mostrar(Files.readString(ultimoPanel, StandardCharsets.UTF_8), c.colores());
            System.out.println("\nEvaluando las diez parejas... El panel anterior se conserva hasta terminar.");
            AlmacenResultados almacen = new AlmacenResultados(c);
            List<ResultadoPareja> anteriores = almacen.anteriores();
            String fecha = Instant.now().toString(), revision = Evaluador.git(c.raiz(), "rev-parse", "--short", "HEAD");
            Path ejecucion = c.carpetaManga().resolve("evaluaciones").resolve(fecha.replace(':', '-') + "-" + UUID.randomUUID().toString().substring(0, 8));
            Files.createDirectories(ejecucion);
            Properties manifiesto = new Properties();
            manifiesto.setProperty("fecha", fecha); manifiesto.setProperty("manga", c.manga()); manifiesto.setProperty("configuracion.sha256", c.clave());
            manifiesto.setProperty("revision.integracion", revision); manifiesto.setProperty("repeticiones", "" + c.repeticiones());
            manifiesto.setProperty("timeout.segundos", "" + c.timeoutSegundos()); manifiesto.setProperty("memoria.mb", "" + c.memoriaMb());
            for (int i = 0; i < c.escenarios().size(); i++) manifiesto.setProperty("escenario." + (i + 1), c.escenarios().get(i).toString());
            AlmacenResultados.escribir(ejecucion.resolve("configuracion.properties"), manifiesto);
            List<ResultadoPareja> resultados = new ArrayList<>();
            for (int numero = 1; numero <= 10; numero++) resultados.add(Evaluador.evaluar(c, numero, ejecucion));
            String terminado = Instant.now().toString();
            almacen.guardar(resultados, terminado, revision, ejecucion);
            String plano = PanelConsola.renderizar(c, resultados, anteriores, almacen.validos(), terminado, revision, false);
            AlmacenResultados.textoAtomico(ultimoPanel, plano);
            PanelConsola.mostrar(PanelConsola.renderizar(c, resultados, anteriores, almacen.validos(), terminado, revision, c.colores()), c.colores());
        }
    }
}
