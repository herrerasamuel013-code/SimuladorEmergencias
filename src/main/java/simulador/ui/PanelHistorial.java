package simulador.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import simulador.estructuras.ListaCircularDoble;
import simulador.modelo.EstadoEmergencia;
import simulador.modelo.RegistroEmergencia;

/**
 * Muestra el registro seleccionado del historial y los cuatro botones de
 * navegación sobre la {@link ListaCircularDoble}.
 */
public class PanelHistorial extends JPanel {

    private final ListaCircularDoble<RegistroEmergencia> lista;
    private final Consumer<RegistroEmergencia> alSeleccionar;

    private final JLabel lblPosicion = new JLabel();
    private final JLabel lblId = valor();
    private final JLabel lblTipo = valor();
    private final JLabel lblUbicacion = valor();
    private final JLabel lblSalida = valor();
    private final JLabel lblRegreso = valor();
    private final JLabel lblResultado = valor();
    private final JLabel lblHoras = valor();
    private final JLabel txtRutaIda = area();
    private final JLabel txtRutaRegreso = area();
    private final JButton btnPrimera = new JButton("|◀ Primera");
    private final JButton btnAnterior = new JButton("◀ Anterior");
    private final JButton btnSiguiente = new JButton("Siguiente ▶");
    private final JButton btnUltima = new JButton("Última ▶|");

    public PanelHistorial(ListaCircularDoble<RegistroEmergencia> lista, Consumer<RegistroEmergencia> alSeleccionar) {
        super(new BorderLayout(0, 6));
        this.lista = lista;
        this.alSeleccionar = alSeleccionar;
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Historial — lista circular doblemente enlazada"),
                BorderFactory.createEmptyBorder(4, 6, 6, 6)));

        lblPosicion.setFont(lblPosicion.getFont().deriveFont(Font.BOLD, 13f));
        add(lblPosicion, BorderLayout.NORTH);

        JPanel datos = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(2, 0, 2, 6);
        c.anchor = GridBagConstraints.NORTHWEST;
        int fila = 0;
        fila = agregar(datos, c, fila, "Identificador:", lblId);
        fila = agregar(datos, c, fila, "Tipo:", lblTipo);
        fila = agregar(datos, c, fila, "Ubicación:", lblUbicacion);
        fila = agregar(datos, c, fila, "Sede de salida:", lblSalida);
        fila = agregar(datos, c, fila, "Ruta de ida:", txtRutaIda);
        fila = agregar(datos, c, fila, "Sede de regreso:", lblRegreso);
        fila = agregar(datos, c, fila, "Ruta de regreso:", txtRutaRegreso);
        fila = agregar(datos, c, fila, "Resultado:", lblResultado);
        agregar(datos, c, fila, "Hora:", lblHoras);
        add(datos, BorderLayout.CENTER);

        JPanel botones = new JPanel(new GridLayout(1, 4, 4, 0));
        botones.add(btnPrimera);
        botones.add(btnAnterior);
        botones.add(btnSiguiente);
        botones.add(btnUltima);
        add(botones, BorderLayout.SOUTH);

        btnPrimera.addActionListener(e -> mostrar(lista.primero()));
        btnUltima.addActionListener(e -> mostrar(lista.ultimo()));
        btnSiguiente.addActionListener(e -> mostrar(lista.siguiente()));
        btnAnterior.addActionListener(e -> mostrar(lista.anterior()));

        refrescar();
    }

    private static JLabel valor() {
        JLabel l = new JLabel("—");
        l.setFont(l.getFont().deriveFont(Font.PLAIN));
        return l;
    }

    private static JLabel area() {
        JLabel a = new JLabel("—");
        a.setFont(a.getFont().deriveFont(Font.PLAIN, 11.5f));
        return a;
    }

    /** Texto de varias líneas que se ajusta al ancho del panel. */
    private static String html(String ruta, String candidatas) {
        return "<html><body style='width:250px'>" + ruta
                + "<br><span style='color:#6B7280'>Candidatas: " + candidatas + "</span></body></html>";
    }

    private int agregar(JPanel p, GridBagConstraints c, int fila, String etiqueta, java.awt.Component comp) {
        c.gridx = 0;
        c.gridy = fila;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        JLabel l = new JLabel(etiqueta);
        l.setFont(l.getFont().deriveFont(Font.BOLD));
        p.add(l, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        p.add(comp, c);
        return fila + 1;
    }

    /** Vuelve a leer el nodo actual (se llama cuando llega un registro nuevo). */
    public void refrescar() {
        mostrar(lista.actual());
    }

    private void mostrar(RegistroEmergencia r) {
        int n = lista.tamanio();
        boolean hay = n > 0;
        btnPrimera.setEnabled(hay);
        btnUltima.setEnabled(hay);
        btnSiguiente.setEnabled(hay);
        btnAnterior.setEnabled(hay);

        if (r == null) {
            lblPosicion.setText("Historial vacío: aún no hay emergencias atendidas");
            lblPosicion.setForeground(Color.GRAY);
            for (JLabel l : new JLabel[]{lblId, lblTipo, lblUbicacion, lblSalida, lblRegreso, lblResultado, lblHoras}) {
                l.setText("—");
                l.setForeground(Color.DARK_GRAY);
            }
            txtRutaIda.setText("—");
            txtRutaRegreso.setText("—");
            alSeleccionar.accept(null);
            return;
        }
        String pos = "Registro " + lista.posicionActual() + " de " + n;
        if (n == 1) {
            pos += "  (único nodo: se enlaza consigo mismo)";
        }
        lblPosicion.setText(pos);
        lblPosicion.setForeground(new Color(0x111827));
        lblId.setText(r.getCodigo() + "  (#" + r.getId() + ")");
        lblTipo.setText(r.getTipo().getNombre() + " → " + r.getTipo().getServicio().getUnidad());
        lblTipo.setForeground(r.getTipo().getServicio().getColor().darker());
        lblUbicacion.setText("Intersección " + r.getUbicacion());
        lblSalida.setText(r.getSedeSalida() + (r.getCostoIda() >= 0 ? "  · costo " + r.getCostoIda() : ""));
        txtRutaIda.setText(html(RegistroEmergencia.rutaComoTexto(r.getRutaIda()), vacio(r.getSeleccionIda())));
        lblRegreso.setText(r.getSedeRegreso() + (r.getCostoRegreso() >= 0 ? "  · costo " + r.getCostoRegreso() : ""));
        txtRutaRegreso.setText(html(RegistroEmergencia.rutaComoTexto(r.getRutaRegreso()), vacio(r.getSeleccionRegreso())));
        lblResultado.setText(r.getResultado().getDescripcion());
        lblResultado.setForeground(r.getResultado() == EstadoEmergencia.ATENDIDA
                ? new Color(0x15803D) : new Color(0xB45309));
        lblHoras.setText("reporte " + r.getHoraReporte() + " · cierre " + r.getHoraFin());
        alSeleccionar.accept(r);
    }

    private static String vacio(String s) {
        return s == null || s.isEmpty() ? "—" : s;
    }
}
