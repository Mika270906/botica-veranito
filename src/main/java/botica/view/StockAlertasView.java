package botica.view;

import botica.Contexto;
import botica.model.catalogo.ItemCatalogo;
import botica.model.catalogo.Medicamento;
import botica.model.reporte.LineaReposicion;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Requisito de usuario del Químico Farmacéutico: ver qué productos están agotados o en su stock mínimo
 * (solo lotes vigentes) para avisar al Administrador, que es quien hace la reposición. Es solo de consulta.
 * Tiene buscador, filtros (estado y tipo de producto) y paginado.
 */
public class StockAlertasView {

    private static final String TODOS = "Todos";
    private static final String AGOTADO = "Agotado";
    private static final String MINIMO = "En el mínimo";

    private final VBox raiz = new VBox(16);
    private final List<LineaReposicion> lineas = new ArrayList<>();
    private final Map<String, String> tipoPorNombre = new HashMap<>();
    private final List<LineaReposicion> filtradas = new ArrayList<>();
    private final TableView<LineaReposicion> tabla = new TableView<>();

    private final TextField buscar = new TextField();
    private final ComboBox<String> cboEstado = new ComboBox<>();
    private final ComboBox<String> cboTipo = new ComboBox<>();
    private final HBox paginacion = new HBox(6);
    private final Label contador = new Label();
    private final VBox cardAgotados;
    private final VBox cardMinimo;
    private int pagina = 1;
    private final ComboBox<Integer> filas = new ComboBox<>();

    public StockAlertasView() {
        raiz.getStyleClass().add("gs-root");
        raiz.setPadding(new Insets(22, 26, 26, 26));

        Label error = new Label();
        try {
            lineas.addAll(Contexto.reposicion().listarAReponer());
        } catch (RuntimeException e) {
            error.setText("No se pudo leer el stock. Revisa que MySQL esté encendido.");
            error.setStyle("-fx-text-fill: #b3261e;");
        }
        cargarTipos();
        long agotados = lineas.stream().filter(l -> l.getStockActual() <= 0).count();
        long enMinimo = lineas.size() - agotados;

        Label titulo = new Label("Alertas de stock");
        titulo.getStyleClass().add("gs-section-titulo");
        Label sub = new Label("Productos agotados o en su stock mínimo. Los lotes vencidos no cuentan como stock. "
                + "Avisa al Administrador para la reposición.");
        sub.getStyleClass().add("gs-subtitulo");
        sub.setWrapText(true);

        // Las tarjetas también filtran: un clic muestra solo ese estado (otro clic vuelve a "Todos")
        cardAgotados = metrica("Agotados", agotados, AGOTADO);
        cardMinimo = metrica("En el mínimo", enMinimo, MINIMO);
        HBox metricas = new HBox(12, cardAgotados, cardMinimo);

        buscar.setPromptText("Buscar medicamento");
        buscar.setPrefWidth(260);
        cboEstado.getItems().addAll(TODOS, AGOTADO, MINIMO);
        cboEstado.setValue(TODOS);
        cboEstado.setPrefWidth(170);
        cboTipo.getItems().addAll(TODOS, "Controlados", "Con receta", "Venta libre");
        cboTipo.setValue(TODOS);
        cboTipo.setPrefWidth(170);
        Button limpiar = new Button("Limpiar");
        limpiar.getStyleClass().add("gs-btn-secundario");
        limpiar.setOnAction(e -> {
            buscar.clear();
            cboEstado.setValue(TODOS);
            cboTipo.setValue(TODOS);
        });
        buscar.textProperty().addListener((o, a, n) -> filtrar());
        cboEstado.setOnAction(e -> filtrar());
        cboTipo.setOnAction(e -> filtrar());

        HBox filtros = new HBox(10, campo("Buscar", buscar), campo("Estado", cboEstado), campo("Tipo", cboTipo),
                campo(" ", limpiar));
        filtros.setAlignment(Pos.BOTTOM_LEFT);

        tabla.getStyleClass().add("gs-tabla");
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tabla.setPlaceholder(new Label("No hay productos con esos filtros."));
        tabla.setFixedCellSize(42);
        TableColumn<LineaReposicion, String> cMed = new TableColumn<>("Medicamento");
        cMed.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMedicamento()));
        TableColumn<LineaReposicion, String> cTipo = new TableColumn<>("Tipo");
        cTipo.setCellValueFactory(c -> new SimpleStringProperty(tipo(c.getValue())));
        TableColumn<LineaReposicion, String> cStock = numerica("Stock vigente",
                l -> String.valueOf(l.getStockActual()));
        TableColumn<LineaReposicion, String> cMin = numerica("Mínimo", l -> String.valueOf(l.getStockMinimo()));
        TableColumn<LineaReposicion, String> cEstado = new TableColumn<>("Estado");
        cEstado.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getStockActual() <= 0 ? "Agotado" : "Stock bajo"));
        cEstado.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                // color: rojo si está agotado, naranja si está en el mínimo
                setStyle(empty ? "" : "Agotado".equals(item)
                        ? "-fx-text-fill: #b3261e; -fx-font-weight: bold;"
                        : "-fx-text-fill: #b26a00; -fx-font-weight: bold;");
            }
        });
        tabla.getColumns().add(cMed);
        tabla.getColumns().add(cTipo);
        tabla.getColumns().add(cStock);
        tabla.getColumns().add(cMin);
        tabla.getColumns().add(cEstado);

        contador.getStyleClass().add("gs-subtitulo");
        Region rellenoPie = new Region();
        HBox.setHgrow(rellenoPie, Priority.ALWAYS);
        HBox pie = new HBox(10, contador, rellenoPie,
                Ui.selectorFilas(filas, new int[]{10, 20, 50}, () -> { pagina = 1; pintar(); }), paginacion);
        pie.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(12, titulo, sub, metricas, filtros, tabla, pie, error);
        card.getStyleClass().add("gs-section-card");
        raiz.getChildren().add(card);
        filtrar();
    }

    public Parent getRaiz() {
        return raiz;
    }

    // Tipo de cada producto (controlado / con receta / venta libre), tomado del catálogo por nombre
    private void cargarTipos() {
        try {
            for (ItemCatalogo i : Contexto.catalogo().listarCatalogo("", 0)) {
                Medicamento m = i.getMedicamento();
                String t = m.isControlado() ? "Controlados" : m.exigeReceta() ? "Con receta" : "Venta libre";
                tipoPorNombre.putIfAbsent(normalizar(m.getNombre()), t);
            }
        } catch (RuntimeException ignorado) {
            // sin catálogo, la columna Tipo queda con "-"
        }
    }

    private String tipo(LineaReposicion l) {
        String t = tipoPorNombre.get(normalizar(l.getMedicamento()));
        if (t == null) {
            return "-";
        }
        return switch (t) {
            case "Controlados" -> "Controlado";
            default -> t;
        };
    }

    private void filtrar() {
        String q = normalizar(buscar.getText());
        String estado = cboEstado.getValue();
        String tipo = cboTipo.getValue();
        filtradas.clear();
        for (LineaReposicion l : lineas) {
            boolean agotado = l.getStockActual() <= 0;
            if (!q.isEmpty() && !normalizar(l.getMedicamento()).contains(q)) {
                continue;
            }
            if (AGOTADO.equals(estado) && !agotado || MINIMO.equals(estado) && agotado) {
                continue;
            }
            if (!TODOS.equals(tipo) && !tipo.equals(tipoPorNombre.get(normalizar(l.getMedicamento())))) {
                continue;
            }
            filtradas.add(l);
        }
        marcarTarjetas();
        pagina = 1;
        pintar();
    }

    private void pintar() {
        int porPagina = filas.getValue() == null ? 10 : filas.getValue();
        int paginas = Math.max(1, (int) Math.ceil(filtradas.size() / (double) porPagina));
        pagina = Math.max(1, Math.min(pagina, paginas));
        int ini = (pagina - 1) * porPagina;
        int fin = Math.min(filtradas.size(), ini + porPagina);
        tabla.setItems(FXCollections.observableArrayList(filtradas.subList(ini, fin)));
        tabla.setPrefHeight(40 + Math.max(1, fin - ini) * 42 + 2);
        contador.setText(filtradas.isEmpty() ? "0 productos"
                : "Mostrando " + (ini + 1) + "–" + fin + " de " + filtradas.size() + " · Página " + pagina + " de " + paginas);
        pintarPaginacion(paginas);
    }

    private void pintarPaginacion(int paginas) {
        paginacion.getChildren().clear();
        Button ant = Ui.boton("Anterior", "cp-btn", "cp-pg");
        ant.setDisable(pagina == 1);
        ant.setOnAction(e -> { pagina--; pintar(); });
        paginacion.getChildren().add(ant);
        int previo = 0;
        for (int i = 1; i <= paginas; i++) {
            if (!(i <= 2 || i > paginas - 2 || Math.abs(i - pagina) <= 1)) {
                continue;
            }
            if (i - previo > 1) {
                paginacion.getChildren().add(new Label("..."));
            }
            final int n = i;
            Button b = Ui.boton(String.valueOf(i), "cp-btn", "cp-pg");
            if (i == pagina) {
                b.getStyleClass().add("act");
            }
            b.setOnAction(e -> { pagina = n; pintar(); });
            paginacion.getChildren().add(b);
            previo = i;
        }
        Button sig = Ui.boton("Siguiente", "cp-btn", "cp-pg");
        sig.setDisable(pagina >= paginas);
        sig.setOnAction(e -> { pagina++; pintar(); });
        paginacion.getChildren().add(sig);
        paginacion.setAlignment(Pos.CENTER_LEFT);
    }

    private VBox metrica(String etiqueta, long valor, String estado) {
        Label v = new Label(String.valueOf(valor));
        v.getStyleClass().add("gs-metric-valor");
        Label e = new Label(etiqueta);
        e.getStyleClass().add("gs-metric-etiqueta");
        VBox box = new VBox(4, v, e);
        box.getStyleClass().add("gs-metric-card");
        box.setCursor(Cursor.HAND);
        box.setUserData(estado);
        box.setOnMouseClicked(ev -> cboEstado.setValue(estado.equals(cboEstado.getValue()) ? TODOS : estado));
        return box;
    }

    // La tarjeta del filtro activo queda resaltada
    private void marcarTarjetas() {
        for (VBox c : new VBox[]{cardAgotados, cardMinimo}) {
            boolean activa = c.getUserData().equals(cboEstado.getValue());
            c.setStyle(activa ? "-fx-border-color: #2f5241; -fx-border-width: 2;" : "");
        }
    }

    private static VBox campo(String etiqueta, javafx.scene.Node control) {
        Label l = new Label(etiqueta);
        l.getStyleClass().add("gs-field-label");
        return new VBox(4, l, control);
    }

    private static String normalizar(String s) {
        if (s == null) {
            return "";
        }
        String n = Normalizer.normalize(s.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return n.replaceAll("\\p{M}", "");
    }

    private static TableColumn<LineaReposicion, String> numerica(
            String titulo, java.util.function.Function<LineaReposicion, String> valor) {
        TableColumn<LineaReposicion, String> col = new TableColumn<>(titulo);
        col.getStyleClass().add("gs-col-num");
        col.setCellValueFactory(c -> new SimpleStringProperty(valor.apply(c.getValue())));
        col.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
        return col;
    }
}
