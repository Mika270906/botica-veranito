package botica.view;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.stage.FileChooser;

/** Exporta tablas a un archivo CSV que Excel abre directo (separador ; y UTF-8 con BOM). */
final class Csv {

    private Csv() {
    }

    static void exportar(Node origen, String nombreSugerido, String[] encabezado, List<String[]> filas) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Exportar a Excel");
        fc.setInitialFileName(nombreSugerido);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivo Excel (CSV)", "*.csv"));
        File archivo = fc.showSaveDialog(origen.getScene() != null ? origen.getScene().getWindow() : null);
        if (archivo == null) {
            return;
        }
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(archivo), StandardCharsets.UTF_8))) {
            pw.write('﻿');
            pw.println(linea(encabezado));
            for (String[] f : filas) {
                pw.println(linea(f));
            }
            avisar(Alert.AlertType.INFORMATION, "Archivo exportado: " + filas.size() + " filas.");
        } catch (Exception ex) {
            avisar(Alert.AlertType.ERROR, "No se pudo guardar el archivo.");
        }
    }

    private static String linea(String[] celdas) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < celdas.length; i++) {
            if (i > 0) {
                sb.append(';');
            }
            String c = celdas[i] == null ? "" : celdas[i];
            if (c.contains(";") || c.contains("\"") || c.contains("\n")) {
                c = "\"" + c.replace("\"", "\"\"") + "\"";
            }
            sb.append(c);
        }
        return sb.toString();
    }

    static void avisar(Alert.AlertType tipo, String texto) {
        Alert a = new Alert(tipo, texto);
        a.setHeaderText(null);
        a.showAndWait();
    }
}
