package edu.masanz.da.ut4.mineria.profesorado;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Panel fijo: la salida detallada de las simulaciones queda en los registros. */
public class PanelConsola {
    public static String renderizar(ConfiguracionDashboard c, List<ResultadoPareja> resultados,
            List<ResultadoPareja> anteriores, List<ResultadoPareja> validos, String fecha, String revision, boolean color) {
        String cyan = color ? "\033[36m" : "", verde = color ? "\033[32m" : "", rojo = color ? "\033[31m" : "", reset = color ? "\033[0m" : "";
        StringBuilder s = new StringBuilder(cyan + "MINERÍA ESPACIAL — CLASIFICACIÓN\n" + reset);
        s.append("Manga: ").append(c.manga()).append(" / ").append(c.clave()).append(" | Actualizado: ").append(hora(fecha)).append(" | Git: ").append(revision).append('\n');
        s.append("Próxima actualización automática: tras ").append(c.intervaloSegundos()).append(" s si el script sigue activo.\n");
        s.append("Media de mineral entregado | ").append(c.escenarios().size()).append(" escenarios × ").append(c.repeticiones()).append(" partidas | carga pendiente no puntúa.\n\n");
        s.append(String.format("%-4s %-23s %9s %9s %8s %-10s %s%n", "POS", "PAREJA", "MEDIA", "EN BASE", "CAMBIO", "CÓDIGO", "ESTADO"));
        s.append("──────────────────────────────────────────────────────────────────────────────────────────\n");
        Map<Integer, Integer> puestos = ResultadoPareja.posiciones(resultados), previos = ResultadoPareja.posiciones(anteriores);
        List<ResultadoPareja> orden = new ArrayList<>(resultados);
        orden.sort(Comparator.comparingInt((ResultadoPareja r) -> puestos.getOrDefault(r.numero(), Integer.MAX_VALUE)).thenComparingInt(ResultadoPareja::numero));
        for (ResultadoPareja r : orden) {
            Integer p = puestos.get(r.numero()), a = previos.get(r.numero());
            String cambio = p == null || a == null ? "—" : a.equals(p) ? "=" : (a > p ? "↑ " : "↓ ") + Math.abs(a - p);
            ResultadoPareja previo = anteriores.stream().filter(x -> x.numero() == r.numero()).findFirst().orElse(null);
            String estado = r.correcto() ? previo == null ? "Evaluado" : previo.huella().equals(r.huella()) ? "Sin cambios de código" : "Nueva versión" : r.estado();
            s.append(r.correcto() ? verde : rojo).append(String.format(Locale.forLanguageTag("es-ES"), "%-4s %-23s %9s %9s %8s %-10s %s%n",
                    p == null ? "—" : p, recortar(r.numero() + ". " + r.nombre(), 23),
                    r.correcto() ? String.format(Locale.forLanguageTag("es-ES"), "%.2f", r.media()) : "—",
                    r.correcto() ? r.enBase() + "/" + r.partidas() : "—", cambio, r.huella().substring(0, Math.min(8, r.huella().length())), estado)).append(reset);
        }
        s.append('\n');
        for (ResultadoPareja r : orden) if (!r.correcto()) {
            s.append(rojo).append("Pareja ").append(r.numero()).append(": ").append(recortar(r.mensaje(), 150)).append(reset).append('\n');
            validos.stream().filter(v -> v.numero() == r.numero()).findFirst().ifPresent(v ->
                    s.append(String.format(Locale.forLanguageTag("es-ES"), "  Último válido: %.2f | %s | código %s (fuera de la clasificación actual)%n", v.media(), hora(v.fecha()), v.huella().substring(0, Math.min(8, v.huella().length())))));
            s.append("  Registro: ").append(r.log()).append('\n');
        }
        s.append("Resultados e historial: ").append(c.carpetaManga()).append('\n');
        s.append("Los resultados pueden variar con el azar aunque el código sea el mismo.\n");
        return s.toString();
    }
    public static void mostrar(String panel, boolean limpiar) {
        if (limpiar) System.out.print("\033[H\033[2J");
        System.out.print(panel); System.out.flush();
    }
    private static String hora(String fecha) {
        return Instant.parse(fecha).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM HH:mm:ss"));
    }
    private static String recortar(String texto, int limite) {
        String limpio = texto.replaceAll("[\\p{Cntrl}]", " ");
        return limpio.length() <= limite ? limpio : limpio.substring(0, limite - 1) + "…";
    }
}
