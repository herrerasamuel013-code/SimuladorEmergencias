package simulador.modelo;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.StringJoiner;

/**
 * Registro inmutable de una emergencia ya atendida. Es el dato que se guarda
 * en cada nodo de la lista circular doblemente enlazada del historial.
 */
public final class RegistroEmergencia {

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final int id;
    private final String codigo;
    private final TipoEmergencia tipo;
    private final String ubicacion;
    private final int verticeUbicacion;
    private final String sedeSalida;
    private final String sedeRegreso;
    private final int costoIda;
    private final int costoRegreso;
    private final List<Integer> rutaIda;
    private final List<Integer> rutaRegreso;
    private final String seleccionIda;
    private final String seleccionRegreso;
    private final EstadoEmergencia resultado;
    private final LocalTime horaReporte;
    private final LocalTime horaFin;

    RegistroEmergencia(Emergencia e) {
        this.id = e.getId();
        this.codigo = e.getCodigo();
        this.tipo = e.getTipo();
        this.ubicacion = e.getUbicacion().getNombre();
        this.verticeUbicacion = e.getUbicacion().getId();
        this.sedeSalida = e.getSedeSalida() == null ? "Ninguna (sin ruta)" : e.getSedeSalida().getDescripcion();
        this.sedeRegreso = e.getSedeRegreso() == null ? "Ninguna (sin ruta)" : e.getSedeRegreso().getDescripcion();
        this.costoIda = e.getCostoIda();
        this.costoRegreso = e.getCostoRegreso();
        this.rutaIda = e.getRutaIda();
        this.rutaRegreso = e.getRutaRegreso();
        this.seleccionIda = e.getDetalleSeleccionIda();
        this.seleccionRegreso = e.getDetalleSeleccionRegreso();
        this.resultado = e.getEstado();
        this.horaReporte = e.getHoraReporte();
        this.horaFin = e.getHoraFin() == null ? LocalTime.now() : e.getHoraFin();
    }

    public int getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public TipoEmergencia getTipo() {
        return tipo;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public int getVerticeUbicacion() {
        return verticeUbicacion;
    }

    public String getSedeSalida() {
        return sedeSalida;
    }

    public String getSedeRegreso() {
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

    public String getSeleccionIda() {
        return seleccionIda;
    }

    public String getSeleccionRegreso() {
        return seleccionRegreso;
    }

    public EstadoEmergencia getResultado() {
        return resultado;
    }

    public String getHoraReporte() {
        return horaReporte.format(FORMATO_HORA);
    }

    public String getHoraFin() {
        return horaFin.format(FORMATO_HORA);
    }

    /** Ruta como texto: "V3 → V4 → V12". */
    public static String rutaComoTexto(List<Integer> ruta) {
        if (ruta == null || ruta.isEmpty()) {
            return "—";
        }
        StringJoiner sj = new StringJoiner(" → ");
        for (int v : ruta) {
            sj.add("V" + v);
        }
        return sj.toString();
    }

    @Override
    public String toString() {
        return codigo + " " + tipo.getNombre() + " en " + ubicacion + " — " + resultado.getDescripcion();
    }
}
