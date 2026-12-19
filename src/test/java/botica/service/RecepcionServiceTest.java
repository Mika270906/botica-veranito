package botica.service;

import botica.exception.DatosInvalidosException;
import botica.model.catalogo.ProductoRecepcion;
import botica.service.RecepcionService.LecturaPrecios;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecepcionServiceTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 26);
    private static final ProductoRecepcion P = new ProductoRecepcion(1, "7750001", "Paracetamol", "500 mg",
            "Tableta", 1.50, null);

    @Test
    void leePreciosConEncabezadoYPuntoYComa() {
        LecturaPrecios r = RecepcionService.leerPrecios(List.of("Codigo;Precio", "7750001;12.5", "7750002;3"));
        assertEquals(new BigDecimal("12.50"), r.precios().get("7750001"));
        assertEquals(new BigDecimal("3.00"), r.precios().get("7750002"));
        assertTrue(r.errores().isEmpty());
    }

    @Test
    void informaLasLineasConError() {
        LecturaPrecios r = RecepcionService.leerPrecios(List.of("7750001;abc", "7750002", "7750003;-4", "7750004,8.90"));
        assertEquals(1, r.precios().size());
        assertEquals(3, r.errores().size());
    }

    @Test
    void itemValido() {
        assertEquals(50, RecepcionService.validarItem(P, " L-1 ", HOY.plusYears(1), 50, 0.80, 1.50, "EN-1", HOY)
                .cantidad());
    }

    @Test
    void venceHoyOAntesNoSeAcepta() {
        assertThrows(DatosInvalidosException.class,
                () -> RecepcionService.validarItem(P, "L-1", HOY, 10, 1, 2, null, HOY));
    }

    @Test
    void precioDeVentaMenorAlCostoNoSeAcepta() {
        assertThrows(DatosInvalidosException.class,
                () -> RecepcionService.validarItem(P, "L-1", HOY.plusMonths(6), 10, 3, 2, null, HOY));
    }

    @Test
    void cantidadCeroNoSeAcepta() {
        assertThrows(DatosInvalidosException.class,
                () -> RecepcionService.validarItem(P, "L-1", HOY.plusMonths(6), 0, 1, 2, null, HOY));
    }
}
