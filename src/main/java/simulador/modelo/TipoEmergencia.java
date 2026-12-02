package simulador.modelo;

/** Tipos de emergencia y el servicio que debe atender cada uno. */
public enum TipoEmergencia {

    ACCIDENTE("Accidente", TipoServicio.HOSPITAL),
    INCENDIO("Incendio", TipoServicio.BOMBEROS),
    ASALTO("Asalto", TipoServicio.POLICIA);

    private final String nombre;
    private final TipoServicio servicio;

    TipoEmergencia(String nombre, TipoServicio servicio) {
        this.nombre = nombre;
        this.servicio = servicio;
    }

    public String getNombre() {
        return nombre;
    }

    /** Servicio compatible: accidente→hospital, incendio→bomberos, asalto→policía. */
    public TipoServicio getServicio() {
        return servicio;
    }
}
