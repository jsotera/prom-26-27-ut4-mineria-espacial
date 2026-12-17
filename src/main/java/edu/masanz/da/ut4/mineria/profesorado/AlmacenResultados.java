package edu.masanz.da.ut4.mineria.profesorado;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Conserva estado y últimos resultados válidos de cada manga, además del historial CSV. */
public class AlmacenResultados {
    private final ConfiguracionDashboard config;
    private final Properties estado;
    public AlmacenResultados(ConfiguracionDashboard config) throws IOException {
        this.config = config;
        Files.createDirectories(config.carpetaManga());
        estado = leer(config.carpetaManga().resolve("estado.properties"));
    }
    public List<ResultadoPareja> anteriores() { return resultados("actual."); }
    public List<ResultadoPareja> validos() { return resultados("valido."); }
    private List<ResultadoPareja> resultados(String prefijo) {
        List<ResultadoPareja> lista = new ArrayList<>();
        for (int n = 1; n <= 10; n++) {
            String k = prefijo + n + ".";
            if (!estado.containsKey(k + "estado")) continue;
            lista.add(new ResultadoPareja(n, estado.getProperty(k + "nombre"), estado.getProperty(k + "estado"),
                    Double.parseDouble(estado.getProperty(k + "media")), Integer.parseInt(estado.getProperty(k + "base")),
                    Integer.parseInt(estado.getProperty(k + "partidas")), Double.parseDouble(estado.getProperty(k + "carga")),
                    estado.getProperty(k + "mensaje"), estado.getProperty(k + "revision"), estado.getProperty(k + "huella"),
                    estado.getProperty(k + "fecha"), estado.getProperty(k + "log")));
        }
        return lista;
    }
    public void guardar(List<ResultadoPareja> nuevos, String fecha, String revision, Path ejecucion) throws IOException {
        List<ResultadoPareja> previos = anteriores();
        for (ResultadoPareja r : nuevos) {
            poner("actual.", r);
            if (r.correcto()) poner("valido.", r);
        }
        estado.setProperty("manga", config.manga());
        estado.setProperty("configuracion.sha256", config.clave());
        estado.setProperty("fecha", fecha);
        estado.setProperty("revision.integracion", revision);
        escribir(config.carpetaManga().resolve("estado.properties"), estado);
        String cabecera = csv("fecha", "manga", "configuracion", "revision_integracion", "pareja", "nombre", "revision_clase", "huella_clase", "estado", "media_entregado", "en_base", "partidas", "carga_media", "posicion", "cambio_posicion", "mensaje", "log");
        StringBuilder filas = new StringBuilder();
        Map<Integer, Integer> puestos = ResultadoPareja.posiciones(nuevos), antes = ResultadoPareja.posiciones(previos);
        for (ResultadoPareja r : nuevos) {
            Integer p = puestos.get(r.numero()), anterior = antes.get(r.numero());
            filas.append(csv(fecha, config.manga(), config.clave(), revision, r.numero(), r.nombre(), r.revision(), r.huella(), r.estado(),
                    r.correcto() ? r.media() : "", r.correcto() ? r.enBase() : "", r.partidas(), r.correcto() ? r.cargaMedia() : "", p == null ? "" : p,
                    p == null || anterior == null ? "" : anterior - p, r.mensaje(), r.log()));
        }
        textoAtomico(ejecucion.resolve("clasificacion.csv"), cabecera + filas);
        textoAtomico(config.carpetaManga().resolve("clasificacion.csv"), cabecera + filas);
        Path historial = config.carpetaManga().resolve("historial.csv");
        if (!Files.exists(historial)) Files.writeString(historial, cabecera, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        Files.writeString(historial, filas, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
    }
    private void poner(String prefijo, ResultadoPareja r) {
        String k = prefijo + r.numero() + ".";
        estado.setProperty(k + "nombre", r.nombre()); estado.setProperty(k + "estado", r.estado());
        estado.setProperty(k + "media", "" + r.media()); estado.setProperty(k + "base", "" + r.enBase());
        estado.setProperty(k + "partidas", "" + r.partidas()); estado.setProperty(k + "carga", "" + r.cargaMedia());
        estado.setProperty(k + "mensaje", r.mensaje()); estado.setProperty(k + "revision", r.revision());
        estado.setProperty(k + "huella", r.huella()); estado.setProperty(k + "fecha", r.fecha()); estado.setProperty(k + "log", r.log());
    }
    public static Properties leer(Path archivo) throws IOException {
        Properties p = new Properties();
        if (Files.exists(archivo)) try (Reader r = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) { p.load(r); }
        return p;
    }
    public static void escribir(Path archivo, Properties p) throws IOException {
        StringWriter escritor = new StringWriter(); p.store(escritor, "Dashboard Minería espacial");
        textoAtomico(archivo, escritor.toString());
    }
    public static void textoAtomico(Path archivo, String contenido) throws IOException {
        Files.createDirectories(archivo.toAbsolutePath().getParent());
        Path temporal = Files.createTempFile(archivo.toAbsolutePath().getParent(), "dashboard-", ".tmp");
        try {
            Files.writeString(temporal, contenido, StandardCharsets.UTF_8);
            try { Files.move(temporal, archivo, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temporal, archivo, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temporal); }
    }
    public static String csv(Object... valores) {
        StringJoiner fila = new StringJoiner(";");
        for (Object valor : valores) fila.add("\"" + String.valueOf(valor).replace("\"", "\"\"") + "\"");
        return fila + System.lineSeparator();
    }
}
