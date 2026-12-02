package simulador.modelo;

import java.awt.Color;

/** Tipos de sede de atención y la unidad que despachan. */
public enum TipoServicio {

    HOSPITAL("Hospital", "Ambulancia", "H", new Color(0xD62839)),
    BOMBEROS("Estación de bomberos", "Camión de bomberos", "B", new Color(0xF0780F)),
    POLICIA("Estación de policía", "Patrulla", "P", new Color(0x1F5FD1));

    private final String nombre;
    private final String unidad;
    private final String prefijo;
    private final Color color;

    TipoServicio(String nombre, String unidad, String prefijo, Color color) {
        this.nombre = nombre;
        this.unidad = unidad;
        this.prefijo = prefijo;
        this.color = color;
    }

    public String getNombre() {
        return nombre;
    }

    public String getUnidad() {
        return unidad;
    }

    /** Prefijo para identificar sedes: H1, B2, P1... */
    public String getPrefijo() {
        return prefijo;
    }

    public Color getColor() {
        return color;
    }
}
