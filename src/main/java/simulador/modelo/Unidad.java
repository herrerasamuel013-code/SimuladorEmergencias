package simulador.modelo;

import java.awt.geom.Point2D;

/**
 * Vehículo (ambulancia, camión de bomberos o patrulla) que se desplaza por
 * el mapa. Su hilo de emergencia actualiza la posición y el hilo de Swing la
 * lee para dibujarla; los métodos sincronizados garantizan que x e y se lean
 * siempre como un par coherente.
 */
public class Unidad {

    private final Emergencia emergencia;
    private final TipoServicio tipo;
    private double x;
    private double y;
    private boolean regresando;

    public Unidad(Emergencia emergencia, TipoServicio tipo, double x, double y) {
        this.emergencia = emergencia;
        this.tipo = tipo;
        this.x = x;
        this.y = y;
    }

    public Emergencia getEmergencia() {
        return emergencia;
    }

    public TipoServicio getTipo() {
        return tipo;
    }

    public synchronized void moverA(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public synchronized Point2D.Double getPosicion() {
        return new Point2D.Double(x, y);
    }

    public synchronized boolean isRegresando() {
        return regresando;
    }

    public synchronized void setRegresando(boolean regresando) {
        this.regresando = regresando;
    }
}
