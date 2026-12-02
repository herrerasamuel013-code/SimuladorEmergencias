package simulador.estructuras;

import java.util.function.Consumer;

/**
 * Lista circular doblemente enlazada genérica, implementada desde cero
 * (no usa ArrayList, LinkedList ni ninguna colección de Java).
 *
 * <pre>
 *        +-----------------------------------------------+
 *        v                                               |
 *   [cabeza] <-> [nodo 2] <-> [nodo 3] <-> ... <-> [último]
 *        |                                               ^
 *        +-----------------------------------------------+
 * </pre>
 *
 * <ul>
 *   <li>cabeza.anterior == último y último.siguiente == cabeza.</li>
 *   <li>Con un solo elemento, el nodo se apunta a sí mismo en ambos sentidos.</li>
 *   <li>Lista vacía: cabeza == null y actual == null.</li>
 * </ul>
 *
 * Además mantiene un cursor {@code actual} que usan los botones
 * «Primera», «Última», «Siguiente» y «Anterior» de la interfaz.
 *
 * Los métodos están sincronizados porque varios hilos de emergencia pueden
 * insertar registros al mismo tiempo mientras la interfaz navega la lista.
 */
public class ListaCircularDoble<T> {

    /** Nodo con enlaces al anterior y al siguiente. */
    private static final class Nodo<T> {
        final T dato;
        Nodo<T> anterior;
        Nodo<T> siguiente;

        Nodo(T dato) {
            this.dato = dato;
        }
    }

    private Nodo<T> cabeza;
    private Nodo<T> actual;
    private int tamanio;

    /** Inserta al final, es decir, entre el último nodo y la cabeza. O(1). */
    public synchronized void insertarAlFinal(T dato) {
        Nodo<T> nuevo = new Nodo<>(dato);
        if (cabeza == null) {
            nuevo.siguiente = nuevo;
            nuevo.anterior = nuevo;
            cabeza = nuevo;
            actual = nuevo;
        } else {
            Nodo<T> ultimo = cabeza.anterior;
            nuevo.anterior = ultimo;
            nuevo.siguiente = cabeza;
            ultimo.siguiente = nuevo;
            cabeza.anterior = nuevo;
        }
        tamanio++;
    }

    /** Mueve el cursor al primer nodo y devuelve su dato (null si está vacía). */
    public synchronized T primero() {
        actual = cabeza;
        return datoActual();
    }

    /** Mueve el cursor al último nodo (cabeza.anterior) en O(1). */
    public synchronized T ultimo() {
        actual = (cabeza == null) ? null : cabeza.anterior;
        return datoActual();
    }

    /** Avanza el cursor; desde el último continúa en el primero. */
    public synchronized T siguiente() {
        if (actual != null) {
            actual = actual.siguiente;
        }
        return datoActual();
    }

    /** Retrocede el cursor; desde el primero continúa en el último. */
    public synchronized T anterior() {
        if (actual != null) {
            actual = actual.anterior;
        }
        return datoActual();
    }

    /** Dato del nodo donde está el cursor (null si la lista está vacía). */
    public synchronized T actual() {
        return datoActual();
    }

    private T datoActual() {
        return actual == null ? null : actual.dato;
    }

    /** Posición del cursor contando desde 1, o 0 si la lista está vacía. */
    public synchronized int posicionActual() {
        if (actual == null) {
            return 0;
        }
        int pos = 1;
        Nodo<T> n = cabeza;
        while (n != actual) {
            n = n.siguiente;
            pos++;
        }
        return pos;
    }

    public synchronized int tamanio() {
        return tamanio;
    }

    public synchronized boolean estaVacia() {
        return tamanio == 0;
    }

    public synchronized void limpiar() {
        // Se rompe el ciclo para facilitar la recolección de basura
        if (cabeza != null) {
            cabeza.anterior.siguiente = null;
        }
        cabeza = null;
        actual = null;
        tamanio = 0;
    }

    /** Recorre la lista una vuelta completa, desde la cabeza. */
    public synchronized void recorrer(Consumer<T> accion) {
        if (cabeza == null) {
            return;
        }
        Nodo<T> n = cabeza;
        do {
            accion.accept(n.dato);
            n = n.siguiente;
        } while (n != cabeza);
    }

    /**
     * Comprueba la consistencia de los enlaces: para todo nodo n,
     * n.siguiente.anterior == n y n.anterior.siguiente == n, y que al dar
     * una vuelta completa se vuelve a la cabeza tras exactamente
     * {@code tamanio} pasos en ambos sentidos. Se usa en las pruebas.
     */
    public synchronized boolean enlacesConsistentes() {
        if (cabeza == null) {
            return tamanio == 0 && actual == null;
        }
        Nodo<T> n = cabeza;
        int pasos = 0;
        do {
            if (n.siguiente.anterior != n || n.anterior.siguiente != n) {
                return false;
            }
            n = n.siguiente;
            pasos++;
        } while (n != cabeza && pasos <= tamanio);
        if (pasos != tamanio) {
            return false;
        }
        n = cabeza;
        pasos = 0;
        do {
            n = n.anterior;
            pasos++;
        } while (n != cabeza && pasos <= tamanio);
        return pasos == tamanio;
    }
}
