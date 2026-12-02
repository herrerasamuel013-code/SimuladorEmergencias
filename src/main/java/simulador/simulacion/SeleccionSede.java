package simulador.simulacion;

import java.util.Collections;
import java.util.List;
import simulador.modelo.Sede;

/**
 * Resultado de elegir la sede compatible con menor costo de ruta real.
 * Si {@code sede} es null, ninguna sede compatible tiene ruta válida.
 */
public class SeleccionSede {

    private final Sede sede;
    private final int costo;
    private final List<Integer> ruta;
    /** Texto con el costo calculado para cada candidata, p. ej. "H1=34, H2=51, H3=sin ruta". */
    private final String detalle;

    public SeleccionSede(Sede sede, int costo, List<Integer> ruta, String detalle) {
        this.sede = sede;
        this.costo = costo;
        this.ruta = ruta == null ? Collections.emptyList() : ruta;
        this.detalle = detalle;
    }

    public boolean hayRuta() {
        return sede != null;
    }

    public Sede getSede() {
        return sede;
    }

    public int getCosto() {
        return costo;
    }

    public List<Integer> getRuta() {
        return ruta;
    }

    public String getDetalle() {
        return detalle;
    }
}
