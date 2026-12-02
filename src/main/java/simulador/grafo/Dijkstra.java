package simulador.grafo;

import java.util.Arrays;
import java.util.PriorityQueue;

/**
 * Algoritmo de Dijkstra para caminos mínimos desde un origen en un grafo
 * dirigido con pesos no negativos.
 *
 * <p><b>Justificación:</b> todas las calles tienen distancia positiva, por lo
 * que Dijkstra es correcto y más eficiente que Bellman-Ford. Como sólo sigue
 * las aristas salientes de cada vértice, respeta automáticamente el sentido
 * de circulación de las calles de una vía.</p>
 *
 * <p><b>Complejidad:</b> O((V + E) log V) usando una cola de prioridad
 * (montículo binario) con "eliminación perezosa": cuando una distancia
 * mejora se inserta una nueva entrada y las entradas viejas se descartan
 * al salir de la cola.</p>
 *
 * <p>Es un método sin estado compartido: cada hilo crea sus propios arreglos,
 * así que puede ejecutarse en paralelo desde varias emergencias.</p>
 */
public final class Dijkstra {

    private Dijkstra() {
    }

    public static ResultadoDijkstra ejecutar(Grafo grafo, int origen) {
        int n = grafo.getCantidadVertices();
        int[] distancia = new int[n];
        int[] previo = new int[n];
        boolean[] visitado = new boolean[n];
        Arrays.fill(distancia, ResultadoDijkstra.INFINITO);
        Arrays.fill(previo, -1);

        // Cada entrada es {distancia acumulada, vértice}
        PriorityQueue<int[]> cola = new PriorityQueue<>((a, b) -> Integer.compare(a[0], b[0]));
        distancia[origen] = 0;
        cola.add(new int[]{0, origen});

        while (!cola.isEmpty()) {
            int[] actual = cola.poll();
            int u = actual[1];
            if (visitado[u]) {
                continue; // entrada obsoleta
            }
            visitado[u] = true;

            // Relajación de las aristas salientes de u
            for (Arista arista : grafo.getAdyacentes(u)) {
                int v = arista.getDestino().getId();
                if (visitado[v]) {
                    continue;
                }
                int nuevaDistancia = distancia[u] + arista.getPeso();
                if (nuevaDistancia < distancia[v]) {
                    distancia[v] = nuevaDistancia;
                    previo[v] = u;
                    cola.add(new int[]{nuevaDistancia, v});
                }
            }
        }
        return new ResultadoDijkstra(origen, distancia, previo);
    }
}
