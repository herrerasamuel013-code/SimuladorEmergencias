package simulador.simulacion;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import simulador.grafo.Arista;
import simulador.grafo.Grafo;
import simulador.grafo.Vertice;
import simulador.modelo.Sede;
import simulador.modelo.TipoServicio;

/**
 * Construye una ciudad aleatoria sobre una cuadrícula de intersecciones.
 *
 * <ol>
 *   <li>Crea FILAS x COLUMNAS vértices con un pequeño desplazamiento aleatorio.</li>
 *   <li>Conecta vecinos horizontales y verticales, y algunas diagonales.</li>
 *   <li>Elimina algunas calles sin desconectar la ciudad.</li>
 *   <li>Asigna a cada calle un peso = longitud × factor de tráfico, y decide
 *       si es de doble vía o de una sola vía (sentido aleatorio).</li>
 *   <li>Repara la red: mientras el grafo no sea fuertemente conexo, convierte
 *       calles de una vía en doble vía. Así toda sede puede llegar a todo
 *       punto y volver.</li>
 *   <li>Coloca entre 1 y 3 sedes de cada tipo en vértices distintos.</li>
 * </ol>
 *
 * En el «modo de prueba de rutas inexistentes» además se crea un vértice
 * sin salida y otro sin entrada, para demostrar que el programa informa y
 * maneja la falta de ruta sin bloquearse.
 */
public final class GeneradorCiudad {

    public static final int COLUMNAS = 8;
    public static final int FILAS = 6;
    private static final double SEPARACION_X = 120;
    private static final double SEPARACION_Y = 105;
    private static final double MARGEN = 55;
    private static final double DESPLAZAMIENTO = 16;
    private static final double PROB_DIAGONAL = 0.18;
    private static final double PROB_ELIMINAR = 0.10;
    private static final double PROB_UNA_VIA = 0.45;
    public static final int MAX_SEDES_POR_TIPO = 3;

    private GeneradorCiudad() {
    }

    public static Ciudad generar(Random rnd, boolean conZonasAisladas) {
        Grafo grafo = new Grafo();
        for (int f = 0; f < FILAS; f++) {
            for (int c = 0; c < COLUMNAS; c++) {
                double x = MARGEN + c * SEPARACION_X + desplazamiento(rnd);
                double y = MARGEN + f * SEPARACION_Y + desplazamiento(rnd);
                grafo.agregarVertice(x, y);
            }
        }
        int n = grafo.getCantidadVertices();

        // 1) Calles candidatas (no dirigidas todavía)
        List<int[]> calles = new ArrayList<>();
        for (int f = 0; f < FILAS; f++) {
            for (int c = 0; c < COLUMNAS; c++) {
                int v = indice(f, c);
                if (c + 1 < COLUMNAS) {
                    calles.add(new int[]{v, indice(f, c + 1)});
                }
                if (f + 1 < FILAS) {
                    calles.add(new int[]{v, indice(f + 1, c)});
                }
                if (c + 1 < COLUMNAS && f + 1 < FILAS && rnd.nextDouble() < PROB_DIAGONAL) {
                    if (rnd.nextBoolean()) {
                        calles.add(new int[]{v, indice(f + 1, c + 1)});
                    } else {
                        calles.add(new int[]{indice(f, c + 1), indice(f + 1, c)});
                    }
                }
            }
        }

        // 2) Eliminar algunas calles manteniendo la ciudad conectada
        Collections.shuffle(calles, rnd);
        List<int[]> definitivas = new ArrayList<>(calles);
        for (int[] calle : calles) {
            if (rnd.nextDouble() < PROB_ELIMINAR) {
                definitivas.remove(calle);
                if (grado(definitivas, calle[0]) < 2 || grado(definitivas, calle[1]) < 2
                        || !conexoNoDirigido(definitivas, n)) {
                    definitivas.add(calle); // se revierte
                }
            }
        }

        // 3) Pesos y sentido de circulación
        List<int[]> unaVia = new ArrayList<>();
        for (int[] calle : definitivas) {
            Vertice a = grafo.getVertice(calle[0]);
            Vertice b = grafo.getVertice(calle[1]);
            double longitud = Math.hypot(a.getX() - b.getX(), a.getY() - b.getY());
            double trafico = 0.8 + rnd.nextDouble() * 0.9;
            int peso = (int) Math.max(1, Math.round(longitud / 10.0 * trafico));
            if (rnd.nextDouble() < PROB_UNA_VIA) {
                if (rnd.nextBoolean()) {
                    grafo.agregarArista(calle[0], calle[1], peso);
                    unaVia.add(new int[]{calle[0], calle[1]});
                } else {
                    grafo.agregarArista(calle[1], calle[0], peso);
                    unaVia.add(new int[]{calle[1], calle[0]});
                }
            } else {
                grafo.agregarCalleDobleVia(calle[0], calle[1], peso);
            }
        }

        // 4) Reparar hasta que el grafo sea fuertemente conexo
        Collections.shuffle(unaVia, rnd);
        while (!grafo.esFuertementeConexo() && !unaVia.isEmpty()) {
            int[] calle = unaVia.remove(unaVia.size() - 1);
            Arista a = grafo.getArista(calle[0], calle[1]);
            grafo.agregarArista(calle[1], calle[0], a.getPeso());
        }

        // 5) Modo de prueba: un vértice sin salida y otro sin entrada
        int sinSalida = -1;
        int sinEntrada = -1;
        if (conZonasAisladas) {
            List<Integer> candidatos = new ArrayList<>();
            for (int f = 1; f < FILAS - 1; f++) {
                for (int c = 1; c < COLUMNAS - 1; c++) {
                    candidatos.add(indice(f, c));
                }
            }
            Collections.shuffle(candidatos, rnd);
            sinSalida = candidatos.get(0);
            for (int cand : candidatos) {
                if (cand != sinSalida && !sonVecinos(grafo, cand, sinSalida)) {
                    sinEntrada = cand;
                    break;
                }
            }
            convertirEnSumidero(grafo, sinSalida);
            if (sinEntrada >= 0) {
                convertirEnFuente(grafo, sinEntrada);
            }
        }

        // 6) Sedes: entre 1 y MAX_SEDES_POR_TIPO por cada tipo, en vértices distintos
        List<Integer> libres = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (i != sinSalida && i != sinEntrada) {
                libres.add(i);
            }
        }
        Collections.shuffle(libres, rnd);
        List<Sede> sedes = new ArrayList<>();
        int siguienteLibre = 0;
        for (TipoServicio tipo : TipoServicio.values()) {
            int cantidad = 1 + rnd.nextInt(MAX_SEDES_POR_TIPO);
            for (int k = 1; k <= cantidad; k++) {
                Vertice v = grafo.getVertice(libres.get(siguienteLibre++));
                sedes.add(new Sede(tipo.getPrefijo() + k, tipo, v));
            }
        }

        double ancho = MARGEN * 2 + (COLUMNAS - 1) * SEPARACION_X;
        double alto = MARGEN * 2 + (FILAS - 1) * SEPARACION_Y;
        return new Ciudad(grafo, sedes, ancho, alto, sinSalida, sinEntrada);
    }

    private static int indice(int fila, int columna) {
        return fila * COLUMNAS + columna;
    }

    private static double desplazamiento(Random rnd) {
        return (rnd.nextDouble() * 2 - 1) * DESPLAZAMIENTO;
    }

    private static int grado(List<int[]> calles, int v) {
        int g = 0;
        for (int[] c : calles) {
            if (c[0] == v || c[1] == v) {
                g++;
            }
        }
        return g;
    }

    private static boolean conexoNoDirigido(List<int[]> calles, int n) {
        List<List<Integer>> ady = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ady.add(new ArrayList<>());
        }
        for (int[] c : calles) {
            ady.get(c[0]).add(c[1]);
            ady.get(c[1]).add(c[0]);
        }
        boolean[] visto = new boolean[n];
        Deque<Integer> cola = new ArrayDeque<>();
        cola.add(0);
        visto[0] = true;
        int cuenta = 1;
        while (!cola.isEmpty()) {
            int u = cola.poll();
            for (int v : ady.get(u)) {
                if (!visto[v]) {
                    visto[v] = true;
                    cuenta++;
                    cola.add(v);
                }
            }
        }
        return cuenta == n;
    }

    private static boolean sonVecinos(Grafo g, int a, int b) {
        return g.existeArista(a, b) || g.existeArista(b, a);
    }

    /** Deja al vértice sólo con calles de entrada (se llega pero no se sale). */
    private static void convertirEnSumidero(Grafo g, int v) {
        for (Arista a : new ArrayList<>(g.getAdyacentes(v))) {
            int d = a.getDestino().getId();
            if (!g.existeArista(d, v)) {
                g.agregarArista(d, v, a.getPeso());
            }
            g.eliminarArista(v, d);
        }
    }

    /** Deja al vértice sólo con calles de salida (se sale pero no se llega). */
    private static void convertirEnFuente(Grafo g, int v) {
        for (int u = 0; u < g.getCantidadVertices(); u++) {
            Arista a = g.getArista(u, v);
            if (a != null) {
                if (!g.existeArista(v, u)) {
                    g.agregarArista(v, u, a.getPeso());
                }
                g.eliminarArista(u, v);
            }
        }
    }
}
