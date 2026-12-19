package botica.view;

import botica.Contexto;
import botica.model.persona.Quimico;
import botica.model.reporte.BalanceControlado;
import botica.model.reporte.MovimientoControl;
import botica.service.LibroControlService.LibroMes;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * RF8: libro de control digital de medicamentos controlados, con los datos reales del kardex.
 * Observación de la Q.F.: cada movimiento muestra la cantidad y el saldo que queda, y el saldo final
 * de un mes es el saldo inicial del siguiente. Cada consulta queda en la auditoría (RF31).
 */
public class LibroControlView {

    private static final Locale ES = Locale.of("es", "PE");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String TODOS = "Todos";

    private final Quimico quimico;
    private final Navegador navegador;
    private final VBox raiz = new VBox(16);

    private final ComboBox<YearMonth> cbMes = new ComboBox<>();
    private final ComboBox<String> cbMedicamento = new ComboBox<>();
    private final ComboBox<String> cbTipo = new ComboBox<>();
    private final TextField txtBuscar = new TextField();
    private final Label lblContador = new Label();
    private final Label lblError = new Label();

    private LibroMes libro;
    private YearMonth mesCargado;
    private final ObservableList<BalanceControlado> balance = FXCollections.observableArrayList();
    private final ObservableList<MovimientoControl> movimientos = FXCollections.observableArrayList();
    private TableView<BalanceControlado> tablaBalance;
    private TableView<MovimientoControl> tablaMovimientos;
    private final List<MovimientoControl> movFiltrados = new ArrayList<>();
    private final HBox paginacion = new HBox(6);
    private int pagina = 1;
    private final ComboBox<Integer> filas = new ComboBox<>();

    public LibroControlView(Quimico quimico, Navegador navegador) {
        this.quimico = quimico;
        this.navegador = navegador;
        construirVista();
        cargar();
    }

    public Parent getRaiz() {
        return raiz;
    }

    private void construirVista() {
        raiz.getStyleClass().add("gs-root");
        raiz.setPadding(new Insets(22, 26, 26, 26));

        Label titulo = new Label("Libro de control");
        titulo.getStyleClass().add("gs-titulo");
        Label sub = new Label("Entradas, ventas y bajas de medicamentos controlados, con la cantidad y el saldo que queda. "
                + "El saldo final del mes pasa como saldo inicial del mes siguiente.");
        sub.getStyleClass().add("gs-subtitulo");
        sub.setWrapText(true);
        Label rol = new Label(quimico != null ? quimico.getCargo() : "Químico Farmacéutico");
        rol.getStyleClass().add("gs-rol");
        rol.setMinWidth(Region.USE_PREF_SIZE);
        VBox izq = new VBox(4, titulo, sub);
        HBox.setHgrow(izq, Priority.ALWAYS);
        HBox cabecera = new HBox(16, izq, rol);

        // Filtros
        List<YearMonth> meses = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            meses.add(YearMonth.now().minusMonths(i));
        }
        cbMes.getItems().setAll(meses);
        cbMes.setValue(meses.get(0));
        cbMes.setCellFactory(l -> celdaMes());
        cbMes.setButtonCell(celdaMes());
        cbMedicamento.getItems().add(TODOS);
        cbMedicamento.setValue(TODOS);
        cbTipo.getItems().setAll(TODOS, "Entrada", "Venta", "Baja", "Devolución (anulación)");
        cbTipo.setValue(TODOS);
        txtBuscar.setPromptText("Paciente, DNI, médico o comprobante");
        txtBuscar.setMaxWidth(Double.MAX_VALUE);
        txtBuscar.setOnAction(e -> aplicarFiltros());
        for (ComboBox<?> combo : List.of(cbMes, cbMedicamento, cbTipo)) {
            combo.getStyleClass().add("av-input");
            combo.setPrefHeight(34);
        }
        txtBuscar.getStyleClass().add("av-input");
        Button btnFiltrar = Ui.boton("Filtrar", "av-btn", "cat-btn-filtrar");
        btnFiltrar.setMinWidth(90);
        btnFiltrar.setOnAction(e -> aplicarFiltros());
        Button btnExportar = new Button("Exportar a Excel (CSV)");
        btnExportar.getStyleClass().add("gs-btn-primario");
        btnExportar.setOnAction(e -> exportar());
        // Ancho fijo: si no, el ComboBox se estira o encoge según el texto elegido
        fijarAncho(cbMes, 170);
        fijarAncho(cbMedicamento, 240);
        fijarAncho(cbTipo, 210);
        txtBuscar.setMinWidth(200);
        VBox cajaBuscar = filtro("Buscar", txtBuscar);
        HBox.setHgrow(cajaBuscar, Priority.ALWAYS);   // el buscador se estira hasta el borde derecho
        HBox filtros = new HBox(10, filtro("Mes", cbMes), filtro("Medicamento", cbMedicamento),
                filtro("Movimiento", cbTipo), cajaBuscar, btnFiltrar, btnExportar);
        filtros.setAlignment(Pos.BOTTOM_LEFT);

        // Balance del mes
        Label tBal = new Label("Balance del mes por medicamento");
        tBal.getStyleClass().add("gs-section-titulo");
        tablaBalance = new TableView<>(balance);
        tablaBalance.getStyleClass().add("gs-tabla");
        tablaBalance.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tablaBalance.setFixedCellSize(40);
        tablaBalance.setPlaceholder(new Label("No hay medicamentos controlados."));
        tablaBalance.getColumns().add(col("Medicamento", BalanceControlado::medicamento, false));
        tablaBalance.getColumns().add(col("Saldo inicial", (BalanceControlado b) -> String.valueOf(b.saldoInicial()), true));
        tablaBalance.getColumns().add(col("Entradas", (BalanceControlado b) -> String.valueOf(b.entradas()), true));
        tablaBalance.getColumns().add(col("Ventas", (BalanceControlado b) -> String.valueOf(b.salidas()), true));
        tablaBalance.getColumns().add(col("Bajas", (BalanceControlado b) -> String.valueOf(b.bajas()), true));
        tablaBalance.getColumns().add(col("Saldo final", (BalanceControlado b) -> String.valueOf(b.saldoFinal()), true));
        VBox cardBal = new VBox(10, tBal, tablaBalance);
        cardBal.getStyleClass().add("gs-section-card");

        // Movimientos
        Label tMov = new Label("Movimientos");
        tMov.getStyleClass().add("gs-section-titulo");
        lblContador.getStyleClass().add("gs-subtitulo");
        tablaMovimientos = new TableView<>(movimientos);
        tablaMovimientos.getStyleClass().add("gs-tabla");
        tablaMovimientos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tablaMovimientos.setFixedCellSize(46);
        tablaMovimientos.setPlaceholder(new Label("No hay movimientos con estos filtros."));
        tablaMovimientos.getColumns().add(col("Fecha", (MovimientoControl m) -> m.fecha().format(FMT), false));
        tablaMovimientos.getColumns().add(col("Medicamento", MovimientoControl::medicamento, false));
        tablaMovimientos.getColumns().add(col("Movimiento", MovimientoControl::tipo, false));
        tablaMovimientos.getColumns().add(col("Cantidad", (MovimientoControl m) -> signo(m) + m.cantidad(), true));
        tablaMovimientos.getColumns().add(col("Saldo", (MovimientoControl m) -> String.valueOf(m.saldo()), true));
        tablaMovimientos.getColumns().add(col("Lote", MovimientoControl::lote, false));
        tablaMovimientos.getColumns().add(col("Comprobante", MovimientoControl::comprobante, false));
        tablaMovimientos.getColumns().add(col("Paciente / DNI", (MovimientoControl m) -> juntar(m.paciente(), m.dni()), false));
        tablaMovimientos.getColumns().add(col("Médico / CMP", (MovimientoControl m) -> juntar(m.medico(), m.cmp()), false));
        tablaMovimientos.getColumns().add(col("Receta", (MovimientoControl m) -> m.recetaRetenida() ? "Retenida" : "", false));
        tablaMovimientos.getColumns().add(col("Usuario", MovimientoControl::usuario, false));
        tablaMovimientos.setPrefHeight(40 + 46 + 2);
        HBox pie = new HBox(10, lblContador, Ui.espacio(),
                Ui.selectorFilas(filas, new int[]{10, 20, 50}, () -> { pagina = 1; pintarMovimientos(); }), paginacion);
        pie.setAlignment(Pos.CENTER_LEFT);
        paginacion.setAlignment(Pos.CENTER_LEFT);
        VBox cardMov = new VBox(10, tMov, tablaMovimientos, pie);
        cardMov.getStyleClass().add("gs-section-card");

        lblError.setStyle("-fx-text-fill: #b3261e;");
        lblError.managedProperty().bind(lblError.visibleProperty());
        lblError.setVisible(false);

        Label nota = new Label("Registro de apoyo: el libro oficial es el visado por la autoridad sanitaria (DIRIS). "
                + "Para usar este registro como libro oficial se debe gestionar su autorización.");
        nota.getStyleClass().add("gs-nota-pie");
        nota.setWrapText(true);

        raiz.getChildren().addAll(cabecera, filtros, lblError, cardBal, cardMov, nota);
    }

    private void cargar() {
        try {
            libro = Contexto.libroControl().libroDelMes(cbMes.getValue());
            mesCargado = cbMes.getValue();
            lblError.setVisible(false);
        } catch (RuntimeException e) {
            libro = null;
            mesCargado = null;
            lblError.setText("No se pudo leer el libro de control: " + e.getMessage());
            lblError.setVisible(true);
        }
        String elegido = cbMedicamento.getValue();
        cbMedicamento.getItems().setAll(TODOS);
        if (libro != null) {
            for (BalanceControlado b : libro.balance()) {
                cbMedicamento.getItems().add(b.medicamento());
            }
        }
        cbMedicamento.setValue(cbMedicamento.getItems().contains(elegido) ? elegido : TODOS);
        filtrar();
    }

    private void aplicarFiltros() {
        if (!java.util.Objects.equals(mesCargado, cbMes.getValue())) {
            cargar();
        } else {
            filtrar();
        }
    }

    private void filtrar() {
        balance.clear();
        movimientos.clear();
        movFiltrados.clear();
        if (libro == null) {
            pagina = 1;
            pintarMovimientos();
            return;
        }
        String med = cbMedicamento.getValue();
        String tipo = cbTipo.getValue();
        String q = txtBuscar.getText() == null ? "" : txtBuscar.getText().trim().toLowerCase();
        for (BalanceControlado b : libro.balance()) {
            if (TODOS.equals(med) || b.medicamento().equals(med)) {
                balance.add(b);
            }
        }
        for (MovimientoControl m : libro.movimientos()) {
            boolean ok = (TODOS.equals(med) || m.medicamento().equals(med))
                    && (tipo == null || TODOS.equals(tipo) || m.tipo().equals(tipo))
                    && (q.isEmpty() || (m.paciente() + " " + m.dni() + " " + m.medico() + " " + m.comprobante())
                            .toLowerCase().contains(q));
            if (ok) {
                movFiltrados.add(m);
            }
        }
        tablaBalance.setPrefHeight(40 + Math.max(1, Math.min(balance.size(), 8)) * 40 + 2);
        pagina = 1;
        pintarMovimientos();
    }

    // Muestra solo la página actual de movimientos; sin datos la tabla queda chica
    private void pintarMovimientos() {
        int porPagina = filas.getValue() == null ? 10 : filas.getValue();
        int paginas = Math.max(1, (int) Math.ceil(movFiltrados.size() / (double) porPagina));
        pagina = Math.max(1, Math.min(pagina, paginas));
        int ini = (pagina - 1) * porPagina;
        int fin = Math.min(movFiltrados.size(), ini + porPagina);
        movimientos.setAll(movFiltrados.subList(ini, fin));
        tablaMovimientos.setPrefHeight(40 + Math.max(1, fin - ini) * 46 + 2);
        lblContador.setText(movFiltrados.isEmpty() ? "0 movimientos"
                : "Mostrando " + (ini + 1) + "–" + fin + " de " + movFiltrados.size());
        pintarPaginacion(paginas);
    }

    private void pintarPaginacion(int paginas) {
        paginacion.getChildren().clear();
        Button ant = Ui.boton("Anterior", "cp-btn", "cp-pg");
        ant.setDisable(pagina == 1);
        ant.setOnAction(e -> { pagina--; pintarMovimientos(); });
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
            b.setOnAction(e -> { pagina = n; pintarMovimientos(); });
            paginacion.getChildren().add(b);
            previo = i;
        }
        Button sig = Ui.boton("Siguiente", "cp-btn", "cp-pg");
        sig.setDisable(pagina >= paginas);
        sig.setOnAction(e -> { pagina++; pintarMovimientos(); });
        paginacion.getChildren().add(sig);
    }

    private void exportar() {
        if (libro == null) {
            return;
        }
        List<String[]> filas = new ArrayList<>();
        for (BalanceControlado b : balance) {
            filas.add(new String[]{"", b.medicamento(), "SALDO INICIAL", "", String.valueOf(b.saldoInicial()),
                "", "", "", "", "", "", ""});
        }
        for (MovimientoControl m : movFiltrados) {
            filas.add(new String[]{m.fecha().format(FMT), m.medicamento(), m.tipo(), signo(m) + m.cantidad(),
                String.valueOf(m.saldo()), m.lote(), m.comprobante(), m.paciente(), m.dni(), m.medico(), m.cmp(),
                m.usuario()});
        }
        for (BalanceControlado b : balance) {
            filas.add(new String[]{"", b.medicamento(), "SALDO FINAL", "", String.valueOf(b.saldoFinal()),
                "", "", "", "", "", "", ""});
        }
        Csv.exportar(raiz, "libro-control-" + cbMes.getValue() + ".csv",
                new String[]{"Fecha", "Medicamento", "Movimiento", "Cantidad", "Saldo", "Lote", "Comprobante",
                    "Paciente", "DNI", "Médico", "CMP", "Usuario"}, filas);
    }

    private static String signo(MovimientoControl m) {
        return (m.tipo().equals("Venta") || m.tipo().equals("Baja")) ? "-" : "+";
    }

    private static String juntar(String a, String b) {
        if ((a == null || a.isBlank()) && (b == null || b.isBlank())) {
            return "";
        }
        return a + "\n" + b;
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
                    setStyle(empty ? "" : "-fx-text-fill: #1f2937;");
                }
            });
        }
        return c;
    }

    private static void fijarAncho(Region control, double ancho) {
        control.setMinWidth(ancho);
        control.setPrefWidth(ancho);
        control.setMaxWidth(ancho);
    }

    private static VBox filtro(String etiqueta, Region control) {
        Label l = new Label(etiqueta);
        l.getStyleClass().add("gs-input-etiqueta");
        return new VBox(2, l, control);
    }

    private static ListCell<YearMonth> celdaMes() {
        return new ListCell<>() {
            @Override
            protected void updateItem(YearMonth item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    String mes = item.getMonth().getDisplayName(TextStyle.FULL, ES);
                    setText(Character.toUpperCase(mes.charAt(0)) + mes.substring(1) + " " + item.getYear());
                }
            }
        };
    }
}
