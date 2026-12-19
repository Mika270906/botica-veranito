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

public class GestionView {

    private static final String IC_RECEPCION =
            "M3 10l9-7 9 7v10H3z M8 20v-7h8v7 M10 9h4";
    private static final String IC_REPOSICION =
            "M4 4v16h16 M7 15l4-4 3 3 5-6";
    private static final String IC_VENCER =
            "M12 5a8 8 0 1 0 0 16a8 8 0 1 0 0-16z M12 8v5l3 2 M9 2h6";
    private static final String IC_EMPLEADOS =
            "M9 5a4 4 0 1 0 0 8a4 4 0 1 0 0-8z M2 20c0-4 3.2-6.5 7-6.5s7 2.5 7 6.5 M19 8v6 M16 11h6";
    private static final String IC_ASISTENCIA =
            "M4 5h16v15H4z M8 3v4 M16 3v4 M4 9h16 M9 14l2 2 4-4";
    private static final String IC_REPORTES =
            "M6 3h9l4 4v14H6z M14 3v5h5 M9 13h6 M9 17h4";

    private final Consumer<String> alAbrirModulo;
    private final IntSupplier contadorAlertas;

    private final VBox raiz = new VBox(18);
    private Label badgeReposicion;

    public GestionView(Consumer<String> alAbrirModulo, IntSupplier contadorAlertas) {
        this.alAbrirModulo = alAbrirModulo;
        this.contadorAlertas = contadorAlertas;
        construirVista();
        refrescarAlertas();
    }

    public Parent getRaiz() {
        return raiz;
    }

    public void refrescarAlertas() {
        int pendientes = contadorAlertas != null ? contadorAlertas.getAsInt() : 0;
        if (badgeReposicion != null) {
            if (pendientes > 0) {
                badgeReposicion.setText(String.valueOf(pendientes));
                badgeReposicion.setVisible(true);
            } else {
                badgeReposicion.setVisible(false);
            }
        }
    }

    private void construirVista() {
        raiz.getStyleClass().add("gs-root");
        raiz.setPadding(new Insets(22, 26, 26, 26));
        cargarHojaCss();

        Label titulo = new Label("Gestión");
        titulo.getStyleClass().add("gs-titulo");

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);

        for (int i = 0; i < 3; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(33.33);
            grid.getColumnConstraints().add(col);
        }

        grid.add(crearTarjeta("Recepción de Mercadería", IC_RECEPCION, "recepcion", false), 0, 0);
        grid.add(crearTarjeta("Reposición y Reportes", IC_REPOSICION, "reposicion", true), 1, 0);
        grid.add(crearTarjeta("Próximos a Vencer", IC_VENCER, "vencer_prop", false), 2, 0);

        grid.add(crearTarjeta("Gestión de Empleados", IC_EMPLEADOS, "empleados", false), 0, 1);
        grid.add(crearTarjeta("Control de Asistencia", IC_ASISTENCIA, "asistencia", false), 1, 1);
        grid.add(crearTarjeta("Reportes y envíos", IC_REPORTES, "reportes_envios", false), 2, 1);

        raiz.getChildren().addAll(titulo, grid);
    }

    private void cargarHojaCss() {
        var url = getClass().getResource("/gestion-propietario.css");
        if (url != null) {
            String hoja = url.toExternalForm();
            if (!raiz.getStylesheets().contains(hoja)) {
                raiz.getStylesheets().add(hoja);
            }
        }
    }

    private Node crearTarjeta(String tituloTexto, String iconoSvg, String destino, boolean conBadge) {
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
        contenedor.setOnMouseClicked(e -> {
            if (alAbrirModulo != null) {
                alAbrirModulo.accept(destino);
            }
        });

        if (conBadge) {
            badgeReposicion = new Label("1");
            badgeReposicion.getStyleClass().add("gs-card-badge");
            badgeReposicion.setMouseTransparent(true);
            contenedor.getChildren().add(badgeReposicion);
            StackPane.setAlignment(badgeReposicion, Pos.TOP_RIGHT);
            StackPane.setMargin(badgeReposicion, new Insets(8, 8, 0, 0));
        }

        return contenedor;
    }
}