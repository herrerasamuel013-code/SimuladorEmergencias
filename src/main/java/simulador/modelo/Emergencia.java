package simulador.modelo;

import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import simulador.grafo.Vertice;

/**
 * Emergencia en curso. La modifica únicamente su propio hilo de atención;
 * la interfaz sólo la lee para dibujarla. Por eso los campos son
 * {@code volatile}: así cada cambio es visible de inmediato en el hilo de Swing.
 */
public class Emergencia {

    private final int id;
    private final TipoEmergencia tipo;
    private final Vertice ubicacion;
    private final LocalTime horaReporte = LocalTime.now();

    private volatile EstadoEmergencia estado = EstadoEmergencia.REPORTADA;
    private volatile Sede sedeSalida;
    private volatile Sede sedeRegreso;
    private volatile int costoIda = -1;
    private volatile int costoRegreso = -1;
    private volatile List<Integer> rutaIda = Collections.emptyList();
    private volatile List<Integer> rutaRegreso = Collections.emptyList();
    private volatile String detalleSeleccionIda = "";
    private volatile String detalleSeleccionRegreso = "";
    private volatile LocalTime horaFin;

    public Emergencia(int id, TipoEmergencia tipo, Vertice ubicacion) {
        this.id = id;
        this.tipo = tipo;
        this.ubicacion = ubicacion;
    }

    public int getId() {
        return id;
    }

    public String getCodigo() {
        return "E" + id;
    }

    public TipoEmergencia getTipo() {
        return tipo;
    }

    public Vertice getUbicacion() {
        return ubicacion;
    }

    public LocalTime getHoraReporte() {
        return horaReporte;
    }

    public EstadoEmergencia getEstado() {
        return estado;
    }

    public void setEstado(EstadoEmergencia estado) {
        this.estado = estado;
        if (estado.esFinal()) {
            horaFin = LocalTime.now();
        }
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public Sede getSedeSalida() {
        return sedeSalida;
    }

    public Sede getSedeRegreso() {
        return sedeRegreso;
    }

    public int getCostoIda() {
        return costoIda;
    }

    public int getCostoRegreso() {
        return costoRegreso;
    }

    public List<Integer> getRutaIda() {
        return rutaIda;
    }

    public List<Integer> getRutaRegreso() {
        return rutaRegreso;
    }

    public String getDetalleSeleccionIda() {
        return detalleSeleccionIda;
    }

    public String getDetalleSeleccionRegreso() {
        return detalleSeleccionRegreso;
    }

    public void asignarIda(Sede sede, int costo, List<Integer> ruta, String detalle) {
        this.sedeSalida = sede;
        this.costoIda = costo;
        this.rutaIda = Collections.unmodifiableList(ruta);
        this.detalleSeleccionIda = detalle;
    }

    public void asignarRegreso(Sede sede, int costo, List<Integer> ruta, String detalle) {
        this.sedeRegreso = sede;
        this.costoRegreso = costo;
        this.rutaRegreso = Collections.unmodifiableList(ruta);
        this.detalleSeleccionRegreso = detalle;
    }

    public void setDetalleSeleccionIda(String detalle) {
        this.detalleSeleccionIda = detalle;
    }

    public void setDetalleSeleccionRegreso(String detalle) {
        this.detalleSeleccionRegreso = detalle;
    }

    /** Copia inmutable de los datos para guardarla en el historial. */
    public RegistroEmergencia crearRegistro() {
        return new RegistroEmergencia(this);
    }
}
