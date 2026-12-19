package botica.view;

import botica.Contexto;
import botica.model.persona.Quimico;
import botica.model.reporte.BalanceControlado;
import botica.model.reporte.ConteoFisico;
import botica.service.LibroControlService.LibroMes;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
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
 * Balance de medicamentos controlados (observación de la Q.F.): cuánto hay, cuánto se vendió hoy y en el mes,
 * el balance del trimestre, y el conteo físico contra el stock del sistema (las diferencias generan observaciones).
 */
public class BalanceTrimestralView {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Quimico quimico;
    private final VBox raiz = new VBox(16);

    private final ObservableList<BalanceControlado> hoy = FXCollections.observableArrayList();
    private final ObservableList<BalanceControlado> trimestre = FXCollections.observableArrayList();
    private final ObservableList<ConteoFisico> conteos = FXCollections.observableArrayList();

    private final ComboBox<Integer> cbAnio = new ComboBox<>();
    private final ComboBox<Integer> cbTrimestre = new ComboBox<>();
    private final ComboBox<BalanceControlado> cbMedConteo = new ComboBox<>();
    private final TextField txtFisico = new TextField();
    private final TextField txtObs = new TextField();
    private final Label lblResultado = new Label();
    private final Label lblError = new Label();

    private TableView<BalanceControlado> tablaHoy;
    private TableView<BalanceControlado> tablaTrimestre;
    private TableView<ConteoFisico> tablaConteos;
    private LibroMes libroTrimestre;

    public BalanceTrimestralView(Quimico quimico) {
        this.quimico = quimico;
        construirVista();
        cargarHoy();
        cargarTrimestre();
        cargarConteos();
    }

    public Parent getRaiz() {
        return raiz;
    }

    private void construirVista() {
        raiz.getStyleClass().add("gs-root");
        raiz.setPadding(new Insets(22, 26, 26, 26));

        Label titulo = new Label("Balance de controlados");
        titulo.getStyleClass().add("gs-titulo");
        Label sub = new Label("Existencias de cada medicamento controlado, lo vendido hoy y en el mes, el balance "
                + "trimestral y el conteo físico contra el sistema.");
        sub.getStyleClass().add("gs-subtitulo");
        sub.setWrapText(true);
        Label rol = new Label(quimico != null ? quimico.getCargo() : "Químico Farmacéutico");
        rol.getStyleClass().add("gs-rol");
        rol.setMinWidth(Region.USE_PREF_SIZE);
        VBox izq = new VBox(4, titulo, sub);
        HBox.setHgrow(izq, Priority.ALWAYS);
        HBox cabecera = new HBox(16, izq, rol);

        lblError.setStyle("-fx-text-fill: #b3261e;");
        lblError.managedProperty().bind(lblError.visibleProperty());
        lblError.setVisible(false);

        // pestañas: así la pantalla no es una sola página larga
        Node[] paneles = {tarjetaHoy(), tarjetaConteo(), tarjetaTrimestre()};
        Button[] tabs = {
            Ui.boton("Situación actual", "cor-op", "sel"),
            Ui.boton("Conteo físico", "cor-op"),
            Ui.boton("Balance trimestral", "cor-op")};
        VBox contenido = new VBox(paneles[0]);
        HBox filaTabs = new HBox(8);
        for (int i = 0; i < tabs.length; i++) {
            final int k = i;
            tabs[i].setOnAction(e -> {
                for (Button t : tabs) {
                    t.getStyleClass().remove("sel");
                }
                tabs[k].getStyleClass().add("sel");
                contenido.getChildren().setAll(paneles[k]);
            });
            filaTabs.getChildren().add(tabs[i]);
        }
        raiz.getChildren().addAll(cabecera, lblError, filaTabs, contenido);
    }

    // ------------------------------------------------------------------ Hoy
    private Node tarjetaHoy() {
        Label t = new Label("Situación actual");
        t.getStyleClass().add("gs-section-titulo");
        tablaHoy = new TableView<>(hoy);
        estilo(tablaHoy);
        tablaHoy.getColumns().add(col("Medicamento", BalanceControlado::medicamento, false));
        tablaHoy.getColumns().add(col("Stock en sistema", (BalanceControlado b) -> String.valueOf(b.stockSistema()), true));
        tablaHoy.getColumns().add(col("Vendido hoy", (BalanceControlado b) -> String.valueOf(b.vendidoHoy()), true));
        tablaHoy.getColumns().add(col("Vendido en el mes", (BalanceControlado b) -> String.valueOf(b.vendidoMes()), true));
        tablaHoy.getColumns().add(col("Saldo inicial del mes", (BalanceControlado b) -> String.valueOf(b.saldoInicial()), true));
        VBox card = new VBox(10, t, tablaHoy);
        card.getStyleClass().add("gs-section-card");
        return card;
    }

    private void cargarHoy() {
        try {
            hoy.setAll(Contexto.libroControl().libroDelMes(YearMonth.now()).balance());
            cbMedConteo.getItems().setAll(hoy);
            lblError.setVisible(false);
        } catch (RuntimeException e) {
            hoy.clear();
            lblError.setText("No se pudo leer el balance: " + e.getMessage());
            lblError.setVisible(true);
        }
        altura(tablaHoy, hoy.size());
    }

    // ------------------------------------------------------------------ Conteo físico
    private Node tarjetaConteo() {
        Label t = new Label("Conteo físico");
        t.getStyleClass().add("gs-section-titulo");
        Label sub = new Label("Cuenta las unidades en el anaquel y regístralas: el sistema calcula la diferencia "
                + "y la deja guardada con tu usuario.");
        sub.getStyleClass().add("gs-subtitulo");
        sub.setWrapText(true);

        cbMedConteo.getStyleClass().add("gs-combo");
        cbMedConteo.setPromptText("Medicamento");
        cbMedConteo.setMaxWidth(Double.MAX_VALUE);
        cbMedConteo.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(BalanceControlado b) {
                return b == null ? "" : b.medicamento() + " (sistema: " + b.stockSistema() + ")";
            }

            @Override
            public BalanceControlado fromString(String s) {
                return null;
            }
        });
        txtFisico.getStyleClass().add("av-input");
        txtObs.getStyleClass().add("av-input");
        txtFisico.setPromptText("Unidades contadas");
        Ui.soloDigitos(txtFisico, 6);
        txtObs.setPromptText("Observación (opcional)");
        Button btn = new Button("Registrar conteo");
        btn.getStyleClass().add("gs-btn-primario");
        btn.setOnAction(e -> registrarConteo());
        HBox.setHgrow(txtObs, Priority.ALWAYS);
        txtFisico.setPrefWidth(180);
        HBox filaDatos = new HBox(10, txtFisico, txtObs, btn);
        filaDatos.setAlignment(Pos.CENTER_LEFT);
        VBox fila = new VBox(10, cbMedConteo, filaDatos);
        lblResultado.setWrapText(true);

        Label tHist = new Label("Últimos conteos");
        tHist.getStyleClass().add("gs-subseccion-titulo");
        tablaConteos = new TableView<>(conteos);
        estilo(tablaConteos);
        tablaConteos.setPlaceholder(new Label("Aún no hay conteos registrados."));
        tablaConteos.getColumns().add(col("Fecha", (ConteoFisico c) -> c.fecha().format(FMT), false));
        tablaConteos.getColumns().add(col("Medicamento", ConteoFisico::medicamento, false));
        tablaConteos.getColumns().add(col("Sistema", (ConteoFisico c) -> String.valueOf(c.stockSistema()), true));
        tablaConteos.getColumns().add(col("Físico", (ConteoFisico c) -> String.valueOf(c.stockFisico()), true));
        TableColumn<ConteoFisico, String> cDif = col("Diferencia", (ConteoFisico c) -> (c.diferencia() > 0 ? "+" : "") + c.diferencia(), true);
        cDif.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setAlignment(Pos.CENTER);
                setStyle(empty || "0".equals(item) ? "" : "-fx-text-fill: #b3261e; -fx-font-weight: bold;");
            }
        });
        tablaConteos.getColumns().add(cDif);
        tablaConteos.getColumns().add(col("Observación", (ConteoFisico c) -> c.observacion() == null ? "" : c.observacion(), false));
        tablaConteos.getColumns().add(col("Registró", ConteoFisico::empleado, false));

        VBox card = new VBox(10, t, sub, fila, lblResultado, tHist, tablaConteos);
        card.getStyleClass().add("gs-section-card");
        return card;
    }

    private void registrarConteo() {
        BalanceControlado med = cbMedConteo.getValue();
        if (med == null || txtFisico.getText().isBlank()) {
            resultado("Elige el medicamento e ingresa las unidades contadas.", true);
            return;
        }
        try {
            int fisico = Integer.parseInt(txtFisico.getText());
            int dif = Contexto.libroControl().registrarConteo(med.idMedicamento(), fisico, txtObs.getText());
            if (dif == 0) {
                resultado("Conteo correcto: el físico coincide con el sistema (" + fisico + " unidades).", false);
            } else {
                resultado("Diferencia de " + (dif > 0 ? "+" : "") + dif + " unidades en " + med.medicamento()
                        + ". Revisa el libro de control antes de la inspección.", true);
            }
            txtFisico.clear();
            txtObs.clear();
            cargarConteos();
            cargarHoy();
        } catch (RuntimeException e) {
            resultado(e.getMessage(), true);
        }
    }

    private void cargarConteos() {
        try {
            conteos.setAll(Contexto.libroControl().listarConteos());
        } catch (RuntimeException e) {
            conteos.clear();
        }
        altura(tablaConteos, conteos.size());
    }

    // ------------------------------------------------------------------ Trimestre
    private Node tarjetaTrimestre() {
        Label t = new Label("Balance trimestral");
        t.getStyleClass().add("gs-section-titulo");
        int anioActual = LocalDate.now().getYear();
        cbAnio.getItems().setAll(anioActual, anioActual - 1);
        cbAnio.setValue(anioActual);
        cbTrimestre.getItems().setAll(1, 2, 3, 4);
        cbTrimestre.setValue((LocalDate.now().getMonthValue() - 1) / 3 + 1);
        cbTrimestre.setConverter(new javafx.util.StringConverter<>() {
            private final String[] nombres = {"", "T1 (ene–mar)", "T2 (abr–jun)", "T3 (jul–sep)", "T4 (oct–dic)"};

            @Override
            public String toString(Integer n) {
                return n == null ? "" : nombres[n];
            }

            @Override
            public Integer fromString(String s) {
                return null;
            }
        });
        cbAnio.getStyleClass().add("gs-combo");
        cbTrimestre.getStyleClass().add("gs-combo");
        cbAnio.valueProperty().addListener((o, a, n) -> cargarTrimestre());
        cbTrimestre.valueProperty().addListener((o, a, n) -> cargarTrimestre());
        Button btnExp = new Button("Exportar a Excel (CSV)");
        btnExp.getStyleClass().add("gs-btn-primario");
        btnExp.setOnAction(e -> exportarTrimestre());
        for (Region r : new Region[]{cbAnio, cbTrimestre}) {
            r.setMinWidth(r == cbAnio ? 110 : 170);
            r.setPrefWidth(r.getMinWidth());
            r.setMaxWidth(r.getMinWidth());
        }
        HBox filtros = new HBox(10, cbAnio, cbTrimestre, btnExp);
        filtros.setAlignment(Pos.CENTER_LEFT);

        tablaTrimestre = new TableView<>(trimestre);
        estilo(tablaTrimestre);
        tablaTrimestre.getColumns().add(col("Medicamento", BalanceControlado::medicamento, false));
        tablaTrimestre.getColumns().add(col("Saldo inicial", (BalanceControlado b) -> String.valueOf(b.saldoInicial()), true));
        tablaTrimestre.getColumns().add(col("Entradas", (BalanceControlado b) -> String.valueOf(b.entradas()), true));
        tablaTrimestre.getColumns().add(col("Ventas", (BalanceControlado b) -> String.valueOf(b.salidas()), true));
        tablaTrimestre.getColumns().add(col("Bajas", (BalanceControlado b) -> String.valueOf(b.bajas()), true));
        tablaTrimestre.getColumns().add(col("Saldo final", (BalanceControlado b) -> String.valueOf(b.saldoFinal()), true));

        VBox card = new VBox(10, t, filtros, tablaTrimestre);
        card.getStyleClass().add("gs-section-card");
        return card;
    }

    private void cargarTrimestre() {
        try {
            libroTrimestre = Contexto.libroControl().libroDelTrimestre(cbAnio.getValue(), cbTrimestre.getValue());
            trimestre.setAll(libroTrimestre.balance());
        } catch (RuntimeException e) {
            libroTrimestre = null;
            trimestre.clear();
        }
        altura(tablaTrimestre, trimestre.size());
    }

    private void exportarTrimestre() {
        List<String[]> filas = new ArrayList<>();
        for (BalanceControlado b : trimestre) {
            filas.add(new String[]{b.medicamento(), String.valueOf(b.saldoInicial()), String.valueOf(b.entradas()),
                String.valueOf(b.salidas()), String.valueOf(b.bajas()), String.valueOf(b.saldoFinal())});
        }
        Csv.exportar(raiz, "balance-controlados-" + cbAnio.getValue() + "-T" + cbTrimestre.getValue() + ".csv",
                new String[]{"Medicamento", "Saldo inicial", "Entradas", "Ventas", "Bajas", "Saldo final"}, filas);
    }

    // ------------------------------------------------------------------ Apoyo
    private void resultado(String texto, boolean alerta) {
        lblResultado.setText(texto);
        lblResultado.setStyle(alerta ? "-fx-text-fill: #b3261e; -fx-font-weight: bold;"
                : "-fx-text-fill: #1f7a4d; -fx-font-weight: bold;");
    }

    private static void estilo(TableView<?> t) {
        t.getStyleClass().add("gs-tabla");
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        t.setFixedCellSize(40);
        t.setPlaceholder(new Label("Sin datos."));
    }

    private static void altura(TableView<?> t, int filas) {
        if (t == null) {
            return;
        }
        double alto = 40 + Math.max(1, Math.min(filas, 10)) * 40 + 2;
        t.setPrefHeight(alto);
        t.setMinHeight(alto);
        t.setMaxHeight(alto);
    }

    private static <T> TableColumn<T, String> col(String titulo, Function<T, String> valor, boolean derecha) {
        TableColumn<T, String> c = new TableColumn<>(titulo);
        c.setCellValueFactory(d -> new SimpleStringProperty(valor.apply(d.getValue())));
        if (derecha) {
            c.getStyleClass().add("gs-col-num");
            c.setCellFactory(tc -> new TableCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty ? null : item);
                    setAlignment(Pos.CENTER);
                }
            });
        }
        return c;
    }
}
