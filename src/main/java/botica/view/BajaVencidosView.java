package botica.view;

import botica.model.persona.Quimico;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class BajaVencidosView {

    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_KARDEX = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static class LoteStock {
        private final int idLote;
        private final String medicamento;
        private final String codigoLote;
        private final LocalDate fechaVencimiento;
        private final String venceTexto;
        private int stock;

        public LoteStock(int idLote, String medicamento, String codigoLote, LocalDate fechaVencimiento, int stock) {
            this.idLote = idLote;
            this.medicamento = medicamento;
            this.codigoLote = codigoLote;
            this.fechaVencimiento = fechaVencimiento;
            this.venceTexto = fechaVencimiento.format(FMT_FECHA);
            this.stock = stock;
        }

        public int getIdLote() { return idLote; }
        public String getMedicamento() { return medicamento; }
        public String getCodigoLote() { return codigoLote; }
        public LocalDate getFechaVencimiento() { return fechaVencimiento; }
        public String getVenceTexto() { return venceTexto; }
        public int getStock() { return stock; }
        public void descontar(int cant) { this.stock = Math.max(0, this.stock - cant); }

        @Override
        public String toString() {
            return codigoLote + " · vence " + venceTexto + " · " + stock + " u.";
        }
    }

    public static class UnidadCuarentena {
        private final String medicamento;
        private final String lote;
        private final String cantidad;
        private final String motivo;
        private final String fecha;
        private final String destinoFinal;
        private final String cantRetirar;

        public UnidadCuarentena(String medicamento, String lote, String cantidad, String motivo,
                String fecha, String destinoFinal, String cantRetirar) {
            this.medicamento = medicamento;
            this.lote = lote;
            this.cantidad = cantidad;
            this.motivo = motivo;
            this.fecha = fecha;
            this.destinoFinal = destinoFinal;
            this.cantRetirar = cantRetirar;
        }

        public String getMedicamento() { return medicamento; }
        public String getLote() { return lote; }
        public String getCantidad() { return cantidad; }
        public String getMotivo() { return motivo; }
        public String getFecha() { return fecha; }
        public String getDestinoFinal() { return destinoFinal; }
        public String getCantRetirar() { return cantRetirar; }
    }

    public static class MovimientoKardex {
        private final String fechaHora;
        private final String movimiento;
        private final String medicamento;
        private final String lote;
        private final String cantidad;

        public MovimientoKardex(String fechaHora, String movimiento, String medicamento, String lote, String cantidad) {
            this.fechaHora = fechaHora;
            this.movimiento = movimiento;
            this.medicamento = medicamento;
            this.lote = lote;
            this.cantidad = cantidad;
        }

        public String getFechaHora() { return fechaHora; }
        public String getMovimiento() { return movimiento; }
        public String getMedicamento() { return medicamento; }
        public String getLote() { return lote; }
        public String getCantidad() { return cantidad; }
    }

    private final Quimico quimico;

    private final VBox raiz = new VBox(16);
    private final Map<String, List<LoteStock>> lotesPorMedicamento = new LinkedHashMap<>();
    private final List<LoteStock> lotesVencidos = new ArrayList<>();
    private final ObservableList<UnidadCuarentena> listaCuarentena = FXCollections.observableArrayList();
    private final ObservableList<MovimientoKardex> listaKardex = FXCollections.observableArrayList();

    private final VBox filasCuarentena = new VBox(10);
    private String errorCarga;
    private ComboBox<String> cbMedicamento;
    private ComboBox<LoteStock> cbLote;
    private TextField txtCantidad;
    private ComboBox<String> cbMotivo;
    private Label lblMensaje;
    private TableView<UnidadCuarentena> tablaCuarentena;
    private TableView<MovimientoKardex> tablaKardex;
    private TableView<LoteStock> tablaLotesVencidos;
    private ComboBox<String> filtroLotesVencidos;
    private ComboBox<String> filtroCuarentena;
    private ComboBox<String> filtroKardex;
    private final ObservableList<LoteStock> lotesVencidosPagina = FXCollections.observableArrayList();
    private final HBox paginacionVencidos = new HBox(6);
    private int paginaVencidos = 1;
    private static final int VENCIDOS_POR_PAGINA = 10;
    private final VBox paginaRegistro = new VBox(16);
    private final VBox vistaCuarentena = new VBox(16);
    private final VBox vistaKardex = new VBox(16);
    private final Button tabRegistro = Ui.boton("Registrar baja", "cor-op", "sel");
    private final Button tabCuarentena = Ui.boton("Unidades en cuarentena", "cor-op");
    private final Button tabKardex = Ui.boton("Kardex", "cor-op");

    public BajaVencidosView(Quimico quimico) {
        this.quimico = quimico;
        cargarLotesIniciales();
        construirVista();
    }

    public Parent getRaiz() {
        return raiz;
    }

    public void preseleccionarLote(String medicamento, String codigoLote) {
        mostrarPestana(0);
        ocultarMensaje();
        if (medicamento != null && lotesPorMedicamento.containsKey(medicamento)) {
            cbMedicamento.setValue(medicamento);
            actualizarComboLotes(medicamento);
            if (codigoLote != null) {
                for (LoteStock l : cbLote.getItems()) {
                    if (l.getCodigoLote().equalsIgnoreCase(codigoLote)) {
                        cbLote.setValue(l);
                        break;
                    }
                }
            }
        }
        rellenarCantidad();
        cbMotivo.setValue("Vencido");
    }

    // La cantidad se llena sola con el stock del lote elegido (se puede bajar si solo se retira una parte)
    private void rellenarCantidad() {
        LoteStock l = cbLote == null ? null : cbLote.getValue();
        txtCantidad.setText(String.valueOf(l == null ? 0 : l.getStock()));
    }

    private void cargarLotesIniciales() {
        lotesPorMedicamento.clear();
        lotesVencidos.clear();
        try {
            for (botica.model.catalogo.LoteResumen l : botica.Contexto.inventario().listarLotesConStock()) {
                LoteStock lote = new LoteStock(l.getIdLote(), l.getMedicamento(), l.getNroLote(),
                        l.getFechaVencimiento(), l.getStockActual());
                lotesPorMedicamento.computeIfAbsent(l.getMedicamento(), k -> new ArrayList<>())
                        .add(lote);
                if (l.estaVencido()) {
                    lotesVencidos.add(lote);
                }
            }
            lotesVencidos.sort(Comparator.comparing(LoteStock::getFechaVencimiento)
                    .thenComparing(LoteStock::getMedicamento));
        } catch (RuntimeException e) {
            errorCarga = "No se pudieron leer los lotes: " + e.getMessage();
        }
    }

    private void construirVista() {
        raiz.getStyleClass().add("bv-root");
        raiz.setPadding(new Insets(22, 26, 26, 26));
        cargarHojaCss();

        Node cabecera = construirCabecera();
        Node tarjetaRegistro = construirTarjetaRegistro();
        Node tarjetaLotesVencidos = construirTarjetaLotesVencidos();
        Node tarjetaCuarentena = construirTarjetaCuarentena();
        Node tarjetaKardex = construirTarjetaKardex();
        HBox pestañas = new HBox(8, tabRegistro, tabCuarentena, tabKardex);
        pestañas.setMaxWidth(Double.MAX_VALUE);
        tabRegistro.setOnAction(e -> mostrarPestana(0));
        tabCuarentena.setOnAction(e -> mostrarPestana(1));
        tabKardex.setOnAction(e -> mostrarPestana(2));
        paginaRegistro.getChildren().addAll(tarjetaRegistro, tarjetaLotesVencidos);
        vistaCuarentena.getChildren().add(tarjetaCuarentena);
        vistaKardex.getChildren().add(tarjetaKardex);
        vistaCuarentena.setMaxWidth(Double.MAX_VALUE);
        vistaKardex.setMaxWidth(Double.MAX_VALUE);
        raiz.getChildren().addAll(cabecera, pestañas, paginaRegistro, vistaCuarentena, vistaKardex);
        mostrarPestana(0);
        cargarCuarentena();
        cargarKardex();
        if (errorCarga != null) {
            mostrarMensaje(errorCarga);
        }
    }

    /** Vuelve a leer lotes, cuarentena y kardex de la base de datos. */
    public void refrescar() {
        String sel = cbMedicamento.getValue();
        errorCarga = null;
        cargarLotesIniciales();
        cbMedicamento.getItems().setAll(lotesPorMedicamento.keySet());
        String nuevo = sel != null && lotesPorMedicamento.containsKey(sel) ? sel
                : (lotesPorMedicamento.isEmpty() ? null : lotesPorMedicamento.keySet().iterator().next());
        cbMedicamento.setValue(nuevo);
        actualizarComboLotes(nuevo);
        rellenarCantidad();
        paginaVencidos = 1;
        pintarLotesVencidos();
        cargarCuarentena();
        cargarKardex();
        if (errorCarga != null) {
            mostrarMensaje(errorCarga);
        }
        if (alCambiarStock != null) {
            alCambiarStock.run();   // el número rojo del menú se actualiza al instante
        }
    }

    /** Lo pone el marco principal para refrescar el número rojo cuando cambia el stock. */
    public static Runnable alCambiarStock;

    private static GridPane filaCuarentena() {
        GridPane g = new GridPane();
        g.setHgap(12);
        double[] pct = {24, 10, 8, 12, 20, 10, 16};
        for (double p : pct) {
            javafx.scene.layout.ColumnConstraints c = new javafx.scene.layout.ColumnConstraints();
            c.setPercentWidth(p);
            c.setHgrow(Priority.ALWAYS);
            g.getColumnConstraints().add(c);
        }
        return g;
    }

    private void cargarKardex() {
        List<MovimientoKardex> lista = new ArrayList<>();
        try {
            for (String[] b : botica.Contexto.inventario().ultimasBajas(10000)) {
                lista.add(new MovimientoKardex(b[0], b[1], b[2], b[3], "-" + b[4]));
            }
        } catch (RuntimeException e) {
            errorCarga = "No se pudo leer el kardex: " + e.getMessage();
        }
        todoKardex = lista;
        paginaKardex = 1;
        pintarKardex();
    }

    private static final int KARDEX_POR_PAGINA = 10;
    private static final List<String> PERIODOS_FILTRO = List.of(
            "Todo", "Última semana", "Último mes", "Último trimestre", "Últimos 6 meses");
    private List<MovimientoKardex> todoKardex = new ArrayList<>();
    private int paginaKardex = 1;
    private final HBox paginadorKardex = new HBox(6);

    private void pintarKardex() {
        List<MovimientoKardex> lista = filtrarKardexPorPeriodo();
        int paginas = Math.max(1, (int) Math.ceil(lista.size() / (double) KARDEX_POR_PAGINA));
        paginaKardex = Math.max(1, Math.min(paginaKardex, paginas));
        int ini = (paginaKardex - 1) * KARDEX_POR_PAGINA;
        int fin = Math.min(lista.size(), ini + KARDEX_POR_PAGINA);
        listaKardex.setAll(lista.subList(ini, fin));
        if (tablaKardex != null) ajustarAlturaTabla(tablaKardex, KARDEX_POR_PAGINA);
        paginadorKardex.getChildren().clear();
        Label info = new Label("Mostrando " + (lista.isEmpty() ? 0 : ini + 1) + "–" + fin
                + " de " + lista.size() + " · Página " + paginaKardex + " de " + paginas);
        Region sep = new Region();
        HBox.setHgrow(sep, Priority.ALWAYS);
        Button ant = botica.view.Ui.boton("Anterior", "cp-btn", "cp-pg");
        ant.setDisable(paginaKardex == 1);
        ant.setOnAction(e -> { paginaKardex--; pintarKardex(); });
        int previo = 0;
        for (int i = 1; i <= paginas; i++) {
            if (i <= 2 || i > paginas - 2 || Math.abs(i - paginaKardex) <= 1) {
                if (i - previo > 1) paginadorKardex.getChildren().add(new Label("…"));
                Button b = botica.view.Ui.boton(String.valueOf(i), "cp-btn", "cp-pg");
                if (i == paginaKardex) b.getStyleClass().add("act");
                int p = i; b.setOnAction(e -> { paginaKardex = p; pintarKardex(); });
                paginadorKardex.getChildren().add(b); previo = i;
            }
        }
        Button sig = botica.view.Ui.boton("Siguiente", "cp-btn", "cp-pg");
        sig.setDisable(paginaKardex >= paginas);
        sig.setOnAction(e -> { paginaKardex++; pintarKardex(); });
        paginadorKardex.setAlignment(Pos.CENTER_LEFT);
        paginadorKardex.getChildren().addAll(0, List.of(info, sep, ant));
        paginadorKardex.getChildren().add(sig);
    }

    private Node construirTarjetaLotesVencidos() {
        VBox card = new VBox(12);
        card.getStyleClass().add("bv-card");
        card.setMaxWidth(Double.MAX_VALUE);

        Label titulo = new Label("Medicamentos vencidos con stock");
        titulo.getStyleClass().add("bv-card-titulo");
        filtroLotesVencidos = crearFiltroPeriodo(() -> {
            paginaVencidos = 1;
            pintarLotesVencidos();
        });
        Button exportar = Ui.boton("Exportar CSV", "av-btn", "av-oscuro");
        exportar.setOnAction(e -> exportarLotesVencidos());
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox cabecera = new HBox(10, titulo, espacio, filtroLotesVencidos, exportar);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        tablaLotesVencidos = new TableView<>(lotesVencidosPagina);
        tablaLotesVencidos.getStyleClass().add("bv-tabla");
        tablaLotesVencidos.getStyleClass().add("bv-tabla-sin-seleccion");
        tablaLotesVencidos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tablaLotesVencidos.setFixedCellSize(42);
        tablaLotesVencidos.setPlaceholder(new Label("No hay medicamentos vencidos con stock."));
        tablaLotesVencidos.setMaxWidth(Double.MAX_VALUE);

        TableColumn<LoteStock, String> medicamento = new TableColumn<>("Medicamento");
        medicamento.setMinWidth(170);
        medicamento.setPrefWidth(400);
        medicamento.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMedicamento()));
        TableColumn<LoteStock, String> lote = new TableColumn<>("Lote");
        lote.setMinWidth(110);
        lote.setPrefWidth(150);
        lote.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCodigoLote()));
        TableColumn<LoteStock, String> vence = new TableColumn<>("Venció");
        vence.setMinWidth(110);
        vence.setPrefWidth(150);
        vence.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getVenceTexto()));
        TableColumn<LoteStock, String> stock = new TableColumn<>("Stock");
        stock.setMinWidth(80);
        stock.setPrefWidth(100);
        stock.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getStock())));
        TableColumn<LoteStock, Void> accion = new TableColumn<>("Acción");
        accion.getStyleClass().add("bv-col-accion");
        accion.setMinWidth(130);
        accion.setPrefWidth(170);
        accion.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
            private final Button seleccionar = Ui.boton("Dar de baja", "cat-btn-det", "bv-accion-verde");
            {
                seleccionar.setOnAction(e -> {
                    LoteStock loteSeleccionado = getTableView().getItems().get(getIndex());
                    if (loteSeleccionado != null) {
                        darDeBajaLoteVencido(loteSeleccionado);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty ? null : seleccionar);
                setAlignment(Pos.CENTER);
            }
        });
        tablaLotesVencidos.getColumns().addAll(medicamento, lote, vence, stock, accion);
        tablaLotesVencidos.setFocusTraversable(false);
        tablaLotesVencidos.getSelectionModel().selectedItemProperty().addListener((obs, anterior, seleccionado) -> {
            if (seleccionado != null) {
                tablaLotesVencidos.getSelectionModel().clearSelection();
            }
        });
        pintarLotesVencidos();

        Region separador = new Region();
        separador.getStyleClass().add("bv-separador-pie");
        card.getChildren().addAll(cabecera, tablaLotesVencidos, separador, paginacionVencidos);
        return card;
    }

    /** Retira todo el stock del lote vencido (motivo "Vencido") después de pedir confirmación. */
    private void darDeBajaLoteVencido(LoteStock lote) {
        ConfirmarModal.confirmar("Dar de baja",
                "¿Dar de baja " + lote.getStock() + " unidades de " + lote.getMedicamento() + "?",
                "Lote " + lote.getCodigoLote() + " (venció el " + lote.getVenceTexto()
                + "). Pasan a cuarentena hasta registrar su destrucción.",
                "Dar de baja", () -> {
                    try {
                        botica.Contexto.inventario().darDeBaja(lote.getIdLote(), lote.getStock(),
                                botica.tipo.MotivoBaja.VENCIDO);
                    } catch (RuntimeException ex) {
                        mostrarMensaje(ex.getMessage());
                        mostrarPestana(0);
                        return;
                    }
                    ocultarMensaje();
                    refrescar();
                });
    }

    private void seleccionarLoteVencido(LoteStock lote) {
        mostrarPestana(0);
        cbMedicamento.setValue(lote.getMedicamento());
        actualizarComboLotes(lote.getMedicamento());
        cbLote.getItems().stream()
                .filter(item -> item.getIdLote() == lote.getIdLote())
                .findFirst().ifPresent(cbLote::setValue);
        cbMotivo.setValue("Vencido");
        ocultarMensaje();
    }

    private void pintarLotesVencidos() {
        if (tablaLotesVencidos == null) {
            return;
        }
        List<LoteStock> lista = filtrarLotesVencidosPorPeriodo();
        int paginas = Math.max(1, (int) Math.ceil(lista.size() / (double) VENCIDOS_POR_PAGINA));
        paginaVencidos = Math.max(1, Math.min(paginaVencidos, paginas));
        int ini = (paginaVencidos - 1) * VENCIDOS_POR_PAGINA;
        int fin = Math.min(lista.size(), ini + VENCIDOS_POR_PAGINA);
        lotesVencidosPagina.setAll(lista.subList(ini, fin));
        double alto = 52 + Math.max(1, fin - ini) * 42 + 8;
        tablaLotesVencidos.setPrefHeight(alto);
        tablaLotesVencidos.setMinHeight(alto);
        tablaLotesVencidos.setMaxHeight(alto);

        paginacionVencidos.getChildren().clear();
        Label info = new Label("Mostrando " + (lista.isEmpty() ? 0 : ini + 1) + "–" + fin
                + " de " + lista.size());
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        Button anterior = Ui.boton("Anterior", "cp-btn", "cp-pg");
        anterior.setDisable(paginaVencidos == 1);
        anterior.setOnAction(e -> { paginaVencidos--; pintarLotesVencidos(); });
        Button siguiente = Ui.boton("Siguiente", "cp-btn", "cp-pg");
        siguiente.setDisable(paginaVencidos >= paginas);
        siguiente.setOnAction(e -> { paginaVencidos++; pintarLotesVencidos(); });
        paginacionVencidos.getChildren().addAll(info, espacio, anterior,
                new Label(paginaVencidos + " / " + paginas), siguiente);
        paginacionVencidos.setAlignment(Pos.CENTER_LEFT);
    }

    private ComboBox<String> crearFiltroPeriodo(Runnable alCambiar) {
        ComboBox<String> filtro = new ComboBox<>(FXCollections.observableArrayList(PERIODOS_FILTRO));
        filtro.getStyleClass().add("av-input");
        filtro.setValue("Todo");
        filtro.setPrefWidth(170);
        filtro.setMinWidth(160);
        filtro.valueProperty().addListener((obs, anterior, nuevo) -> alCambiar.run());
        return filtro;
    }

    private LocalDateTime inicioPeriodo(String periodo) {
        LocalDateTime ahora = LocalDateTime.now();
        if (periodo == null || "Todo".equals(periodo)) {
            return null;
        }
        return switch (periodo) {
            case "Última semana" -> ahora.minusWeeks(1);
            case "Último mes" -> ahora.minusMonths(1);
            case "Último trimestre" -> ahora.minusMonths(3);
            case "Últimos 6 meses" -> ahora.minusMonths(6);
            default -> null;
        };
    }

    private List<LoteStock> filtrarLotesVencidosPorPeriodo() {
        LocalDateTime desde = inicioPeriodo(filtroLotesVencidos == null ? null : filtroLotesVencidos.getValue());
        if (desde == null) {
            return lotesVencidos;
        }
        LocalDate fechaDesde = desde.toLocalDate();
        return lotesVencidos.stream()
                .filter(lote -> !lote.getFechaVencimiento().isBefore(fechaDesde))
                .toList();
    }

    private List<botica.repository.InventarioRepository.LoteCuarentena> filtrarCuarentenaPorPeriodo() {
        LocalDateTime desde = inicioPeriodo(filtroCuarentena == null ? null : filtroCuarentena.getValue());
        if (desde == null) {
            return todaCuarentena;
        }
        return todaCuarentena.stream()
                .filter(lote -> lote.fechaBaja() != null && !lote.fechaBaja().isBefore(desde))
                .toList();
    }

    private final TextField txtBuscarKardex = new TextField();

    private void exportarKardex() {
        List<String[]> filas = new ArrayList<>();
        for (MovimientoKardex m : filtrarKardexPorPeriodo()) {
            filas.add(new String[]{m.getFechaHora(), m.getMovimiento(), m.getMedicamento(), m.getLote(),
                m.getCantidad()});
        }
        Csv.exportar(raiz, "kardex-bajas.csv",
                new String[]{"Fecha y hora", "Movimiento", "Medicamento", "Lote", "Cantidad"}, filas);
    }

    private List<MovimientoKardex> filtrarKardexPorPeriodo() {
        LocalDateTime desde = inicioPeriodo(filtroKardex == null ? null : filtroKardex.getValue());
        String q = txtBuscarKardex.getText() == null ? "" : txtBuscarKardex.getText().trim().toLowerCase();
        return todoKardex.stream().filter(m -> q.isEmpty() || m.getMedicamento().toLowerCase().contains(q)
                || m.getLote().toLowerCase().contains(q)).filter(movimiento -> {
            if (desde == null) {
                return true;
            }
            try {
                return !LocalDateTime.parse(movimiento.getFechaHora(), FMT_KARDEX).isBefore(desde);
            } catch (RuntimeException ex) {
                return false;
            }
        }).toList();
    }

    private void exportarLotesVencidos() {
        List<String[]> filas = new ArrayList<>();
        for (LoteStock lote : filtrarLotesVencidosPorPeriodo()) {
            filas.add(new String[]{lote.getMedicamento(), lote.getCodigoLote(), lote.getVenceTexto(),
                String.valueOf(lote.getStock())});
        }
        Csv.exportar(raiz, "medicamentos-vencidos.csv",
                new String[]{"Medicamento", "Lote", "Fecha de vencimiento", "Stock"}, filas);
    }

    private void exportarCuarentena() {
        List<String[]> filas = new ArrayList<>();
        for (botica.repository.InventarioRepository.LoteCuarentena c : filtrarCuarentenaPorPeriodo()) {
            String fecha = c.fechaBaja() == null ? "-" : c.fechaBaja().format(FMT_KARDEX);
            filas.add(new String[]{c.medicamento(), c.nroLote(), String.valueOf(c.cantidad()), fecha,
                "Destrucción"});
        }
        Csv.exportar(raiz, "unidades-en-cuarentena.csv",
                new String[]{"Medicamento", "Lote", "Cantidad", "Fecha de baja", "Destino final"}, filas);
    }

    private static final int CUARENTENA_POR_PAGINA = 5;
    private List<botica.repository.InventarioRepository.LoteCuarentena> todaCuarentena = List.of();
    private int paginaCuarentena = 1;
    private final HBox paginadorCuarentena = new HBox(6);

    private void cargarCuarentena() {
        try {
            todaCuarentena = botica.Contexto.inventario().listarEnCuarentena();
        } catch (RuntimeException e) {
            todaCuarentena = List.of();
            errorCarga = "No se pudo leer la cuarentena: " + e.getMessage();
        }
        paginaCuarentena = 1;
        pintarCuarentena();
    }

    private void pintarCuarentena() {
        filasCuarentena.getChildren().clear();
        paginadorCuarentena.getChildren().clear();
        List<botica.repository.InventarioRepository.LoteCuarentena> lista = filtrarCuarentenaPorPeriodo();
        if (lista.isEmpty()) {
            Label vacio = new Label("No hay unidades en cuarentena.");
            vacio.setMaxWidth(Double.MAX_VALUE);
            vacio.setAlignment(Pos.CENTER);
            filasCuarentena.getChildren().add(vacio);
        }
        int paginas = Math.max(1, (int) Math.ceil(lista.size() / (double) CUARENTENA_POR_PAGINA));
        paginaCuarentena = Math.max(1, Math.min(paginaCuarentena, paginas));
        int ini = (paginaCuarentena - 1) * CUARENTENA_POR_PAGINA;
        int fin = Math.min(lista.size(), ini + CUARENTENA_POR_PAGINA);
        int indiceFila = 0;
        for (botica.repository.InventarioRepository.LoteCuarentena c : lista.subList(ini, fin)) {
            Label med = new Label(c.medicamento());
            med.setMinWidth(160);
            med.setMaxWidth(Double.MAX_VALUE);
            med.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(med, Priority.ALWAYS);
            Label lote = new Label(c.nroLote());
            lote.setPrefWidth(110);
            lote.setAlignment(Pos.CENTER_LEFT);
            Label cant = new Label(c.cantidad() + " u.");
            cant.setPrefWidth(70);
            cant.setAlignment(Pos.CENTER_LEFT);
            Label fecha = new Label(c.fechaBaja() == null ? "-" : c.fechaBaja().format(FMT_FECHA));
            fecha.setPrefWidth(100);
            fecha.setAlignment(Pos.CENTER_LEFT);
            Label destino = new Label("Destrucción");
            destino.getStyleClass().add("bv-destino-estatico");
            destino.setMaxWidth(Double.MAX_VALUE);
            destino.setAlignment(Pos.CENTER_LEFT);
            TextField retirar = new TextField(String.valueOf(c.cantidad()));
            retirar.getStyleClass().add("bv-input");
            retirar.setMaxWidth(Double.MAX_VALUE);
            retirar.setAlignment(Pos.CENTER_LEFT);
            Button reg = new Button("Registrar destrucción");
            reg.getStyleClass().addAll("cat-btn-det", "bv-accion-verde");
            reg.setOnAction(e -> {
                try {
                    int n = Integer.parseInt(retirar.getText().trim());
                    botica.Contexto.inventario().registrarDestinoFinal(c.idLote(), n,
                            botica.tipo.DestinoFinal.DESTRUCCION);
                    ocultarMensaje();
                    refrescar();
                } catch (NumberFormatException ex) {
                    mostrarMensaje("Ingrese una cantidad válida.");
                } catch (RuntimeException ex) {
                    mostrarMensaje(ex.getMessage());
                }
            });
            reg.setMinWidth(Region.USE_PREF_SIZE);
            reg.setMaxWidth(Region.USE_PREF_SIZE);
            reg.setAlignment(Pos.CENTER);
            GridPane fila = filaCuarentena();
            fila.getStyleClass().add("bv-cuarentena-fila");
            if (indiceFila++ % 2 == 1) fila.getStyleClass().add("alt");
            fila.addRow(0, med, lote, cant, fecha, destino, retirar, reg);
            GridPane.setHalignment(reg, HPos.CENTER);
            for (Node celda : fila.getChildren()) {
                GridPane.setValignment(celda, javafx.geometry.VPos.CENTER);
            }
            fila.setMinHeight(48);
            fila.setPrefHeight(48);
            GridPane.setValignment(reg, VPos.CENTER);
            GridPane.setValignment(med, VPos.CENTER);
            GridPane.setValignment(lote, VPos.CENTER);
            GridPane.setValignment(cant, VPos.CENTER);
            GridPane.setValignment(fecha, VPos.CENTER);
            GridPane.setValignment(destino, VPos.CENTER);
            GridPane.setValignment(retirar, VPos.CENTER);
            fila.setAlignment(Pos.CENTER_LEFT);
            fila.setPadding(new javafx.geometry.Insets(2, 8, 2, 8));
            filasCuarentena.getChildren().add(fila);
        }
        Label info = new Label("Mostrando " + (lista.isEmpty() ? 0 : ini + 1) + "–" + fin + " de " + lista.size()
                + " · Página " + paginaCuarentena + " de " + paginas);
        Region sep = new Region();
        HBox.setHgrow(sep, Priority.ALWAYS);
        Button ant = botica.view.Ui.boton("Anterior", "cp-btn", "cp-pg");
        ant.setDisable(paginaCuarentena == 1);
        ant.setOnAction(e -> { paginaCuarentena--; pintarCuarentena(); });
        paginadorCuarentena.getChildren().addAll(info, sep, ant);
        int previo = 0;
        for (int i = 1; i <= paginas; i++) {
            if (i <= 2 || i > paginas - 2 || Math.abs(i - paginaCuarentena) <= 1) {
                if (i - previo > 1) paginadorCuarentena.getChildren().add(new Label("…"));
                Button b = botica.view.Ui.boton(String.valueOf(i), "cp-btn", "cp-pg");
                if (i == paginaCuarentena) b.getStyleClass().add("act");
                int destino = i;
                b.setOnAction(e -> { paginaCuarentena = destino; pintarCuarentena(); });
                paginadorCuarentena.getChildren().add(b);
                previo = i;
            }
        }
        Button sig = botica.view.Ui.boton("Siguiente", "cp-btn", "cp-pg");
        sig.setDisable(paginaCuarentena >= paginas);
        sig.setOnAction(e -> { paginaCuarentena++; pintarCuarentena(); });
        paginadorCuarentena.setAlignment(Pos.CENTER_LEFT);
        paginadorCuarentena.getChildren().add(sig);
    }

    private void cargarHojaCss() {
        var url = getClass().getResource("/baja-vencidos.css");
        if (url != null) {
            String hoja = url.toExternalForm();
            if (!raiz.getStylesheets().contains(hoja)) {
                raiz.getStylesheets().add(hoja);
            }
        }
    }

    private Node construirCabecera() {
        Label titulo = new Label("Baja de medicamentos vencidos");
        titulo.getStyleClass().add("bv-titulo");

        Label subtitulo = new Label(
                "Retira unidades vencidas o con empaque deteriorado del stock de venta y las pasa a cuarentena hasta registrar su destino final.");
        subtitulo.getStyleClass().add("bv-subtitulo");
        subtitulo.setWrapText(true);

        VBox izquierda = new VBox(4, titulo, subtitulo);
        HBox.setHgrow(izquierda, Priority.ALWAYS);

        String rolTexto = (quimico != null && quimico.getCargo() != null && !quimico.getCargo().isBlank())
                ? quimico.getCargo()
                : "Químico Farmacéutico";
        Label rol = new Label(rolTexto);
        rol.getStyleClass().add("bv-rol");
        rol.setMinWidth(Region.USE_PREF_SIZE);

        HBox fila = new HBox(16, izquierda, rol);
        fila.setAlignment(Pos.TOP_LEFT);
        return fila;
    }

    private Node construirTarjetaRegistro() {
        VBox card = new VBox(14);
        card.getStyleClass().add("bv-card");

        Label lblTitulo = new Label("Registrar baja");
        lblTitulo.getStyleClass().add("bv-card-titulo");

        GridPane filaDatos = new GridPane();
        filaDatos.setHgap(12);
        filaDatos.setVgap(10);

        cbMedicamento = new ComboBox<>();
        cbMedicamento.getStyleClass().add("bv-combo");
        cbMedicamento.getItems().addAll(lotesPorMedicamento.keySet());
        cbMedicamento.setValue(lotesPorMedicamento.isEmpty() ? null : lotesPorMedicamento.keySet().iterator().next());
        cbMedicamento.setMaxWidth(Double.MAX_VALUE);
        cbMedicamento.valueProperty().addListener((obs, oldV, newV) -> {
            actualizarComboLotes(newV);
            ocultarMensaje();
        });

        cbLote = new ComboBox<>();
        cbLote.getStyleClass().add("bv-combo");
        cbLote.setMaxWidth(Double.MAX_VALUE);
        actualizarComboLotes(cbMedicamento.getValue());

        txtCantidad = new TextField("0");
        txtCantidad.getStyleClass().add("bv-input");
        txtCantidad.setMaxWidth(Double.MAX_VALUE);
        cbLote.valueProperty().addListener((obs, a, n) -> rellenarCantidad());
        rellenarCantidad();

        cbMotivo = new ComboBox<>();
        cbMotivo.getStyleClass().add("bv-combo");
        cbMotivo.getItems().addAll("Vencido", "Empaque deteriorado");
        cbMotivo.setValue("Vencido");
        cbMotivo.setMaxWidth(Double.MAX_VALUE);
        ColumnConstraints[] columnas = new ColumnConstraints[3];
        for (int i = 0; i < columnas.length; i++) {
            columnas[i] = new ColumnConstraints();
            columnas[i].setPercentWidth(100.0 / columnas.length);
            columnas[i].setHgrow(Priority.ALWAYS);
            filaDatos.getColumnConstraints().add(columnas[i]);
        }
        filaDatos.add(campoCaja("Medicamento", cbMedicamento), 0, 0);
        filaDatos.add(campoCaja("Lote", cbLote), 1, 0);
        filaDatos.add(campoCaja("Cantidad", txtCantidad), 2, 0);

        Button btnRegistrar = new Button("Registrar baja");
        btnRegistrar.getStyleClass().add("bv-btn-primario");
        btnRegistrar.setOnAction(e -> registrarBaja());

        VBox campoMotivo = campoCaja("Motivo", cbMotivo);
        campoMotivo.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(campoMotivo, Priority.ALWAYS);
        btnRegistrar.setPrefHeight(58);
        btnRegistrar.setMinWidth(126);
        btnRegistrar.setPrefWidth(126);
        btnRegistrar.setMaxWidth(126);
        HBox filaMotivo = new HBox(12, campoMotivo, btnRegistrar);
        filaMotivo.setAlignment(Pos.CENTER_LEFT);

        lblMensaje = new Label();
        lblMensaje.getStyleClass().add("bv-mensaje-alerta");
        lblMensaje.setMaxWidth(Double.MAX_VALUE);
        lblMensaje.setVisible(false);
        lblMensaje.setManaged(false);

        card.getChildren().addAll(lblTitulo, filaDatos, filaMotivo, lblMensaje);
        return card;
    }

    private VBox campoCaja(String etiqueta, Node control) {
        Label lbl = new Label(etiqueta);
        lbl.getStyleClass().add("bv-campo-etiqueta");
        VBox box = new VBox(2, lbl, control);
        box.getStyleClass().add("bv-campo-box");
        return box;
    }

    private void actualizarComboLotes(String medicamento) {
        List<LoteStock> lotes = lotesPorMedicamento.getOrDefault(medicamento, List.of());
        cbLote.getItems().setAll(lotes);
        if (!lotes.isEmpty()) {
            cbLote.setValue(lotes.get(0));
        }
    }

    private void mostrarMensaje(String texto) {
        lblMensaje.setText(texto);
        lblMensaje.getStyleClass().remove("bv-mensaje-aviso");
        String lower = texto == null ? "" : texto.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("todavía no está vencido") || lower.contains("aún no está vencido")) {
            lblMensaje.getStyleClass().add("bv-mensaje-aviso");
        }
        lblMensaje.setVisible(true);
        lblMensaje.setManaged(true);
    }

    private void ocultarMensaje() {
        lblMensaje.setVisible(false);
        lblMensaje.setManaged(false);
    }

    private void registrarBaja() {
        LoteStock loteSel = cbLote.getValue();
        int cant;
        try {
            cant = Integer.parseInt(txtCantidad.getText().trim());
        } catch (NumberFormatException ex) {
            mostrarMensaje("Ingrese una cantidad válida.");
            return;
        }

        if (loteSel == null || cant <= 0 || cant > loteSel.getStock()) {
            mostrarMensaje("Ingrese una cantidad válida.");
            return;
        }

        botica.tipo.MotivoBaja motivo = "Vencido".equals(cbMotivo.getValue())
                ? botica.tipo.MotivoBaja.VENCIDO : botica.tipo.MotivoBaja.EMPAQUE_DETERIORADO;
        try {
            botica.Contexto.inventario().darDeBaja(loteSel.getIdLote(), cant, motivo);
        } catch (RuntimeException ex) {
            mostrarMensaje(ex.getMessage());
            return;
        }
        ocultarMensaje();
        refrescar();
    }

    private Node construirTarjetaCuarentena() {
        VBox card = new VBox(12);
        card.getStyleClass().add("bv-card");

        Label lblTitulo = new Label("Unidades en cuarentena");
        lblTitulo.getStyleClass().add("bv-card-titulo");
        filtroCuarentena = crearFiltroPeriodo(() -> {
            paginaCuarentena = 1;
            pintarCuarentena();
        });
        Button btnExportar = Ui.boton("Exportar CSV", "av-btn", "av-oscuro");
        btnExportar.setOnAction(e -> exportarCuarentena());
        Region espacioTitulo = new Region();
        HBox.setHgrow(espacioTitulo, Priority.ALWAYS);
        HBox cabeceraTitulo = new HBox(10, lblTitulo, espacioTitulo, filtroCuarentena, btnExportar);
        cabeceraTitulo.setAlignment(Pos.CENTER_LEFT);

        Label hMed = new Label("Medicamento");
        Label hLote = new Label("Lote");
        Label hCant = new Label("Cant.");
        Label hFecha = new Label("Fecha de baja");
        Label hDestino = new Label("Destino final");
        Label hRetirar = new Label("Cant. a retirar");
        Label hAccion = new Label("Acción");
        GridPane cab = filaCuarentena();
        cab.addRow(0, hMed, hLote, hCant, hFecha, hDestino, hRetirar, hAccion);
        hAccion.setMaxWidth(Double.MAX_VALUE);
        hAccion.setAlignment(Pos.CENTER);
        for (Label l : new Label[]{hMed, hLote, hCant, hFecha, hDestino, hRetirar, hAccion}) {
            l.setStyle("-fx-font-weight: bold;");
            l.setMaxWidth(Double.MAX_VALUE);
        }
        cab.setStyle("-fx-background-color: #eaeeed; -fx-padding: 10 8 10 8;");

        Region separadorPie = new Region();
        separadorPie.getStyleClass().add("bv-separador-pie");
        filasCuarentena.setSpacing(0);
        VBox bloqueTabla = new VBox(0, cab, filasCuarentena);
        card.getChildren().addAll(cabeceraTitulo, bloqueTabla, separadorPie, paginadorCuarentena);
        return card;
    }

    private Node construirTarjetaKardex() {
        VBox card = new VBox(12);
        card.getStyleClass().add("bv-card");
        card.setMaxWidth(Double.MAX_VALUE);

        Label lblTitulo = new Label("Kardex (últimas bajas)");
        lblTitulo.getStyleClass().add("bv-card-titulo");
        filtroKardex = crearFiltroPeriodo(() -> {
            paginaKardex = 1;
            pintarKardex();
        });
        Region espacioTitulo = new Region();
        HBox.setHgrow(espacioTitulo, Priority.ALWAYS);
        txtBuscarKardex.setPromptText("Buscar medicamento o lote");
        txtBuscarKardex.getStyleClass().add("av-input");
        txtBuscarKardex.setPadding(new Insets(0, 14, 0, 14));
        txtBuscarKardex.setPrefWidth(300);
        txtBuscarKardex.setMinWidth(220);
        txtBuscarKardex.textProperty().addListener((obs, a, n) -> {
            paginaKardex = 1;
            pintarKardex();
        });
        Button btnExportarKardex = Ui.boton("Exportar CSV", "av-btn", "av-oscuro");
        btnExportarKardex.setOnAction(e -> exportarKardex());
        btnExportarKardex.setPrefHeight(34);
        btnExportarKardex.setStyle("-fx-background-radius: 10; -fx-border-radius: 10;");
        HBox cabeceraTitulo = new HBox(10, lblTitulo, espacioTitulo, txtBuscarKardex, filtroKardex,
                btnExportarKardex);
        cabeceraTitulo.setAlignment(Pos.CENTER_LEFT);

        tablaKardex = new TableView<>(listaKardex);
        tablaKardex.getStyleClass().add("bv-tabla");
        tablaKardex.setMaxWidth(Double.MAX_VALUE);
        tablaKardex.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tablaKardex.setPlaceholder(new Label("Sin movimientos todavía."));
        tablaKardex.setFixedCellSize(42);
        ajustarAlturaTabla(tablaKardex, 0);

        TableColumn<MovimientoKardex, String> cFecha = new TableColumn<>("Fecha y hora");
        cFecha.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFechaHora()));

        TableColumn<MovimientoKardex, String> cMov = new TableColumn<>("Movimiento");
        cMov.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMovimiento()));

        TableColumn<MovimientoKardex, String> cMed = new TableColumn<>("Medicamento");
        cMed.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMedicamento()));

        TableColumn<MovimientoKardex, String> cLote = new TableColumn<>("Lote");
        cLote.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getLote()));

        TableColumn<MovimientoKardex, String> cCant = new TableColumn<>("Cantidad");
        cCant.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCantidad()));

        tablaKardex.getColumns().addAll(cFecha, cMov, cMed, cLote, cCant);

        javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle();
        clip.setArcWidth(26);
        clip.setArcHeight(26);
        clip.widthProperty().bind(tablaKardex.widthProperty());
        clip.heightProperty().bind(tablaKardex.heightProperty());
        tablaKardex.setClip(clip);
        StackPane marcoTabla = new StackPane(tablaKardex);
        marcoTabla.getStyleClass().add("bv-tabla-marco");
        marcoTabla.setMaxWidth(Double.MAX_VALUE);
        Region separadorPie = new Region();
        separadorPie.getStyleClass().add("bv-separador-pie");
        card.getChildren().addAll(cabeceraTitulo, marcoTabla, separadorPie, paginadorKardex);
        return card;
    }

    private void ajustarAlturaTabla(TableView<?> tabla, int filas) {
        double alto = 52 + (KARDEX_POR_PAGINA * 42) + 8;
        tabla.setPrefHeight(alto);
        tabla.setMinHeight(alto);
        tabla.setMaxHeight(alto);
    }

    private void mostrarPestana(int pestana) {
        paginaRegistro.setVisible(pestana == 0); paginaRegistro.setManaged(pestana == 0);
        vistaCuarentena.setVisible(pestana == 1); vistaCuarentena.setManaged(pestana == 1);
        vistaKardex.setVisible(pestana == 2); vistaKardex.setManaged(pestana == 2);
        tabRegistro.getStyleClass().remove("sel");
        tabCuarentena.getStyleClass().remove("sel");
        tabKardex.getStyleClass().remove("sel");
        (pestana == 0 ? tabRegistro : pestana == 1 ? tabCuarentena : tabKardex)
                .getStyleClass().add("sel");
    }
}
