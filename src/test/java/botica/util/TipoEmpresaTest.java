package botica.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TipoEmpresaTest {

    @Test
    void rucValidoDeSociedad() {
        assertNull(TipoEmpresa.SAC.validarRuc("20123456786"));
    }

    @Test
    void rucValidoDePersonaNatural() {
        assertNull(TipoEmpresa.PERSONA_NATURAL.validarRuc("10456789019"));
    }

    @Test
    void digitoVerificadorIncorrecto() {
        assertEquals("El RUC ingresado no es válido (dígito verificador incorrecto).",
                TipoEmpresa.SAC.validarRuc("20123456785"));
    }

    @Test
    void prefijoQueNoCorrespondeAlTipo() {
        assertEquals("Para S.A.C. el RUC debe empezar con 20.", TipoEmpresa.SAC.validarRuc("10456789019"));
        assertEquals("Para Persona Natural con Negocio el RUC debe empezar con 10.",
                TipoEmpresa.PERSONA_NATURAL.validarRuc("20123456786"));
    }

    @Test
    void largoIncorrectoOLetras() {
        assertEquals("El RUC debe tener 11 dígitos.", TipoEmpresa.SAC.validarRuc("2051318749"));
        assertEquals("El RUC debe tener 11 dígitos.", TipoEmpresa.SAC.validarRuc("2051318749A"));
        assertEquals("El RUC debe tener 11 dígitos.", TipoEmpresa.SAC.validarRuc(null));
    }
}
