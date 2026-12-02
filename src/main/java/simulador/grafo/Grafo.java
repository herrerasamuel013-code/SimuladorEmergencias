package simulador.grafo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Grafo dirigido y ponderado implementado con listas de adyacencia.
 *
 * <ul>
 *   <li>Vértices = intersecciones de la ciudad.</li>
 *   <li>Aristas = tramos de calle con un sentido de circulación y un peso.</li>
 * </ul>
 *
 * La lista de adyacencia ocupa O(V + E) de memoria y permite recorrer los
 * vecinos salientes de un vértice en O(grado), lo que es ideal para Dijkstra.
 *
 * Una vez construida la ciudad el grafo no se modifica; por eso varios hilos
 * (uno por emergencia) pueden consultarlo al mismo tiempo sin bloqueos.
 */
public class Grafo {

    private final List<Vertice> vertices = new ArrayList<>();
    /** adyacencia.get(i) = aristas que SALEN del vértice i. */
    private final List<List<Arista>> adyacencia = new ArrayList<>();

    public Vertice agregarVertice(double x, double y) {
        Vertice v = new Vertice(vertices.size(), x, y);
        vertices.add(v);
        adyacencia.add(new ArrayList<>());
        return v;
    }

    /** Agrega una arista dirigida origen -> destino (calle de una vía). */
    public Arista agregarArista(int origen, int destino, int peso) {
        if (origen == destino) {
            throw new IllegalArgumentException("No se permiten lazos");
        }
        if (existeArista(origen, destino)) {
            throw new IllegalArgumentException("La arista ya existe: " + origen + "->" + destino);
        }
        Arista a = new Arista(vertices.get(origen), vertices.get(destino), peso);
        adyacencia.get(origen).add(a);
        return a;
    }

    /** Agrega una calle de doble vía (dos aristas con el mismo peso). */
    public void agregarCalleDobleVia(int a, int b, int peso) {
        agregarArista(a, b, peso);
        agregarArista(b, a, peso);
    }

    public boolean eliminarArista(int origen, int destino) {
        return adyacencia.get(origen).removeIf(a -> a.getDestino().getId() == destino);
    }

    public boolean existeArista(int origen, int destino) {
        for (Arista a : adyacencia.get(origen)) {
            if (a.getDestino().getId() == destino) {
                return true;
            }
        }
        return false;
    }

    public Arista getArista(int origen, int destino) {
        for (Arista a : adyacencia.get(origen)) {
            if (a.getDestino().getId() == destino) {
                return a;
            }
        }
        return null;
    }

    /** Aristas salientes del vértice indicado (vista de sólo lectura). */
    public List<Arista> getAdyacentes(int id) {
        return Collections.unmodifiableList(adyacencia.get(id));
    }

    public Vertice getVertice(int id) {
        return vertices.get(id);
    }

    public List<Vertice> getVertices() {
        return Collections.unmodifiableList(vertices);
    }

    public int getCantidadVertices() {
        return vertices.size();
    }

    public int getCantidadAristas() {
        int total = 0;
        for (List<Arista> lista : adyacencia) {
            total += lista.size();
        }
        return total;
    }

    /** Todas las aristas del grafo (para dibujar el mapa). */
    public List<Arista> getAristas() {
        List<Arista> todas = new ArrayList<>();
        for (List<Arista> lista : adyacencia) {
            todas.addAll(lista);
        }
        return todas;
    }

    /**
     * Vértices alcanzables desde {@code origen} siguiendo el sentido de las
     * calles (BFS). Si {@code invertido} es true recorre las aristas al revés,
     * es decir, devuelve los vértices que PUEDEN LLEGAR a {@code origen}.
     */
    public boolean[] alcanzables(int origen, boolean invertido) {
        int n = vertices.size();
        boolean[] visitado = new boolean[n];
        List<List<Integer>> vecinos = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            vecinos.add(new ArrayList<>());
        }
        for (int i = 0; i < n; i++) {
            for (Arista a : adyacencia.get(i)) {
                int d = a.getDestino().getId();
                if (invertido) {
                    vecinos.get(d).add(i);
                } else {
                    vecinos.get(i).add(d);
                }
            }
        }
        Deque<Integer> cola = new ArrayDeque<>();
        cola.add(origen);
        visitado[origen] = true;
        while (!cola.isEmpty()) {
            int u = cola.poll();
            for (int v : vecinos.get(u)) {
                if (!visitado[v]) {
                    visitado[v] = true;
                    cola.add(v);
                }
            }
        }
        return visitado;
    }

    /**
     * Un grafo dirigido es fuertemente conexo si desde un vértice cualquiera
     * se llega a todos, y todos pueden llegar a él (dos BFS: normal e invertido).
     */
    public boolean esFuertementeConexo() {
        if (vertices.isEmpty()) {
            return true;
        }
        boolean[] ida = alcanzables(0, false);
        boolean[] vuelta = alcanzables(0, true);
        for (int i = 0; i < vertices.size(); i++) {
            if (!ida[i] || !vuelta[i]) {
                return false;
            }
        }
        return true;
    }
}
