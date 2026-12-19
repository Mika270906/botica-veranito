package botica.view;

import botica.util.Dinero;
import botica.Contexto;
import botica.model.reporte.DatosComprobante;
import botica.model.reporte.LineaComprobante;
import botica.util.DatosNegocio;
import botica.util.NumeroALetras;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;

/** Ventana "Comprobante" con el diseño exacto del ticket de Botica Veranito (boleta B001 y factura F001). */
final class ComprobanteDoc {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ComprobanteDoc() {
    }

    /** Arma la ventana; "alCerrar" decide a dónde volver. */
    static Node crear(int idVenta, Runnable alCerrar) {
        return crear(idVenta, alCerrar, -1);
    }

    /** pagoCon = lo que entregó el cliente en efectivo; si es menor que cero se usa el total. */
    static Node crear(int idVenta, Runnable alCerrar, double pagoCon) {
        DatosComprobante d;
        String error = null;
        try {
            d = Contexto.comprobante().datos(idVenta);
        } catch (RuntimeException e) {
            d = null;
            Throwable causa = e.getCause() != null ? e.getCause() : e;
            error = causa.getMessage() == null ? e.getMessage() : causa.getMessage();
        }

        Button x = Ui.boton("Cerrar", "rl-btn", "peq");
        x.setOnAction(e -> alCerrar.run());
        HBox cab = new HBox(Ui.label("Comprobante", "rp-modal-h2"), Ui.espacio(), x);
        cab.setAlignment(Pos.CENTER_LEFT);
        cab.getStyleClass().add("rp-modal-cab");

        VBox doc = new VBox(12);
        doc.getStyleClass().add("cp-doc");
        if (d == null) {
            Label aviso = Ui.label(error == null
                    ? "La venta " + idVenta + " no tiene boleta ni factura emitida."
                    : "No se pudo leer el comprobante de la venta " + idVenta + ": " + error, "nota-pago");
            aviso.setWrapText(true);
            doc.getChildren().add(aviso);
        } else {
            llenar(doc, d, pagoCon);
        }

        Button imprimir = Ui.boton("Imprimir", "rl-btn", "osc");
        imprimir.setOnAction(e -> imprimir(doc));
        Button cerrar = Ui.boton("Cerrar", "rl-btn");
        cerrar.setOnAction(e -> alCerrar.run());
        HBox fila = new HBox(10, imprimir, cerrar);

        ScrollPane sp = new ScrollPane(doc);
        sp.setFitToWidth(true);
        sp.setPrefViewportHeight(470);
        sp.getStyleClass().add("sin-fondo");

        VBox modal = new VBox(14, cab, sp, fila);
        modal.getStyleClass().add("rp-modal");
        modal.setPrefWidth(640);
        modal.setMaxWidth(640);
        return modal;
    }

    // Comprobante con el formato exacto de Botica Veranito (B001-000001 para Boleta, F001-000001 para Factura)
    private static void llenar(VBox doc, DatosComprobante d, double pagoCon) {
        boolean anulada = "Anulada".equalsIgnoreCase(d.getEstadoVenta());
        boolean factura = "FACTURA".equalsIgnoreCase(d.getTipo());
        doc.setAlignment(Pos.TOP_CENTER);

        VBox t = new VBox(3);
        t.getStyleClass().add("tk");
        t.setPrefWidth(360);
        t.setMaxWidth(360);

        if (anulada) {
            t.getChildren().add(centrado("*** ANULADO ***", "tk-anulado"));
        }

        // Logo superior centrado (logo_bn.png ya contiene el isotipo + el nombre de la botica)
        java.net.URL urlLogo = ComprobanteDoc.class.getResource("/botica/img/logo_bn.png");
        if (urlLogo != null) {
            ImageView logo = new ImageView(new Image(urlLogo.toExternalForm(), 230, 62, true, true));
            VBox cajaLogo = new VBox(logo);
            cajaLogo.setAlignment(Pos.CENTER);
            VBox.setMargin(cajaLogo, new javafx.geometry.Insets(0, 0, 4, 0));
            t.getChildren().add(cajaLogo);
        } else {
            t.getChildren().add(centrado("Botica Veranito", "tk-nombre"));
        }

        // Datos de empresa y local
        t.getChildren().addAll(
                centrado(DatosNegocio.NOMBRE_COMERCIAL, "tk-c"),
                centrado(DatosNegocio.RAZON_SOCIAL, "tk-c"),
                centrado(DatosNegocio.DIRECCION, "tk-c"),
                centrado("RUC: " + DatosNegocio.RUC, "tk-c"),
                separador());

        // Bloque Fecha, Hora, Vendedor, Cliente y Puntos alineado en dos columnas como el ticket físico
        String fecha = d.getFecha() == null ? "-" : d.getFecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String hora = d.getFecha() == null ? "-" : d.getFecha().format(DateTimeFormatter.ofPattern("HH:mm"));
        HBox valorFechaHora = new HBox(12,
                Ui.label(fecha, "tk-b"),
                Ui.label("HORA : " + hora, "tk-f"));
        t.getChildren().add(datoColumna("FECHA :", valorFechaHora));

        t.getChildren().add(dato("VENDEDOR :", d.getVendedor()));
        boolean hayCliente = d.getCliente() != null && !d.getCliente().isBlank();
        if (factura) {
            t.getChildren().add(dato("RAZÓN SOCIAL :", hayCliente ? d.getCliente().trim() : "-"));
            t.getChildren().add(dato("RUC :", d.getNroDocumento() == null ? "-" : d.getNroDocumento()));
            if (d.getDireccion() != null && !d.getDireccion().isBlank()) {
                t.getChildren().add(dato("DIRECCIÓN :", d.getDireccion().trim()));
            }
        } else {
            t.getChildren().add(dato("CLIENTE :", hayCliente ? d.getCliente().trim() : "CLIENTE VARIOS"));
            if (hayCliente && d.getNroDocumento() != null) {
                t.getChildren().add(dato(d.getTipoDocumento().toUpperCase() + " :", d.getNroDocumento()));
            }
            String puntos = d.getPuntos() != null ? String.valueOf(d.getPuntos()) : "0";
            t.getChildren().add(dato("PUNTOS ACUMULADOS\nHASTA LA FECHA :", puntos));
        }

        // Serie SUNAT: B001-000001 para Boleta y F001-000001 para Factura
        String serie = (d.getSerie() != null && !d.getSerie().isBlank())
                ? d.getSerie().trim().toUpperCase()
                : (factura ? "F001" : "B001");
        String correlativo = String.format("%s-%06d", serie, d.getNumero());

        t.getChildren().addAll(
                separador(),
                centrado((factura ? "Factura Electrónica - " : "Boleta de Venta Electrónica - ") + correlativo, "tk-titulo"));

        // Tabla de detalle: Cant | Descripcion | Marca | P.UNit | S.Total
        GridPane tabla = new GridPane();
        tabla.setHgap(4);
        tabla.setVgap(2);
        double[] pct = {9, 36, 22, 16, 17};
        String[] cabT = {"Cant", "Descripcion", "Marca", "P.UNit", "S.Total"};
        for (int i = 0; i < 5; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(pct[i]);
            tabla.getColumnConstraints().add(cc);
            Label th = Ui.label(cabT[i], "tk-th");
            th.setMaxWidth(Double.MAX_VALUE);
            th.setAlignment(i >= 3 ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
            tabla.add(th, i, 0);
        }
        int f = 1;
        for (LineaComprobante l : d.getLineas()) {
            String[] v = {
                String.valueOf(l.getCantidad()),
                l.getDescripcion(),
                l.getMarca() == null ? "" : l.getMarca(),
                dos(l.getPrecioUnitario()),
                dos(l.getSubtotal())
            };
            for (int i = 0; i < 5; i++) {
                Label td = Ui.label(v[i], "tk-td");
                td.setMaxWidth(Double.MAX_VALUE);
                td.setWrapText(i == 1 || i == 2);
                td.setAlignment(i >= 3 ? Pos.CENTER_RIGHT : Pos.TOP_LEFT);
                tabla.add(td, i, f);
            }
            f++;
        }
        t.getChildren().addAll(tabla, separador());

        // Totales (GRAVADA, INAFECTO, IGV, TOTAL) alineados en bloque derecho como en la foto
        Dinero[] partes = Dinero.de(d.getTotal()).separarIgv();
        double gravada = partes[0].aDouble();
        double igv = partes[1].aDouble();
        t.getChildren().addAll(
                total("GRAVADA:", dos(gravada), false),
                total("INAFECTO:", "0.00", false),
                total("IGV:", dos(igv), false),
                total("TOTAL:", "S/ " + dos(d.getTotal()), true),
                separador());

        // Importe en letras (sin duplicar "SON:"), Pagó con y Vuelto
        String textoLetras = NumeroALetras.convertir(d.getTotal());
        if (!textoLetras.toUpperCase().startsWith("SON:")) {
            textoLetras = "SON: " + textoLetras;
        }
        Label son = Ui.label(textoLetras, "tk-f");
        son.setWrapText(true);
        double pago = pagoCon >= 0 ? pagoCon : d.getTotal();
        double vuelto = Math.max(0, pago - d.getTotal());
        t.getChildren().addAll(
                son,
                datoPago("PAGÓ con:", "S/ " + dos(pago)),
                datoPago("VUELTO:", "S/ " + dos(vuelto)),
                separador(),
                centrado("NO SE ACEPTAN CAMBIOS NI DEVOLUCION\nDE MERCADERIA", "tk-b"),
                centrado("Consultar comprobantes en :", "tk-c"),
                centrado("boticaveranito.example/comprobantes", "tk-c"),
                centrado("N. I. -0000000", "tk-c"));

        // Código QR inferior centrado
        Label qr = Ui.label("QR", "cp-qr");
        qr.setMinSize(96, 96);
        qr.setMaxSize(96, 96);
        qr.setAlignment(Pos.CENTER);
        VBox cajaQr = new VBox(qr);
        cajaQr.setAlignment(Pos.CENTER);
        VBox.setMargin(cajaQr, new javafx.geometry.Insets(6, 0, 0, 0));
        t.getChildren().add(cajaQr);

        doc.getChildren().add(t);
        doc.getChildren().add(Ui.envolver(Ui.label("Muestra del formato del prototipo: sin validez tributaria, no fue enviado a la SUNAT.", "cp-nota")));
    }

    private static String dos(double x) {
        return String.format(Locale.US, "%.2f", x);
    }

    private static Label centrado(String texto, String clase) {
        Label l = Ui.label(texto, clase);
        l.setWrapText(true);
        l.setMaxWidth(Double.MAX_VALUE);
        l.setAlignment(Pos.CENTER);
        l.setTextAlignment(TextAlignment.CENTER);
        return l;
    }

    private static Region separador() {
        Region r = new Region();
        r.getStyleClass().add("tk-sep");
        return r;
    }

    private static HBox dato(String etiqueta, String valor) {
        Label b = Ui.label(valor == null ? "-" : valor, "tk-b");
        b.setWrapText(true);
        return datoColumna(etiqueta, b);
    }

    private static HBox datoColumna(String etiqueta, Node contenido) {
        Label a = Ui.label(etiqueta, "tk-f");
        a.setMinWidth(135);
        a.setPrefWidth(135);
        a.setMaxWidth(135);
        HBox h = new HBox(4, a, contenido);
        h.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(contenido, Priority.ALWAYS);
        return h;
    }

    private static HBox datoPago(String etiqueta, String valor) {
        Label a = Ui.label(etiqueta, "tk-f");
        a.setMinWidth(95);
        a.setPrefWidth(95);
        Label b = Ui.label(valor, "tk-b");
        HBox h = new HBox(6, a, b);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    private static HBox total(String etiqueta, String monto, boolean fuerte) {
        Label a = Ui.label(etiqueta, fuerte ? "tk-total" : "tk-f");
        a.setMinWidth(85);
        a.setPrefWidth(85);
        a.setAlignment(Pos.CENTER_LEFT);
        Label b = Ui.label(monto, fuerte ? "tk-total" : "tk-f");
        b.setMinWidth(80);
        b.setPrefWidth(80);
        b.setAlignment(Pos.CENTER_RIGHT);
        HBox h = new HBox(10, a, b);
        h.setAlignment(Pos.CENTER_RIGHT);
        return h;
    }

    private static HBox fila(String a, String b, boolean total) {
        HBox h = new HBox(Ui.label(a, total ? "cp-total" : "cp-tot"), Ui.espacio(), Ui.label(b, total ? "cp-total" : "cp-tot-b"));
        if (total) {
            h.getStyleClass().add("cp-total-fila");
        }
        return h;
    }

    private static void imprimir(Node doc) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job != null && job.showPrintDialog(doc.getScene() == null ? null : doc.getScene().getWindow())) {
            if (job.printPage(doc)) {
                job.endJob();
            }
        }
    }
}