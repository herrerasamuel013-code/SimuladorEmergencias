package simulador.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;
import java.util.StringJoiner;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import simulador.modelo.Emergencia;
import simulador.modelo.Sede;
import simulador.modelo.TipoServicio;
import simulador.simulacion.CentralEmergencias;
import simulador.simulacion.Ciudad;
import simulador.simulacion.EscuchaSimulacion;

/**
 * Ventana principal. Todo lo que hace esta clase ocurre en el hilo de
 * eventos de Swing (EDT). Los hilos de emergencia se comunican con ella sólo
 * a través de {@link EscuchaSimulacion}, cuyos métodos se reenvían al EDT con
 * {@link SwingUtilities#invokeLater(Runnable)}.
 */
public class VentanaPrincipal extends JFrame implements EscuchaSimulacion {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final CentralEmergencias central;
    private final MapaPanel mapa;
    private final PanelHistorial panelHistorial;

    private final JButton btnGenerar = new JButton();
    private final JButton btnNueva = new JButton("Nueva simulación");
    private final JCheckBox chkAislados = new JCheckBox("Modo prueba: zonas sin ruta");
    private final JCheckBox chkPesos = new JCheckBox("Pesos", true);
    private final JCheckBox chkIds = new JCheckBox("Nº de vértice", true);
    private final JSlider sldVelocidad = new JSlider(25, 300, 100);
    private final JLabel lblVelocidad = new JLabel("1.0x");
    private final JLabel lblAviso = new JLabel(" ");
    private final JLabel lblSedes = new JLabel();
    private final JTextArea txtActivas = new JTextArea(5, 30);
    private final JTextArea txtBitacora = new JTextArea(8, 80);

    public VentanaPrincipal() {
        super("Simulador de atención de emergencias — Grafos, Dijkstra, hilos y lista circular doble");
        central = new CentralEmergencias(new Random());
        central.setEscucha(this);
        mapa = new MapaPanel(central);
        panelHistorial = new PanelHistorial(central.getHistorial(), mapa::setRegistroResaltado);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(crearBarraSuperior(), BorderLayout.NORTH);

        JPanel lateral = crearPanelLateral();
        lateral.setPreferredSize(new Dimension(450, 600));
        lateral.setMinimumSize(new Dimension(380, 400));

        txtBitacora.setEditable(false);
        txtBitacora.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scrollBitacora = new JScrollPane(txtBitacora);
        scrollBitacora.setBorder(BorderFactory.createTitledBorder("Bitácora de eventos (cada línea indica qué hilo la generó)"));

        JSplitPane centro = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, mapa, lateral);
        centro.setResizeWeight(1.0);
        centro.setBorder(null);
        JSplitPane vertical = new JSplitPane(JSplitPane.VERTICAL_SPLIT, centro, scrollBitacora);
        vertical.setResizeWeight(1.0);
        vertical.setBorder(null);
        add(vertical, BorderLayout.CENTER);

        // El mapa se redibuja ~30 veces por segundo en el EDT (animación segura para Swing)
        Timer animacion = new Timer(33, e -> mapa.repaint());
        animacion.start();
        Timer estado = new Timer(250, e -> actualizarActivas());
        estado.start();

        setSize(1440, 900);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);
        SwingUtilities.invokeLater(() -> vertical.setDividerLocation(0.78));

        central.nuevaSimulacion(false);
    }

    private JPanel crearBarraSuperior() {
        JPanel barra = new JPanel(new BorderLayout());
        barra.setBorder(BorderFactory.createEmptyBorder(8, 10, 6, 10));

        JPanel izquierda = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnGenerar.setFont(btnGenerar.getFont().deriveFont(Font.BOLD, 14f));
        btnGenerar.setBackground(new Color(0xD62839));
        btnGenerar.setForeground(Color.WHITE);
        btnGenerar.setFocusPainted(false);
        actualizarBotonGenerar();
        btnGenerar.addActionListener(e -> generarEmergencia());
        btnNueva.addActionListener(e -> nuevaSimulacion());
        izquierda.add(btnGenerar);
        izquierda.add(btnNueva);
        izquierda.add(chkAislados);
        chkAislados.setToolTipText("<html>Al crear una nueva simulación agrega un vértice sin salida y otro sin entrada,<br>"
                + "para demostrar cómo se maneja una emergencia sin ruta de ida o de regreso.</html>");
        chkAislados.addActionListener(e -> lblAviso.setText(chkAislados.isSelected()
                ? "Presione «Nueva simulación» para aplicar el modo prueba." : " "));
        lblAviso.setForeground(new Color(0xB91C1C));
        lblAviso.setFont(lblAviso.getFont().deriveFont(Font.BOLD));
        izquierda.add(lblAviso);

        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        derecha.add(chkPesos);
        derecha.add(chkIds);
        derecha.add(new JLabel("Velocidad:"));
        sldVelocidad.setPreferredSize(new Dimension(130, 24));
        sldVelocidad.addChangeListener(e -> {
            double v = sldVelocidad.getValue() / 100.0;
            central.setVelocidad(v);
            lblVelocidad.setText(String.format("%.1fx", v));
        });
        derecha.add(sldVelocidad);
        derecha.add(lblVelocidad);
        chkPesos.addActionListener(e -> mapa.setMostrarPesos(chkPesos.isSelected()));
        chkIds.addActionListener(e -> mapa.setMostrarIds(chkIds.isSelected()));

        barra.add(izquierda, BorderLayout.WEST);
        barra.add(derecha, BorderLayout.EAST);
        return barra;
    }

    private JPanel crearPanelLateral() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 8));

        JPanel sedes = new JPanel(new BorderLayout());
        sedes.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Sedes de atención (generadas al azar)"),
                BorderFactory.createEmptyBorder(2, 6, 4, 6)));
        sedes.add(lblSedes, BorderLayout.CENTER);

        JPanel activas = new JPanel(new BorderLayout());
        activas.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Emergencias activas (un hilo por emergencia)"),
                BorderFactory.createEmptyBorder(2, 6, 4, 6)));
        txtActivas.setEditable(false);
        txtActivas.setLineWrap(true);
        txtActivas.setWrapStyleWord(true);
        txtActivas.setOpaque(false);
        txtActivas.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        activas.add(txtActivas, BorderLayout.CENTER);

        for (JPanel bloque : new JPanel[]{sedes, activas, panelHistorial}) {
            bloque.setAlignmentX(LEFT_ALIGNMENT);
            p.add(bloque);
            p.add(Box.createVerticalStrut(6));
        }
        p.add(Box.createVerticalGlue());
        return p;
    }

    // ------------------------------------------------------------------ acciones

    private void generarEmergencia() {
        Emergencia e = central.generarEmergencia();
        actualizarBotonGenerar();
        if (e == null && central.getActivaciones() >= CentralEmergencias.MAX_EMERGENCIAS) {
            JOptionPane.showMessageDialog(this,
                    "Ya se generaron " + CentralEmergencias.MAX_EMERGENCIAS + " emergencias en esta simulación.\n"
                    + "La cuarta activación no crea un nuevo incidente.\n\n"
                    + "Use «Nueva simulación» para empezar otra vez.",
                    "Límite de emergencias alcanzado", JOptionPane.WARNING_MESSAGE);
        }
        actualizarActivas();
    }

    private void nuevaSimulacion() {
        if (!central.getActivas().isEmpty()) {
            int r = JOptionPane.showConfirmDialog(this,
                    "Hay emergencias en curso. ¿Cancelarlas y generar una ciudad nueva?",
                    "Nueva simulación", JOptionPane.YES_NO_OPTION);
            if (r != JOptionPane.YES_OPTION) {
                return;
            }
        }
        txtBitacora.setText("");
        central.nuevaSimulacion(chkAislados.isSelected());
        lblAviso.setText(chkAislados.isSelected() ? "Modo prueba activo: hay intersecciones sin salida / sin entrada." : " ");
        actualizarBotonGenerar();
        actualizarSedes();
        actualizarActivas();
        panelHistorial.refrescar();
    }

    private void actualizarBotonGenerar() {
        int usadas = central.getActivaciones();
        btnGenerar.setText("Generar emergencia (" + usadas + "/" + CentralEmergencias.MAX_EMERGENCIAS + ")");
        btnGenerar.setBackground(usadas >= CentralEmergencias.MAX_EMERGENCIAS ? new Color(0x6B7280) : new Color(0xD62839));
    }

    private void actualizarSedes() {
        Ciudad c = central.getCiudad();
        if (c == null) {
            return;
        }
        StringBuilder html = new StringBuilder("<html>");
        for (TipoServicio t : TipoServicio.values()) {
            List<Sede> lista = c.getSedes(t);
            String color = String.format("#%06X", t.getColor().getRGB() & 0xFFFFFF);
            StringJoiner sj = new StringJoiner(", ");
            for (Sede s : lista) {
                sj.add("<b>" + s.getId() + "</b> en " + s.getVertice().getNombre());
            }
            html.append("<span style='color:").append(color).append("'><b>■ ")
                    .append(t.getNombre()).append(" (").append(lista.size()).append(")</b></span>: ")
                    .append(sj).append("<br>");
        }
        html.append("<span style='color:#6B7280'>Red vial: ").append(c.getGrafo().getCantidadVertices())
                .append(" vértices · ").append(c.getGrafo().getCantidadAristas()).append(" aristas dirigidas</span>");
        html.append("</html>");
        lblSedes.setText(html.toString());
    }

    private void actualizarActivas() {
        List<Emergencia> activas = central.getActivas();
        if (activas.isEmpty()) {
            txtActivas.setText("Ninguna. Presione «Generar emergencia».");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (Emergencia e : activas) {
            sb.append(e.getCodigo()).append(" · ").append(e.getTipo().getNombre())
                    .append(" en ").append(e.getUbicacion().getNombre()).append('\n')
                    .append("    ").append(e.getEstado().getDescripcion());
            if (e.getSedeSalida() != null) {
                sb.append(" · sale de ").append(e.getSedeSalida().getId())
                        .append(" (costo ").append(e.getCostoIda()).append(')');
            }
            if (e.getSedeRegreso() != null) {
                sb.append(" · regresa a ").append(e.getSedeRegreso().getId())
                        .append(" (costo ").append(e.getCostoRegreso()).append(')');
            }
            sb.append('\n');
        }
        String texto = sb.toString().trim();
        if (!texto.equals(txtActivas.getText())) {
            txtActivas.setText(texto);
        }
    }

    // ------------------------------------------------------------------ EscuchaSimulacion (llamados desde otros hilos)

    @Override
    public void registro(String mensaje) {
        String linea = "[" + LocalTime.now().format(HORA) + "] " + mensaje + "\n";
        SwingUtilities.invokeLater(() -> {
            txtBitacora.append(linea);
            txtBitacora.setCaretPosition(txtBitacora.getDocument().getLength());
        });
    }

    @Override
    public void estadoActualizado() {
        SwingUtilities.invokeLater(() -> {
            actualizarActivas();
            actualizarSedes();
        });
    }

    @Override
    public void historialActualizado() {
        SwingUtilities.invokeLater(panelHistorial::refrescar);
    }
}
