package botica.view;

import botica.Contexto;
import botica.exception.AccesoDatosException;
import botica.model.catalogo.Categoria;
import botica.model.catalogo.Medicamento;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.stage.Popup;
import javafx.util.Duration;
import javafx.util.StringConverter;

class BarraVentas {
    private final VBox raiz = new VBox(20);
    private final TextField txtBuscar = new TextField();
    private final ComboBox<Categoria> cboCategoria = new ComboBox<>();
    private final Button btnCobrar = new Button();

    private final Popup popupSugerencias = new Popup();
    private final VBox listaSugerencias = new VBox(4);
    private final PauseTransition esperaTecleo = new PauseTransition(Duration.millis(160));
    private final Runnable alBuscar;
    private boolean seleccionandoSugerencia = false;
    private int indiceSeleccionado = -1;

    BarraVentas(List<Categoria> categorias, Runnable alBuscar, Runnable alCobrar) {
        this.alBuscar = alBuscar;

        txtBuscar.setPromptText("Buscar medicamento por nombre o código");
        txtBuscar.getStyleClass().add("busqueda-input");
        txtBuscar.setOnAction(e -> {
            ocultarSugerencias();
            alBuscar.run();
        });
        HBox.setHgrow(txtBuscar, Priority.ALWAYS);

        configurarAutocompletado();

        Button btnBuscar = Ui.boton("Buscar", "btn", "btn-buscar");
        btnBuscar.setOnAction(e -> {
            ocultarSugerencias();
            alBuscar.run();
        });

        SVGPath carrito = Ui.icono("M2 3h3l3 12h11l2-8H6 M9 18.5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 1 0 0-3z "
                + "M18 18.5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 1 0 0-3z", "ico-blanco");
        carrito.setScaleX(0.6);
        carrito.setScaleY(0.6);
        btnCobrar.setGraphic(carrito);
        btnCobrar.getStyleClass().addAll("btn", "btn-cobrar");
        btnCobrar.setOnAction(e -> alCobrar.run());
        setUnidades(0);

        HBox busqueda = new HBox(16, txtBuscar, btnBuscar, btnCobrar);
        busqueda.setAlignment(Pos.CENTER_LEFT);

        SVGPath embudo = Ui.icono("M2 3h20l-8 10v8l-4-2v-6z", "ico-linea");
        Categoria todas = new Categoria(0, "Todas las categorías");
        cboCategoria.getItems().add(todas);
        if (categorias != null) {
            cboCategoria.getItems().addAll(categorias);
        }
        cboCategoria.setConverter(new StringConverter<>() {
            @Override public String toString(Categoria c) { return c == null ? "" : c.getNombre(); }
            @Override public Categoria fromString(String s) { return null; }
        });
        cboCategoria.getSelectionModel().selectFirst();
        cboCategoria.getStyleClass().add("filtro-select");
        cboCategoria.setPrefWidth(300);
        HBox filtroCat = new HBox(12, embudo, cboCategoria);
        filtroCat.setAlignment(Pos.CENTER_LEFT);

        Button btnFiltrar = Ui.boton("Filtrar", "btn-filtrar");
        btnFiltrar.setOnAction(e -> {
            ocultarSugerencias();
            alBuscar.run();
        });

        HBox filtros = new HBox(filtroCat, Ui.espacio(), btnFiltrar);
        filtros.setAlignment(Pos.CENTER_LEFT);

        raiz.getChildren().addAll(busqueda, filtros);
    }

    private void configurarAutocompletado() {
        popupSugerencias.setAutoHide(true);
        popupSugerencias.setHideOnEscape(true);

        listaSugerencias.setStyle(
                "-fx-background-color: #ffffff;"
                + "-fx-background-radius: 14px;"
                + "-fx-border-color: #cfd9d4;"
                + "-fx-border-radius: 14px;"
                + "-fx-border-width: 1px;"
                + "-fx-padding: 8;"
                + "-fx-effect: dropshadow(gaussian, rgba(16, 24, 20, 0.14), 18, 0, 0, 6);");
        popupSugerencias.getContent().add(listaSugerencias);

        esperaTecleo.setOnFinished(e -> consultarSugerencias());

        txtBuscar.textProperty().addListener((obs, anterior, nuevo) -> {
            if (seleccionandoSugerencia) {
                return;
            }
            String q = nuevo == null ? "" : nuevo.trim();
            if (q.length() < 2) {
                esperaTecleo.stop();
                ocultarSugerencias();
                return;
            }
            esperaTecleo.playFromStart();
        });

        txtBuscar.setOnKeyPressed(e -> {
            if (!popupSugerencias.isShowing() || listaSugerencias.getChildren().isEmpty()) {
                return;
            }
            int total = listaSugerencias.getChildren().size();
            if (e.getCode() == KeyCode.ESCAPE) {
                ocultarSugerencias();
                e.consume();
            } else if (e.getCode() == KeyCode.DOWN) {
                indiceSeleccionado = (indiceSeleccionado + 1) % total;
                resaltarFila(indiceSeleccionado);
                e.consume();
            } else if (e.getCode() == KeyCode.UP) {
                indiceSeleccionado = (indiceSeleccionado - 1 + total) % total;
                resaltarFila(indiceSeleccionado);
                e.consume();
            } else if (e.getCode() == KeyCode.ENTER && indiceSeleccionado >= 0 && indiceSeleccionado < total) {
                listaSugerencias.getChildren().get(indiceSeleccionado).fireEvent(
                        new javafx.scene.input.MouseEvent(
                                javafx.scene.input.MouseEvent.MOUSE_CLICKED,
                                0, 0, 0, 0, javafx.scene.input.MouseButton.PRIMARY, 1,
                                false, false, false, false, true, false, false, true, false, false, null));
                e.consume();
            }
        });

        txtBuscar.focusedProperty().addListener((obs, antes, ahora) -> {
            if (!ahora) {
                ocultarSugerencias();
            }
        });
    }

    private void ocultarSugerencias() {
        indiceSeleccionado = -1;
        popupSugerencias.hide();
    }

    private void consultarSugerencias() {
        String q = txtBuscar.getText() == null ? "" : txtBuscar.getText().trim();
        if (q.length() < 2 || !txtBuscar.isFocused() || txtBuscar.getScene() == null) {
            ocultarSugerencias();
            return;
        }
        try {
            List<Medicamento> resultados = Contexto.catalogo().buscarMedicamentos(q);
            listaSugerencias.getChildren().clear();
            indiceSeleccionado = -1;

            if (resultados.isEmpty()) {
                ocultarSugerencias();
                return;
            }

            int limite = Math.min(8, resultados.size());
            double ancho = Math.max(360, txtBuscar.getWidth());
            listaSugerencias.setPrefWidth(ancho);
            listaSugerencias.setMaxWidth(ancho);

            for (int i = 0; i < limite; i++) {
                final int idx = i;
                Medicamento m = resultados.get(i);
                String conc = (m.getConcentracion() == null || "N/A".equalsIgnoreCase(m.getConcentracion()))
                        ? "" : " " + m.getConcentracion();
                String pa = (m.getPrincipioActivo() == null || "N/A".equalsIgnoreCase(m.getPrincipioActivo()))
                        ? "" : m.getPrincipioActivo() + " · ";

                Label lblPrincipal = new Label(m.getNombre() + conc);
                lblPrincipal.setStyle("-fx-font-weight: bold; -fx-text-fill: #1a2822; -fx-font-size: 13px;");

                Label lblDetalle = new Label(pa + m.getPresentacion() + " · " + Ui.soles(m.getPrecio()));
                lblDetalle.setStyle("-fx-text-fill: #586c63; -fx-font-size: 11.5px;");

                VBox textos = new VBox(2, lblPrincipal, lblDetalle);
                HBox.setHgrow(textos, Priority.ALWAYS);

                Label badgePrecio = new Label(Ui.soles(m.getPrecio()));
                badgePrecio.setStyle(
                        "-fx-background-color: #e9f2ee;"
                        + "-fx-text-fill: #2f5241;"
                        + "-fx-font-weight: bold;"
                        + "-fx-font-size: 12px;"
                        + "-fx-padding: 4 10 4 10;"
                        + "-fx-background-radius: 999;");

                HBox fila = new HBox(12, textos, badgePrecio);
                fila.setAlignment(Pos.CENTER_LEFT);
                fila.setCursor(Cursor.HAND);
                fila.setPadding(new Insets(8, 12, 8, 12));
                aplicarEstiloFila(fila, false);

                fila.setOnMouseEntered(ev -> {
                    indiceSeleccionado = idx;
                    resaltarFila(idx);
                });
                fila.setOnMouseExited(ev -> aplicarEstiloFila(fila, false));
                fila.setOnMouseClicked(ev -> {
                    seleccionandoSugerencia = true;
                    txtBuscar.setText(m.getNombre());
                    txtBuscar.positionCaret(m.getNombre().length());
                    seleccionandoSugerencia = false;
                    ocultarSugerencias();
                    alBuscar.run();
                });

                listaSugerencias.getChildren().add(fila);
            }

            Bounds b = txtBuscar.localToScreen(txtBuscar.getBoundsInLocal());
            if (b != null) {
                popupSugerencias.show(txtBuscar.getScene().getWindow(), b.getMinX(), b.getMaxY() + 6);
            }
        } catch (RuntimeException ex) {
            ocultarSugerencias();
        }
    }

    private void resaltarFila(int idxActivo) {
        for (int i = 0; i < listaSugerencias.getChildren().size(); i++) {
            if (listaSugerencias.getChildren().get(i) instanceof HBox h) {
                aplicarEstiloFila(h, i == idxActivo);
            }
        }
    }

    private static void aplicarEstiloFila(HBox fila, boolean activo) {
        if (activo) {
            fila.setStyle(
                    "-fx-background-color: #e7f1ec;"
                    + "-fx-background-radius: 10px;"
                    + "-fx-border-color: #2f5241;"
                    + "-fx-border-radius: 10px;"
                    + "-fx-border-width: 1px;");
        } else {
            fila.setStyle(
                    "-fx-background-color: transparent;"
                    + "-fx-background-radius: 10px;"
                    + "-fx-border-color: transparent;"
                    + "-fx-border-radius: 10px;"
                    + "-fx-border-width: 1px;");
        }
    }

    /** Agrega las categorías cuando terminan de cargarse en segundo plano. */
    void setCategorias(List<Categoria> categorias) {
        if (categorias != null) {
            cboCategoria.getItems().addAll(categorias);
        }
    }

    static List<Categoria> cargarCategorias() {
        try {
            return botica.Contexto.catalogo().listarCategorias();
        } catch (AccesoDatosException e) {
            return List.of();
        }
    }

    VBox getRaiz() { return raiz; }

    String getTexto() { return txtBuscar.getText(); }

    /** Abre "Cobrar venta" igual que el botón del carrito. */
    void cobrar() { btnCobrar.fire(); }

    void limpiarTexto() {
        seleccionandoSugerencia = true;
        txtBuscar.clear();
        seleccionandoSugerencia = false;
        ocultarSugerencias();
    }

    void setTexto(String t) {
        seleccionandoSugerencia = true;
        txtBuscar.setText(t);
        seleccionandoSugerencia = false;
        ocultarSugerencias();
    }

    int getIdCategoria() {
        Categoria c = cboCategoria.getValue();
        return c == null ? 0 : c.getIdCategoria();
    }

    private int unidadesPrevias = 0;

    void setUnidades(int n) {
        btnCobrar.setText("Cobrar Venta (" + n + ")");
        if (n > unidadesPrevias) {
            // pequeño "salto" del botón para que se note que el carrito cambió
            javafx.animation.ScaleTransition salto =
                    new javafx.animation.ScaleTransition(javafx.util.Duration.millis(140), btnCobrar);
            salto.setFromX(1);
            salto.setFromY(1);
            salto.setToX(1.08);
            salto.setToY(1.08);
            salto.setAutoReverse(true);
            salto.setCycleCount(2);
            salto.play();
        }
        unidadesPrevias = n;
    }

    void setCajaAbierta(boolean abierta) {
        btnCobrar.setDisable(!abierta);
    }
}