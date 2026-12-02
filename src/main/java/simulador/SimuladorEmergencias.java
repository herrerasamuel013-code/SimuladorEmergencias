package simulador;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import simulador.ui.VentanaPrincipal;

/**
 * Punto de entrada del Simulador de atención de emergencias.
 *
 * Curso: Análisis de Algoritmos.
 * Estructuras: grafo dirigido y ponderado (red vial), Dijkstra (caminos
 * mínimos), hilos (una emergencia por hilo) y lista circular doblemente
 * enlazada (historial).
 */
public class SimuladorEmergencias {

    public static void main(String[] args) {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            // Si Nimbus no está disponible se usa el aspecto por defecto
        }
        // Toda la interfaz se crea en el hilo de eventos de Swing
        SwingUtilities.invokeLater(() -> new VentanaPrincipal().setVisible(true));
    }
}
