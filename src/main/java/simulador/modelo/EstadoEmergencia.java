package simulador.modelo;

/** Ciclo de vida de una emergencia. */
public enum EstadoEmergencia {

    REPORTADA("Reportada", false),
    EN_CAMINO("Unidad en camino", false),
    ATENDIENDO("Atendiendo en el lugar", false),
    REGRESANDO("Unidad regresando", false),
    ATENDIDA("Atendida, unidad en sede", true),
    SIN_RUTA_IDA("Sin ruta: ninguna sede compatible puede llegar", true),
    SIN_RUTA_REGRESO("Atendida, pero sin ruta de regreso a una sede", true),
    CANCELADA("Cancelada (nueva simulación)", true);

    private final String descripcion;
    private final boolean finalizado;

    EstadoEmergencia(String descripcion, boolean finalizado) {
        this.descripcion = descripcion;
        this.finalizado = finalizado;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public boolean esFinal() {
        return finalizado;
    }
}
