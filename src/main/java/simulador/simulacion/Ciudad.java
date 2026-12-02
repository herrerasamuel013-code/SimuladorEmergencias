package simulador.simulacion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import simulador.grafo.Grafo;
import simulador.modelo.Sede;
import simulador.modelo.TipoServicio;

/** La ciudad: red vial (grafo) y sedes de atención ubicadas en sus vértices. */
public class Ciudad {

    private final Grafo grafo;
    private final List<Sede> sedes;
    private final double ancho;
    private final double alto;
    /** Vértice al que se puede llegar pero del que no se puede salir (sólo en modo prueba). */
    private final int verticeSinSalida;
    /** Vértice del que se puede salir pero al que no se puede llegar (sólo en modo prueba). */
    private final int verticeSinEntrada;

    public Ciudad(Grafo grafo, List<Sede> sedes, double ancho, double alto,
            int verticeSinSalida, int verticeSinEntrada) {
        this.grafo = grafo;
        this.sedes = Collections.unmodifiableList(new ArrayList<>(sedes));
        this.ancho = ancho;
        this.alto = alto;
        this.verticeSinSalida = verticeSinSalida;
        this.verticeSinEntrada = verticeSinEntrada;
    }

    public Grafo getGrafo() {
        return grafo;
    }

    public List<Sede> getSedes() {
        return sedes;
    }

    public List<Sede> getSedes(TipoServicio tipo) {
        List<Sede> resultado = new ArrayList<>();
        for (Sede s : sedes) {
            if (s.getTipo() == tipo) {
                resultado.add(s);
            }
        }
        return resultado;
    }

    public Sede getSedeEn(int vertice) {
        for (Sede s : sedes) {
            if (s.getVertice().getId() == vertice) {
                return s;
            }
        }
        return null;
    }

    public double getAncho() {
        return ancho;
    }

    public double getAlto() {
        return alto;
    }

    public int getVerticeSinSalida() {
        return verticeSinSalida;
    }

    public int getVerticeSinEntrada() {
        return verticeSinEntrada;
    }

    public boolean tieneZonasAisladas() {
        return verticeSinSalida >= 0 || verticeSinEntrada >= 0;
    }
}
