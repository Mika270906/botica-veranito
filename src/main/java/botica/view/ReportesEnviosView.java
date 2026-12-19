package botica.view;

import botica.Contexto;
import botica.model.persona.Administrador;
import botica.model.reporte.LineaReposicion;
import botica.model.reporte.ResumenComprobantes;
import botica.util.Dinero;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Reportes para SUNAT, DIGEMID e inventario con los datos reales de MySQL.
 * Solo se exportan a Excel (CSV); la app no envía nada a ninguna entidad.
 */
public class ReportesEnviosView {

    private static final Locale ES = Locale.of("es", "PE");
    private static final DateTimeFormatter FMT_DIA = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final Administrador propietario;
    private final Runnable alVolver;
    private final VBox raiz = new VBox(16);

    private DatePicker dpFechaBoletas;
    private ComboBox<YearMonth> cbMesVentas;
    private final HBox metricasDia = new HBox(12);
    private final HBox metricasMes = new HBox(12);
    private final Label lblInfoDigemid = new Label();

    public ReportesEnviosView(Administrador propietario, Runnable alVolver) {
        this.propietario = propietario;
        this.alVolver = alVolver;
        construirVista();
    }

    public Parent getRaiz() {
        return raiz;
    }

    private void construirVista() {
        raiz.getStyleClass().add("gs-root");
        raiz.setPadding(new Insets(22, 26, 26, 26));
        raiz.getChildren().addAll(
                construirCabecera(),
                construirTarjetaSunat(),
                construirTarjetaDigemid(),
                construirTarjetaInventario());
        pintarDia();
        pintarMes();
    }

    private Node construirCabecera() {
        Button btnVolver = new Button("‹");
        btnVolver.getStyleClass().add("gs-btn-back");
        btnVolver.setOnAction(e -> {
            if (alVolver != null) {
                alVolver.run();
            }
        });

        Label titulo = new Label("Reportes y envíos");
        titulo.getStyleClass().add("gs-titulo");

        HBox filaTitulo = new HBox(12, btnVolver, titulo);
        filaTitulo.setAlignment(Pos.CENTER_LEFT);

        Label subtitulo = new Label(
                "El sistema prepara los archivos para descargarlos en Excel. Cada uno se presenta en la entidad que le corresponde: desde aquí no se envía nada.");
        subtitulo.getStyleClass().add("gs-subtitulo");
        subtitulo.setWrapText(true);

        VBox izquierda = new VBox(4, filaTitulo, subtitulo);
        HBox.setHgrow(izquierda, Priority.ALWAYS);

        Label rol = new Label(propietario != null ? propietario.getCargo() : "Administrador");
        rol.getStyleClass().add("gs-rol");
        rol.setMinWidth(Region.USE_PREF_SIZE);

        HBox fila = new HBox(16, izquierda, rol);
        fila.setAlignment(Pos.TOP_LEFT);
        return fila;
    }

    // ------------------------------------------------------------------ SUNAT
    private Node construirTarjetaSunat() {
        VBox card = new VBox(14);
        card.getStyleClass().add("gs-section-card");

        Label titulo = new Label("SUNAT · Ventas e impuestos");
        titulo.getStyleClass().add("gs-section-titulo");
        Label sub = new Label("Boletas y facturas emitidas por el sistema, con la base gravada y el IGV de cada una.");
        sub.getStyleClass().add("gs-subtitulo");

        // Resumen diario de boletas
        Label sub1 = new Label("Resumen diario de boletas");
        sub1.getStyleClass().add("gs-subseccion-titulo");
        dpFechaBoletas = new DatePicker(LocalDate.now());
        dpFechaBoletas.getStyleClass().add("gs-date-pill");
        dpFechaBoletas.setPrefWidth(150);
        dpFechaBoletas.valueProperty().addListener((o, a, n) -> pintarDia());
        Button btnExpDia = new Button("Exportar a Excel (CSV)");
        btnExpDia.getStyleClass().add("gs-btn-primario");
        btnExpDia.setOnAction(e -> exportarDia());
        HBox filaDia = new HBox(12, etiqueta("Fecha"), dpFechaBoletas, btnExpDia);
        filaDia.setAlignment(Pos.CENTER_LEFT);

        // Registro de ventas del mes
        Label sub2 = new Label("Registro de ventas del mes");
        sub2.getStyleClass().add("gs-subseccion-titulo");
        cbMesVentas = new ComboBox<>();
        cbMesVentas.getStyleClass().add("gs-filter-pill");
        cbMesVentas.setCellFactory(l -> celdaMes());
        cbMesVentas.setButtonCell(celdaMes());
        cbMesVentas.setMinWidth(180);
        cbMesVentas.setPrefWidth(180);
        cbMesVentas.setMaxWidth(180);
        List<YearMonth> meses = new ArrayList<>();
        try {
            meses.addAll(Contexto.reportes().mesesConComprobantes());
        } catch (RuntimeException ignorado) {
            // sin conexión: se deja solo el mes actual
        }
        if (!meses.contains(YearMonth.now())) {
            meses.add(0, YearMonth.now());
        }
        cbMesVentas.getItems().setAll(meses);
        cbMesVentas.setValue(meses.get(0));
        cbMesVentas.valueProperty().addListener((o, a, n) -> pintarMes());
        Button btnExpMes = new Button("Exportar a Excel (CSV)");
        btnExpMes.getStyleClass().add("gs-btn-primario");
        btnExpMes.setOnAction(e -> exportarMes());
        HBox filaMes = new HBox(12, etiqueta("Mes"), cbMesVentas, btnExpMes);
        filaMes.setAlignment(Pos.CENTER_LEFT);

        Node nota = crearCajaNota("Dónde se presenta:",
                "la declaración y el pago de impuestos se hacen en el portal de la SUNAT. Estos archivos son de apoyo para el contador.");

        card.getChildren().addAll(titulo, sub, new Separator(),
                sub1, filaDia, metricasDia, new Separator(),
                sub2, filaMes, metricasMes, nota);
        return card;
    }

    private void pintarDia() {
        metricasDia.getChildren().clear();
        try {
            ResumenComprobantes r = Contexto.reportes().resumenBoletasDia(dpFechaBoletas.getValue());
            Dinero[] partes = Dinero.de(r.totalEmitido()).separarIgv();
            metricasDia.getChildren().addAll(
                    metrica("Boletas emitidas", String.valueOf(r.emitidos())),
                    metrica("Anuladas", String.valueOf(r.anulados())),
                    metrica("Op. gravada", partes[0].toString()),
                    metrica("IGV (18 %)", partes[1].toString()),
                    metrica("Total", Dinero.de(r.totalEmitido()).toString()));
        } catch (RuntimeException e) {
            metricasDia.getChildren().add(error());
        }
    }

    private void pintarMes() {
        metricasMes.getChildren().clear();
        if (cbMesVentas.getValue() == null) {
            return;
        }
        try {
            ResumenComprobantes r = Contexto.reportes().resumenMes(cbMesVentas.getValue());
            metricasMes.getChildren().addAll(
                    metrica("Comprobantes", String.valueOf(r.comprobantes())),
                    metrica("Emitidos", String.valueOf(r.emitidos())),
                    metrica("Anulados", String.valueOf(r.anulados())),
                    metrica("Total emitido", Dinero.de(r.totalEmitido()).toString()));
        } catch (RuntimeException e) {
            metricasMes.getChildren().add(error());
        }
    }

    private static final String[] CABECERA_VENTAS =
            {"Fecha", "Tipo", "Comprobante", "Documento cliente", "Cliente", "Op. gravada", "IGV", "Total", "Estado"};

    private void exportarDia() {
        LocalDate dia = dpFechaBoletas.getValue();
        try {
            Csv.exportar(raiz, "sunat-resumen-boletas-" + dia.format(FMT_DIA) + ".csv", CABECERA_VENTAS,
                    Contexto.reportes().boletasDelDia(dia));
        } catch (RuntimeException e) {
            Csv.avisar(Alert.AlertType.ERROR, "No se pudo leer MySQL: " + e.getMessage());
        }
    }

    private void exportarMes() {
        YearMonth mes = cbMesVentas.getValue();
        try {
            Csv.exportar(raiz, "sunat-registro-ventas-" + mes + ".csv", CABECERA_VENTAS,
                    Contexto.reportes().registroVentasMes(mes));
        } catch (RuntimeException e) {
            Csv.avisar(Alert.AlertType.ERROR, "No se pudo leer MySQL: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ DIGEMID
    private Node construirTarjetaDigemid() {
        VBox card = new VBox(12);
        card.getStyleClass().add("gs-section-card");

        Label titulo = new Label("DIGEMID · Observatorio de precios");
        titulo.getStyleClass().add("gs-section-titulo");
        Label sub = new Label("Reporte mensual con el catálogo de medicamentos, su registro sanitario y su precio de venta.");
        sub.getStyleClass().add("gs-subtitulo");

        Button btnExportar = new Button("Exportar a Excel (CSV)");
        btnExportar.getStyleClass().add("gs-btn-primario");
        btnExportar.setOnAction(e -> {
            try {
                Csv.exportar(raiz, "digemid-precios-" + YearMonth.now() + ".csv",
                        new String[]{"Código", "Medicamento", "Concentración", "Presentación", "Principio activo",
                            "Registro sanitario", "Precio de venta"},
                        Contexto.reportes().preciosDigemid());
            } catch (RuntimeException ex) {
                Csv.avisar(Alert.AlertType.ERROR, "No se pudo leer MySQL: " + ex.getMessage());
            }
        });
        try {
            lblInfoDigemid.setText(Contexto.reportes().preciosDigemid().size() + " medicamentos en el catálogo");
        } catch (RuntimeException e) {
            lblInfoDigemid.setText("No se pudo leer el catálogo");
        }
        lblInfoDigemid.getStyleClass().add("gs-subtitulo");

        HBox fila = new HBox(12, btnExportar, lblInfoDigemid);
        fila.setAlignment(Pos.CENTER_LEFT);

        Node nota = crearCajaNota("Dónde se presenta:",
                "el archivo se sube en la plataforma de DIGEMID. El formato exacto de carga se confirma allí; este archivo es de apoyo.");

        card.getChildren().addAll(titulo, sub, fila, nota);
        return card;
    }

    // ------------------------------------------------------------------ Inventario
    private Node construirTarjetaInventario() {
        VBox card = new VBox(12);
        card.getStyleClass().add("gs-section-card");

        Label titulo = new Label("Inventario · Reportes internos");
        titulo.getStyleClass().add("gs-section-titulo");
        Label sub = new Label("Reportes de gestión de la botica. No se presentan a ninguna entidad.");
        sub.getStyleClass().add("gs-subtitulo");

        Button btnFaltantes = new Button("Medicamentos que faltan (Excel)");
        btnFaltantes.getStyleClass().add("gs-btn-primario");
        btnFaltantes.setOnAction(e -> {
            try {
                List<String[]> filas = new ArrayList<>();
                for (LineaReposicion l : Contexto.reposicion().listarAReponer()) {
                    filas.add(new String[]{l.getMedicamento(), String.valueOf(l.getStockActual()),
                        String.valueOf(l.getStockMinimo()), String.valueOf(l.getCantidadSugerida()),
                        l.getStockActual() <= 0 ? "Agotado" : "Stock bajo"});
                }
                Csv.exportar(raiz, "inventario-faltantes-" + LocalDate.now().format(FMT_DIA) + ".csv",
                        new String[]{"Medicamento", "Stock vigente", "Mínimo", "Cantidad sugerida", "Estado"}, filas);
            } catch (RuntimeException ex) {
                Csv.avisar(Alert.AlertType.ERROR, "No se pudo leer MySQL: " + ex.getMessage());
            }
        });

        Button btnLotes = new Button("Lotes y vencimientos (Excel)");
        btnLotes.getStyleClass().add("gs-btn-secundario");
        btnLotes.setOnAction(e -> {
            try {
                Csv.exportar(raiz, "inventario-lotes-" + LocalDate.now().format(FMT_DIA) + ".csv",
                        new String[]{"Medicamento", "Lote", "Vence", "Cantidad", "Estado"},
                        Contexto.reportes().lotesYVencimientos());
            } catch (RuntimeException ex) {
                Csv.avisar(Alert.AlertType.ERROR, "No se pudo leer MySQL: " + ex.getMessage());
            }
        });

        HBox fila = new HBox(12, btnFaltantes, btnLotes);
        fila.setAlignment(Pos.CENTER_LEFT);

        Node nota = crearCajaNota("Para qué sirve:",
                "decidir qué reponer y qué vigilar por vencimiento. Se usa solo dentro de la botica.");

        card.getChildren().addAll(titulo, sub, fila, nota);
        return card;
    }

    // ------------------------------------------------------------------ Apoyo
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

    private static Label etiqueta(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("gs-subtitulo");
        return l;
    }

    private static Label error() {
        Label l = new Label("No se pudo leer MySQL. Revisa la conexión.");
        l.setStyle("-fx-text-fill: #b3261e;");
        return l;
    }

    private VBox metrica(String etiqueta, String valor) {
        Label lblEt = new Label(etiqueta);
        lblEt.getStyleClass().add("gs-metric-etiqueta");
        Label lblVal = new Label(valor);
        lblVal.getStyleClass().add("gs-metric-valor");
        VBox box = new VBox(4, lblEt, lblVal);
        box.getStyleClass().add("gs-metric-card");
        box.setMinWidth(135);
        box.setPrefWidth(145);
        return box;
    }

    private HBox crearCajaNota(String negrita, String resto) {
        Label l1 = new Label(negrita);
        l1.getStyleClass().add("gs-nota-bold");
        Label l2 = new Label(resto);
        l2.getStyleClass().add("gs-nota-pie");
        l2.setWrapText(true);
        HBox.setHgrow(l2, Priority.ALWAYS);
        HBox box = new HBox(4, l1, l2);
        box.getStyleClass().add("gs-dashed-box");
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }
}
