package simulador.ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.JPanel;
import simulador.grafo.Arista;
import simulador.grafo.Grafo;
import simulador.grafo.Vertice;
import simulador.modelo.Emergencia;
import simulador.modelo.EstadoEmergencia;
import simulador.modelo.RegistroEmergencia;
import simulador.modelo.Sede;
import simulador.modelo.TipoServicio;
import simulador.modelo.Unidad;
import simulador.simulacion.CentralEmergencias;
import simulador.simulacion.Ciudad;

/**
 * Dibuja la ciudad: calles (con su sentido y peso), intersecciones, sedes,
 * emergencias, unidades en movimiento y las rutas de ida y regreso.
 *
 * Sólo se pinta en el hilo de eventos de Swing; los datos que mueven los
 * hilos de emergencia se leen a través de estructuras seguras para hilos.
 */
public class MapaPanel extends JPanel {

    private static final Color FONDO = new Color(0xEEF0EA);
    private static final Color MANZANA = new Color(0xE2E5DC);
    private static final Color CALLE = new Color(0xB9C0CA);
    private static final Color CALLE_UNA_VIA = new Color(0xA7B0BD);
    private static final Color FLECHA = new Color(0x3F4A5A);
    private static final Color VERTICE = new Color(0x4B5563);
    private static final Color TEXTO_SUAVE = new Color(0x6B7280);
    private static final Color AISLADO = new Color(0x7C3AED);
    private static final int ALTO_LEYENDA = 96;

    private final CentralEmergencias central;
    private boolean mostrarPesos = true;
    private boolean mostrarIds = true;
    private RegistroEmergencia registroResaltado;
    private final long inicio = System.currentTimeMillis();

    public MapaPanel(CentralEmergencias central) {
        this.central = central;
        setBackground(FONDO);
        setOpaque(true);
    }

    public void setMostrarPesos(boolean mostrarPesos) {
        this.mostrarPesos = mostrarPesos;
        repaint();
    }

    public void setMostrarIds(boolean mostrarIds) {
        this.mostrarIds = mostrarIds;
        repaint();
    }

    /** Registro del historial cuyas rutas se resaltan en el mapa (puede ser null). */
    public void setRegistroResaltado(RegistroEmergencia registro) {
        this.registroResaltado = registro;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Ciudad ciudad = central.getCiudad();
        if (ciudad == null) {
            return;
        }
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        // Escalar el mapa lógico al tamaño del panel manteniendo la proporción
        // (se reserva una franja inferior para la leyenda)
        double altoDisponible = getHeight() - ALTO_LEYENDA - 12;
        double escala = Math.min((getWidth() - 16) / ciudad.getAncho(), altoDisponible / ciudad.getAlto());
        double dx = (getWidth() - ciudad.getAncho() * escala) / 2;
        double dy = 4 + (altoDisponible - ciudad.getAlto() * escala) / 2;
        AffineTransform original = g.getTransform();
        g.translate(dx, dy);
        g.scale(escala, escala);

        g.setColor(MANZANA);
        g.fill(new RoundRectangle2D.Double(8, 8, ciudad.getAncho() - 16, ciudad.getAlto() - 16, 24, 24));

        Grafo grafo = ciudad.getGrafo();
        dibujarCalles(g, grafo);

        RegistroEmergencia reg = registroResaltado;
        if (reg != null) {
            Color c = reg.getTipo().getServicio().getColor();
            dibujarRuta(g, grafo, reg.getRutaIda(), transparente(c, 120), false);
            dibujarRuta(g, grafo, reg.getRutaRegreso(), transparente(c, 120), true);
        }
        for (Emergencia e : central.getActivas()) {
            Color c = e.getTipo().getServicio().getColor();
            EstadoEmergencia est = e.getEstado();
            if (est == EstadoEmergencia.EN_CAMINO || est == EstadoEmergencia.ATENDIENDO) {
                dibujarRuta(g, grafo, e.getRutaIda(), transparente(c, 200), false);
            }
            if (est == EstadoEmergencia.REGRESANDO) {
                dibujarRuta(g, grafo, e.getRutaRegreso(), transparente(c, 210), true);
            }
        }

        dibujarVertices(g, ciudad);
        for (Sede s : ciudad.getSedes()) {
            dibujarSede(g, s);
        }
        if (reg != null && central.getActivas().stream().noneMatch(e -> e.getId() == reg.getId())) {
            dibujarMarcadorHistorial(g, grafo.getVertice(reg.getVerticeUbicacion()), reg);
        }
        for (Emergencia e : central.getActivas()) {
            dibujarEmergencia(g, e);
        }
        for (Unidad u : central.getUnidades()) {
            dibujarUnidad(g, u);
        }

        g.setTransform(original);
        dibujarLeyenda(g);
        g.dispose();
    }

    // ------------------------------------------------------------------ calles

    private void dibujarCalles(Graphics2D g, Grafo grafo) {
        Set<Long> dibujadas = new HashSet<>();
        Stroke calle = new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        Stroke lineaCentral = new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND,
                10f, new float[]{6f, 6f}, 0f);
        List<Arista> aristas = grafo.getAristas();

        // Primero el asfalto
        for (Arista a : aristas) {
            int u = a.getOrigen().getId();
            int v = a.getDestino().getId();
            long clave = clave(u, v);
            if (!dibujadas.add(clave)) {
                continue;
            }
            boolean dobleVia = grafo.existeArista(v, u);
            g.setStroke(calle);
            g.setColor(dobleVia ? CALLE : CALLE_UNA_VIA);
            g.draw(new java.awt.geom.Line2D.Double(a.getOrigen().getX(), a.getOrigen().getY(),
                    a.getDestino().getX(), a.getDestino().getY()));
        }
        // Después las marcas: línea central (doble vía) o flechas (una vía), y pesos
        dibujadas.clear();
        for (Arista a : aristas) {
            int u = a.getOrigen().getId();
            int v = a.getDestino().getId();
            if (!dibujadas.add(clave(u, v))) {
                continue;
            }
            Vertice o = a.getOrigen();
            Vertice d = a.getDestino();
            boolean dobleVia = grafo.existeArista(v, u);
            if (dobleVia) {
                g.setStroke(lineaCentral);
                g.setColor(Color.WHITE);
                g.draw(new java.awt.geom.Line2D.Double(o.getX(), o.getY(), d.getX(), d.getY()));
            } else {
                g.setColor(FLECHA);
                dibujarFlecha(g, o, d, 0.30);
                dibujarFlecha(g, o, d, 0.72);
            }
            if (mostrarPesos) {
                dibujarPeso(g, o, d, a.getPeso());
            }
        }
    }

    private static long clave(int u, int v) {
        int a = Math.min(u, v);
        int b = Math.max(u, v);
        return ((long) a << 32) | b;
    }

    private void dibujarFlecha(Graphics2D g, Vertice o, Vertice d, double t) {
        double x = o.getX() + (d.getX() - o.getX()) * t;
        double y = o.getY() + (d.getY() - o.getY()) * t;
        double ang = Math.atan2(d.getY() - o.getY(), d.getX() - o.getX());
        Path2D.Double p = new Path2D.Double();
        p.moveTo(6, 0);
        p.lineTo(-4, -4.5);
        p.lineTo(-1.5, 0);
        p.lineTo(-4, 4.5);
        p.closePath();
        AffineTransform at = new AffineTransform();
        at.translate(x, y);
        at.rotate(ang);
        g.fill(at.createTransformedShape(p));
    }

    private void dibujarPeso(Graphics2D g, Vertice o, Vertice d, int peso) {
        double mx = (o.getX() + d.getX()) / 2;
        double my = (o.getY() + d.getY()) / 2;
        double len = Math.hypot(d.getX() - o.getX(), d.getY() - o.getY());
        // desplazamiento perpendicular para no tapar la calle
        double nx = -(d.getY() - o.getY()) / len;
        double ny = (d.getX() - o.getX()) / len;
        if (ny > 0 || (ny == 0 && nx > 0)) {
            nx = -nx;
            ny = -ny;
        }
        double x = mx + nx * 13;
        double y = my + ny * 13;
        String txt = String.valueOf(peso);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
        FontMetrics fm = g.getFontMetrics();
        double w = fm.stringWidth(txt) + 6;
        double h = 12;
        g.setColor(new Color(255, 255, 255, 230));
        g.fill(new RoundRectangle2D.Double(x - w / 2, y - h / 2, w, h, 6, 6));
        g.setColor(new Color(0x9CA3AF));
        g.setStroke(new BasicStroke(0.6f));
        g.draw(new RoundRectangle2D.Double(x - w / 2, y - h / 2, w, h, 6, 6));
        g.setColor(new Color(0x374151));
        g.drawString(txt, (float) (x - fm.stringWidth(txt) / 2.0), (float) (y + 3.5));
    }

    // ------------------------------------------------------------------ rutas

    private void dibujarRuta(Graphics2D g, Grafo grafo, List<Integer> ruta, Color color, boolean regreso) {
        if (ruta == null || ruta.size() < 2) {
            return;
        }
        Path2D.Double p = new Path2D.Double();
        Vertice v0 = grafo.getVertice(ruta.get(0));
        p.moveTo(v0.getX(), v0.getY());
        for (int i = 1; i < ruta.size(); i++) {
            Vertice v = grafo.getVertice(ruta.get(i));
            p.lineTo(v.getX(), v.getY());
        }
        Stroke s = regreso
                ? new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{10f, 8f}, 0f)
                : new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        g.setStroke(s);
        g.setColor(color);
        g.draw(p);
        // flechas de sentido sobre la ruta
        g.setColor(color.darker());
        for (int i = 0; i + 1 < ruta.size(); i++) {
            dibujarFlecha(g, grafo.getVertice(ruta.get(i)), grafo.getVertice(ruta.get(i + 1)), 0.5);
        }
    }

    // ------------------------------------------------------------------ vértices, sedes, emergencias

    private void dibujarVertices(Graphics2D g, Ciudad ciudad) {
        Grafo grafo = ciudad.getGrafo();
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 9));
        for (Vertice v : grafo.getVertices()) {
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(v.getX() - 6, v.getY() - 6, 12, 12));
            g.setColor(VERTICE);
            g.fill(new Ellipse2D.Double(v.getX() - 4, v.getY() - 4, 8, 8));
            if (mostrarIds) {
                g.setColor(TEXTO_SUAVE);
                g.drawString(String.valueOf(v.getId()), (float) v.getX() + 6, (float) v.getY() - 6);
            }
        }
        int[] aislados = {ciudad.getVerticeSinSalida(), ciudad.getVerticeSinEntrada()};
        String[] textos = {"sin salida", "sin entrada"};
        for (int i = 0; i < 2; i++) {
            if (aislados[i] < 0) {
                continue;
            }
            Vertice v = grafo.getVertice(aislados[i]);
            g.setColor(AISLADO);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{4f, 3f}, 0f));
            g.draw(new Ellipse2D.Double(v.getX() - 15, v.getY() - 15, 30, 30));
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
            g.drawString(textos[i], (float) v.getX() - 22, (float) v.getY() + 26);
        }
    }

    private void dibujarSede(Graphics2D g, Sede s) {
        Vertice v = s.getVertice();
        double x = v.getX();
        double y = v.getY();
        double t = 26;
        Color c = s.getTipo().getColor();
        RoundRectangle2D.Double caja = new RoundRectangle2D.Double(x - t / 2, y - t / 2, t, t, 8, 8);
        g.setColor(new Color(0, 0, 0, 40));
        g.fill(new RoundRectangle2D.Double(x - t / 2 + 1.5, y - t / 2 + 2, t, t, 8, 8));
        g.setColor(c);
        g.fill(caja);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f));
        g.draw(caja);
        dibujarIcono(g, s.getTipo(), x, y, 1.0);

        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        FontMetrics fm = g.getFontMetrics();
        String id = s.getId();
        double w = fm.stringWidth(id) + 8;
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Double(x - w / 2, y + t / 2 + 2, w, 14, 7, 7));
        g.setColor(c.darker());
        g.drawString(id, (float) (x - fm.stringWidth(id) / 2.0), (float) (y + t / 2 + 13));
    }

    /** Icono blanco: cruz (hospital), llama (bomberos) o estrella (policía). */
    static void dibujarIcono(Graphics2D g, TipoServicio tipo, double x, double y, double k) {
        g.setColor(Color.WHITE);
        switch (tipo) {
            case HOSPITAL:
                g.fill(new java.awt.geom.Rectangle2D.Double(x - 2.5 * k, y - 8 * k, 5 * k, 16 * k));
                g.fill(new java.awt.geom.Rectangle2D.Double(x - 8 * k, y - 2.5 * k, 16 * k, 5 * k));
                break;
            case BOMBEROS: {
                Path2D.Double llama = new Path2D.Double();
                llama.moveTo(x, y - 9 * k);
                llama.curveTo(x + 7 * k, y - 2 * k, x + 7 * k, y + 8 * k, x, y + 8 * k);
                llama.curveTo(x - 7 * k, y + 8 * k, x - 7 * k, y, x - 3 * k, y - 4 * k);
                llama.curveTo(x - 2 * k, y - 1 * k, x - 1 * k, y, x, y);
                llama.curveTo(x + 1 * k, y - 3 * k, x - 1 * k, y - 6 * k, x, y - 9 * k);
                llama.closePath();
                g.fill(llama);
                break;
            }
            default: {
                Path2D.Double estrella = new Path2D.Double();
                for (int i = 0; i < 10; i++) {
                    double r = (i % 2 == 0 ? 9 : 4) * k;
                    double a = -Math.PI / 2 + i * Math.PI / 5;
                    double px = x + Math.cos(a) * r;
                    double py = y + Math.sin(a) * r;
                    if (i == 0) {
                        estrella.moveTo(px, py);
                    } else {
                        estrella.lineTo(px, py);
                    }
                }
                estrella.closePath();
                g.fill(estrella);
            }
        }
    }

    private Path2D.Double triangulo(double x, double y, double r) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(x, y - r);
        p.lineTo(x + r * 0.95, y + r * 0.7);
        p.lineTo(x - r * 0.95, y + r * 0.7);
        p.closePath();
        return p;
    }

    private void dibujarEmergencia(Graphics2D g, Emergencia e) {
        Vertice v = e.getUbicacion();
        double x = v.getX();
        double y = v.getY();
        Color c = e.getTipo().getServicio().getColor();
        boolean sinRuta = e.getEstado() == EstadoEmergencia.SIN_RUTA_IDA
                || e.getEstado() == EstadoEmergencia.SIN_RUTA_REGRESO;

        // anillo pulsante
        double fase = ((System.currentTimeMillis() - inicio) % 1200) / 1200.0;
        double r = 12 + fase * 16;
        g.setColor(transparente(sinRuta ? AISLADO : c, (int) (160 * (1 - fase))));
        g.setStroke(new BasicStroke(3f));
        g.draw(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));

        Path2D.Double tri = triangulo(x, y - 1, 14);
        g.setColor(c);
        g.fill(tri);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(tri);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        g.drawString("!", (float) x - 2, (float) y + 7);

        String etiqueta = e.getCodigo() + " · " + e.getTipo().getNombre() + (sinRuta ? " · SIN RUTA" : "");
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        FontMetrics fm = g.getFontMetrics();
        double w = fm.stringWidth(etiqueta) + 12;
        double ex = x - w / 2;
        double ey = y - 36;
        g.setColor(sinRuta ? AISLADO : c);
        g.fill(new RoundRectangle2D.Double(ex, ey, w, 17, 9, 9));
        g.setColor(Color.WHITE);
        g.drawString(etiqueta, (float) (ex + 6), (float) (ey + 12.5));
    }

    private void dibujarMarcadorHistorial(Graphics2D g, Vertice v, RegistroEmergencia reg) {
        Color c = reg.getTipo().getServicio().getColor();
        Path2D.Double tri = triangulo(v.getX(), v.getY() - 1, 12);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
        g.setColor(c);
        g.fill(tri);
        g.setComposite(AlphaComposite.SrcOver);
        g.setColor(c.darker());
        g.setStroke(new BasicStroke(1.5f));
        g.draw(tri);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        g.drawString(reg.getCodigo() + " (historial)", (float) v.getX() - 30, (float) v.getY() - 18);
    }

    private void dibujarUnidad(Graphics2D g, Unidad u) {
        Point2D.Double p = u.getPosicion();
        Color c = u.getTipo().getColor();
        g.setColor(new Color(0, 0, 0, 60));
        g.fill(new Ellipse2D.Double(p.x - 10, p.y - 8, 21, 21));
        g.setColor(c);
        g.fill(new Ellipse2D.Double(p.x - 11, p.y - 11, 22, 22));
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2.5f));
        g.draw(new Ellipse2D.Double(p.x - 11, p.y - 11, 22, 22));
        dibujarIcono(g, u.getTipo(), p.x, p.y, 0.62);

        String txt = u.getEmergencia().getCodigo() + (u.isRegresando() ? " regreso" : "");
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        FontMetrics fm = g.getFontMetrics();
        double w = fm.stringWidth(txt) + 8;
        g.setColor(new Color(0x111827));
        g.fill(new RoundRectangle2D.Double(p.x + 9, p.y + 6, w, 14, 7, 7));
        g.setColor(Color.WHITE);
        g.drawString(txt, (float) p.x + 13, (float) p.y + 17);
    }

    // ------------------------------------------------------------------ leyenda

    private void dibujarLeyenda(Graphics2D g) {
        int w = 540;
        int h = ALTO_LEYENDA;
        int x = Math.max(8, (getWidth() - w) / 2);
        int y = getHeight() - h - 8;
        g.setColor(new Color(255, 255, 255, 225));
        g.fill(new RoundRectangle2D.Double(x, y, w, h, 12, 12));
        g.setColor(new Color(0xD1D5DB));
        g.setStroke(new BasicStroke(1f));
        g.draw(new RoundRectangle2D.Double(x, y, w, h, 12, 12));

        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        g.setColor(new Color(0x111827));
        g.drawString("Leyenda", x + 10, y + 16);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));

        int fila = y + 36;
        int col = x + 12;
        for (TipoServicio t : TipoServicio.values()) {
            g.setColor(t.getColor());
            g.fill(new RoundRectangle2D.Double(col, fila - 10, 16, 16, 5, 5));
            dibujarIcono(g, t, col + 8, fila - 2, 0.55);
            g.setColor(new Color(0x111827));
            g.drawString(t.getNombre(), col + 22, fila + 2);
            col += 165;
        }

        fila += 24;
        col = x + 12;
        g.setColor(new Color(0xD62839));
        g.fill(triangulo(col + 8, fila - 3, 8));
        g.setColor(new Color(0x111827));
        g.drawString("Emergencia", col + 22, fila + 2);
        col += 100;
        g.setColor(new Color(0x1F5FD1));
        g.fill(new Ellipse2D.Double(col, fila - 10, 16, 16));
        g.setColor(new Color(0x111827));
        g.drawString("Unidad", col + 22, fila + 2);
        col += 80;
        g.setColor(CALLE);
        g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(col, fila - 2, col + 30, fila - 2);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f, new float[]{4f, 4f}, 0f));
        g.drawLine(col, fila - 2, col + 30, fila - 2);
        g.setColor(new Color(0x111827));
        g.drawString("Doble vía", col + 36, fila + 2);
        col += 110;
        g.setColor(CALLE_UNA_VIA);
        g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(col, fila - 2, col + 30, fila - 2);
        g.setColor(FLECHA);
        Path2D.Double fl = new Path2D.Double();
        fl.moveTo(col + 21, fila - 2);
        fl.lineTo(col + 11, fila - 6.5);
        fl.lineTo(col + 13.5, fila - 2);
        fl.lineTo(col + 11, fila + 2.5);
        fl.closePath();
        g.fill(fl);
        g.setColor(new Color(0x111827));
        g.drawString("Una vía (sentido)", col + 36, fila + 2);

        fila += 24;
        col = x + 12;
        g.setColor(new Color(0x1F5FD1));
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(col, fila - 2, col + 30, fila - 2);
        g.setColor(new Color(0x111827));
        g.drawString("Ruta de ida", col + 36, fila + 2);
        col += 120;
        g.setColor(new Color(0x1F5FD1));
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{7f, 6f}, 0f));
        g.drawLine(col, fila - 2, col + 30, fila - 2);
        g.setColor(new Color(0x111827));
        g.drawString("Ruta de regreso", col + 36, fila + 2);
        col += 140;
        g.setColor(new Color(0x374151));
        g.drawString("Número junto a la calle = peso (distancia)", col, fila + 2);
    }

    private static Color transparente(Color c, int alfa) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alfa)));
    }
}
