package simulador.grafo;

/**
 * Arista dirigida y ponderada: un tramo de calle que se puede recorrer
 * desde {@code origen} hacia {@code destino} con un costo {@code peso}
 * (distancia en cuadras / cientos de metros).
 *
 * Una calle de doble vía se modela con dos aristas, una en cada sentido.
 * Una calle de una sola vía se modela con una única arista.
 */
public class Arista {

    private final Vertice origen;
    private final Vertice destino;
    private final int peso;

    public Arista(Vertice origen, Vertice destino, int peso) {
        if (peso < 0) {
            throw new IllegalArgumentException("Dijkstra requiere pesos no negativos");
        }
        this.origen = origen;
        this.destino = destino;
        this.peso = peso;
    }

    public Vertice getOrigen() {
        return origen;
    }

    public Vertice getDestino() {
        return destino;
    }

    public int getPeso() {
        return peso;
    }

    @Override
    public String toString() {
        return origen + " -> " + destino + " (" + peso + ")";
    }
}
