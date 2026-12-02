package simulador.grafo;

/**
 * Vértice del grafo: representa una intersección (esquina) de la ciudad.
 * Las coordenadas (x, y) sólo se usan para dibujar el mapa y para animar
 * las unidades; los recorridos se calculan exclusivamente con los pesos
 * de las aristas, nunca con la distancia en línea recta.
 */
public class Vertice {

    private final int id;
    private final double x;
    private final double y;

    public Vertice(int id, double x, double y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }

    public int getId() {
        return id;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    /** Nombre legible de la intersección, por ejemplo "V12". */
    public String getNombre() {
        return "V" + id;
    }

    @Override
    public String toString() {
        return getNombre();
    }
}
