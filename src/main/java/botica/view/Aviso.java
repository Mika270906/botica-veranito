package botica.view;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/** Aviso flotante (toast) abajo a la derecha: no bloquea la pantalla y desaparece solo. */
final class Aviso {

    enum Tipo { OK, ALERTA, ERROR }

    private static final String ID = "aviso-flotante";

    private Aviso() {
    }

    static void mostrar(Node referencia, String texto, Tipo tipo) {
        if (referencia == null || referencia.getScene() == null) {
            return;
        }
        StackPane destino = capaDestino(referencia.getScene().getRoot());
        if (destino == null) {
            return;
        }
        // Solo un aviso a la vez: el nuevo reemplaza al anterior
        destino.getChildren().removeIf(n -> ID.equals(n.getId()));

        Label aviso = new Label(texto);
        aviso.setId(ID);
        aviso.setWrapText(true);
        aviso.setMaxWidth(380);
        aviso.setMouseTransparent(true);
        aviso.setStyle("-fx-background-color: " + color(tipo) + ";"
                + "-fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: bold;"
                + "-fx-padding: 12 18 12 18; -fx-background-radius: 10;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.25), 12, 0, 0, 3);");
        StackPane.setAlignment(aviso, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(aviso, new Insets(0, 24, 90, 0));
        destino.getChildren().add(aviso);

        FadeTransition entrar = new FadeTransition(Duration.millis(150), aviso);
        entrar.setFromValue(0);
        entrar.setToValue(1);
        PauseTransition esperar = new PauseTransition(Duration.millis(tipo == Tipo.OK ? 2200 : 3500));
        FadeTransition salir = new FadeTransition(Duration.millis(300), aviso);
        salir.setFromValue(1);
        salir.setToValue(0);
        SequentialTransition animacion = new SequentialTransition(entrar, esperar, salir);
        animacion.setOnFinished(e -> destino.getChildren().remove(aviso));
        animacion.play();
    }

    // En el marco principal la raíz es un BorderPane cuyo centro es el StackPane de capas
    private static StackPane capaDestino(Parent raiz) {
        if (raiz instanceof BorderPane bp && bp.getCenter() instanceof StackPane sp) {
            return sp;
        }
        return raiz instanceof StackPane sp ? sp : null;
    }

    private static String color(Tipo tipo) {
        return switch (tipo) {
            case OK -> "#1f7a4d";
            case ALERTA -> "#b26a00";
            case ERROR -> "#b3261e";
        };
    }
}
