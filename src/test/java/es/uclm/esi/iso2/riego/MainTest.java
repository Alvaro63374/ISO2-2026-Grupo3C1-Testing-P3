package es.uclm.esi.iso2.riego;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Pruebas de la capa de consola (Main) redirigiendo System.in/out/err. */
class MainTest {

    private final InputStream inOriginal = System.in;
    private final PrintStream outOriginal = System.out;
    private final PrintStream errOriginal = System.err;
    private ByteArrayOutputStream out;
    private ByteArrayOutputStream err;

    @BeforeEach
    void redirigir() {
        out = new ByteArrayOutputStream();
        err = new ByteArrayOutputStream();
        System.setOut(new PrintStream(out));
        System.setErr(new PrintStream(err));
    }

    @AfterEach
    void restaurar() {
        System.setIn(inOriginal);
        System.setOut(outOriginal);
        System.setErr(errOriginal);
    }

    private void ejecutar(String entrada) {
        System.setIn(new ByteArrayInputStream(entrada.getBytes()));
        Main.main(new String[0]);
    }

    @Test
    void entradaValida_muestraRecomendacion() {
        ejecutar("15\n30\nfalse\n10:00\n");
        assertTrue(out.toString().contains("RIEGO_INTENSO"));
        assertEquals("", err.toString());
    }

    @Test
    void humedadNoNumerica_errorDeFormato() {
        ejecutar("abc\n");
        assertTrue(err.toString().contains("numéricos"));
    }

    @Test
    void horaMalFormada_errorDeFormato() {
        ejecutar("50\n20\nfalse\n25:99\n");
        assertTrue(err.toString().contains("HH:mm"));
    }

    @Test
    void humedadFueraDeRango_datosFueraDeRango() {
        ejecutar("150\n20\nfalse\n10:00\n");
        assertTrue(err.toString().contains("fuera de rango"));
    }
}
