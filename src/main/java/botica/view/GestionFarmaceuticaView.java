package botica.view;

import java.util.function.Consumer;
import java.util.function.IntSupplier;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;

/** Pantalla "Gestión Farmacéutica" del Químico: tarjetas con lo que vence y lo controlado, cada una con su número de alertas. */
public class GestionFarmaceuticaView {

    private static final String IC_RECETAS = "M6 3h9l4 4v14H6z M14 3v5h5 M9 13h7 M9 17h5";
    private static final String IC_VENCER = "M12 5a8 8 0 1 0 0 16a8 8 0 1 0 0-16z M12 8v5l3 2 M9 2h6";
    private static final String IC_BAJA = "M4 8h16v13H4z M2 4h20v4H2z M10 13h4";
    private static final String IC_BALANCE = "M3 3h18v18H3z M3 9h18 M9 9v12 M13 14h5 M13 17h5";

    private final Consumer<String> alAbrirModulo;
    private final VBox raiz = new VBox(18);
    private final Label badgeRecetas = new Label();
    private final Label badgeVencer = new Label();
    private final IntSupplier contarRecetas;
    private final IntSupplier contarVencer;

    public GestionFarmaceuticaView(Consumer<String> alAbrirModulo, IntSupplier contarRecetas, IntSupplier contarVencer) {
        this.alAbrirModulo = alAbrirModulo;
        this.contarRecetas = contarRecetas;
        this.contarVencer = contarVencer;
        construirVista();
        refrescarAlertas();
    }

    public Parent getRaiz() {
        return raiz;
    }

    public void refrescarAlertas() {
        ponerBadge(badgeRecetas, contarRecetas.getAsInt());
        ponerBadge(badgeVencer, contarVencer.getAsInt());
    }

    private static void ponerBadge(Label badge, int n) {
        badge.setText(String.valueOf(n));
        badge.setVisible(n > 0);
    }

    private void construirVista() {
        raiz.getStyleClass().add("gs-root");
        raiz.setPadding(new Insets(22, 26, 26, 26));

        Label titulo = new Label("Gestión Farmacéutica");
        titulo.getStyleClass().add("gs-titulo");

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(50);
            grid.getColumnConstraints().add(col);
        }
        grid.add(crearTarjeta("Recetas Retenidas", IC_RECETAS, "recetas", badgeRecetas), 0, 0);
        grid.add(crearTarjeta("Próximos a Vencer", IC_VENCER, "vencer", badgeVencer), 1, 0);
        grid.add(crearTarjeta("Baja de Vencidos", IC_BAJA, "baja", null), 0, 1);
        grid.add(crearTarjeta("Balance de Controlados", IC_BALANCE, "balance", null), 1, 1);

        raiz.getChildren().addAll(titulo, grid);
    }

    private Node crearTarjeta(String tituloTexto, String iconoSvg, String destino, Label badge) {
        SVGPath svg = Ui.icono(iconoSvg, "gs-card-ico");
        StackPane cajaIcono = new StackPane(svg);
        cajaIcono.getStyleClass().add("gs-icon-box");
        cajaIcono.setPrefHeight(104);
        cajaIcono.setMinHeight(104);

        Label lblTitulo = new Label(tituloTexto);
        lblTitulo.getStyleClass().add("gs-card-titulo");

        VBox contenido = new VBox(12, cajaIcono, lblTitulo);
        contenido.setAlignment(Pos.CENTER);
        contenido.getStyleClass().add("gs-card");

        StackPane contenedor = new StackPane(contenido);
        contenedor.setOnMouseClicked(e -> alAbrirModulo.accept(destino));

        if (badge != null) {
            badge.getStyleClass().add("gs-card-badge");
            badge.setMouseTransparent(true);
            contenedor.getChildren().add(badge);
            StackPane.setAlignment(badge, Pos.TOP_RIGHT);
            StackPane.setMargin(badge, new Insets(8, 8, 0, 0));
        }
        return contenedor;
    }
}
