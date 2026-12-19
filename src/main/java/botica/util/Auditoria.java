package botica.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Auditoria {

    private static final Path ARCHIVO = Paths.get("auditoria.log");
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void registrar(String usuario, String accion, String detalle) {
        String linea = LocalDateTime.now().format(FORMATO) + " | " + usuario + " | "
                + accion + " | " + detalle + System.lineSeparator();
        try {
            Files.write(ARCHIVO, linea.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("No se pudo escribir la auditoria: " + e.getMessage());
        }
    }
}