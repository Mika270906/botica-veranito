package botica.repository;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SolicitudReposicionRepositoryTest {

    @Test
    void sugiereLlegarAlDobleDelMinimo() {
        assertEquals(17, SolicitudReposicionRepository.cantidadSugerida(3, 10));
    }

    @Test
    void agotadoPideElDobleDelMinimo() {
        assertEquals(20, SolicitudReposicionRepository.cantidadSugerida(0, 10));
    }

    @Test
    void justoEnElMinimo() {
        assertEquals(10, SolicitudReposicionRepository.cantidadSugerida(10, 10));
    }

    @Test
    void nuncaMenosDeUno() {
        assertEquals(1, SolicitudReposicionRepository.cantidadSugerida(25, 10));
        assertEquals(1, SolicitudReposicionRepository.cantidadSugerida(0, 0));
    }

    @Test
    void stockNegativoSeTrataComoCero() {
        assertEquals(10, SolicitudReposicionRepository.cantidadSugerida(-2, 5));
    }
}
