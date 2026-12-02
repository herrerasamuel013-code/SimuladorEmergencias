package simulador.simulacion;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.Test;
import simulador.grafo.Dijkstra;
import simulador.grafo.ResultadoDijkstra;
import simulador.modelo.EstadoEmergencia;
import simulador.modelo.RegistroEmergencia;
import simulador.modelo.Sede;
import simulador.modelo.TipoServicio;

public class CentralEmergenciasTest {

    @Test
    public void laCiudadGeneradaEsFuertementeConexaYTieneSedesValidas() {
        for (long semilla = 0; semilla < 50; semilla++) {
            Ciudad c = GeneradorCiudad.generar(new Random(semilla), false);
            assertTrue("semilla " + semilla, c.getGrafo().esFuertementeConexo());
            Set<Integer> usados = new HashSet<>();
            for (TipoServicio t : TipoServicio.values()) {
                int n = c.getSedes(t).size();
                assertTrue(n >= 1 && n <= GeneradorCiudad.MAX_SEDES_POR_TIPO);
            }
            for (Sede s : c.getSedes()) {
                assertTrue("sedes en vértices distintos", usados.add(s.getVertice().getId()));
            }
        }
    }

    @Test
    public void seleccionaLaSedeConMenorCostoDeRuta() {
        Ciudad c = GeneradorCiudad.generar(new Random(7), false);
        for (int destino = 0; destino < c.getGrafo().getCantidadVertices(); destino++) {
            for (TipoServicio t : TipoServicio.values()) {
                SeleccionSede sel = CentralEmergencias.seleccionarSedeIda(c, t, destino);
                assertNotNull(sel.getSede());
                for (Sede s : c.getSedes(t)) {
                    ResultadoDijkstra r = Dijkstra.ejecutar(c.getGrafo(), s.getVertice().getId());
                    assertTrue(sel.getCosto() <= r.getDistancia(destino));
                }
                List<Integer> ruta = sel.getRuta();
                assertEquals(sel.getSede().getVertice().getId(), (int) ruta.get(0));
                assertEquals(destino, (int) ruta.get(ruta.size() - 1));
                // cada paso de la ruta debe ser una arista existente (respeta el sentido)
                int costo = 0;
                for (int i = 0; i + 1 < ruta.size(); i++) {
                    assertTrue(c.getGrafo().existeArista(ruta.get(i), ruta.get(i + 1)));
                    costo += c.getGrafo().getArista(ruta.get(i), ruta.get(i + 1)).getPeso();
                }
                assertEquals(sel.getCosto(), costo);
            }
        }
    }

    @Test
    public void modoPruebaCreaVerticesSinSalidaYSinEntrada() {
        Ciudad c = GeneradorCiudad.generar(new Random(3), true);
        int sinSalida = c.getVerticeSinSalida();
        int sinEntrada = c.getVerticeSinEntrada();
        assertTrue(c.getGrafo().getAdyacentes(sinSalida).isEmpty());
        for (TipoServicio t : TipoServicio.values()) {
            assertFalse(CentralEmergencias.seleccionarSedeRegreso(c, t, sinSalida).hayRuta());
            assertFalse(CentralEmergencias.seleccionarSedeIda(c, t, sinEntrada).hayRuta());
        }
    }

    @Test
    public void permiteTresEmergenciasYBloqueaLaCuarta() throws InterruptedException {
        CentralEmergencias central = new CentralEmergencias(new Random(11));
        central.setVelocidad(25); // acelera la animación para la prueba
        central.nuevaSimulacion(false);
        assertNotNull(central.generarEmergencia());
        assertNotNull(central.generarEmergencia());
        assertNotNull(central.generarEmergencia());
        assertEquals(3, central.getActivas().size());
        assertNull("la cuarta activación no debe crear un incidente", central.generarEmergencia());
        assertEquals(3, central.getActivaciones());

        central.esperarHilos(60_000);
        assertTrue(central.getActivas().isEmpty());
        assertEquals(3, central.getHistorial().tamanio());
        assertTrue(central.getHistorial().enlacesConsistentes());
        central.getHistorial().recorrer(r -> assertEquals(EstadoEmergencia.ATENDIDA, r.getResultado()));
    }

    @Test
    public void manejaEmergenciasSinRutaSinBloquearse() throws InterruptedException {
        CentralEmergencias central = new CentralEmergencias(new Random(5));
        central.setVelocidad(25);
        central.nuevaSimulacion(true);
        for (int i = 0; i < 3; i++) {
            central.generarEmergencia();
        }
        central.esperarHilos(60_000);
        assertEquals(3, central.getHistorial().tamanio());
        final boolean[] huboSinRuta = {false};
        central.getHistorial().recorrer((RegistroEmergencia r) -> {
            if (r.getResultado() == EstadoEmergencia.SIN_RUTA_IDA
                    || r.getResultado() == EstadoEmergencia.SIN_RUTA_REGRESO) {
                huboSinRuta[0] = true;
            }
        });
        // Con esta semilla al menos una cae en un vértice aislado; lo importante es que terminó.
        assertTrue(huboSinRuta[0]);
    }
}
