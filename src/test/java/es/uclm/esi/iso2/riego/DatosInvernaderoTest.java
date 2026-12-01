package es.uclm.esi.iso2.riego;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas de la unidad DatosInvernadero (constructor + consultores).
 * Cubre apartados 4, 6 (Each Use), 8 (decisiones D1-D3) y 9 (MC/DC D1-D3)
 * del documento de diseño de la Pareja 1.
 * Un caso por excepción: el constructor hace cortocircuito en la primera
 * validación que falla, así que no se pueden agrupar valores inválidos.
 */
class DatosInvernaderoTest {

    private static final LocalTime HORA_OK = LocalTime.of(10, 0);

    // ---------- Construcción válida y consultores ----------

    @Test
    @DisplayName("Constructor válido: los consultores devuelven lo que se pasó")
    void constructorValido_consultores() {
        DatosInvernadero d = new DatosInvernadero(55.5, 22.0, true, LocalTime.of(14, 30));
        assertEquals(55.5, d.getHumedadSuelo());
        assertEquals(22.0, d.getTemperaturaAmbiente());
        assertTrue(d.isPrevisionLluvia());
        assertEquals(LocalTime.of(14, 30), d.getHora());
    }

    @Test
    @DisplayName("Previsión de lluvia false se conserva")
    void consultor_lluviaFalse() {
        assertFalse(new DatosInvernadero(50, 20, false, HORA_OK).isPrevisionLluvia());
    }

    // ---------- Valores límite VÁLIDOS (no deben lanzar) ----------

    @ParameterizedTest(name = "humedad límite válida {0}")
    @ValueSource(doubles = {0.0, 0.01, 99.99, 100.0})
    void humedadLimiteValida_noLanza(double h) {
        assertDoesNotThrow(() -> new DatosInvernadero(h, 20.0, false, HORA_OK));
    }

    @ParameterizedTest(name = "temperatura límite válida {0}")
    @ValueSource(doubles = {-50.0, -49.99, 69.99, 70.0})
    void temperaturaLimiteValida_noLanza(double t) {
        assertDoesNotThrow(() -> new DatosInvernadero(50.0, t, false, HORA_OK));
    }

    @Test
    @DisplayName("Hora límite 00:00 y 23:59 válidas")
    void horaLimitesValidas() {
        assertDoesNotThrow(() -> new DatosInvernadero(50, 20, false, LocalTime.MIDNIGHT));
        assertDoesNotThrow(() -> new DatosInvernadero(50, 20, false, LocalTime.of(23, 59)));
    }

    // ---------- D1: humedad fuera de rango (MC/DC C1, C2) ----------

    @ParameterizedTest(name = "humedad inválida inferior {0}")
    @ValueSource(doubles = {-0.01, -1.0, -10.0, Double.NEGATIVE_INFINITY})
    void humedadMenorQueCero_lanza(double h) {
        assertThrows(IllegalArgumentException.class,
                () -> new DatosInvernadero(h, 20.0, false, HORA_OK));
    }

    @ParameterizedTest(name = "humedad inválida superior {0}")
    @ValueSource(doubles = {100.01, 101.0, 120.0, Double.POSITIVE_INFINITY})
    void humedadMayorQueCien_lanza(double h) {
        assertThrows(IllegalArgumentException.class,
                () -> new DatosInvernadero(h, 20.0, false, HORA_OK));
    }

    // ---------- D2: temperatura fuera de rango (MC/DC C3, C4) ----------

    @ParameterizedTest(name = "temperatura inválida inferior {0}")
    @ValueSource(doubles = {-50.01, -51.0, -60.0, Double.NEGATIVE_INFINITY})
    void temperaturaMenorQueMinimo_lanza(double t) {
        assertThrows(IllegalArgumentException.class,
                () -> new DatosInvernadero(50.0, t, false, HORA_OK));
    }

    @ParameterizedTest(name = "temperatura inválida superior {0}")
    @ValueSource(doubles = {70.01, 71.0, 85.0, Double.POSITIVE_INFINITY})
    void temperaturaMayorQueMaximo_lanza(double t) {
        assertThrows(IllegalArgumentException.class,
                () -> new DatosInvernadero(50.0, t, false, HORA_OK));
    }

    // ---------- D3: hora nula (MC/DC C5) ----------

    @Test
    @DisplayName("Hora nula lanza IllegalArgumentException")
    void horaNula_lanza() {
        assertThrows(IllegalArgumentException.class,
                () -> new DatosInvernadero(50.0, 20.0, false, null));
    }

    // ---------- Mensajes de error ----------

    @Test
    @DisplayName("Los mensajes identifican la validación que falló")
    void mensajesDeError() {
        IllegalArgumentException eh = assertThrows(IllegalArgumentException.class,
                () -> new DatosInvernadero(-1, 20, false, HORA_OK));
        assertTrue(eh.getMessage().contains("humedad"));

        IllegalArgumentException et = assertThrows(IllegalArgumentException.class,
                () -> new DatosInvernadero(50, 99, false, HORA_OK));
        assertTrue(et.getMessage().contains("temperatura"));

        IllegalArgumentException ef = assertThrows(IllegalArgumentException.class,
                () -> new DatosInvernadero(50, 20, false, null));
        assertTrue(ef.getMessage().contains("hora"));
    }

    // ---------- Conjetura de errores: NaN ----------
    // DEFECTO DETECTADO: NaN no cumple (x < min) ni (x > max), así que el
    // constructor lo acepta. Se deja deshabilitado hasta que la pareja 3
    // corrija el constructor (p. ej. Double.isNaN(x) ||). Quitar @Disabled tras el fix.

    @Test
    @Disabled("Defecto: el constructor acepta humedad NaN (ver informe)")
    void humedadNaN_deberiaLanzar() {
        assertThrows(IllegalArgumentException.class,
                () -> new DatosInvernadero(Double.NaN, 20.0, false, HORA_OK));
    }

    @Test
    @Disabled("Defecto: el constructor acepta temperatura NaN (ver informe)")
    void temperaturaNaN_deberiaLanzar() {
        assertThrows(IllegalArgumentException.class,
                () -> new DatosInvernadero(50.0, Double.NaN, false, HORA_OK));
    }
}
