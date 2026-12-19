package botica.view;

import botica.Contexto;
import botica.model.persona.Administrador;
import botica.model.reporte.ReporteDiario;
import botica.model.reporte.SolicitudGuardada;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

public class ReposicionReportesView {

    private static final DateTimeFormatter FMT_FECHA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy, h:mm:ss a", Locale.of("es", "PE"));

    public static class SolicitudReposicion {
        private final String numero;
        private final String fecha;
        private final String medicamento;
        private final int stockActual;
        private final int minimo;
        private final int cantidadSugerida;
        private final StringProperty estado = new SimpleStringProperty();
        private int idSolicitud;
        private String fechaPedido = "";
        private String proveedor = "";

        public SolicitudReposicion(String numero, String fecha, String medicamento,
                int stockActual, int minimo, int cantidadSugerida, String estadoInicial) {
            this.numero = numero;
            this.fecha = fecha;
            this.medicamento = medicamento;
            this.stockActual = stockActual;
            this.minimo = minimo;
            this.cantidadSugerida = cantidadSugerida;
            this.estado.set(estadoInicial);
        }

        public int getIdSolicitud() { return idSolicitud; }
        public void setIdSolicitud(int id) { this.idSolicitud = id; }
        public String getFechaPedido() { return fechaPedido; }
        public String getProveedor() { return proveedor; }
        public void setProveedor(String p) { this.proveedor = p == null ? "" : p; }
        public void setFechaPedido(String f) { this.fechaPedido = f; }
        public String getNumero() { return numero; }
        public String getFecha() { return fecha; }
        public String getMedicamento() { return medicamento; }
        public int getStockActual() { return stockActual; }
        public int getMinimo() { return minimo; }
        public int getCantidadSugerida() { return cantidadSugerida; }
        public String getEstado() { return estado.get(); }
        public void setEstado(String nuevo) { estado.set(nuevo); }
        public StringProperty estadoProperty() { return estado; }
        public boolean esPendiente() { return "Pendiente".equalsIgnoreCase(estado.get()); }
    }

    private final Administrador propietario;
    private final Runnable alVolver;
    private final Runnable alCambiarAlertas;

    private final VBox raiz = new VBox(16);
    private final ObservableList<SolicitudReposicion> solicitudes = FXCollections.observableArrayList();
    private final Label errorCarga = new Label();
    private final ObservableList<ReporteDiario> envios = FXCollections.observableArrayList();

    private TableView<SolicitudReposicion> tablaSolicitudes;
    private TableView<ReporteDiario> tablaEnvios;

    // páginas y filtro de la tabla de solicitudes (misma idea que Stock y alertas)
    private final ObservableList<SolicitudReposicion> visibles = FXCollections.observableArrayList();
    private final List<SolicitudReposicion> filtradasSol = new java.util.ArrayList<>();
    private final javafx.scene.control.ComboBox<String> cboEstadoSol = new javafx.scene.control.ComboBox<>();
    private final HBox paginacionSol = new HBox(6);
    private final Label contadorSol = new Label();
    private int paginaSol = 1;
    private static final int FILAS_POR_PAGINA_SOL = 10;

    public ReposicionReportesView(Administrador propietario, Runnable alVolver, Runnable alCambiarAlertas) {
        this.propietario = propietario;
        this.alVolver = alVolver;
        this.alCambiarAlertas = alCambiarAlertas;
        recargar();
        construirVista();
    }

    public Parent getRaiz() {
        return raiz;
    }

    public int contarPendientes() {
        int total = 0;
        for (SolicitudReposicion s : solicitudes) {
            if (s.esPendiente()) {
                total++;
            }
        }
        return total;
    }

    /**
     * Pone al día las solicitudes con el stock real y las lee de MySQL (tabla solicitud_reposicion):
     * cada medicamento que llega al mínimo o se agota tiene una solicitud abierta, que se crea sola
     * y no se duplica. Las solicitudes quedan guardadas con su fecha, hora y estado.
     */
    public void recargar() {
        List<SolicitudGuardada> guardadas;
        try {
            Contexto.reposicion().sincronizar(propietario.getId(), true);
            guardadas = Contexto.reposicion().listarAbiertas();
            errorCarga.setText("");
            errorCarga.setVisible(false);
        } catch (RuntimeException e) {
            guardadas = List.of();
            // se muestra el error real en pantalla (por ejemplo, si la tabla solicitud_reposicion no existe)
            Throwable causa = e;
            while (causa.getCause() != null) {
                causa = causa.getCause();
            }
            errorCarga.setText("No se pudieron leer las solicitudes de reposición: " + causa.getMessage());
            errorCarga.setVisible(true);
        }
        solicitudes.clear();
        for (SolicitudGuardada g : guardadas) {
            SolicitudReposicion s = new SolicitudReposicion(String.format("%04d", g.id()),
                    g.fecha().format(FMT_FECHA_HORA), g.medicamento(), g.stockAlSolicitar(), g.stockMinimo(),
                    g.cantidadSugerida(), g.estado());
            s.setIdSolicitud(g.id());
            s.setFechaPedido(g.fechaPedido() == null ? "" : g.fechaPedido().format(FMT_FECHA_HORA));
            s.setProveedor(g.proveedor());
            solicitudes.add(s);
        }
        pintarSolicitudes();
        // RF16: los reportes diarios quedan guardados en MySQL (tabla reporte_diario)
        try {
            envios.setAll(Contexto.reposicion().listarReportesDiarios());
        } catch (RuntimeException e) {
            envios.clear();
        }
        if (tablaEnvios != null) {
            ajustarAltura(tablaEnvios, envios.size(), 42);
        }
    }

    private void construirVista() {
        raiz.getStyleClass().add("gs-root");
        raiz.setPadding(new Insets(22, 26, 26, 26));
        cargarHojaCss();

        raiz.getChildren().addAll(
                construirCabecera(),
                construirTarjetaSolicitudes(),
                construirTarjetaReporteDiario());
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

    private Node construirCabecera() {
        Button btnVolver = new Button("‹");
        btnVolver.getStyleClass().add("gs-btn-back");
        btnVolver.setOnAction(e -> {
            if (alVolver != null) {
                alVolver.run();
            }
        });

        Label titulo = new Label("Reposición y reportes");
        titulo.getStyleClass().add("gs-titulo");

        HBox filaTitulo = new HBox(12, btnVolver, titulo);
        filaTitulo.setAlignment(Pos.CENTER_LEFT);

        Label subtitulo = new Label(
                "Cuando un medicamento llega al stock mínimo, el sistema genera la alerta y una solicitud de reposición. El Administrador decide el pedido al proveedor.");
        subtitulo.getStyleClass().add("gs-subtitulo");

        VBox izquierda = new VBox(4, filaTitulo, subtitulo);
        HBox.setHgrow(izquierda, Priority.ALWAYS);

        String rolTexto = (propietario != null && propietario.getCargo() != null && !propietario.getCargo().isBlank())
                ? propietario.getCargo()
                : "Administrador";
        Label rol = new Label(rolTexto);
        rol.getStyleClass().add("gs-rol");
        rol.setMinWidth(Region.USE_PREF_SIZE);

        HBox fila = new HBox(16, izquierda, rol);
        fila.setAlignment(Pos.TOP_LEFT);
        return fila;
    }

    private Node construirTarjetaSolicitudes() {
        VBox card = new VBox(12);
        card.getStyleClass().add("gs-section-card");

        Label lblTitulo = new Label("Solicitudes de reposición");
        lblTitulo.getStyleClass().add("gs-section-titulo");

        tablaSolicitudes = new TableView<>(visibles);
        tablaSolicitudes.setPlaceholder(new Label("No hay solicitudes con ese estado."));
        tablaSolicitudes.getStyleClass().add("gs-tabla");
        tablaSolicitudes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tablaSolicitudes.setFocusTraversable(false);
        tablaSolicitudes.setFixedCellSize(46);
        ajustarAltura(tablaSolicitudes, visibles.size(), 46);

        TableColumn<SolicitudReposicion, String> cNum = new TableColumn<>("N°");
        cNum.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNumero()));
        cNum.setMinWidth(50);
        cNum.setMaxWidth(65);

        TableColumn<SolicitudReposicion, String> cFecha = new TableColumn<>("Fecha");
        cFecha.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFecha()));
        cFecha.setMinWidth(185);

        TableColumn<SolicitudReposicion, String> cMed = new TableColumn<>("Medicamento");
        cMed.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMedicamento()));
        cMed.setMinWidth(180);

        TableColumn<SolicitudReposicion, String> cStock = crearColumnaNumericaSolicitudes("Stock actual",
                c -> String.valueOf(c.getValue().getStockActual()));
        cStock.setMinWidth(105);
        cStock.setMaxWidth(125);
        // rojo y negrita si está agotado; ámbar si llegó al mínimo (mismos colores que Stock y alertas)
        cStock.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("gs-num-agotado", "gs-num-minimo");
                setText(empty ? null : item);
                setAlignment(Pos.CENTER_RIGHT);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    return;
                }
                SolicitudReposicion s = getTableView().getItems().get(getIndex());
                if (s.getStockActual() <= 0) {
                    getStyleClass().add("gs-num-agotado");
                } else if (s.getStockActual() <= s.getMinimo()) {
                    getStyleClass().add("gs-num-minimo");
                }
            }
        });

        TableColumn<SolicitudReposicion, String> cMin = crearColumnaNumericaSolicitudes("Mínimo",
                c -> String.valueOf(c.getValue().getMinimo()));
        cMin.setMinWidth(90);
        cMin.setMaxWidth(110);

        TableColumn<SolicitudReposicion, String> cSug = crearColumnaNumericaSolicitudes("Cantidad sugerida",
                c -> String.valueOf(c.getValue().getCantidadSugerida()));
        cSug.setMinWidth(135);
        cSug.setMaxWidth(155);

        TableColumn<SolicitudReposicion, String> cEstado = new TableColumn<>("Estado");
        cEstado.setCellValueFactory(c -> c.getValue().estadoProperty());
        cEstado.setMinWidth(105);
        cEstado.setMaxWidth(125);
        cEstado.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    Label pill = new Label(item);
                    pill.getStyleClass().add("gs-pill-estado");
                    if ("Pedido".equalsIgnoreCase(item)) {
                        pill.getStyleClass().add("gs-pill-pedido");
                    } else if ("Pendiente".equalsIgnoreCase(item)) {
                        pill.getStyleClass().add("gs-pill-pendiente");
                    }
                    setGraphic(pill);
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        TableColumn<SolicitudReposicion, Void> cAccion = new TableColumn<>("");
        cAccion.setMinWidth(160);
        cAccion.setMaxWidth(180);
        cAccion.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("Marcar como pedido");
            {
                btn.getStyleClass().add("gs-btn-secundario-sm");
                btn.setOnAction(e -> {
                    SolicitudReposicion item = getTableView().getItems().get(getIndex());
                    if (item.esPendiente()) {
                        botica.model.catalogo.Proveedor prov = elegirProveedor(item);
                        if (prov == null) {
                            return;
                        }
                        try {
                            Contexto.reposicion().marcarPedido(item.getIdSolicitud(), prov.idProveedor());
                        } catch (RuntimeException ex) {
                            Alert err = new Alert(Alert.AlertType.ERROR, "No se pudo guardar el pedido: " + ex.getMessage());
                            err.setHeaderText(null);
                            err.showAndWait();
                            return;
                        }
                        recargar();
                        if (alCambiarAlertas != null) {
                            alCambiarAlertas.run();
                        }
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                } else {
                    SolicitudReposicion sol = getTableView().getItems().get(getIndex());
                    if (sol.esPendiente()) {
                        setGraphic(btn);
                        setAlignment(Pos.CENTER_LEFT);
                    } else {
                        setGraphic(null);
                    }
                }
            }
        });

        TableColumn<SolicitudReposicion, String> cProv = new TableColumn<>("Proveedor");
        cProv.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getProveedor()));
        cProv.setMinWidth(160);

        tablaSolicitudes.getColumns().addAll(cNum, cFecha, cMed, cStock, cMin, cSug, cEstado, cProv, cAccion);

        Label nota = new Label(
                "El sistema solo sugiere la cantidad. Si ya existe una solicitud pendiente para el medicamento, no se crea otra.");
        nota.getStyleClass().add("gs-nota-pie");

        errorCarga.getStyleClass().add("alerta");
        errorCarga.setWrapText(true);
        errorCarga.setMaxWidth(Double.MAX_VALUE);
        errorCarga.setVisible(false);
        errorCarga.managedProperty().bind(errorCarga.visibleProperty());

        cboEstadoSol.getItems().addAll("Todos", "Pendiente", "Pedido");
        cboEstadoSol.setValue("Todos");
        cboEstadoSol.setPrefWidth(170);
        cboEstadoSol.setOnAction(e -> { paginaSol = 1; pintarSolicitudes(); });

        Label etqEstado = new Label("Estado");
        etqEstado.getStyleClass().add("gs-field-label");
        HBox filtros = new HBox(10, new VBox(4, etqEstado, cboEstadoSol));
        filtros.setAlignment(Pos.BOTTOM_LEFT);

        contadorSol.getStyleClass().add("gs-subtitulo");
        Region relleno = new Region();
        HBox.setHgrow(relleno, Priority.ALWAYS);
        HBox pie = new HBox(10, contadorSol, relleno, paginacionSol);
        pie.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(lblTitulo, filtros, tablaSolicitudes, pie, errorCarga, nota);
        pintarSolicitudes();
        return card;
    }

    /** Filtra por estado, parte en páginas y pinta solo las filas de la página actual. */
    private void pintarSolicitudes() {
        if (tablaSolicitudes == null) {
            return;
        }
        String estado = cboEstadoSol.getValue();
        filtradasSol.clear();
        for (SolicitudReposicion s : solicitudes) {
            if (estado == null || "Todos".equals(estado) || estado.equalsIgnoreCase(s.getEstado())) {
                filtradasSol.add(s);
            }
        }
        int porPagina = FILAS_POR_PAGINA_SOL;
        int paginas = Math.max(1, (int) Math.ceil(filtradasSol.size() / (double) porPagina));
        paginaSol = Math.max(1, Math.min(paginaSol, paginas));
        int ini = (paginaSol - 1) * porPagina;
        int fin = Math.min(filtradasSol.size(), ini + porPagina);
        visibles.setAll(filtradasSol.subList(ini, fin));
        ajustarAltura(tablaSolicitudes, visibles.size(), 46);
        tablaSolicitudes.refresh();
        contadorSol.setText(filtradasSol.isEmpty() ? "0 solicitudes"
                : "Mostrando " + (ini + 1) + "–" + fin + " de " + filtradasSol.size()
                        + " · Página " + paginaSol + " de " + paginas);
        pintarPaginacionSol(paginas);
    }

    private void pintarPaginacionSol(int paginas) {
        paginacionSol.getChildren().clear();
        Button ant = Ui.boton("Anterior", "cp-btn", "cp-pg");
        ant.setDisable(paginaSol == 1);
        ant.setOnAction(e -> { paginaSol--; pintarSolicitudes(); });
        paginacionSol.getChildren().add(ant);
        int previo = 0;
        for (int i = 1; i <= paginas; i++) {
            if (!(i <= 2 || i > paginas - 2 || Math.abs(i - paginaSol) <= 1)) {
                continue;
            }
            if (i - previo > 1) {
                paginacionSol.getChildren().add(new Label("..."));
            }
            final int n = i;
            Button b = Ui.boton(String.valueOf(i), "cp-btn", "cp-pg");
            if (i == paginaSol) {
                b.getStyleClass().add("act");
            }
            b.setOnAction(e -> { paginaSol = n; pintarSolicitudes(); });
            paginacionSol.getChildren().add(b);
            previo = i;
        }
        Button sig = Ui.boton("Siguiente", "cp-btn", "cp-pg");
        sig.setDisable(paginaSol >= paginas);
        sig.setOnAction(e -> { paginaSol++; pintarSolicitudes(); });
        paginacionSol.getChildren().add(sig);
        paginacionSol.setAlignment(Pos.CENTER_LEFT);
    }

    private Node construirTarjetaReporteDiario() {
        VBox card = new VBox(12);
        card.getStyleClass().add("gs-section-card");

        Label lblTitulo = new Label("Reporte diario consolidado");
        lblTitulo.getStyleClass().add("gs-section-titulo");

        Label lblSub = new Label(
                "Se genera solo al primer ingreso del día del Administrador, con el stock real (solo lotes vigentes). "
                + "Este botón lo vuelve a calcular ahora.");
        lblSub.getStyleClass().add("gs-subtitulo");
        lblSub.setWrapText(true);

        Button btnEnviar = new Button("Generar reporte del día");
        btnEnviar.getStyleClass().add("gs-btn-primario");
        btnEnviar.setOnAction(e -> generarYEnviarReporte());

        Button btnExcel = new Button("Descargar medicamentos que faltan (Excel)");
        btnExcel.getStyleClass().add("gs-btn-secundario");
        btnExcel.setOnAction(e -> exportarExcelFaltantes());

        Button btnPedidos = new Button("Exportar pedidos por proveedor (Excel)");
        btnPedidos.getStyleClass().add("gs-btn-secundario");
        btnPedidos.setOnAction(e -> exportarPedidosPorProveedor());

        HBox filaBotones = new HBox(12, btnEnviar, btnExcel, btnPedidos);
        filaBotones.setAlignment(Pos.CENTER_LEFT);

        Label lblSubTabla = new Label("Reportes de los últimos 30 días");
        lblSubTabla.getStyleClass().add("gs-subseccion-titulo");
        lblSubTabla.setPadding(new Insets(6, 0, 0, 0));

        tablaEnvios = new TableView<>(envios);
        tablaEnvios.getStyleClass().add("gs-tabla");
        tablaEnvios.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tablaEnvios.setFocusTraversable(false);
        tablaEnvios.setPlaceholder(new Label("Aún no hay reportes generados."));
        tablaEnvios.setFixedCellSize(42);
        ajustarAltura(tablaEnvios, envios.size(), 42);

        TableColumn<ReporteDiario, String> cFecha = new TableColumn<>("Generado");
        cFecha.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().generadoEn().format(FMT_FECHA_HORA)));

        tablaEnvios.getColumns().add(cFecha);
        tablaEnvios.getColumns().add(crearColumnaNumericaEnvios("En el mínimo", c -> String.valueOf(c.getValue().enMinimo())));
        tablaEnvios.getColumns().add(crearColumnaNumericaEnvios("Agotados", c -> String.valueOf(c.getValue().agotados())));
        tablaEnvios.getColumns().add(crearColumnaNumericaEnvios("Lotes vencidos", c -> String.valueOf(c.getValue().vencidos())));
        tablaEnvios.getColumns().add(crearColumnaNumericaEnvios("Por vencer (90 d)", c -> String.valueOf(c.getValue().porVencer())));
        tablaEnvios.getColumns().add(crearColumnaNumericaEnvios("Solicitudes pendientes",
                c -> String.valueOf(c.getValue().solicitudesPendientes())));

        card.getChildren().addAll(lblTitulo, lblSub, filaBotones, lblSubTabla, tablaEnvios);
        return card;
    }

    private TableColumn<SolicitudReposicion, String> crearColumnaNumericaSolicitudes(
            String titulo,
            javafx.util.Callback<TableColumn.CellDataFeatures<SolicitudReposicion, String>, String> extractor) {
        TableColumn<SolicitudReposicion, String> col = new TableColumn<>(titulo);
        col.getStyleClass().add("gs-col-num");
        col.setCellValueFactory(c -> new SimpleStringProperty(extractor.call(c)));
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

    private TableColumn<ReporteDiario, String> crearColumnaNumericaEnvios(
            String titulo,
            javafx.util.Callback<TableColumn.CellDataFeatures<ReporteDiario, String>, String> extractor) {
        TableColumn<ReporteDiario, String> col = new TableColumn<>(titulo);
        col.getStyleClass().add("gs-col-num");
        col.setCellValueFactory(c -> new SimpleStringProperty(extractor.call(c)));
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

    private void generarYEnviarReporte() {
        try {
            Contexto.reposicion().generarReporteDiario(propietario.getId());
        } catch (RuntimeException e) {
            Alert err = new Alert(Alert.AlertType.ERROR, "No se pudo generar el reporte: " + e.getMessage());
            err.setHeaderText(null);
            err.showAndWait();
            return;
        }
        recargar();   // el reporte sale del stock real del momento
        if (alCambiarAlertas != null) {
            alCambiarAlertas.run();
        }
    }

    private void exportarExcelFaltantes() {
        recargar();   // el Excel sale del stock real del momento
        FileChooser fc = new FileChooser();
        fc.setTitle("Descargar medicamentos que faltan");
        fc.setInitialFileName("medicamentos-stock-minimo.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivo Excel (CSV)", "*.csv"));
        File archivo = fc.showSaveDialog(raiz.getScene() != null ? raiz.getScene().getWindow() : null);
        if (archivo == null) {
            return;
        }
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(archivo), StandardCharsets.UTF_8))) {
            pw.write('\ufeff');
            pw.println("N;Fecha y hora;Medicamento;Stock al solicitar;Minimo;Cantidad sugerida;Estado;Fecha de pedido;Proveedor");
            for (SolicitudReposicion s : solicitudes) {
                pw.println(s.getNumero() + ";" + s.getFecha() + ";" + s.getMedicamento() + ";"
                        + s.getStockActual() + ";" + s.getMinimo() + ";" + s.getCantidadSugerida() + ";" + s.getEstado()
                        + ";" + s.getFechaPedido() + ";" + s.getProveedor());
            }
            Alert ok = new Alert(Alert.AlertType.INFORMATION, "Reporte descargado correctamente.");
            ok.setHeaderText(null);
            ok.showAndWait();
        } catch (Exception ex) {
            Alert err = new Alert(Alert.AlertType.ERROR, "No se pudo guardar el archivo.");
            err.setHeaderText(null);
            err.showAndWait();
        }
    }

    // RF17: al marcar el pedido se elige el proveedor
    private botica.model.catalogo.Proveedor elegirProveedor(SolicitudReposicion item) {
        ProveedorSelector selector = new ProveedorSelector();
        selector.setPrefWidth(560);
        javafx.scene.control.Dialog<javafx.scene.control.ButtonType> d = new javafx.scene.control.Dialog<>();
        d.setTitle("Registrar pedido");
        d.setHeaderText(item.getMedicamento() + " · cantidad sugerida: " + item.getCantidadSugerida());
        d.getDialogPane().getButtonTypes().addAll(javafx.scene.control.ButtonType.OK,
                javafx.scene.control.ButtonType.CANCEL);
        Ui.estilizarDialogo(d);
        d.getDialogPane().setContent(new VBox(8, new Label("¿A qué proveedor se le pidió?"), selector));
        javafx.scene.control.Button ok =
                (javafx.scene.control.Button) d.getDialogPane().lookupButton(javafx.scene.control.ButtonType.OK);
        ok.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
            if (selector.getValue() == null) {
                ev.consume();
                Alert a = new Alert(Alert.AlertType.WARNING, "Elige el proveedor.");
                a.setHeaderText(null);
                a.showAndWait();
            }
        });
        return d.showAndWait().orElse(javafx.scene.control.ButtonType.CANCEL) == javafx.scene.control.ButtonType.OK
                ? selector.getValue() : null;
    }

    // RF17: un archivo por proveedor con lo que se le pidió (estado Pedido), listo para enviárselo
    private void exportarPedidosPorProveedor() {
        recargar();
        java.util.Map<String, java.util.List<SolicitudReposicion>> porProveedor = new java.util.TreeMap<>();
        for (SolicitudReposicion s : solicitudes) {
            if ("Pedido".equalsIgnoreCase(s.getEstado())) {
                String prov = s.getProveedor().isBlank() ? "Sin proveedor" : s.getProveedor();
                porProveedor.computeIfAbsent(prov, k -> new java.util.ArrayList<>()).add(s);
            }
        }
        if (porProveedor.isEmpty()) {
            Alert a = new Alert(Alert.AlertType.INFORMATION, "No hay solicitudes marcadas como pedido.");
            a.setHeaderText(null);
            a.showAndWait();
            return;
        }
        javafx.stage.DirectoryChooser dc = new javafx.stage.DirectoryChooser();
        dc.setTitle("Carpeta donde guardar los pedidos");
        File carpeta = dc.showDialog(raiz.getScene() != null ? raiz.getScene().getWindow() : null);
        if (carpeta == null) {
            return;
        }
        String hoy = java.time.LocalDate.now().toString();
        int archivos = 0;
        for (java.util.Map.Entry<String, java.util.List<SolicitudReposicion>> e : porProveedor.entrySet()) {
            String nombre = "pedido-" + e.getKey().replaceAll("[^A-Za-z0-9]+", "-").toLowerCase() + "-" + hoy + ".csv";
            try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(
                    new FileOutputStream(new File(carpeta, nombre)), StandardCharsets.UTF_8))) {
                pw.write('\ufeff');
                pw.println("Pedido de reposicion;" + botica.util.DatosNegocio.NOMBRE_COMERCIAL);
                pw.println("Proveedor;" + e.getKey());
                pw.println("Fecha;" + hoy);
                pw.println();
                pw.println("N;Medicamento;Cantidad;Fecha de pedido");
                for (SolicitudReposicion s : e.getValue()) {
                    pw.println(s.getNumero() + ";" + s.getMedicamento() + ";" + s.getCantidadSugerida() + ";"
                            + s.getFechaPedido());
                }
                archivos++;
            } catch (Exception ex) {
                Alert err = new Alert(Alert.AlertType.ERROR, "No se pudo guardar " + nombre);
                err.setHeaderText(null);
                err.showAndWait();
            }
        }
        Alert ok = new Alert(Alert.AlertType.INFORMATION, archivos + " archivo(s) de pedido guardados en " + carpeta);
        ok.setHeaderText(null);
        ok.showAndWait();
    }

    private void ajustarAltura(TableView<?> tabla, int filas, double altoFila) {
        int visibles = Math.max(1, filas);
        double alto = 38 + (visibles * altoFila) + 2;
        tabla.setPrefHeight(alto);
        tabla.setMinHeight(alto);
        tabla.setMaxHeight(alto);
    }
}
