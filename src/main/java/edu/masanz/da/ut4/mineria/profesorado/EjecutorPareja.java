package edu.masanz.da.ut4.mineria.profesorado;

import edu.masanz.da.ut4.mineria.modelo.Nave;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Proceso hijo: evalúa una pareja y deja un resultado estructurado independiente de la consola. */
public class EjecutorPareja {
    public static void main(String[] args) throws Exception {
        // Impide que un println dentro de un bucle llene el disco antes del timeout.
        PrintStream salida = new PrintStream(new SalidaLimitada(System.out, 2 * 1024 * 1024), true, StandardCharsets.UTF_8);
        System.setOut(salida); System.setErr(salida);
        Path trabajo = Path.of(System.getProperty("dashboard.trabajo"));
        Properties p = AlmacenResultados.leer(trabajo), resultado = new Properties();
        Path destino = Path.of(p.getProperty("resultado")), detalle = destino.resolveSibling("partidas.csv");
        try (BufferedWriter csv = Files.newBufferedWriter(detalle, StandardCharsets.UTF_8)) {
            csv.write(AlmacenResultados.csv("escenario", "universo", "capacidad", "rondas", "repeticion", "entregado", "en_base", "carga", "energia", "rondas_utilizadas"));
            int numero = Integer.parseInt(p.getProperty("pareja"));
            int repeticiones = Integer.parseInt(p.getProperty("repeticiones"));
            int escenarios = Integer.parseInt(p.getProperty("escenarios"));
            Class<?> tipo = Class.forName("edu.masanz.da.ut4.mineria.simulacion.Simulador" + numero);
            Constructor<?> constructor = tipo.getConstructor(String.class, int.class);
            Method resolver = tipo.getMethod("resolver", String.class, int.class);
            Method rondasUsadas = tipo.getMethod("getRondasUtilizadas");
            long entregado = 0, carga = 0; int bases = 0, partidas = 0;
            for (int i = 1; i <= escenarios; i++) {
                String id = p.getProperty("escenario." + i + ".universo");
                int capacidad = Integer.parseInt(p.getProperty("escenario." + i + ".capacidad"));
                int rondas = Integer.parseInt(p.getProperty("escenario." + i + ".rondas"));
                for (int repeticion = 1; repeticion <= repeticiones; repeticion++) {
                    Object simulador = constructor.newInstance(p.getProperty("nombre"), capacidad);
                    Object devuelto = resolver.invoke(simulador, id, rondas);
                    if (!(devuelto instanceof Nave nave)) throw new IllegalStateException("resolver no ha devuelto una Nave.");
                    String nombreNave = nave.getNombre();
                    if (nombreNave != null) nombreNave = nombreNave.replaceAll("[\\p{Cntrl}]", " ").trim();
                    if (!resultado.containsKey("nombre") && nombreNave != null && !nombreNave.isEmpty()) {
                        resultado.setProperty("nombre", nombreNave);
                        // Permite recuperar la identidad aunque una partida posterior agote el tiempo.
                        AlmacenResultados.escribir(destino, resultado);
                    }
                    int utilizadas = (Integer) rondasUsadas.invoke(simulador);
                    if (nave.getEntregado() < 0 || nave.getBodega().getCapacidad() != capacidad
                            || nave.getBodega().getCarga() < 0 || nave.getBodega().getCarga() > capacidad
                            || nave.getBateria().getEnergia() < 0 || nave.getBateria().getEnergia() > nave.getBateria().getCapacidad()
                            || utilizadas < 0 || utilizadas > rondas) throw new IllegalStateException("El estado devuelto incumple los límites de la partida.");
                    entregado += nave.getEntregado(); carga += nave.getBodega().getCarga();
                    if (nave.estaEnBase()) bases++;
                    partidas++;
                    csv.write(AlmacenResultados.csv(i, id, capacidad, rondas, repeticion, nave.getEntregado(), nave.estaEnBase(),
                            nave.getBodega().getCarga(), nave.getBateria().getEnergia(), utilizadas));
                    csv.flush();
                }
            }
            resultado.setProperty("estado", "OK"); resultado.setProperty("media", "" + entregado / (double) partidas);
            resultado.setProperty("enBase", "" + bases); resultado.setProperty("partidas", "" + partidas);
            resultado.setProperty("cargaMedia", "" + carga / (double) partidas); resultado.setProperty("mensaje", "");
        } catch (Throwable error) {
            Throwable causa = error;
            while (causa instanceof InvocationTargetException && causa.getCause() != null) causa = causa.getCause();
            causa.printStackTrace();
            resultado.setProperty("estado", "ERROR");
            String mensaje = causa.getClass().getSimpleName() + ": " + String.valueOf(causa.getMessage());
            resultado.setProperty("mensaje", mensaje.substring(0, Math.min(500, mensaje.length())));
        }
        AlmacenResultados.escribir(destino, resultado);
    }

    private static class SalidaLimitada extends OutputStream {
        private final OutputStream destino;
        private int restantes;
        SalidaLimitada(OutputStream destino, int maximo) { this.destino = destino; restantes = maximo; }
        @Override public synchronized void write(int valor) throws IOException {
            if (restantes > 0) { destino.write(valor); restantes--; }
        }
        @Override public synchronized void write(byte[] datos, int inicio, int longitud) throws IOException {
            int admitidos = Math.min(restantes, longitud);
            if (admitidos > 0) { destino.write(datos, inicio, admitidos); restantes -= admitidos; }
        }
        @Override public void flush() throws IOException { destino.flush(); }
    }
}
