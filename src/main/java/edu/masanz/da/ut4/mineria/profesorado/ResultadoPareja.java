package edu.masanz.da.ut4.mineria.profesorado;

import java.util.*;

/** Resultado de una evaluación completa. Un error nunca se convierte en una media parcial. */
public record ResultadoPareja(int numero, String nombre, String estado, double media, int enBase,
        int partidas, double cargaMedia, String mensaje, String revision, String huella, String fecha, String log) {
    public boolean correcto() { return estado.equals("OK"); }

    /** Empates comparten posición: 1, 1, 3. Solo puntúa la media de mineral entregado. */
    public static Map<Integer, Integer> posiciones(List<ResultadoPareja> resultados) {
        List<ResultadoPareja> orden = resultados.stream().filter(ResultadoPareja::correcto)
                .sorted(Comparator.comparingDouble(ResultadoPareja::media).reversed().thenComparingInt(ResultadoPareja::numero)).toList();
        Map<Integer, Integer> posiciones = new HashMap<>();
        int puesto = 0;
        for (int i = 0; i < orden.size(); i++) {
            if (i == 0 || Double.compare(orden.get(i).media(), orden.get(i - 1).media()) != 0) puesto = i + 1;
            posiciones.put(orden.get(i).numero(), puesto);
        }
        return posiciones;
    }
}
