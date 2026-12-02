package simulador.simulacion;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.StringJoiner;
import java.util.concurrent.CopyOnWriteArrayList;
import simulador.estructuras.ListaCircularDoble;
import simulador.grafo.Dijkstra;
import simulador.grafo.ResultadoDijkstra;
import simulador.modelo.Emergencia;
import simulador.modelo.EstadoEmergencia;
import simulador.modelo.RegistroEmergencia;
import simulador.modelo.Sede;
import simulador.modelo.TipoEmergencia;
import simulador.modelo.TipoServicio;
import simulador.modelo.Unidad;

/**
 * Central de emergencias: coordina la ciudad, el límite de tres
 * activaciones, los hilos de atención y el historial.
 *
 * <p><b>Concurrencia:</b></p>
 * <ul>
 *   <li>Cada emergencia se atiende en su propio {@link Thread}
 *       ({@link AtencionEmergencia}); la interfaz nunca se bloquea.</li>
 *   <li>El contador de activaciones y la elección del vértice se protegen
 *       con {@code synchronized} para que dos clics casi simultáneos no
 *       superen el límite ni elijan el mismo punto.</li>
 *   <li>Las emergencias activas y las unidades viven en
 *       {@link CopyOnWriteArrayList}: los hilos agregan/quitan y el hilo de
 *       Swing las recorre para dibujar sin {@code ConcurrentModificationException}.</li>
 *   <li>El grafo no cambia durante la simulación, así que Dijkstra puede
 *       ejecutarse en varios hilos a la vez sin candados.</li>
 *   <li>El historial es una {@link ListaCircularDoble} con métodos sincronizados.</li>
 * </ul>
 */
public class CentralEmergencias {

    public static final int MAX_EMERGENCIAS = 3;

    private final Random rnd;
    private final ListaCircularDoble<RegistroEmergencia> historial = new ListaCircularDoble<>();
    private final List<Emergencia> activas = new CopyOnWriteArrayList<>();
    private final List<Unidad> unidades = new CopyOnWriteArrayList<>();
    private final List<Thread> hilos = new CopyOnWriteArrayList<>();

    private volatile Ciudad ciudad;
    private volatile EscuchaSimulacion escucha;
    private volatile double velocidad = 1.0;
    /** Identifica la simulación actual; los hilos de una simulación anterior se ignoran. */
    private volatile int numeroSimulacion;
    private int activaciones;

    public CentralEmergencias(Random rnd) {
        this.rnd = rnd;
    }

    public void setEscucha(EscuchaSimulacion escucha) {
        this.escucha = escucha;
    }

    // ------------------------------------------------------------------ ciclo de simulación

    /** Detiene los hilos en curso y genera una ciudad nueva con sedes aleatorias. */
    public synchronized void nuevaSimulacion(boolean conZonasAisladas) {
        numeroSimulacion++;
        for (Thread t : hilos) {
            t.interrupt();
        }
        hilos.clear();
        activas.clear();
        unidades.clear();
        historial.limpiar();
        activaciones = 0;
        ciudad = GeneradorCiudad.generar(rnd, conZonasAisladas);

        registrar("=== Nueva simulación: " + ciudad.getGrafo().getCantidadVertices() + " intersecciones, "
                + ciudad.getGrafo().getCantidadAristas() + " aristas dirigidas ===");
        for (TipoServicio tipo : TipoServicio.values()) {
            StringJoiner sj = new StringJoiner(", ");
            for (Sede s : ciudad.getSedes(tipo)) {
                sj.add(s.getId() + " en " + s.getVertice().getNombre());
            }
            registrar(tipo.getNombre() + " (" + ciudad.getSedes(tipo).size() + "): " + sj);
        }
        if (ciudad.tieneZonasAisladas()) {
            registrar("Modo prueba: V" + ciudad.getVerticeSinSalida() + " no tiene salida y V"
                    + ciudad.getVerticeSinEntrada() + " no tiene entrada.");
        }
        notificarEstado();
        notificarHistorial();
    }

    /**
     * Atiende un clic en «Generar emergencia».
     *
     * @return la emergencia creada, o null si ya se usaron las tres activaciones.
     */
    public synchronized Emergencia generarEmergencia() {
        if (ciudad == null) {
            return null;
        }
        if (activaciones >= MAX_EMERGENCIAS) {
            registrar("BLOQUEADO: ya se generaron " + MAX_EMERGENCIAS
                    + " emergencias en esta simulación; no se crea otra.");
            return null;
        }
        int vertice = elegirVerticeEmergencia();
        if (vertice < 0) {
            registrar("No hay intersecciones libres para una nueva emergencia.");
            return null;
        }
        activaciones++;
        TipoEmergencia[] tipos = TipoEmergencia.values();
        TipoEmergencia tipo = tipos[rnd.nextInt(tipos.length)];
        Emergencia e = new Emergencia(activaciones, tipo, ciudad.getGrafo().getVertice(vertice));
        activas.add(e);

        Thread hilo = new Thread(new AtencionEmergencia(this, ciudad, e, numeroSimulacion), "Hilo-" + e.getCodigo());
        hilo.setDaemon(true);
        hilos.add(hilo);
        hilo.start();
        notificarEstado();
        return e;
    }

    /** Vértice aleatorio que no sea sede ni tenga otra emergencia activa. */
    private int elegirVerticeEmergencia() {
        List<Integer> libres = new ArrayList<>();
        for (int i = 0; i < ciudad.getGrafo().getCantidadVertices(); i++) {
            if (ciudad.getSedeEn(i) == null && !hayEmergenciaEn(i)) {
                libres.add(i);
            }
        }
        if (libres.isEmpty()) {
            return -1;
        }
        // En el modo de prueba se favorecen los vértices aislados para poder
        // demostrar el manejo de "sin ruta" durante la presentación.
        if (ciudad.tieneZonasAisladas() && rnd.nextDouble() < 0.6) {
            List<Integer> aislados = new ArrayList<>();
            for (int v : new int[]{ciudad.getVerticeSinSalida(), ciudad.getVerticeSinEntrada()}) {
                if (libres.contains(v)) {
                    aislados.add(v);
                }
            }
            if (!aislados.isEmpty()) {
                return aislados.get(rnd.nextInt(aislados.size()));
            }
        }
        return libres.get(rnd.nextInt(libres.size()));
    }

    private boolean hayEmergenciaEn(int vertice) {
        for (Emergencia e : activas) {
            if (e.getUbicacion().getId() == vertice) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ selección por costo de ruta

    /**
     * Sede compatible con MENOR COSTO DE RUTA hacia el incidente.
     * Ejecuta Dijkstra desde cada sede del tipo pedido y compara la distancia
     * real por la red vial dirigida (no la línea recta).
     * Complejidad: O(S · (V + E) log V), con S = sedes de ese tipo (máx. 3).
     */
    public static SeleccionSede seleccionarSedeIda(Ciudad c, TipoServicio tipo, int destino) {
        Sede mejor = null;
        ResultadoDijkstra mejorResultado = null;
        StringJoiner detalle = new StringJoiner(", ");
        for (Sede sede : c.getSedes(tipo)) {
            ResultadoDijkstra r = Dijkstra.ejecutar(c.getGrafo(), sede.getVertice().getId());
            if (r.esAlcanzable(destino)) {
                detalle.add(sede.getId() + "=" + r.getDistancia(destino));
                if (mejor == null || r.getDistancia(destino) < mejorResultado.getDistancia(destino)) {
                    mejor = sede;
                    mejorResultado = r;
                }
            } else {
                detalle.add(sede.getId() + "=sin ruta");
            }
        }
        if (mejor == null) {
            return new SeleccionSede(null, -1, null, detalle.toString());
        }
        return new SeleccionSede(mejor, mejorResultado.getDistancia(destino),
                mejorResultado.getCamino(destino), detalle.toString());
    }

    /**
     * Sede compatible más cercana PARA REGRESAR desde el incidente.
     * Un solo Dijkstra desde el punto de la emergencia da el costo hacia
     * todas las sedes. Puede ser distinta de la sede de salida porque las
     * calles de una vía hacen que ida y vuelta tengan costos diferentes.
     */
    public static SeleccionSede seleccionarSedeRegreso(Ciudad c, TipoServicio tipo, int origen) {
        ResultadoDijkstra r = Dijkstra.ejecutar(c.getGrafo(), origen);
        Sede mejor = null;
        StringJoiner detalle = new StringJoiner(", ");
        for (Sede sede : c.getSedes(tipo)) {
            int v = sede.getVertice().getId();
            if (r.esAlcanzable(v)) {
                detalle.add(sede.getId() + "=" + r.getDistancia(v));
                if (mejor == null || r.getDistancia(v) < r.getDistancia(mejor.getVertice().getId())) {
                    mejor = sede;
                }
            } else {
                detalle.add(sede.getId() + "=sin ruta");
            }
        }
        if (mejor == null) {
            return new SeleccionSede(null, -1, null, detalle.toString());
        }
        int destino = mejor.getVertice().getId();
        return new SeleccionSede(mejor, r.getDistancia(destino), r.getCamino(destino), detalle.toString());
    }

    // ------------------------------------------------------------------ usado por los hilos

    boolean esVigente(int simulacion) {
        return simulacion == numeroSimulacion;
    }

    void agregarUnidad(Unidad u, int simulacion) {
        if (esVigente(simulacion)) {
            unidades.add(u);
            notificarEstado();
        }
    }

    /** Llamado por el hilo al terminar: guarda en el historial y libera recursos. */
    void finalizar(Emergencia e, Unidad u, int simulacion) {
        if (u != null) {
            unidades.remove(u);
        }
        activas.remove(e);
        hilos.remove(Thread.currentThread());
        if (esVigente(simulacion) && e.getEstado() != EstadoEmergencia.CANCELADA) {
            historial.insertarAlFinal(e.crearRegistro());
            registrar(e.getCodigo() + " registrada en el historial (" + historial.tamanio() + " registro(s)).");
            notificarHistorial();
        }
        notificarEstado();
    }

    void registrar(String mensaje) {
        EscuchaSimulacion l = escucha;
        if (l != null) {
            l.registro(mensaje);
        }
    }

    void registrar(String mensaje, int simulacion) {
        if (esVigente(simulacion)) {
            registrar(mensaje);
        }
    }

    void notificarEstado() {
        EscuchaSimulacion l = escucha;
        if (l != null) {
            l.estadoActualizado();
        }
    }

    private void notificarHistorial() {
        EscuchaSimulacion l = escucha;
        if (l != null) {
            l.historialActualizado();
        }
    }

    // ------------------------------------------------------------------ consultas

    public Ciudad getCiudad() {
        return ciudad;
    }

    public List<Emergencia> getActivas() {
        return activas;
    }

    public List<Unidad> getUnidades() {
        return unidades;
    }

    public ListaCircularDoble<RegistroEmergencia> getHistorial() {
        return historial;
    }

    public synchronized int getActivaciones() {
        return activaciones;
    }

    public double getVelocidad() {
        return velocidad;
    }

    public void setVelocidad(double velocidad) {
        this.velocidad = Math.max(0.1, velocidad);
    }

    /** Espera a que terminen todos los hilos (útil en pruebas). */
    public void esperarHilos(long maxMilisegundos) throws InterruptedException {
        long limite = System.currentTimeMillis() + maxMilisegundos;
        for (Thread t : new ArrayList<>(hilos)) {
            long resto = limite - System.currentTimeMillis();
            if (resto > 0) {
                t.join(resto);
            }
        }
    }
}
