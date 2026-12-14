package es.uclm.esi.iso2.riego;

import static es.uclm.esi.iso2.riego.RecomendacionRiego.*;
import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Pruebas de GestorRiegoImpl.evaluarCicloRiego.
 * Implementa los casos del documento de diseño (Pareja 1):
 *   - Each Use (EU-xx, apdo. 6)
 *   - Pairwise (apdo. 7)
 *   - Cobertura de decisiones (CD-xx, apdo. 8)
 *   - MC/DC (MC-xx, apdo. 9)
 * Entrada de los CSV: humedad, temperatura, lluvia, hora, resultado esperado.
 */
class GestorRiegoImplTest {

    private IGestorRiego gestor;

    @BeforeEach
    void setUp() {
        gestor = new GestorRiegoImpl();
    }

    private RecomendacionRiego evaluar(double h, double t, boolean l, String hora) {
        return gestor.evaluarCicloRiego(new DatosInvernadero(h, t, l, LocalTime.parse(hora)));
    }

    // ---------------- datos nulo (EU-01, CD-04, MC-06) ----------------

    @Test
    @DisplayName("EU-01 / CD-04 / MC-06: datos nulo lanza IllegalArgumentException")
    void datosNulo_lanza() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> gestor.evaluarCicloRiego(null));
        assertTrue(e.getMessage().contains("nulos"));
    }

    // ---------------- Each Use (apdo. 6): casos válidos ----------------
    // Los casos EU-02, 03, 04, 09 y 15 son de excepción en el constructor y
    // están en DatosInvernaderoTest / abajo en eachUse_excepciones.

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "EU-05, 9.99, 5.0,  false, 14:00, RIEGO_CRITICO",
        "EU-06, 10.0, 18.0, true,  16:00, POSPONER_RIEGO",
        "EU-07, 15.0, 25.0, false, 16:01, SIN_ACCION",
        "EU-08, 19.99, 25.01, true, 11:59, NO_REGAR",
        "EU-10, 30.0, 25.01, false, 16:01, RIEGO_LIGERO",
        "EU-11, 40.0, 18.0, true,  11:59, SIN_ACCION",
        "EU-12, 50.0, 25.0, false, 14:00, POSPONER_RIEGO",
        "EU-13, 60.0, 4.99, true,  16:01, SIN_ACCION",
        "EU-14, 60.01, 4.99, false, 12:00, DRENAJE_EMERGENCIA"
    })
    void eachUse_validos(String id, double h, double t, boolean l, String hora,
                         RecomendacionRiego esperado) {
        assertEquals(esperado, evaluar(h, t, l, hora), id);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "EU-02, -0.01, -50.0, true,  11:59",
        "EU-03, 0.0,  -50.01, false, 12:00",
        "EU-09, 20.0,  70.01, false, 12:00",
        "EU-15, 100.01, 18.0, true,  16:00"
    })
    void eachUse_excepciones(String id, double h, double t, boolean l, String hora) {
        assertThrows(IllegalArgumentException.class, () -> evaluar(h, t, l, hora), id);
    }

    @Test
    @DisplayName("EU-04: hora nula lanza IllegalArgumentException")
    void eachUse_horaNula() {
        assertThrows(IllegalArgumentException.class,
                () -> new DatosInvernadero(5.0, 4.99, true, null));
    }

    // ---------------- Cobertura de decisiones (apdo. 8) ----------------

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "CD-05, 70.0, 2.0,  false, 10:00, DRENAJE_EMERGENCIA",
        "CD-06, 5.0,  30.0, false, 14:00, RIEGO_CRITICO",
        "CD-07, 25.0, 30.0, false, 14:00, POSPONER_RIEGO",
        "CD-08, 25.0, 30.0, true,  10:00, NO_REGAR",
        "CD-09, 15.0, 30.0, false, 10:00, RIEGO_INTENSO",
        "CD-10, 30.0, 30.0, false, 10:00, RIEGO_LIGERO",
        "CD-11, 50.0, 20.0, false, 10:00, SIN_ACCION"
    })
    void decisiones(String id, double h, double t, boolean l, String hora,
                    RecomendacionRiego esperado) {
        assertEquals(esperado, evaluar(h, t, l, hora), id);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "CD-01, -1.0, 20.0, false, 10:00",
        "CD-02, 50.0, -55.0, false, 10:00"
    })
    void decisiones_excepciones(String id, double h, double t, boolean l, String hora) {
        assertThrows(IllegalArgumentException.class, () -> evaluar(h, t, l, hora), id);
    }

    @Test
    @DisplayName("CD-03: hora nula")
    void decisiones_horaNula() {
        assertThrows(IllegalArgumentException.class,
                () -> new DatosInvernadero(50.0, 20.0, false, null));
    }

    // ---------------- MC/DC (apdo. 9) ----------------

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "MC-07, 70.0, 2.0,  false, 10:00, DRENAJE_EMERGENCIA",
        "MC-08, 50.0, 2.0,  false, 10:00, SIN_ACCION",
        "MC-09, 70.0, 10.0, false, 10:00, SIN_ACCION",
        "MC-10, 5.0,  20.0, false, 14:00, RIEGO_CRITICO",
        "MC-11, 25.0, 20.0, false, 14:00, POSPONER_RIEGO",
        "MC-12, 25.0, 20.0, false, 11:00, SIN_ACCION",
        "MC-13, 25.0, 20.0, false, 17:00, SIN_ACCION",
        "MC-14, 25.0, 20.0, true,  10:00, NO_REGAR",
        "MC-15, 50.0, 20.0, true,  10:00, SIN_ACCION",
        "MC-16, 15.0, 30.0, false, 10:00, RIEGO_INTENSO",
        "MC-17, 15.0, 20.0, false, 10:00, SIN_ACCION",
        "MC-18, 30.0, 30.0, false, 10:00, RIEGO_LIGERO",
        "MC-19, 45.0, 30.0, false, 10:00, SIN_ACCION",
        "MC-20, 30.0, 20.0, false, 10:00, SIN_ACCION",
        "MC-21, 40.0, 30.0, true,  10:00, SIN_ACCION"
    })
    void mcdc(String id, double h, double t, boolean l, String hora,
              RecomendacionRiego esperado) {
        assertEquals(esperado, evaluar(h, t, l, hora), id);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "MC-01, -1.0, 20.0, false, 10:00",
        "MC-02, 101.0, 20.0, false, 10:00",
        "MC-03, 50.0, -51.0, false, 10:00",
        "MC-04, 50.0, 71.0, false, 10:00"
    })
    void mcdc_excepciones(String id, double h, double t, boolean l, String hora) {
        assertThrows(IllegalArgumentException.class, () -> evaluar(h, t, l, hora), id);
    }

    // ---------------- Fronteras exactas de la franja y prioridades ----------------

    @ParameterizedTest(name = "hora {0} -> {1}")
    @CsvSource({
        "11:59, SIN_ACCION",
        "12:00, POSPONER_RIEGO",
        "16:00, POSPONER_RIEGO",
        "16:01, SIN_ACCION"
    })
    @DisplayName("Fronteras de la franja de insolación [12:00, 16:00]")
    void fronterasFranja(String hora, RecomendacionRiego esperado) {
        assertEquals(esperado, evaluar(50.0, 20.0, false, hora));
    }

    @Test
    @DisplayName("Prioridad: drenaje de emergencia gana a la franja de insolación")
    void prioridadDrenajeSobreInsolacion() {
        assertEquals(DRENAJE_EMERGENCIA, evaluar(70.0, 2.0, false, "14:00"));
    }

    @Test
    @DisplayName("Prioridad: franja de insolación gana a la previsión de lluvia")
    void prioridadInsolacionSobreLluvia() {
        assertEquals(POSPONER_RIEGO, evaluar(25.0, 20.0, true, "14:00"));
        assertEquals(RIEGO_CRITICO, evaluar(5.0, 20.0, true, "14:00"));
    }

    @ParameterizedTest(name = "humedad {0} -> {1}")
    @CsvSource({
        "19.99, RIEGO_INTENSO",
        "20.0,  RIEGO_LIGERO",
        "39.99, RIEGO_LIGERO",
        "40.0,  RIEGO_LIGERO",
        "40.01, SIN_ACCION"
    })
    @DisplayName("Fronteras 20 y 40 con calor, sin lluvia, fuera de insolación")
    void fronterasHumedadConCalor(double h, RecomendacionRiego esperado) {
        assertEquals(esperado, evaluar(h, 30.0, false, "10:00"));
    }

    @ParameterizedTest(name = "temp {0} -> {1}")
    @CsvSource({
        "25.0,  SIN_ACCION",
        "25.01, RIEGO_LIGERO"
    })
    @DisplayName("Frontera de temperatura 25 ºC")
    void fronteraTemperatura(double t, RecomendacionRiego esperado) {
        assertEquals(esperado, evaluar(30.0, t, false, "10:00"));
    }

    @ParameterizedTest(name = "humedad {0}, temp {1} -> {2}")
    @CsvSource({
        "60.0,  4.99, SIN_ACCION",
        "60.01, 4.99, DRENAJE_EMERGENCIA",
        "60.01, 5.0,  SIN_ACCION"
    })
    @DisplayName("Fronteras del drenaje de emergencia (H > 60 y T < 5)")
    void fronterasDrenaje(double h, double t, RecomendacionRiego esperado) {
        assertEquals(esperado, evaluar(h, t, false, "10:00"));
    }

    // ---------------- Pairwise (apdo. 7, bloque B) ----------------
    // 12 humedades x 6 temperaturas = 72 casos que cubren todos los pares de
    // las 4 variables (ver comentario en construirPairwise). El resultado
    // esperado lo calcula un oráculo escrito a partir del enunciado, no del código.

    private static final double[] H = {0.0, 5.0, 9.99, 10.0, 15.0, 19.99, 20.0, 30.0, 40.0, 50.0, 60.0, 60.01};
    private static final double[] T = {-50.0, 4.99, 5.0, 18.0, 25.0, 25.01};
    private static final boolean[] L = {true, false};
    private static final String[] F = {"11:59", "12:00", "14:00", "16:00", "16:01"};

    /** Oráculo según el enunciado, con las prioridades documentadas en el diseño. */
    private static RecomendacionRiego oraculo(double h, double t, boolean l, String hora) {
        LocalTime f = LocalTime.parse(hora);
        boolean insolacion = !f.isBefore(LocalTime.of(12, 0)) && !f.isAfter(LocalTime.of(16, 0));
        if (h > 60 && t < 5) return DRENAJE_EMERGENCIA;
        if (insolacion) return h < 10 ? RIEGO_CRITICO : POSPONER_RIEGO;
        if (h < 40 && l) return NO_REGAR;
        if (t > 25 && !l) {
            if (h < 20) return RIEGO_INTENSO;
            if (h <= 40) return RIEGO_LIGERO;
        }
        return SIN_ACCION;
    }

    /**
     * Construcción: fila (i,j) con i = índice de humedad, j = índice de temperatura.
     * Lluvia = (i+j) mod 2 y hora = (i+j) mod 5. Así todo par de variables queda cubierto:
     * H-T (producto completo), H-L y H-F (para cada i, j recorre 6 valores consecutivos),
     * T-L y T-F (para cada j, i recorre 12 valores consecutivos) y L-F ((i+j) recorre 17
     * valores, que cubren los 10 restos mod 10).
     */
    static Stream<Arguments> construirPairwise() {
        List<Arguments> casos = new ArrayList<>();
        for (int i = 0; i < H.length; i++) {
            for (int j = 0; j < T.length; j++) {
                boolean l = L[(i + j) % 2];
                String f = F[(i + j) % 5];
                casos.add(Arguments.of(H[i], T[j], l, f, oraculo(H[i], T[j], l, f)));
            }
        }
        return casos.stream();
    }

    @ParameterizedTest(name = "PW h={0} t={1} lluvia={2} hora={3} -> {4}")
    @MethodSource("construirPairwise")
    void pairwise_validos(double h, double t, boolean l, String hora, RecomendacionRiego esperado) {
        assertEquals(esperado, evaluar(h, t, l, hora));
    }

    @Test
    @DisplayName("El conjunto pairwise tiene 72 casos")
    void pairwise_tamano() {
        assertEquals(72, construirPairwise().count());
    }
}
