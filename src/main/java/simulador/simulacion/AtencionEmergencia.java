package simulador.simulacion;

import java.util.List;
import simulador.grafo.Arista;
import simulador.grafo.Grafo;
import simulador.grafo.Vertice;
import simulador.modelo.Emergencia;
import simulador.modelo.EstadoEmergencia;
import simulador.modelo.Sede;
import simulador.modelo.TipoServicio;
import simulador.modelo.Unidad;

/**
 * Tarea que atiende UNA emergencia en su propio hilo:
 *
 * <ol>
 *   <li>Elige la sede compatible con menor costo de ruta (Dijkstra).</li>
 *   <li>Anima la unidad arista por arista hasta el incidente.</li>
 *   <li>Simula la atención en el lugar.</li>
 *   <li>Recalcula desde el incidente la sede compatible alcanzable más
 *       cercana y anima el regreso (puede ser otra sede).</li>
 *   <li>Registra el resultado en el historial.</li>
 * </ol>
 *
 * El hilo sólo modifica su propia {@link Emergencia} y su {@link Unidad};
 * nunca toca componentes Swing. La interfaz se redibuja con un
 * {@code javax.swing.Timer} en el hilo de eventos (EDT).
 */
public class AtencionEmergencia implements Runnable {

    /** Milisegundos que tarda la unidad en recorrer 1 unidad de peso a velocidad 1x. */
    static final double MS_POR_UNIDAD_DE_PESO = 70;
    static final long PAUSA_REPORTE_MS = 700;
    static final long TIEMPO_ATENCION_MS = 2200;
    private static final long TICK_MS = 25;

    private final CentralEmergencias central;
    private final Ciudad ciudad;
    private final Emergencia emergencia;
    private final int simulacion;

    public AtencionEmergencia(CentralEmergencias central, Ciudad ciudad, Emergencia emergencia, int simulacion) {
        this.central = central;
        this.ciudad = ciudad;
        this.emergencia = emergencia;
        this.simulacion = simulacion;
    }

    @Override
    public void run() {
        Unidad unidad = null;
        Emergencia e = emergencia;
        TipoServicio servicio = e.getTipo().getServicio();
        int lugar = e.getUbicacion().getId();
        try {
            log(e.getCodigo() + " " + e.getTipo().getNombre().toUpperCase() + " reportado en "
                    + e.getUbicacion().getNombre() + " → requiere " + servicio.getUnidad().toLowerCase()
                    + " [" + Thread.currentThread().getName() + "]");
            pausar(PAUSA_REPORTE_MS);

            // ---------- 1. Selección de sede de salida por costo de ruta real
            SeleccionSede ida = CentralEmergencias.seleccionarSedeIda(ciudad, servicio, lugar);
            log(e.getCodigo() + " costos de ruta hacia " + e.getUbicacion().getNombre() + ": " + ida.getDetalle());
            if (!ida.hayRuta()) {
                e.setDetalleSeleccionIda(ida.getDetalle());
                e.setEstado(EstadoEmergencia.SIN_RUTA_IDA);
                log("[!] " + e.getCodigo() + ": NINGUNA sede de tipo " + servicio.getNombre().toLowerCase()
                        + " puede llegar a " + e.getUbicacion().getNombre()
                        + " respetando el sentido de las calles. Se registra sin atención.");
                central.notificarEstado();
                pausar(3000); // deja el marcador visible un momento
                return;
            }
            Sede salida = ida.getSede();
            e.asignarIda(salida, ida.getCosto(), ida.getRuta(), ida.getDetalle());
            e.setEstado(EstadoEmergencia.EN_CAMINO);
            log(e.getCodigo() + " despacha " + servicio.getUnidad().toLowerCase() + " desde " + salida.getId()
                    + " (costo " + ida.getCosto() + "). Ruta: " + texto(ida.getRuta()));

            // ---------- 2. Animación de ida
            Vertice inicio = salida.getVertice();
            unidad = new Unidad(e, servicio, inicio.getX(), inicio.getY());
            central.agregarUnidad(unidad, simulacion);
            recorrer(unidad, ida.getRuta());

            // ---------- 3. Atención en el lugar
            e.setEstado(EstadoEmergencia.ATENDIENDO);
            log(e.getCodigo() + " unidad llegó a " + e.getUbicacion().getNombre() + ". Atendiendo...");
            central.notificarEstado();
            pausar(TIEMPO_ATENCION_MS);

            // ---------- 4. Recalcular sede de regreso desde el incidente
            SeleccionSede regreso = CentralEmergencias.seleccionarSedeRegreso(ciudad, servicio, lugar);
            log(e.getCodigo() + " costos de regreso desde " + e.getUbicacion().getNombre() + ": " + regreso.getDetalle());
            if (!regreso.hayRuta()) {
                e.setDetalleSeleccionRegreso(regreso.getDetalle());
                e.setEstado(EstadoEmergencia.SIN_RUTA_REGRESO);
                log("[!] " + e.getCodigo() + ": desde " + e.getUbicacion().getNombre()
                        + " no existe ruta hacia ninguna sede compatible. La unidad queda en el lugar.");
                central.notificarEstado();
                pausar(2500);
                return;
            }
            Sede destino = regreso.getSede();
            e.asignarRegreso(destino, regreso.getCosto(), regreso.getRuta(), regreso.getDetalle());
            e.setEstado(EstadoEmergencia.REGRESANDO);
            unidad.setRegresando(true);
            String nota = destino == salida ? "misma sede de salida"
                    : "DISTINTA a la sede de salida " + salida.getId();
            log(e.getCodigo() + " regresa a " + destino.getId() + " (" + nota + ", costo "
                    + regreso.getCosto() + "). Ruta: " + texto(regreso.getRuta()));

            // ---------- 5. Animación de regreso
            recorrer(unidad, regreso.getRuta());
            e.setEstado(EstadoEmergencia.ATENDIDA);
            log("[OK] " + e.getCodigo() + " finalizada: unidad en " + destino.getId() + ".");
        } catch (InterruptedException ex) {
            e.setEstado(EstadoEmergencia.CANCELADA);
            Thread.currentThread().interrupt();
        } finally {
            central.finalizar(e, unidad, simulacion);
        }
    }

    /**
     * Mueve la unidad por cada arista de la ruta. El tiempo en cada tramo es
     * proporcional a su peso, por lo que una calle "cara" tarda más.
     */
    private void recorrer(Unidad unidad, List<Integer> ruta) throws InterruptedException {
        Grafo g = ciudad.getGrafo();
        for (int i = 0; i + 1 < ruta.size(); i++) {
            Vertice a = g.getVertice(ruta.get(i));
            Vertice b = g.getVertice(ruta.get(i + 1));
            Arista arista = g.getArista(a.getId(), b.getId());
            if (arista == null) {
                // No debería ocurrir: Dijkstra sólo usa aristas existentes.
                throw new IllegalStateException("La ruta usa una calle inexistente " + a + "->" + b);
            }
            double progreso = 0;
            while (progreso < 1.0) {
                double duracion = arista.getPeso() * MS_POR_UNIDAD_DE_PESO / central.getVelocidad();
                progreso = Math.min(1.0, progreso + TICK_MS / duracion);
                unidad.moverA(a.getX() + (b.getX() - a.getX()) * progreso,
                        a.getY() + (b.getY() - a.getY()) * progreso);
                Thread.sleep(TICK_MS);
            }
        }
    }

    private void pausar(long ms) throws InterruptedException {
        Thread.sleep((long) (ms / Math.max(0.5, central.getVelocidad())));
    }

    private void log(String mensaje) {
        central.registrar(mensaje, simulacion);
    }

    private static String texto(List<Integer> ruta) {
        return simulador.modelo.RegistroEmergencia.rutaComoTexto(ruta);
    }
}
