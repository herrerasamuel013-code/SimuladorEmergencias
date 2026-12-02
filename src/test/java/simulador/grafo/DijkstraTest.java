package simulador.grafo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import org.junit.Test;

public class DijkstraTest {

    /**
     * 0 --1--> 1 --1--> 2      (una vía)
     * 0 <---------10------> 2  (doble vía, más cara)
     */
    private Grafo grafoEjemplo() {
        Grafo g = new Grafo();
        for (int i = 0; i < 4; i++) {
            g.agregarVertice(i * 10, 0);
        }
        g.agregarArista(0, 1, 1);
        g.agregarArista(1, 2, 1);
        g.agregarCalleDobleVia(0, 2, 10);
        // el vértice 3 sólo tiene salida hacia 0
        g.agregarArista(3, 0, 4);
        return g;
    }

    @Test
    public void eligeElCaminoMasBarato() {
        ResultadoDijkstra r = Dijkstra.ejecutar(grafoEjemplo(), 0);
        assertEquals(2, r.getDistancia(2));
        assertEquals(Arrays.asList(0, 1, 2), r.getCamino(2));
    }

    @Test
    public void respetaElSentidoDeLasCalles() {
        // De regreso 2 -> 0 no se puede usar 2->1->0 (es de una vía), sólo la calle de costo 10
        ResultadoDijkstra r = Dijkstra.ejecutar(grafoEjemplo(), 2);
        assertEquals(10, r.getDistancia(0));
        assertEquals(Arrays.asList(2, 0), r.getCamino(0));
        assertFalse(r.esAlcanzable(1) && r.getDistancia(1) < 11);
    }

    @Test
    public void informaCuandoNoHayRuta() {
        ResultadoDijkstra r = Dijkstra.ejecutar(grafoEjemplo(), 0);
        assertFalse(r.esAlcanzable(3));
        assertTrue(r.getCamino(3).isEmpty());
        assertEquals(ResultadoDijkstra.INFINITO, r.getDistancia(3));
    }

    @Test
    public void noUsaLineaRecta() {
        // 0 y 1 están cerca en el plano pero la calle directa es muy cara
        Grafo g = new Grafo();
        g.agregarVertice(0, 0);
        g.agregarVertice(1, 0);
        g.agregarVertice(500, 500);
        g.agregarCalleDobleVia(0, 1, 100);
        g.agregarCalleDobleVia(0, 2, 3);
        g.agregarCalleDobleVia(2, 1, 3);
        ResultadoDijkstra r = Dijkstra.ejecutar(g, 0);
        assertEquals(6, r.getDistancia(1));
        assertEquals(Arrays.asList(0, 2, 1), r.getCamino(1));
    }
}
