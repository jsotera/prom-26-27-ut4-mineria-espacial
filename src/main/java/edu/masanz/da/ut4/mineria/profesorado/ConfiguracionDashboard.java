package edu.masanz.da.ut4.mineria.profesorado;

import edu.masanz.da.ut4.mineria.simulacion.GeneradorEspacio;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;

/** Configuración exclusiva del profesor, independiente de Conf y de los main del alumnado. */
public record ConfiguracionDashboard(Path raiz, String manga, String clave, int repeticiones,
        int timeoutSegundos, int memoriaMb, int intervaloSegundos, boolean colores,
        List<Escenario> escenarios, Map<Integer, String> nombres) {
    public record Escenario(String universo, int capacidad, int rondas) {}

    public static ConfiguracionDashboard cargar(Path raiz) throws Exception {
        Properties p = new Properties();
        leer(p, raiz.resolve("profesorado/dashboard.properties"), true);
        leer(p, raiz.resolve("profesorado/dashboard.local.properties"), false);
        String manga = p.getProperty("manga", "ut4-01").trim();
        if (!manga.matches("[A-Za-z0-9_-]{1,60}")) throw new IllegalArgumentException("manga debe usar letras, números, guiones o guiones bajos.");
        int rep = numero(p, "repeticiones", 3, 1, 1000);
        int timeout = numero(p, "timeout.segundos", 10, 1, 3600);
        int memoria = numero(p, "memoria.mb", 128, 32, 4096);
        int intervalo = numero(p, "intervalo.segundos", 300, 1, 86400);
        String color = p.getProperty("colores", "true").trim();
        if (!color.equals("true") && !color.equals("false")) throw new IllegalArgumentException("colores debe ser true o false.");
        List<Escenario> escenarios = new ArrayList<>();
        StringBuilder firma = new StringBuilder(manga + ";" + rep + ";" + timeout + ";" + memoria);
        List<Integer> indices = p.stringPropertyNames().stream().filter(k -> k.startsWith("escenario."))
                .map(k -> Integer.parseInt(k.substring(10))).sorted().toList();
        for (int indice : indices) {
            String[] partes = p.getProperty("escenario." + indice).trim().split(";", -1);
            if (partes.length != 3) throw new IllegalArgumentException("Cada escenario debe ser ID;capacidad;rondas.");
            String id = partes[0].trim();
            if (!id.matches("(?:dimi|peque|medio|grande|gigante)-[0-9]{4}")) throw new IllegalArgumentException("Usa un ID concreto en escenario." + indice + ", no un selector random.");
            int capacidad = Integer.parseInt(partes[1].trim()), rondas = Integer.parseInt(partes[2].trim());
            if (capacidad <= 0 || rondas < 0 || rondas > 100000) throw new IllegalArgumentException("Capacidad positiva y rondas entre 0 y 100000.");
            GeneradorEspacio.cargar(id);
            escenarios.add(new Escenario(id, capacidad, rondas));
            firma.append(';').append(id).append(';').append(capacidad).append(';').append(rondas);
            try (InputStream entrada = GeneradorEspacio.class.getResourceAsStream("/universos/U-" + id + ".csv")) {
                firma.append(';').append(huella(entrada.readAllBytes()));
            }
        }
        if (escenarios.isEmpty()) throw new IllegalArgumentException("Configura al menos un escenario.");
        // Un cambio de reglas comunes también separa la clasificación en una manga nueva.
        Path fuentes = raiz.resolve("src/main/java/edu/masanz/da/ut4/mineria");
        if (Files.isDirectory(fuentes)) {
            try (var rutas = Files.walk(fuentes)) {
                for (Path ruta : rutas.filter(f -> f.toString().endsWith(".java"))
                        .filter(f -> !f.startsWith(fuentes.resolve("profesorado")))
                        .filter(f -> !f.getFileName().toString().matches("Simulador[0-9]+\\.java"))
                        .sorted().toList()) firma.append(';').append(huella(Files.readAllBytes(ruta)));
            }
        }
        Map<Integer, String> nombres = new LinkedHashMap<>();
        for (int n = 1; n <= 10; n++) {
            String nombre = p.getProperty("pareja." + n, "Pareja " + n).trim();
            if (nombre.isEmpty()) nombre = "Pareja " + n;
            nombres.put(n, nombre.replaceAll("[\\p{Cntrl}]", " "));
        }
        return new ConfiguracionDashboard(raiz, manga, huella(firma.toString().getBytes(StandardCharsets.UTF_8)).substring(0, 12),
                rep, timeout, memoria, intervalo, Boolean.parseBoolean(color), List.copyOf(escenarios), Map.copyOf(nombres));
    }

    private static void leer(Properties p, Path archivo, boolean obligatorio) throws IOException {
        if (!Files.exists(archivo)) {
            if (obligatorio) throw new FileNotFoundException("No se encuentra " + archivo + ". Ejecuta el script desde este proyecto.");
            return;
        }
        try (Reader r = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) { p.load(r); }
    }

    private static int numero(Properties p, String clave, int defecto, int min, int max) {
        int valor = Integer.parseInt(p.getProperty(clave, "" + defecto).trim());
        if (valor < min || valor > max) throw new IllegalArgumentException(clave + " debe estar entre " + min + " y " + max);
        return valor;
    }

    public static String huella(byte[] datos) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(datos)); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    public Path datos() { return raiz.resolve("datos-dashboard"); }
    public Path carpetaManga() { return datos().resolve(manga + "-" + clave); }
    public int partidas() { return repeticiones * escenarios.size(); }
}
