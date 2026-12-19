package botica.view;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Confirmaciones y avisos con la ventana flotante de la app (el marco principal la registra al abrirse). */
final class ConfirmarModal {
    static Navegador nav;

    private ConfirmarModal() {
    }

    /** Pregunta antes de una acción. Si se acepta, ejecuta alAceptar. */
    static void confirmar(String titulo, String pregunta, String detalle, String textoAceptar, Runnable alAceptar) {
        Button aceptar = Ui.boton(textoAceptar, "cor-btn", "cor-pri");
        Button cancelar = Ui.boton("Cancelar", "cor-btn", "cor-sec");
        aceptar.setOnAction(e -> {
            nav.cerrarModal();
            alAceptar.run();
        });
        cancelar.setOnAction(e -> nav.cerrarModal());
        mostrar(titulo, pregunta, detalle, new HBox(10, cancelar, aceptar));
    }

    /** Solo informa (por ejemplo un error) y se cierra con "Entendido". */
    static void aviso(String titulo, String mensaje) {
        Button cerrar = Ui.boton("Entendido", "cor-btn", "cor-pri");
        cerrar.setOnAction(e -> nav.cerrarModal());
        mostrar(titulo, mensaje, null, new HBox(10, cerrar));
    }

    private static void mostrar(String titulo, String texto, String detalle, HBox botones) {
        Button x = Ui.boton("✕", "x");
        x.setOnAction(e -> nav.cerrarModal());
        HBox cab = new HBox(Ui.label(titulo, "cor-h2"), Ui.espacio(), x);
        cab.setAlignment(Pos.CENTER_LEFT);
        cab.getStyleClass().add("cor-cab");

        Label lblTexto = Ui.label(texto == null ? "" : texto, "cor-h2");
        lblTexto.setWrapText(true);
        VBox cuerpo = new VBox(10, lblTexto);
        if (detalle != null && !detalle.isBlank()) {
            Label lblDetalle = Ui.label(detalle, "cor-ayuda");
            lblDetalle.setWrapText(true);
            cuerpo.getChildren().add(lblDetalle);
        }
        cuerpo.getStyleClass().add("cor-cuerpo");

        botones.setAlignment(Pos.CENTER_RIGHT);
        botones.getStyleClass().add("cor-pie");

        VBox modal = new VBox(cab, cuerpo, botones);
        modal.getStyleClass().add("cor-modal");
        modal.setPrefWidth(520);
        modal.setMaxWidth(520);
        nav.mostrarModal(modal);
    }
}
