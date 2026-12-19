package botica.service;

import botica.exception.DatosInvalidosException;
import botica.model.catalogo.Proveedor;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProveedorServiceTest {

    @Test
    void proveedorValido() {
        Proveedor p = ProveedorService.validar(" Droguería Andina S.A.C. ", "20123456786", "987654321",
                "ventas@andina.pe", "");
        assertEquals("Droguería Andina S.A.C.", p.razonSocial());
        assertNull(p.direccion());
    }

    @Test
    void rucConDigitoVerificadorIncorrecto() {
        assertThrows(DatosInvalidosException.class,
                () -> ProveedorService.validar("Droguería Andina", "20123456785", null, null, null));
    }

    @Test
    void rucQueNoEmpiezaCon10o20() {
        assertThrows(DatosInvalidosException.class,
                () -> ProveedorService.validar("Droguería Andina", "15123456786", null, null, null));
    }

    @Test
    void telefonoYCorreoInvalidos() {
        assertThrows(DatosInvalidosException.class,
                () -> ProveedorService.validar("Droguería Andina", "20123456786", "12345", null, null));
        assertThrows(DatosInvalidosException.class,
                () -> ProveedorService.validar("Droguería Andina", "20123456786", null, "ventas@", null));
    }

    @Test
    void razonSocialObligatoria() {
        assertThrows(DatosInvalidosException.class,
                () -> ProveedorService.validar("  ", "20123456786", null, null, null));
    }
}
