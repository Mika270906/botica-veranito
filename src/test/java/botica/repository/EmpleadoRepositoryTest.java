package botica.repository;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EmpleadoRepositoryTest {

    @Test
    void hashearCoincideConMySQL() {
        // = SELECT SHA2(CONCAT('HP2026_SALT_', 'admin123'), 256);
        assertEquals("2352034f57eba869c0d1dbef2f7da12f3b4217c5903eb71a94111b050ce1fcc0",
                EmpleadoRepository.hashear("admin123"));
    }

    @Test
    void hashearDevuelve64CaracteresHex() {
        assertTrue(EmpleadoRepository.hashear("x").matches("[0-9a-f]{64}"));
    }

    @Test
    void clavesDistintasDanHashDistinto() {
        assertNotEquals(EmpleadoRepository.hashear("a"), EmpleadoRepository.hashear("b"));
    }

    @Test
    void nullDevuelveNull() {
        assertNull(EmpleadoRepository.hashear(null));
    }
}
