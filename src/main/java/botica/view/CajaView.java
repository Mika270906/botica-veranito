package botica.view;

import botica.Contexto;
import botica.exception.AccesoDatosException;
import botica.model.contrato.IVendedor;
import botica.model.venta.Caja;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import botica.model.reporte.LineaReposicion;
import botica.model.reporte.LineaVencimiento;
import botica.model.reporte.ReporteCierre;

/** Gestión Caja: "Abrir caja y cerrar caja" (igual que el HTML), guardando en MySQL. */
public class CajaView {
    private static final int[] DEN = {100, 50, 20, 10};
    private static final int[] CANT_INICIAL = {1, 1, 2, 1};

    private final IVendedor usuario;
    private final Runnable alAbrir;       // caja abierta -> ir a Inicio
    private final Runnable alCambiar;     // abrió o cerró: actualizar el menú

    private final VBox raiz = new VBox();

    // Abrir
    private final VBox cardAbrir = new VBox();
    private final Label abrirSub = Ui.label("", "sub-caja");
    private final Label efInicial = Ui.label("", "caja-ef-valor");
    private final TextField[] cantidades = new TextField[DEN.length];
    private final Label[] importes = new Label[DEN.length];
    private final CheckBox chkFondo = new CheckBox("Fondo contado y verificado");
    private final Button btnAbrir = Ui.boton("Abrir caja", "btn-oscuro");

    // Cerrar
    private final VBox cardCerrar = new VBox();
    private final VBox cardReporte = new VBox(8);   // reporte que se muestra al cerrar caja
    private final Label cerrarSub = Ui.label("", "sub-caja");
    private final Label cFondo = Ui.label("", "b");
    private final Label cVentas = Ui.label("", "b");
    private final Label cEsperado = Ui.label("", "grande");
    private final TextField declarado = new TextField();
    private final Label cDif = Ui.label("Diferencia: —", "estado-box");
    private final Label cNota = Ui.label("", "nota-pago");
    private final TextField obs = new TextField();
    private final VBox campoObs;
    private final Button btnCerrar = Ui.boton("Guardar y cerrar caja", "btn-oscuro");
    private final Label error = Ui.label("", "nota-error");

    private Caja caja;
    private double ventasEfectivo;

    public CajaView(IVendedor usuario, Runnable alAbrir, Runnable alCambiar) {
        this.usuario = usuario;
        this.alAbrir = alAbrir;
        this.alCambiar = alCambiar;
        campoObs = Ui.campo("Observación (obligatoria)", obs);
        construir();
    }

    public Parent getRaiz() {
        return raiz;
    }

    /** ¿Tiene caja abierta en MySQL? */
    public static boolean hayCajaAbierta(IVendedor usuario) {
        try {
            return Contexto.caja().recuperarCajaAbierta(usuario) != null;
        } catch (AccesoDatosException e) {
            return false;
        }
    }

    private void construir() {
        raiz.getStyleClass().add("vista");
        Label h1 = Ui.label("Abrir caja y cerrar caja", "titulo-vista");
        HBox crumb = Ui.crumb("Abrir caja y cerrar caja", () -> { if (caja != null) alAbrir.run(); });
        VBox.setMargin(h1, new Insets(8, 0, 16, 0));

        construirAbrir();
        construirCerrar();
        HBox grid = new HBox(16, cardAbrir, cardCerrar);
        HBox.setHgrow(cardAbrir, Priority.ALWAYS);
        HBox.setHgrow(cardCerrar, Priority.ALWAYS);
        cardAbrir.setPrefWidth(560);
        cardCerrar.setPrefWidth(560);

        error.setWrapText(true);
        VBox.setMargin(error, new Insets(10, 0, 0, 0));
        cardReporte.getStyleClass().add("pago-card");
        cardReporte.setVisible(false);
        cardReporte.managedProperty().bind(cardReporte.visibleProperty());
        VBox.setMargin(cardReporte, new Insets(16, 0, 0, 0));
        raiz.getChildren().addAll(crumb, h1, grid, cardReporte, error);
    }

    private void construirAbrir() {
        cardAbrir.getStyleClass().add("pago-card");
        VBox ef = new VBox(2, Ui.label("Efectivo inicial", "small"), efInicial);
        ef.getStyleClass().add("caja-ef");

        GridPane tabla = new GridPane();
        tabla.getStyleClass().add("tabla");
        double[] pct = {40, 30, 30};
        String[] cab = {"Denominación", "Cantidad", "Importe"};
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(pct[i]);
            tabla.getColumnConstraints().add(cc);
            Label th = Ui.label(cab[i], "th");
            th.setMaxWidth(Double.MAX_VALUE);
            tabla.add(th, i, 0);
        }
        for (int i = 0; i < DEN.length; i++) {
            Label den = Ui.label(Ui.soles(DEN[i]), "td", "td-b");
            den.setMaxWidth(Double.MAX_VALUE);
            TextField t = new TextField(String.valueOf(CANT_INICIAL[i]));
            Ui.soloDigitos(t, 3);
            t.getStyleClass().add("den-input");
            t.textProperty().addListener((o, a, n) -> pintar());
            cantidades[i] = t;
            HBox celda = new HBox(t);
            celda.getStyleClass().add("td");
            celda.setAlignment(Pos.CENTER_LEFT);
            importes[i] = Ui.label("", "td");
            importes[i].setMaxWidth(Double.MAX_VALUE);
            tabla.add(den, 0, i + 1);
            tabla.add(celda, 1, i + 1);
            tabla.add(importes[i], 2, i + 1);
        }

        chkFondo.getStyleClass().add("check");
        chkFondo.selectedProperty().addListener((o, a, n) -> pintar());
        btnAbrir.setMaxWidth(Double.MAX_VALUE);
        btnAbrir.setOnAction(e -> abrir());

        VBox.setMargin(ef, new Insets(16, 0, 16, 0));
        VBox.setMargin(chkFondo, new Insets(16, 0, 0, 0));
        cardAbrir.getChildren().addAll(Ui.label("Abrir caja", "sec-tit"), abrirSub, ef, tabla, chkFondo, Ui.espacio(), btnAbrir);
        VBox.setMargin(btnAbrir, new Insets(24, 0, 0, 0));
    }

    private void construirCerrar() {
        cardCerrar.getStyleClass().add("pago-card");
        GridPane datos = new GridPane();
        datos.setHgap(16);
        datos.setVgap(20);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        datos.getColumnConstraints().addAll(c1, c2);
        datos.add(new VBox(2, Ui.label("Fondo inicial", "small"), cFondo), 0, 0);
        datos.add(new VBox(2, Ui.label("Ventas en efectivo", "small"), cVentas), 1, 0);
        datos.add(Ui.dato("Devoluciones", "– S/ 0.00", "b"), 0, 1);
        datos.add(Ui.dato("Retiros registrados", "– S/ 0.00", "b"), 1, 1);

        Ui.soloMonto(declarado);
        declarado.setPromptText("S/ 0.00");
        declarado.textProperty().addListener((o, a, n) -> pintar());
        obs.setPromptText("Describe la diferencia detectada");
        obs.textProperty().addListener((o, a, n) -> pintar());
        campoObs.managedProperty().bind(campoObs.visibleProperty());

        VBox esperado = new VBox(2, Ui.label("Efectivo esperado", "small"), cEsperado);
        VBox campoDecl = Ui.campo("Efectivo declarado", declarado);
        HBox fila = new HBox(16, esperado, campoDecl);
        HBox.setHgrow(esperado, Priority.ALWAYS);
        HBox.setHgrow(campoDecl, Priority.ALWAYS);
        esperado.setPrefWidth(250);
        campoDecl.setPrefWidth(250);

        cDif.setMaxWidth(240);
        btnCerrar.setMaxWidth(Double.MAX_VALUE);
        btnCerrar.setOnAction(e -> cerrar());

        Node sep = Ui.separador();
        VBox.setMargin(datos, new Insets(24, 0, 0, 0));
        VBox.setMargin(sep, new Insets(20, 0, 16, 0));
        VBox.setMargin(cDif, new Insets(18, 0, 0, 0));
        VBox.setMargin(cNota, new Insets(8, 0, 0, 0));
        VBox.setMargin(campoObs, new Insets(8, 0, 0, 0));
        VBox.setMargin(btnCerrar, new Insets(24, 0, 0, 0));
        cardCerrar.getChildren().addAll(Ui.label("Cerrar caja", "sec-tit"), cerrarSub, datos, sep, fila, cDif,
                cNota, campoObs, Ui.espacio(), btnCerrar);
    }

    /** Se llama al entrar a Gestión Caja. */
    public void mostrar() {
        cardReporte.setVisible(false);
        error.setText("");
        try {
            caja = Contexto.caja().recuperarCajaAbierta(usuario);
            ventasEfectivo = caja == null ? 0 : Contexto.caja().efectivoCobrado();
        } catch (AccesoDatosException e) {
            caja = null;
            error.setText("No se pudo leer la caja. Revisa que MySQL esté encendido.");
        }
        if (caja == null) {
            chkFondo.setSelected(false);
            declarado.clear();
            obs.clear();
        }
        pintar();
    }

    private double totalDenominaciones() {
        double tot = 0;
        for (int i = 0; i < DEN.length; i++) {
            tot += DEN[i] * entero(cantidades[i].getText());
        }
        return tot;
    }

    private void pintar() {
        boolean abierta = caja != null;
        String turno = abierta && caja.getFechaApertura() != null
                ? (caja.getFechaApertura().getHour() < 13 ? "mañana" : "tarde") : Ui.turno();

        // Abrir
        double tot = totalDenominaciones();
        for (int i = 0; i < DEN.length; i++) {
            importes[i].setText(Ui.soles(DEN[i] * entero(cantidades[i].getText())));
            cantidades[i].setDisable(abierta);
        }
        efInicial.setText(Ui.soles(abierta ? caja.getEfectivoInicial() : tot));
        abrirSub.setText("Caja 01 · Turno " + turno + " · " + Ui.hoy());
        cardAbrir.getStyleClass().remove("inactiva");
        if (abierta) {
            cardAbrir.getStyleClass().add("inactiva");
        }
        chkFondo.setDisable(abierta);
        btnAbrir.setDisable(abierta || !chkFondo.isSelected() || tot <= 0);

        // Cerrar
        cardCerrar.getStyleClass().remove("inactiva");
        if (!abierta) {
            cardCerrar.getStyleClass().add("inactiva");
        }
        cerrarSub.setText(abierta ? "Caja 01 · Turno " + turno + " · " + Ui.hoy() : "Caja cerrada");
        double fondo = abierta ? caja.getEfectivoInicial() : 0;
        double ventas = abierta ? ventasEfectivo : 0;
        double esperado = Ui.r2(fondo + ventas);
        cFondo.setText(Ui.soles(fondo));
        cVentas.setText(Ui.soles(ventas));
        cEsperado.setText(Ui.soles(esperado));
        declarado.setDisable(!abierta);
        obs.setDisable(!abierta);

        double d = Ui.leer(declarado.getText());
        boolean tiene = abierta && !Double.isNaN(d);
        double diff = tiene ? Ui.r2(d - esperado) : 0;
        cDif.setText(tiene ? "Diferencia: " + (diff > 0 ? "+" : "") + Ui.soles(diff) : "Diferencia: —");
        cDif.getStyleClass().removeAll("ok", "mal");
        if (tiene) {
            cDif.getStyleClass().add(diff == 0 ? "ok" : "mal");
        }
        cNota.setText(!tiene ? "" : (diff < 0 ? "Faltante de efectivo. Requiere observación."
                : (diff > 0 ? "Sobrante de efectivo. Requiere observación." : "Sin diferencia.")));
        campoObs.setVisible(tiene && diff != 0);
        btnCerrar.setDisable(!(tiene && (diff == 0 || !obs.getText().isBlank())));
    }

    private void abrir() {
        try {
            Contexto.caja().abrirCaja(usuario, totalDenominaciones());
            alCambiar.run();
            alAbrir.run();
        } catch (AccesoDatosException e) {
            error.setText("No se pudo abrir la caja. Revisa que MySQL esté encendido.");
        } catch (RuntimeException e) {
            error.setText(e.getMessage());
        }
    }

    private void cerrar() {
        try {
            String o = obs.getText().isBlank() ? null : obs.getText().trim();
            Contexto.caja().cerrarCaja(Ui.leer(declarado.getText()), o);
            caja = null;
            chkFondo.setSelected(false);
            declarado.clear();
            obs.clear();
            alCambiar.run();
            pintar();
            mostrarReporteCierre();
        } catch (AccesoDatosException e) {
            error.setText("No se pudo cerrar la caja. Revisa que MySQL esté encendido.");
        } catch (RuntimeException e) {
            error.setText(e.getMessage());
        }
    }

    // Al cerrar caja se muestra qué hay que reponer (stock mínimo o agotado) y qué vence, con el stock real
    private void mostrarReporteCierre() {
        cardReporte.getChildren().clear();
        try {
            ReporteCierre r = Contexto.caja().generarReporteCierre();
            cardReporte.getChildren().add(Ui.label("Reporte de cierre · " + Ui.hoy(), "sec-tit"));
            if (r.estaVacio()) {
                cardReporte.getChildren().add(Ui.label("Sin novedades: no hay medicamentos en el mínimo, agotados ni por vencer.", "nota-pago"));
            }
            if (!r.getAReponer().isEmpty()) {
                cardReporte.getChildren().add(Ui.label("A reponer (en el stock mínimo o agotados)", "b"));
                for (LineaReposicion l : r.getAReponer()) {
                    String estado = l.getStockActual() == 0 ? "AGOTADO" : "quedan " + l.getStockActual() + " u.";
                    cardReporte.getChildren().add(Ui.label(l.getMedicamento() + " · " + estado + " · mínimo "
                            + l.getStockMinimo() + " · cantidad sugerida " + l.getCantidadSugerida(), "nota-pago"));
                }
            }
            agregarVencimientos("Próximos a vencer", r.getPorVencer());
            agregarVencimientos("Vencidos con stock (pendientes de baja)", r.getVencidos());
            cardReporte.setVisible(true);
        } catch (RuntimeException e) {
            cardReporte.setVisible(false);
        }
    }

    private void agregarVencimientos(String titulo, java.util.List<LineaVencimiento> lineas) {
        if (lineas.isEmpty()) {
            return;
        }
        Label t = Ui.label(titulo, "b");
        VBox.setMargin(t, new Insets(8, 0, 0, 0));
        cardReporte.getChildren().add(t);
        for (LineaVencimiento l : lineas) {
            cardReporte.getChildren().add(Ui.label(l.getMedicamento() + " · lote " + l.getLote() + " · vence "
                    + l.getFechaVencimiento().format(Ui.FECHA) + " · " + l.getCantidad() + " u.", "nota-pago"));
        }
    }

    private static int entero(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
