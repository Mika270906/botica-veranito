package botica.view;

import botica.model.persona.Administrador;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class ControlAsistenciaView {

    private static final DateTimeFormatter FMT_HORA =
            DateTimeFormatter.ofPattern("hh:mm a", Locale.of("es", "PE"));

    public static class AsistenciaFila {
        private final String rol;
        private final String empleado;
        private final StringProperty entrada = new SimpleStringProperty("—");
        private final StringProperty salida = new SimpleStringProperty("—");
        private final StringProperty estado = new SimpleStringProperty("Sin firmar");

        public AsistenciaFila(String rol, String empleado) {
            this.rol = rol;
            this.empleado = empleado;
        }

        public String getRol() { return rol; }
        public String getEmpleado() { return empleado; }
        public String getEntrada() { return entrada.get(); }
        public void setEntrada(String v) { entrada.set(v); }
        public StringProperty entradaProperty() { return entrada; }
        public String getSalida() { return salida.get(); }
        public void setSalida(String v) { salida.set(v); }
        public StringProperty salidaProperty() { return salida; }
        public String getEstado() { return estado.get(); }
        public void setEstado(String v) { estado.set(v); }
        public StringProperty estadoProperty() { return estado; }
    }

    private final Administrador propietario;
    private final Runnable alVolver;

    private final VBox raiz = new VBox(14);
    private final List<AsistenciaFila> baseAsistencia = new ArrayList<>();
    private final ObservableList<AsistenciaFila> visibles = FXCollections.observableArrayList();
    private final List<Button> tabsPeriodo = new ArrayList<>();

    private ComboBox<String> cbFiltroRol;
    private DatePicker dpFecha;
    private TableView<AsistenciaFila> tabla;

    public ControlAsistenciaView(Administrador propietario, Runnable alVolver) {
        this.propietario = propietario;
        this.alVolver = alVolver;
        cargarDatosIniciales();
        construirVista();
    }

    public Parent getRaiz() {
        return raiz;
    }

    private void cargarDatosIniciales() {
        baseAsistencia.clear();
        baseAsistencia.add(new AsistenciaFila("Técnico de Farmacia", "José Antonio Ramírez"));
        baseAsistencia.add(new AsistenciaFila("Químico Farmacéutico", "Luciano García"));
        visibles.setAll(baseAsistencia);
    }

    private void construirVista() {
        raiz.getStyleClass().add("gs-root");
        raiz.setPadding(new Insets(22, 26, 26, 26));
        cargarHojaCss();

        Button btnVolver = new Button("‹");
        btnVolver.getStyleClass().add("gs-btn-back");
        btnVolver.setOnAction(e -> {
            if (alVolver != null) {
                alVolver.run();
            }
        });

        Label titulo = new Label("Control de Asistencia");
        titulo.getStyleClass().add("gs-titulo");

        HBox filaTitulo = new HBox(12, btnVolver, titulo);
        filaTitulo.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(filaTitulo, Priority.ALWAYS);

        String rolTexto = (propietario != null && propietario.getCargo() != null && !propietario.getCargo().isBlank())
                ? propietario.getCargo()
                : "Administrador";
        Label rol = new Label(rolTexto);
        rol.getStyleClass().add("gs-rol");
        rol.setMinWidth(Region.USE_PREF_SIZE);

        HBox cabecera = new HBox(16, filaTitulo, rol);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        HBox filaTabs = new HBox(8,
                crearTab("Diaria", true),
                crearTab("Semanal", false),
                crearTab("Mensual", false),
                crearTab("Registro", false));
        filaTabs.setAlignment(Pos.CENTER_LEFT);

        Label lblFecha = new Label("Fecha");
        lblFecha.getStyleClass().add("gs-subtitulo");

        dpFecha = new DatePicker(LocalDate.of(2026, 11, 20));
        dpFecha.getStyleClass().add("gs-date-pill");
        dpFecha.setPrefWidth(150);

        Label lblFiltroRol = new Label("Filtrar por rol");
        lblFiltroRol.getStyleClass().add("gs-subtitulo");
        lblFiltroRol.setPadding(new Insets(0, 0, 0, 12));

        cbFiltroRol = new ComboBox<>();
        cbFiltroRol.getStyleClass().add("gs-filter-pill");
        cbFiltroRol.getItems().addAll("Todos", "Técnico de Farmacia", "Químico Farmacéutico");
        cbFiltroRol.setValue("Todos");
        cbFiltroRol.valueProperty().addListener((obs, o, n) -> aplicarFiltroRol());

        HBox filaFiltros = new HBox(10, lblFecha, dpFecha, lblFiltroRol, cbFiltroRol);
        filaFiltros.setAlignment(Pos.CENTER_LEFT);

        tabla = new TableView<>(visibles);
        tabla.getStyleClass().add("gs-tabla");
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tabla.setFocusTraversable(false);
        tabla.setFixedCellSize(48);

        TableColumn<AsistenciaFila, String> cRol = new TableColumn<>("Rol");
        cRol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRol()));

        TableColumn<AsistenciaFila, String> cEmp = new TableColumn<>("Empleado");
        cEmp.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmpleado()));

        TableColumn<AsistenciaFila, String> cEnt = new TableColumn<>("Entrada");
        cEnt.setCellValueFactory(c -> c.getValue().entradaProperty());

        TableColumn<AsistenciaFila, String> cSal = new TableColumn<>("Salida");
        cSal.setCellValueFactory(c -> c.getValue().salidaProperty());

        TableColumn<AsistenciaFila, String> cEst = new TableColumn<>("Estado");
        cEst.setCellValueFactory(c -> c.getValue().estadoProperty());
        cEst.setCellFactory(col -> new TableCell<>() {
            private final Button btnEstado = new Button();
            {
                btnEstado.getStyleClass().add("gs-pill-btn");
                btnEstado.setOnAction(e -> {
                    AsistenciaFila fila = getTableView().getItems().get(getIndex());
                    String horaAhora = LocalTime.now().format(FMT_HORA);
                    if ("Sin firmar".equals(fila.getEstado())) {
                        fila.setEntrada(horaAhora);
                        fila.setEstado("En turno");
                    } else if ("En turno".equals(fila.getEstado())) {
                        fila.setSalida(horaAhora);
                        fila.setEstado("Completado");
                    } else {
                        fila.setEntrada("—");
                        fila.setSalida("—");
                        fila.setEstado("Sin firmar");
                    }
                    tabla.refresh();
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    btnEstado.setText(item);
                    btnEstado.getStyleClass().removeAll("gs-pill-activo", "gs-pill-completo");
                    if ("En turno".equals(item)) {
                        btnEstado.getStyleClass().add("gs-pill-activo");
                    } else if ("Completado".equals(item)) {
                        btnEstado.getStyleClass().add("gs-pill-completo");
                    }
                    setGraphic(btnEstado);
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        tabla.getColumns().addAll(cRol, cEmp, cEnt, cSal, cEst);
        ajustarAlturaTabla();

        raiz.getChildren().addAll(cabecera, filaTabs, filaFiltros, tabla);
    }

    private Button crearTab(String texto, boolean activoInicial) {
        Button b = new Button(texto);
        b.getStyleClass().add("gs-tab-pill");
        if (activoInicial) {
            b.getStyleClass().add("gs-tab-pill-activo");
        }
        b.setOnAction(e -> {
            for (Button tab : tabsPeriodo) {
                tab.getStyleClass().remove("gs-tab-pill-activo");
            }
            b.getStyleClass().add("gs-tab-pill-activo");
        });
        tabsPeriodo.add(b);
        return b;
    }

    private void aplicarFiltroRol() {
        String sel = cbFiltroRol.getValue();
        if (sel == null || "Todos".equals(sel)) {
            visibles.setAll(baseAsistencia);
        } else {
            List<AsistenciaFila> filtradas = new ArrayList<>();
            for (AsistenciaFila f : baseAsistencia) {
                if (f.getRol().equalsIgnoreCase(sel)) {
                    filtradas.add(f);
                }
            }
            visibles.setAll(filtradas);
        }
        ajustarAlturaTabla();
    }

    private void ajustarAlturaTabla() {
        int filas = Math.max(1, visibles.size());
        double alto = 38 + (filas * 48) + 2;
        tabla.setPrefHeight(alto);
        tabla.setMinHeight(alto);
        tabla.setMaxHeight(alto);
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
}