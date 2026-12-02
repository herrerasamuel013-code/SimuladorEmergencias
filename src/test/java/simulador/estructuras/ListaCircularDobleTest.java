package simulador.estructuras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ListaCircularDobleTest {

    @Test
    public void listaVaciaNoFalla() {
        ListaCircularDoble<String> l = new ListaCircularDoble<>();
        assertTrue(l.estaVacia());
        assertNull(l.primero());
        assertNull(l.ultimo());
        assertNull(l.siguiente());
        assertNull(l.anterior());
        assertEquals(0, l.posicionActual());
        assertTrue(l.enlacesConsistentes());
    }

    @Test
    public void unSoloElementoSeEnlazaConsigoMismo() {
        ListaCircularDoble<String> l = new ListaCircularDoble<>();
        l.insertarAlFinal("A");
        assertEquals("A", l.primero());
        assertEquals("A", l.siguiente());
        assertEquals("A", l.anterior());
        assertEquals("A", l.ultimo());
        assertEquals(1, l.posicionActual());
        assertTrue(l.enlacesConsistentes());
    }

    @Test
    public void navegacionCircularEnAmbosSentidos() {
        ListaCircularDoble<String> l = new ListaCircularDoble<>();
        l.insertarAlFinal("A");
        l.insertarAlFinal("B");
        l.insertarAlFinal("C");
        assertTrue(l.enlacesConsistentes());

        assertEquals("C", l.ultimo());
        assertEquals("A", l.siguiente());   // del último al primero
        assertEquals(1, l.posicionActual());
        assertEquals("C", l.anterior());    // del primero al último
        assertEquals(3, l.posicionActual());
        assertEquals("B", l.anterior());
        assertEquals("A", l.primero());
        assertEquals("B", l.siguiente());
        assertEquals("C", l.siguiente());
        assertEquals("A", l.siguiente());
    }

    @Test
    public void insercionesConcurrentesMantienenLosEnlaces() throws InterruptedException {
        ListaCircularDoble<Integer> l = new ListaCircularDoble<>();
        Thread[] hilos = new Thread[4];
        for (int h = 0; h < hilos.length; h++) {
            hilos[h] = new Thread(() -> {
                for (int i = 0; i < 1000; i++) {
                    l.insertarAlFinal(i);
                }
            });
            hilos[h].start();
        }
        for (Thread t : hilos) {
            t.join();
        }
        assertEquals(4000, l.tamanio());
        assertTrue(l.enlacesConsistentes());
    }
}
