package edu.masanz.da.ut4.mineria.simulacion;

import edu.masanz.da.ut4.mineria.gui.GUI;
import edu.masanz.da.ut4.mineria.modelo.Asteroide;
import edu.masanz.da.ut4.mineria.modelo.Bateria;
import edu.masanz.da.ut4.mineria.modelo.Bodega;
import edu.masanz.da.ut4.mineria.modelo.Nave;
import edu.masanz.da.ut4.mineria.util.Conf;

import java.util.Random;

//Somos Iker P. y Fermín.

/** Simulación automática: el alumnado desarrolla únicamente la toma de decisiones. */
public class Simulador4 {
    /** Ejecuta la estrategia de esta pareja con la configuración escrita en Conf. */
    public static void main(String[] args) {
        try {
            GUI.mostrarTitulo("automático", Conf.UNIVERSO_PREDETERMINADO);
            new Simulador4(Conf.NOMBRE_NAVE, Conf.CAPACIDAD_BODEGA)
                    .resolver(Conf.UNIVERSO_PREDETERMINADO, Conf.TURNOS);
        } catch (IllegalArgumentException | IllegalStateException e) {
            GUI.mostrarError(e.getMessage());
        }
    }

    private String nombre;
    private int capacidadBodega;
    private Nave nave;
    private MotorExpedicion motor;

    /** Crea un simulador con el nombre Equipo y la capacidad predeterminada. */
    public Simulador4() { this("Equipo", Conf.CAPACIDAD_BODEGA); }
    /** Conserva el nombre y utiliza la capacidad predeterminada. */
    public Simulador4(String nombre) { this(nombre, Conf.CAPACIDAD_BODEGA); }
    /** Permite comparar una misma lógica con capacidades de bodega positivas distintas. */
    public Simulador4(String nombre, int capacidadBodega) {
        if (capacidadBodega <= 0) throw new IllegalArgumentException("La capacidad de bodega debe ser positiva.");
        this.nombre = "Budimir Balón D'Or";
        this.capacidadBodega = capacidadBodega;
    }
    /** Devuelve la capacidad configurada para sus partidas. */
    public int getCapacidadBodega() { return capacidadBodega; }

    /**
     * Crea una partida nueva, elige y ejecuta una acción por ronda y devuelve
     * la nave final. Cada llamada reconstruye espacio, nave y motor, incluso
     * si se reutiliza el mismo Simulador4. Con cero rondas devuelve la nave inicial.
     * @param idUniverso ID concreto o selector random, dimi-random, peque-random,
     *                   medio-random, grande-random o gigante-random
     * @param maxRondas presupuesto global no negativo
     * @return la nave de esta simulación, con su estado final y mineral entregado
     */
    public Nave resolver(String idUniverso, int maxRondas) {
        if (maxRondas < 0) throw new IllegalArgumentException("El límite de rondas no puede ser negativo.");
        Espacio espacio = GeneradorEspacio.cargarAleatorio();
        GUI.mostrarMensaje(espacio.toString());
        nave = new Nave(nombre, new Bateria(Conf.CAPACIDAD_ENERGIA),
                new Bodega(capacidadBodega), espacio.getBase());
        motor = new MotorExpedicion(nave, maxRondas);
        while (motor.puedeContinuar()) {
            motor.mostrarEstado();
            int opcion = elegirAccion();
            motor.ejecutarAccion(opcion);
        }
        motor.mostrarResultado();
        return nave;
    }

    /** Devuelve las rondas usadas en la última simulación, o 0 antes de la primera. */
    public int getRondasUtilizadas() { return motor == null ? 0 : motor.getRondasUtilizadas(); }
    /** Devuelve las rondas que quedan, o 0 antes de la primera simulación. */
    public int getRondasRestantes() { return motor == null ? 0 : motor.getRondasRestantes(); }

    /**
     * Decide sin modificar los objetos de la partida ni ejecutar acciones.
     * Puede consultar nave, batería, bodega, asteroides y rondas restantes.
     * Devuelve 1..4 para navegar, 5 para extraer, 6 para repostar,
     * 7 para regresar un salto o 0 para terminar. Puede utilizar auxiliares privados.
     * @return opción que ejecutará el motor en esta ronda
     */
    private int elegirAccion() {
        // TODO 01: Elegir una acción numérica a partir del estado de la nave y las rondas restantes, consultando los objetos sin modificarlos ni ejecutar acciones; se pueden crear los métodos privados necesarios.
        Random generador = new Random();
        int eleccion = 0;
        Asteroide actual = nave.getActual();
        Asteroide destino1;
        Asteroide destino2;
        Asteroide destino3;
        Asteroide destino4;
        int mineralDestino1 = 0;
        int mineralDestino2 = 0;
        int mineralDestino3 = 0;
        int mineralDestino4 = 0;
        if (actual.getConexion(1) != null){
            destino1 = actual.getConexion(1);
            mineralDestino1 = destino1.getTotalMineral();
        }
        if (actual.getConexion(2) != null){
            destino2 = actual.getConexion(2);
            mineralDestino2 = destino2.getTotalMineral();
        }
        if (actual.getConexion(3) != null){
            destino3 = actual.getConexion(3);
            mineralDestino3 = destino3.getTotalMineral();
        }
        if (actual.getConexion(4) != null){
            destino4 = actual.getConexion(4);
            mineralDestino4 = destino4.getTotalMineral();
        }

        if (nave.estaEnBase()){
            Asteroide base = actual;
            eleccion = mejorDestino(actual);
        } else {

            if (generador.nextBoolean()){
                eleccion = 5;
            } else {
                if (generador.nextBoolean()){
                    eleccion = 7;
                } else {
                    if (generador.nextBoolean()){
                        eleccion = mejorDestino(actual);
                    } else {
                        eleccion = 7;
                    }
                }
            }

        }
        return eleccion;
    }

    private int mejorDestino(Asteroide actual){
        Asteroide destino1;
        Asteroide destino2;
        Asteroide destino3;
        Asteroide destino4;
        int mineralDestino1 = 0;
        int mineralDestino2 = 0;
        int mineralDestino3 = 0;
        int mineralDestino4 = 0;
        if (actual.getConexion(1) != null){
            destino1 = actual.getConexion(1);
            mineralDestino1 = destino1.getTotalMineral();
        }
        if (actual.getConexion(2) != null){
            destino2 = actual.getConexion(2);
            mineralDestino2 = destino2.getTotalMineral();
        }
        if (actual.getConexion(3) != null){
            destino3 = actual.getConexion(3);
            mineralDestino3 = destino3.getTotalMineral();
        }
        if (actual.getConexion(4) != null){
            destino4 = actual.getConexion(4);
            mineralDestino4 = destino4.getTotalMineral();
        }
        int max1 = Math.max(mineralDestino1,mineralDestino2);
        int max2 = Math.max(mineralDestino3,mineralDestino4);
        int maxMineral = Math.max(max1,max2);
        int mejorOpcion = 0;
        for (int i = 1; i <= 4; i++) {
            Asteroide a;
            if (actual.getConexion(i) != null){
                a = actual.getConexion(i);
                if (a.getTotalMineral() == maxMineral){
                    mejorOpcion = i;
                }
            }
        }
        return mejorOpcion;
    }

    private int elegirAccion2() {
        // TODO 01: Elegir una acción numérica a partir del estado de la nave y las rondas restantes, consultando los objetos sin modificarlos ni ejecutar acciones; se pueden crear los métodos privados necesarios.
        Random generador = new Random();
        int eleccion = 0;
        Asteroide actual = nave.getActual();
        Asteroide destino1;
        Asteroide destino2;
        Asteroide destino3;
        Asteroide destino4;
        int mineralDestino1 = 0;
        int mineralDestino2 = 0;
        int mineralDestino3 = 0;
        int mineralDestino4 = 0;
        if (actual.getConexion(1) != null){
            destino1 = actual.getConexion(1);
            mineralDestino1 = destino1.getTotalMineral();
        }
        if (actual.getConexion(2) != null){
            destino2 = actual.getConexion(2);
            mineralDestino2 = destino2.getTotalMineral();
        }
        if (actual.getConexion(3) != null){
            destino3 = actual.getConexion(3);
            mineralDestino3 = destino3.getTotalMineral();
        }
        if (actual.getConexion(4) != null){
            destino4 = actual.getConexion(4);
            mineralDestino4 = destino4.getTotalMineral();
        }

        if (nave.estaEnBase()){
            Asteroide base = actual;
            int max1 = Math.max(mineralDestino1,mineralDestino2);
            int max2 = Math.max(mineralDestino3,mineralDestino4);
            int maxMineral = Math.max(max1,max2);
            int mejorOpcion = 0;
            for (int i = 1; i <= 4; i++) {
                Asteroide a;
                if (actual.getConexion(i) != null){
                    a = actual.getConexion(i);
                    if (a.getTotalMineral() == maxMineral){
                        mejorOpcion = i;
                    }
                }
            }
            eleccion = mejorOpcion;
        } else {
            if (actual.getCombustible() > nave.getBateria().getEspacioDisponible()){
                return 6;
            }
            int capacidadRestante = nave.getBodega().getEspacioDisponible();
            if (actual.getTotalMineral() > capacidadRestante){
                int max1 = Math.max(mineralDestino1,mineralDestino2);
                int max2 = Math.max(mineralDestino3,mineralDestino4);
                int maxMineral = Math.max(max1,max2);
                int mejorOpcion = 0;
                for (int i = 1; i <= 4; i++) {
                    Asteroide a;
                    if (actual.getConexion(i) != null){
                        a = actual.getConexion(i);
                        if (a.getTotalMineral() == maxMineral){
                            mejorOpcion = i;
                        }
                    }
                }
                eleccion = mejorOpcion;
            } else {
                eleccion = 5;
            }

        }
        return eleccion;
    }

}
