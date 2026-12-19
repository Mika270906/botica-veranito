package botica.view;

import botica.model.persona.Quimico;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class ProximosVencerView {

    private static final int FILAS_POR_PAGINA = 10;
    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_REPORTE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy, h:mm:ss a", Locale.of("es", "PE"));

    public static class LoteProximoVencer {
        private final String medicamento;
        private final String lote;
        private final LocalDate fechaVence;
        private final int cantidad;
        private int idLote;

        public LoteProximoVencer(String medicamento, String lote, LocalDate fechaVence, int cantidad, int idLote) {
            this(medicamento, lote, fechaVence, cantidad);
            this.idLote = idLote;
        }

        public int getIdLote() { return idLote; }

        public LoteProximoVencer(String medicamento, String lote, LocalDate fechaVence, int cantidad) {
            this.medicamento = medicamento;
            this.lote = lote;
            this.fechaVence = fechaVence;
            this.cantidad = cantidad;
        }

        public String getMedicamento() { return medicamento; }
        public String getLote() { return lote; }
        public LocalDate getFechaVence() { return fechaVence; }
        public String getFechaVenceTexto() { return fechaVence.format(FMT_FECHA); }
        public int getCantidad() { return cantidad; }
        public String getCantidadTexto() { return String.valueOf(cantidad); }

        public long getDiasRestantes(LocalDate referencia) {
            return ChronoUnit.DAYS.between(referencia, fechaVence);
        }
    }

    private final Quimico quimico;
    private final Runnable alVolver;
    private final String rolPersonalizado;
    private final Consumer<LoteProximoVencer> alDarDeBaja;

    private final VBox raiz = new VBox(16);
    private final List<LoteProximoVencer> lotesBase = new ArrayList<>();
    private final ObservableList<LoteProximoVencer> lotesFiltrados = FXCollections.observableArrayList();
    private final LocalDate fechaReferencia = LocalDate.now();

    private TextField txtPlazoDias;
    private Label lblFechaReporte;
    private Label lblResumenInferior;
    private TableView<LoteProximoVencer> tabla;

    public ProximosVencerView(Quimico quimico) {
        this(quimico, null, null, null);
    }

    public ProximosVencerView(Quimico quimico, Runnable alVolver, String rolPersonalizado) {
        this(quimico, alVolver, rolPersonalizado, null);
    }

    public ProximosVencerView(Quimico quimico, Runnable alVolver, String rolPersonalizado,
            Consumer<LoteProximoVencer> alDarDeBaja) {
        this.quimico = quimico;
        this.alVolver = alVolver;
        this.rolPersonalizado = rolPersonalizado;
        this.alDarDeBaja = alDarDeBaja;
        construirVista();
        generarReporte();
    }

    public Parent getRaiz() {
        return raiz;
    }

    /** Cantidad de lotes que vencen dentro de 90 días; es el número de la tarjeta en Gestión Farmacéutica. */
    public static int contarProximos() {
        try {
            java.util.Set<String> vistos = cargarVistos();
            int n = 0;
            for (botica.model.catalogo.LoteResumen l : botica.Contexto.inventario().listarLotesPorVencer(90)) {
                if (!vistos.contains("L" + l.getIdLote())) {
                    n++;
                }
            }
            return n;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    // ---- lotes marcados como vistos: solo se guarda en un archivo de esta computadora ----
    private static java.nio.file.Path archivoVistos() {
        return java.nio.file.Path.of(System.getProperty("user.home"), ".botica-veranito", "vistos-proximos.txt");
    }

    private static java.util.Set<String> cargarVistos() {
        java.util.Set<String> set = new java.util.HashSet<>();
        try {
            java.nio.file.Path f = archivoVistos();
            if (java.nio.file.Files.exists(f)) {
                set.addAll(java.nio.file.Files.readAllLines(f, java.nio.charset.StandardCharsets.UTF_8));
            }
        } catch (Exception ignorado) {
        }
        return set;
    }

    private static void guardarVistos(java.util.Set<String> set) {
        try {
            java.nio.file.Path f = archivoVistos();
            java.nio.file.Files.createDirectories(f.getParent());
            java.nio.file.Files.write(f, set, java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception ignorado) {
        }
    }

    private void marcarVistos(List<LoteProximoVencer> lotes) {
        java.util.Set<String> set = cargarVistos();
        for (LoteProximoVencer l : lotes) {
            set.add("L" + l.getIdLote());
        }
        guardarVistos(set);
        tabla.refresh();
        if (BajaVencidosView.alCambiarStock != null) {
            BajaVencidosView.alCambiarStock.run();
        }
    }

    private void ponerEnCuarentena(LoteProximoVencer lote) {
        ConfirmarModal.confirmar("Poner en cuarentena",
                "¿Poner en cuarentena " + lote.getCantidad() + " unidades de " + lote.getMedicamento() + "?",
                "Lote " + lote.getLote() + " (vence el " + lote.getFechaVenceTexto()
                + "). Dejará de estar disponible para la venta y pasa a Baja de Vencidos, en Cuarentena.",
                "Poner en cuarentena", () -> {
                    try {
                        botica.Contexto.inventario().darDeBaja(lote.getIdLote(), lote.getCantidad(),
                                botica.tipo.MotivoBaja.RETIRO_PREVENTIVO);
                    } catch (RuntimeException ex) {
                        ConfirmarModal.aviso("No se pudo poner en cuarentena", ex.getMessage());
                        return;
                    }
                    generarReporte();
                    if (BajaVencidosView.alCambiarStock != null) {
                        BajaVencidosView.alCambiarStock.run();
                    }
                });
    }

    private void construirVista() {
        raiz.getStyleClass().add("pv-root");
        raiz.setPadding(new Insets(22, 26, 26, 26));
        cargarHojaCss();

        raiz.getChildren().addAll(construirCabecera(), construirTarjetaPrincipal());
    }

    private void cargarHojaCss() {
        var url = getClass().getResource("/proximos-vencer.css");
        if (url != null) {
            String hoja = url.toExternalForm();
            if (!raiz.getStylesheets().contains(hoja)) {
                raiz.getStylesheets().add(hoja);
            }
        }
    }

    private Node construirCabecera() {
        Label titulo = new Label("Medicamentos próximos a vencer");
        titulo.getStyleClass().add("pv-titulo");

        HBox filaTitulo = new HBox(12);
        filaTitulo.setAlignment(Pos.CENTER_LEFT);
        if (alVolver != null) {
            Button btnVolver = new Button("‹");
            btnVolver.setStyle("-fx-background-color: #e9eeec; -fx-text-fill: #1f2937; -fx-font-size: 20px; "
                    + "-fx-font-weight: bold; -fx-background-radius: 6px; -fx-min-width: 34px; "
                    + "-fx-min-height: 34px; -fx-padding: 0 0 2 0; -fx-cursor: hand;");
            btnVolver.setOnAction(e -> alVolver.run());
            filaTitulo.getChildren().add(btnVolver);
        }
        filaTitulo.getChildren().add(titulo);

        Label subtitulo = new Label(
                "El sistema genera este reporte de forma periódica. Solo incluye lotes con stock que aún no vencieron; los vencidos se tratan en \"Baja de Vencidos\".");
        subtitulo.getStyleClass().add("pv-subtitulo");
        subtitulo.setWrapText(true);

        VBox izquierda = new VBox(4, filaTitulo, subtitulo);
        HBox.setHgrow(izquierda, Priority.ALWAYS);

        String rolTexto = rolPersonalizado != null ? rolPersonalizado
                : (quimico != null && quimico.getCargo() != null && !quimico.getCargo().isBlank()
                        ? quimico.getCargo() : "Químico Farmacéutico");
        Label rol = new Label(rolTexto);
        rol.getStyleClass().add("pv-rol");
        rol.setMinWidth(Region.USE_PREF_SIZE);

        HBox fila = new HBox(16, izquierda, rol);
        fila.setAlignment(Pos.TOP_LEFT);
        return fila;
    }

    private Node construirTarjetaPrincipal() {
        VBox card = new VBox(16);
        card.getStyleClass().add("pv-card");

        Label lblPlazo = new Label("Plazo de anticipación (días)");
        lblPlazo.getStyleClass().add("pv-input-etiqueta");

        txtPlazoDias = new TextField("90");
        txtPlazoDias.getStyleClass().add("pv-input");
        txtPlazoDias.setOnAction(e -> generarReporte());

        VBox cajaPlazo = new VBox(2, lblPlazo, txtPlazoDias);
        cajaPlazo.getStyleClass().add("pv-input-box");
        cajaPlazo.setMinWidth(250);
        cajaPlazo.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(cajaPlazo, Priority.ALWAYS);

        Button btnGenerar = new Button("Filtrar");
        btnGenerar.getStyleClass().add("pv-btn-primario");
        btnGenerar.setOnAction(e -> generarReporte());
        Button btnExportar = new Button("Exportar CSV");
        btnExportar.getStyleClass().add("pv-btn-primario");
        btnExportar.setOnAction(e -> exportarCsv());

        lblFechaReporte = new Label();
        lblFechaReporte.getStyleClass().add("pv-fecha-reporte");

        for (Button b : new Button[]{btnGenerar, btnExportar}) {
            b.setMinWidth(150);
            b.setMaxWidth(Double.MAX_VALUE);
            b.setPrefHeight(56);
            HBox.setHgrow(b, Priority.ALWAYS);
        }
        HBox filaControles = new HBox(14, cajaPlazo, btnGenerar, btnExportar);
        filaControles.setAlignment(Pos.CENTER_LEFT);

        Button btnVistosPagina = Ui.boton("Marcar página como vista", "av-btn", "av-oscuro");
        btnVistosPagina.setOnAction(e -> marcarVistos(new ArrayList<>(lotesFiltrados)));
        Button btnVistosTodos = Ui.boton("Marcar todos como vistos", "av-btn", "av-oscuro");
        btnVistosTodos.setOnAction(e -> marcarVistos(new ArrayList<>(todosPv)));

        tabla = new TableView<>(lotesFiltrados);
        tabla.getStyleClass().add("pv-tabla");
        tabla.getStyleClass().add("pv-tabla-sin-seleccion");
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tabla.setFocusTraversable(false);
        tabla.getSelectionModel().selectedItemProperty().addListener((obs, anterior, seleccionado) -> {
            if (seleccionado != null) {
                tabla.getSelectionModel().clearSelection();
            }
        });
        tabla.setFixedCellSize(46);
        tabla.setMinWidth(0);
        tabla.setMaxWidth(Double.MAX_VALUE);

        TableColumn<LoteProximoVencer, String> colMed = new TableColumn<>("Medicamento");
        colMed.setPrefWidth(300);
        colMed.setMinWidth(190);
        colMed.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMedicamento()));

        TableColumn<LoteProximoVencer, String> colLote = new TableColumn<>("Lote");
        colLote.setPrefWidth(160);
        colLote.setMinWidth(100);
        colLote.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getLote()));

        TableColumn<LoteProximoVencer, String> colVence = new TableColumn<>("Vence");
        colVence.setPrefWidth(180);
        colVence.setMinWidth(125);
        colVence.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFechaVenceTexto()));

        TableColumn<LoteProximoVencer, String> colCant = new TableColumn<>("Cantidad");
        colCant.setPrefWidth(130);
        colCant.setMinWidth(100);
        colCant.getStyleClass().add("pv-col-centro");
        colCant.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCantidadTexto()));
        colCant.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setAlignment(Pos.CENTER);
            }
        });

        TableColumn<LoteProximoVencer, String> colDias = new TableColumn<>("Días restantes");
        colDias.setPrefWidth(190);
        colDias.setMinWidth(140);
        colDias.getStyleClass().add("pv-col-centro");
        colDias.setCellValueFactory(c ->
                new SimpleStringProperty(String.valueOf(c.getValue().getDiasRestantes(fechaReferencia))));
        colDias.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setAlignment(Pos.CENTER);
                if (empty || item == null) {
                    setStyle("");
                    return;
                }
                // etiqueta de urgencia: rojo hasta 7 días, naranja hasta 30
                int d;
                try {
                    d = Integer.parseInt(item.trim());
                } catch (NumberFormatException ex) {
                    setStyle("");
                    return;
                }
                if (d <= 7) {
                    setStyle("-fx-text-fill: #b3261e; -fx-font-weight: bold;");
                } else if (d <= 30) {
                    setStyle("-fx-text-fill: #b26a00; -fx-font-weight: bold;");
                } else {
                    setStyle("");
                }
            }
        });

        TableColumn<LoteProximoVencer, String> colAccion = new TableColumn<>("Estado");
        colAccion.getStyleClass().add("pv-col-centro");
        colAccion.setPrefWidth(150);
        colAccion.setMinWidth(110);
        colAccion.setCellValueFactory(c -> new SimpleStringProperty(
                String.valueOf(c.getValue().getDiasRestantes(fechaReferencia))));
        colAccion.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setAlignment(Pos.CENTER);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                int d;
                try {
                    d = Integer.parseInt(item.trim());
                } catch (NumberFormatException ex) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                Label chip = new Label(d <= 7 ? "Urgente" : d <= 30 ? "Pronto" : "Normal");
                chip.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 4 14 4 14;"
                        + "-fx-background-radius: 999; "
                        + (d <= 7 ? "-fx-background-color: #fde8e6; -fx-text-fill: #b3261e;"
                        : d <= 30 ? "-fx-background-color: #fff1d6; -fx-text-fill: #b26a00;"
                        : "-fx-background-color: #e6f0ec; -fx-text-fill: #2f5241;"));
                setText(null);
                setGraphic(chip);
            }
        });

        TableColumn<LoteProximoVencer, String> colCuar = new TableColumn<>("Acción");
        colCuar.getStyleClass().add("pv-col-centro");
        colCuar.setPrefWidth(190);
        colCuar.setMinWidth(160);
        colCuar.setCellValueFactory(c -> new SimpleStringProperty(
                String.valueOf(c.getValue().getDiasRestantes(fechaReferencia))));
        colCuar.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setAlignment(Pos.CENTER);
                if (empty || item == null || quimico == null || getIndex() < 0
                        || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                int d;
                try {
                    d = Integer.parseInt(item.trim());
                } catch (NumberFormatException ex) {
                    setGraphic(null);
                    return;
                }
                if (d > 7) {
                    setGraphic(null);
                    return;
                }
                LoteProximoVencer lote = getTableView().getItems().get(getIndex());
                Button b = Ui.boton("Poner en cuarentena", "cat-btn-det", "bv-accion-verde");
                b.setOnAction(e -> ponerEnCuarentena(lote));
                setGraphic(b);
            }
        });

        tabla.getColumns().addAll(colMed, colLote, colVence, colCant, colDias, colAccion, colCuar);
        tabla.setRowFactory(tv -> new javafx.scene.control.TableRow<>() {
            @Override
            protected void updateItem(LoteProximoVencer lote, boolean empty) {
                super.updateItem(lote, empty);
                setOpacity(!empty && lote != null && cargarVistos().contains("L" + lote.getIdLote()) ? 0.5 : 1.0);
            }
        });
        javafx.scene.shape.Rectangle recorte = new javafx.scene.shape.Rectangle();
        recorte.setArcWidth(14);
        recorte.setArcHeight(14);
        recorte.widthProperty().bind(tabla.widthProperty());
        recorte.heightProperty().bind(tabla.heightProperty());
        tabla.setClip(recorte);

        lblResumenInferior = new Label();
        lblResumenInferior.getStyleClass().add("pv-resumen-box");
        lblResumenInferior.setMaxWidth(Double.MAX_VALUE);

        Label lblNotaPie = new Label(
                "Los lotes urgentes se pueden poner en cuarentena y dejan de venderse. "
                + "Marcar como visto solo sirve para llevar tu control: baja el número rojo y no cambia el stock.");
        lblNotaPie.getStyleClass().add("pv-nota-pie");

        contadorPv.getStyleClass().add("pv-nota-pie");
        Region relleno = new Region();
        HBox.setHgrow(relleno, Priority.ALWAYS);
        HBox pie = new HBox(10, contadorPv, relleno, paginacionPv);
        pie.setMaxWidth(Double.MAX_VALUE);
        pie.setAlignment(Pos.CENTER_LEFT);
        Region separadorPie = new Region();
        separadorPie.getStyleClass().add("pv-separador-pie");
        separadorPie.setMaxWidth(Double.MAX_VALUE);
        HBox resumenCentrado = new HBox(lblResumenInferior);
        resumenCentrado.setAlignment(Pos.CENTER_LEFT);
        lblNotaPie.setMaxWidth(Double.MAX_VALUE);

        VBox.setMargin(pie, new Insets(8, 0, 6, 0));
        Region espFecha = new Region();
        HBox.setHgrow(espFecha, Priority.ALWAYS);
        HBox filaFecha = new HBox(10, lblFechaReporte, espFecha, btnVistosPagina, btnVistosTodos);
        filaFecha.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().addAll(filaControles, filaFecha, tabla, separadorPie, pie,
                lblResumenInferior, lblNotaPie);
        return card;
    }

    private final List<LoteProximoVencer> todosPv = new ArrayList<>();
    private final HBox paginacionPv = new HBox(6);
    private final Label contadorPv = new Label();
    private int paginaPv = 1;

    /** Muestra solo la página actual; la tabla toma la altura justa. */
    private void pintarPaginaPv() {
        int porPagina = FILAS_POR_PAGINA;
        int paginas = Math.max(1, (int) Math.ceil(todosPv.size() / (double) porPagina));
        paginaPv = Math.max(1, Math.min(paginaPv, paginas));
        int ini = (paginaPv - 1) * porPagina;
        int fin = Math.min(todosPv.size(), ini + porPagina);
        lotesFiltrados.setAll(todosPv.subList(ini, fin));
        double alto = 52 + (Math.max(1, lotesFiltrados.size()) * 46) + 8;
        tabla.setPrefHeight(alto);
        tabla.setMinHeight(alto);
        tabla.setMaxHeight(alto);
        contadorPv.setText("Mostrando " + (todosPv.isEmpty() ? 0 : ini + 1) + "–" + fin + " de "
                + todosPv.size() + " · Página " + paginaPv + " de " + paginas);
        paginacionPv.getChildren().clear();
        Button ant = Ui.boton("Anterior", "cp-btn", "cp-pg");
        ant.setDisable(paginaPv == 1);
        ant.setOnAction(e -> { paginaPv--; pintarPaginaPv(); });
        paginacionPv.getChildren().add(ant);
        int previo = 0;
        for (int i = 1; i <= paginas; i++) {
            if (!(i <= 2 || i > paginas - 2 || Math.abs(i - paginaPv) <= 1)) {
                continue;
            }
            if (i - previo > 1) {
                paginacionPv.getChildren().add(new Label("..."));
            }
            final int n = i;
            Button b = Ui.boton(String.valueOf(i), "cp-btn", "cp-pg");
            if (i == paginaPv) {
                b.getStyleClass().add("act");
            }
            b.setOnAction(e -> { paginaPv = n; pintarPaginaPv(); });
            paginacionPv.getChildren().add(b);
            previo = i;
        }
        Button sig = Ui.boton("Siguiente", "cp-btn", "cp-pg");
        sig.setDisable(paginaPv >= paginas);
        sig.setOnAction(e -> { paginaPv++; pintarPaginaPv(); });
        paginacionPv.getChildren().add(sig);
        paginacionPv.setAlignment(Pos.CENTER_LEFT);
    }

    private void generarReporte() {
        int dias = 90;
        try {
            dias = Integer.parseInt(txtPlazoDias.getText().trim());
            if (dias < 0) {
                dias = 0;
            }
        } catch (NumberFormatException ignored) {
            txtPlazoDias.setText("90");
        }

        List<LoteProximoVencer> visibles = new ArrayList<>();
        String error = null;
        try {
            for (botica.model.catalogo.LoteResumen l : botica.Contexto.inventario().listarLotesPorVencer(dias)) {
                visibles.add(new LoteProximoVencer(l.getMedicamento(), l.getNroLote(),
                        l.getFechaVencimiento(), l.getStockActual(), l.getIdLote()));
            }
        } catch (RuntimeException e) {
            error = "No se pudo leer los lotes: " + e.getMessage();
        }
        todosPv.clear();
        todosPv.addAll(visibles);
        paginaPv = 1;
        pintarPaginaPv();

        String ahora = LocalDateTime.now().format(FMT_REPORTE);
        lblFechaReporte.setText("Actualizado el " + ahora);
        lblResumenInferior.setText(error != null ? error : visibles.size() + " lote(s) vencen dentro de " + dias
                + " días.");
    }

    private void exportarCsv() {
        List<String[]> filas = new ArrayList<>();
        for (LoteProximoVencer l : todosPv) {
            filas.add(new String[]{l.getMedicamento(), l.getLote(), l.getFechaVenceTexto(),
                l.getCantidadTexto(), String.valueOf(l.getDiasRestantes(fechaReferencia))});
        }
        Csv.exportar(raiz, "proximos-a-vencer.csv",
                new String[]{"Medicamento", "Lote", "Vence", "Cantidad", "Días restantes"}, filas);
    }
}
