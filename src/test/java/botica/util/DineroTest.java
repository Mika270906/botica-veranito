package botica.util;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DineroTest {

    @Test
    void convierteDecimalACentimosYDeVuelta() {
        Dinero d = Dinero.de(new BigDecimal("12.50"));
        assertEquals(1250, d.centimos());
        assertEquals(new BigDecimal("12.50"), d.aBigDecimal());
    }

    @Test
    void evitaElErrorDelDouble() {
        // en double: 0.1 + 0.2 = 0.30000000000000004
        assertEquals(Dinero.de(0.30), Dinero.de(0.10).sumar(Dinero.de(0.20)));
    }

    @Test
    void subtotalDeUnDetalle() {
        assertEquals(Dinero.de(59.70), Dinero.de(19.90).multiplicar(3));
    }

    @Test
    void separaIgvExacto() {
        Dinero[] r = Dinero.de(118.00).separarIgv();
        assertEquals(Dinero.de(100.00), r[0]);
        assertEquals(Dinero.de(18.00), r[1]);
    }

    @Test
    void separaIgvConRedondeoYSiempreCuadra() {
        Dinero[] r = Dinero.de(10.00).separarIgv();
        assertEquals(Dinero.de(8.47), r[0]);
        assertEquals(Dinero.de(1.53), r[1]);
        assertEquals(Dinero.de(10.00), r[0].sumar(r[1]));
    }

    @Test
    void redondeaMedioCentimoHaciaArriba() {
        assertEquals(1001, Dinero.de(10.005).centimos());
    }

    @Test
    void nullEsCero() {
        assertTrue(Dinero.de((BigDecimal) null).esCero());
    }

    @Test
    void igvDeMontoNegativoFalla() {
        assertThrows(IllegalArgumentException.class, () -> Dinero.de(-5.00).separarIgv());
    }
}
