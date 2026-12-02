package simulador.simulacion;

/**
 * Eventos que la simulación notifica a la interfaz. Se invocan desde los
 * hilos de emergencia, así que la implementación de Swing debe reenviarlos
 * al hilo de eventos (EDT) con {@code SwingUtilities.invokeLater}.
 */
public interface EscuchaSimulacion {

    /** Mensaje para la bitácora. */
    void registro(String mensaje);

    /** Cambió el estado de alguna emergencia o unidad. */
    void estadoActualizado();

    /** Se agregó un registro al historial. */
    void historialActualizado();
}
