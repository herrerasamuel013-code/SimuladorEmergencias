package simulador.modelo;

import simulador.grafo.Vertice;

/** Sede de atención (hospital, bomberos o policía) ubicada en un vértice. */
public class Sede {

    private final String id;
    private final TipoServicio tipo;
    private final Vertice vertice;

    public Sede(String id, TipoServicio tipo, Vertice vertice) {
        this.id = id;
        this.tipo = tipo;
        this.vertice = vertice;
    }

    public String getId() {
        return id;
    }

    public TipoServicio getTipo() {
        return tipo;
    }

    public Vertice getVertice() {
        return vertice;
    }

    /** Ejemplo: "H2 (Hospital en V17)". */
    public String getDescripcion() {
        return id + " (" + tipo.getNombre() + " en " + vertice.getNombre() + ")";
    }

    @Override
    public String toString() {
        return id;
    }
}
