package simulador.grafo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Resultado de ejecutar Dijkstra desde un vértice origen: distancia mínima
 * a cada vértice y el predecesor en el árbol de caminos mínimos, con el que
 * se reconstruye la ruta.
 */
public class ResultadoDijkstra {

    public static final int INFINITO = Integer.MAX_VALUE;

    private final int origen;
    private final int[] distancia;
    private final int[] previo;

    ResultadoDijkstra(int origen, int[] distancia, int[] previo) {
        this.origen = origen;
        this.distancia = distancia;
        this.previo = previo;
    }

    public int getOrigen() {
        return origen;
    }

    public boolean esAlcanzable(int destino) {
        return distancia[destino] != INFINITO;
    }

    /** Costo mínimo hasta destino, o {@link #INFINITO} si no hay ruta. */
    public int getDistancia(int destino) {
        return distancia[destino];
    }

    /**
     * Reconstruye el camino mínimo origen -> destino siguiendo los predecesores.
     *
     * @return lista de ids de vértices (incluye origen y destino), o una lista
     *         vacía si el destino no es alcanzable respetando el sentido de las calles.
     */
    public List<Integer> getCamino(int destino) {
        if (!esAlcanzable(destino)) {
            return Collections.emptyList();
        }
        List<Integer> camino = new ArrayList<>();
        for (int v = destino; v != -1; v = previo[v]) {
            camino.add(v);
        }
        Collections.reverse(camino);
        return camino;
    }
}
