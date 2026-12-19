package botica.view;

import botica.Contexto;
import botica.exception.AccesoDatosException;
import botica.model.persona.Quimico;
import botica.model.reporte.QuimicoTurno;
import botica.model.reporte.VentaDerivada;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Ventas con controlados que el Técnico o el Administrador derivaron al Químico.
 * Solo las ve el Químico que está de turno (marcó su entrada hoy y aún no marcó su salida).
 * El Químico revisa la receta, registra al médico y la valida (la receta queda retenida) o la rechaza.
 * Si la valida, quien derivó la venta la cobra desde su catálogo.
 */
public class VentasControladasView {

    private static final DateTimeFormatter FH = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Quimico quimico;
    private final Navegador navegador;

    private final VBox raiz = new VBox(16);
    private final VBox cuerpo = new VBox(16);
    private List<VentaDerivada> derivadas = new ArrayList<>();
    private VBox listaBox;
    private VBox detalle;
    private Label lblLista;
    private int idSeleccionada = 0;
    private int pestana = 0; // 0 por atender, 1 por cobrar, 2 historial
    private int paginaHist = 0;

    public VentasControladasView(Quimico quimico, Navegador navegador) {
        this.quimico = quimico;
        this.navegador = navegador;
        raiz.getStyleClass().add("vc-root");
        raiz.setPadding(new Insets(22, 26, 26, 26));
        cargarHojaCss();
        raiz.getChildren().addAll(cabecera(), cuerpo);
        recargar();
    }

    public Parent getRaiz() {
        return raiz;
    }

    private void cargarHojaCss() {
        var url = getClass().getResource("/ventas-controladas.css");
        if (url != null && !raiz.getStylesheets().contains(url.toExternalForm())) {
            raiz.getStylesheets().add(url.toExternalForm());
        }
    }

    private Node cabecera() {
        Label titulo = new Label("Ventas con medicamentos controlados");
        titulo.getStyleClass().add("vc-titulo");
        Label sub = new Label("Revisa la receta, valídala y cobra la venta en tu caja. "
                + "Si la receta no es válida, recházala con el motivo.");
        sub.getStyleClass().add("vc-subtitulo");
        sub.setWrapText(true);
        VBox izq = new VBox(4, titulo, sub);
        HBox.setHgrow(izq, Priority.ALWAYS);

        Label rol = new Label(quimico == null ? "Químico Farmacéutico" : quimico.getCargo());
        rol.getStyleClass().add("vc-rol");
        rol.setMinWidth(Region.USE_PREF_SIZE);
        VBox der = new VBox(8, rol);
        der.setAlignment(Pos.TOP_RIGHT);

        HBox fila = new HBox(16, izq, der);
        fila.setAlignment(Pos.TOP_LEFT);
        return fila;
    }

    private Button botonActualizar() {
        Button b = Ui.boton("Actualizar", "av-btn", "av-oscuro");
        b.setOnAction(e -> recargar());
        return b;
    }

    /** Vuelve a leer la lista (también se usa después de validar o rechazar). */
    private void recargar() {
        cuerpo.getChildren().clear();
        boolean enTurno;
        int nPorCobrar = 0;
        try {
            nPorCobrar = Contexto.derivacion().listarPorCobrar().size();
        } catch (RuntimeException e) {
            nPorCobrar = 0;
        }
        try {
            enTurno = Contexto.derivacion().usuarioEnTurno();
            derivadas = enTurno ? Contexto.derivacion().listarParaQuimico() : List.of();
        } catch (AccesoDatosException e) {
            cuerpo.getChildren().add(tarjetaEstado("No se pudieron cargar las ventas derivadas",
                    e.getMessage() + ". Revisa que MySQL esté encendido y que existan las vistas "
                    + "v_ventas_derivadas y v_quimicos_en_turno."));
            return;
        }
        if (!enTurno) {
            cuerpo.getChildren().add(tarjetaEstado("No estás de turno",
                    "Marca tu asistencia (Cuenta → Asistencia) para atender las ventas derivadas. "
                    + "Solo el Químico que marcó su entrada y aún no marcó su salida las ve."));
            HBox filaActualizar = new HBox(Ui.espacio(), botonActualizar());
            cuerpo.getChildren().add(0, filaActualizar);
            cuerpo.getChildren().add(tarjetaPorCobrar());
            return;
        }
        Button tabAtender = Ui.boton("Por atender (" + derivadas.size() + ")", "cor-op");
        Button tabCobrar = Ui.boton("Por cobrar (" + nPorCobrar + ")", "cor-op");
        Button tabHist = Ui.boton("Historial", "cor-op");
        (pestana == 1 ? tabCobrar : pestana == 2 ? tabHist : tabAtender).getStyleClass().add("sel");
        tabAtender.setOnAction(e -> { pestana = 0; recargar(); });
        tabCobrar.setOnAction(e -> { pestana = 1; recargar(); });
        tabHist.setOnAction(e -> { pestana = 2; paginaHist = 0; recargar(); });
        HBox tabs = new HBox(8, tabAtender, tabCobrar, tabHist, Ui.espacio(), botonActualizar());
        tabs.setAlignment(Pos.CENTER_LEFT);
        cuerpo.getChildren().add(tabs);
        if (pestana == 1) {
            cuerpo.getChildren().add(tarjetaPorCobrar());
            return;
        }
        if (pestana == 2) {
            cuerpo.getChildren().add(tarjetaHistorial());
            return;
        }
        if (derivadas.isEmpty()) {
            VBox vacio = new VBox(8);
            vacio.getStyleClass().add("vc-card");
            Label t = new Label("No hay ventas por atender");
            t.getStyleClass().add("vc-card-titulo");
            Label m = new Label("Cuando un Técnico derive una venta con medicamentos controlados aparecerá aquí.");
            m.getStyleClass().add("vc-texto-vacio");
            vacio.getChildren().addAll(t, m);
            cuerpo.getChildren().add(vacio);
            return;
        }
        cuerpo.getChildren().add(bloquePrincipal());
        VentaDerivada sel = null;
        for (VentaDerivada v : derivadas) {
            if (v.idVenta() == idSeleccionada) {
                sel = v;
            }
        }
        if (sel == null && !derivadas.isEmpty()) {
            sel = derivadas.get(0);
        }
        if (sel != null) {
            seleccionar(sel);
        }
    }

    /** Ventas que ya autorizaste: el cliente pasa a tu caja y las cobras tú. */
    private Node tarjetaPorCobrar() {
        List<VentaDerivada> lista;
        try {
            lista = Contexto.derivacion().listarPorCobrar();
        } catch (RuntimeException e) {
            lista = List.of();
        }
        VBox card = new VBox(10);
        card.getStyleClass().add("vc-card");
        Label titulo = new Label("Por cobrar en tu caja (" + lista.size() + ")");
        titulo.getStyleClass().add("vc-card-titulo");
        card.getChildren().add(titulo);
        if (lista.isEmpty()) {
            Label vacio = new Label("Las ventas que autorices aparecerán aquí para cobrarlas.");
            vacio.getStyleClass().add("vc-texto-vacio");
            card.getChildren().add(vacio);
            return card;
        }
        for (VentaDerivada v : lista) {
            Label cab = new Label(codigo(v) + " · " + v.fecha().format(FH) + " · " + nvl(v.cliente()));
            cab.setStyle("-fx-font-weight: bold;");
            Label prods = new Label(v.resumen() + " · " + Ui.soles(v.total()));
            prods.setWrapText(true);
            VBox info = new VBox(3, cab, prods);
            HBox.setHgrow(info, Priority.ALWAYS);
            Button cobrar = new Button("Cobrar");
            cobrar.getStyleClass().add("vc-btn-primario");
            cobrar.setOnAction(e -> navegador.cobrarDerivada(v));
            Button ver = new Button("Ver medicamentos");
            ver.getStyleClass().add("vc-btn-secundario");
            ver.setOnAction(e -> navegador.irVista("consultar"));
            HBox fila = new HBox(12, info, ver, cobrar);
            fila.setAlignment(Pos.CENTER_LEFT);
            fila.setPadding(new Insets(10));
            fila.setStyle("-fx-background-color: #f3f5f4; -fx-background-radius: 10;");
            card.getChildren().add(fila);
        }
        return card;
    }

    /** Ventas ya cobradas o rechazadas, 5 por página. */
    private Node tarjetaHistorial() {
        List<VentaDerivada> lista;
        try {
            lista = Contexto.derivacion().listarHistorial();
        } catch (RuntimeException e) {
            lista = List.of();
        }
        VBox card = new VBox(10);
        card.getStyleClass().add("vc-card");
        Label titulo = new Label("Historial (" + lista.size() + ")");
        titulo.getStyleClass().add("vc-card-titulo");
        card.getChildren().add(titulo);
        if (lista.isEmpty()) {
            Label vacio = new Label("Aquí verás las ventas controladas ya cobradas o rechazadas.");
            vacio.getStyleClass().add("vc-texto-vacio");
            card.getChildren().add(vacio);
            return card;
        }
        int porPag = 5;
        int paginas = Math.max(1, (int) Math.ceil(lista.size() / (double) porPag));
        paginaHist = Math.max(0, Math.min(paginaHist, paginas - 1));
        int ini = paginaHist * porPag;
        int fin = Math.min(lista.size(), ini + porPag);
        for (VentaDerivada v : lista.subList(ini, fin)) {
            boolean rech = "Rechazada".equalsIgnoreCase(v.estado());
            Label cab = new Label(codigo(v) + " · " + v.fecha().format(FH) + " · " + nvl(v.cliente()));
            cab.setStyle("-fx-font-weight: bold;");
            Label prods = new Label(v.resumen() + " · " + Ui.soles(v.total()));
            prods.setWrapText(true);
            VBox info = new VBox(3, cab, prods);
            HBox.setHgrow(info, Priority.ALWAYS);
            Label est = new Label(rech ? "Rechazada" : "Cobrada");
            est.setStyle(rech ? "-fx-text-fill: #b3261e; -fx-font-weight: bold;"
                    : "-fx-text-fill: #2f5241; -fx-font-weight: bold;");
            HBox fila = new HBox(12, info, est);
            fila.setAlignment(Pos.CENTER_LEFT);
            fila.setPadding(new Insets(10));
            fila.setStyle("-fx-background-color: #f3f5f4; -fx-background-radius: 10;");
            card.getChildren().add(fila);
        }
        Label info = new Label("Mostrando " + (ini + 1) + "–" + fin + " de " + lista.size()
                + " · Página " + (paginaHist + 1) + " de " + paginas);
        Button ant = Ui.boton("Anterior", "cp-btn", "cp-pg");
        ant.setDisable(paginaHist == 0);
        ant.setOnAction(e -> { paginaHist--; recargar(); });
        Button sig = Ui.boton("Siguiente", "cp-btn", "cp-pg");
        sig.setDisable(paginaHist >= paginas - 1);
        sig.setOnAction(e -> { paginaHist++; recargar(); });
        HBox pie = new HBox(8, info, Ui.espacio(), ant, sig);
        pie.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().add(pie);
        return card;
    }

    private Node bloquePrincipal() {
        VBox tarjetaLista = new VBox(12);
        tarjetaLista.getStyleClass().add("vc-card");
        tarjetaLista.setMinWidth(340);
        tarjetaLista.setPrefWidth(360);
        tarjetaLista.setMaxWidth(380);
        lblLista = new Label("Ventas derivadas (" + derivadas.size() + ")");
        lblLista.getStyleClass().add("vc-card-titulo");
        listaBox = new VBox(10);
        if (derivadas.isEmpty()) {
            Label vacio = new Label("No hay ventas derivadas por atender.");
            vacio.getStyleClass().add("vc-texto-vacio");
            vacio.setWrapText(true);
            listaBox.getChildren().add(vacio);
        }
        for (VentaDerivada v : derivadas) {
            listaBox.getChildren().add(item(v));
        }
        ScrollPane sp = new ScrollPane(listaBox);
        sp.setFitToWidth(true);
        sp.setPrefViewportHeight(300);
        sp.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        tarjetaLista.getChildren().addAll(lblLista, sp);

        detalle = new VBox(14);
        detalle.getStyleClass().add("vc-card");
        HBox.setHgrow(detalle, Priority.ALWAYS);
        detalle.setMaxWidth(Double.MAX_VALUE);
        Label t = new Label("Detalle de la venta");
        t.getStyleClass().add("vc-card-titulo");
        Label v = new Label(derivadas.isEmpty() ? "Cuando un Técnico derive una venta aparecerá aquí."
                : "Selecciona una venta de la lista.");
        v.getStyleClass().add("vc-texto-vacio");
        detalle.getChildren().addAll(t, v);

        HBox fila = new HBox(16, tarjetaLista, detalle);
        fila.setAlignment(Pos.TOP_LEFT);
        return fila;
    }

    private Node item(VentaDerivada v) {
        VBox item = new VBox(3);
        item.getStyleClass().add("vc-derivada-item");
        item.setUserData(v.idVenta());
        Label cab = new Label(codigo(v) + " · " + nvl(v.cliente()));
        cab.getStyleClass().add("vc-derivada-cab");
        Label desc = new Label(v.resumen() + " · " + Ui.soles(v.total()));
        desc.getStyleClass().add("vc-derivada-desc");
        desc.setWrapText(true);
        Label por = new Label("Derivada por " + nvl(v.derivadaPor()) + " · " + v.fecha().format(FH));
        por.getStyleClass().add("vc-derivada-desc");
        item.getChildren().addAll(cab, desc, por);
        item.setOnMouseClicked(e -> seleccionar(v));
        return item;
    }

    private void seleccionar(VentaDerivada v) {
        idSeleccionada = v.idVenta();
        for (Node n : listaBox.getChildren()) {
            n.getStyleClass().remove("vc-derivada-seleccionada");
            if (Integer.valueOf(v.idVenta()).equals(n.getUserData())) {
                n.getStyleClass().add("vc-derivada-seleccionada");
            }
        }
        detalle.getChildren().clear();

        Label titulo = new Label("Venta " + codigo(v));
        titulo.getStyleClass().add("vc-venta-titulo");

        GridPane datos = new GridPane();
        datos.setHgap(24);
        datos.setVgap(12);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(33.3);
            datos.getColumnConstraints().add(c);
        }
        datos.add(dato("Paciente", nvl(v.cliente())), 0, 0);
        datos.add(dato("Documento", nvl(v.documentoCliente())), 1, 0);
        datos.add(dato("Derivada por", nvl(v.derivadaPor()) + " (" + nvl(v.cargoDerivador()) + ")"), 2, 0);
        datos.add(dato("Fecha", v.fecha().format(FH)), 0, 1);
        datos.add(dato("Unidades", String.valueOf(v.unidades())), 1, 1);
        datos.add(dato("Total", Ui.soles(v.total())), 2, 1);

        // Datos de la receta (CU16)
        TextField medico = new TextField();
        medico.setPromptText("Ej. Dr. Julio Ramos");
        TextField cmp = new TextField();
        cmp.setPromptText("Ej. 48213");
        Ui.soloDigitos(cmp, 6);
        DatePicker fecha = new DatePicker(LocalDate.now());
        fecha.setMaxWidth(Double.MAX_VALUE);
        TextArea indicaciones = new TextArea();
        indicaciones.setPromptText("Dosis e indicaciones. Ej. 1 tableta cada noche");
        indicaciones.setPrefRowCount(2);
        indicaciones.setWrapText(true);
        CheckBox firma = new CheckBox("La receta tiene firma y sello del médico");
        firma.getStyleClass().add("vc-checkbox");
        for (TextField t : new TextField[]{medico, cmp}) {
            t.getStyleClass().add("vc-input");
        }

        GridPane receta = new GridPane();
        receta.setHgap(16);
        receta.setVgap(10);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(33.3);
            receta.getColumnConstraints().add(c);
        }
        receta.add(campo("Nombre del médico", medico), 0, 0);
        receta.add(campo("N° de colegiatura (CMP)", cmp), 1, 0);
        receta.add(campo("Fecha de emisión de la receta", fecha), 2, 0);
        receta.add(campo("Indicaciones / dosis", indicaciones), 0, 1, 3, 1);
        receta.add(firma, 0, 2, 3, 1);

        Label error = new Label();
        error.setStyle("-fx-text-fill: #b3261e;");
        error.setWrapText(true);

        Button rechazar = new Button("Rechazar receta");
        rechazar.getStyleClass().add("vc-btn-secundario");
        rechazar.setOnAction(e -> pedirMotivo().ifPresent(motivo -> {
            try {
                Contexto.derivacion().rechazar(v.idVenta(), motivo);
                Aviso.mostrar(rechazar, "Venta " + codigo(v) + " rechazada. Quien la derivó verá el aviso.",
                        Aviso.Tipo.ALERTA);
                idSeleccionada = 0;
                recargar();
            } catch (RuntimeException ex) {
                error.setText(ex.getMessage());
            }
        }));
        Button validar = new Button("Validar receta y autorizar");
        validar.getStyleClass().add("vc-btn-primario");
        validar.setOnAction(e -> {
            error.setText("");
            try {
                var r = Contexto.derivacion().autorizar(v.idVenta(), medico.getText(), cmp.getText(),
                        fecha.getValue(), firma.isSelected(), indicaciones.getText());
                Aviso.mostrar(validar, "Receta R-" + String.format("%04d", r.getIdReceta())
                        + " retenida. El cliente debe pasar a tu caja: cóbrala en \"Por cobrar\".", Aviso.Tipo.OK);
                idSeleccionada = 0;
                recargar();
            } catch (AccesoDatosException ex) {
                error.setText("No se pudo guardar: " + ex.getMessage());
            } catch (RuntimeException ex) {
                error.setText(ex.getMessage());
            }
        });
        HBox botones = new HBox(10, error, Ui.espacio(), rechazar, validar);
        HBox.setHgrow(error, Priority.ALWAYS);
        botones.setAlignment(Pos.CENTER_RIGHT);

        Label tituloReceta = new Label("Receta médica (se retiene)");
        tituloReceta.getStyleClass().add("vc-card-titulo");
        Button verMeds = new Button("Ver medicamentos en el catálogo");
        verMeds.getStyleClass().add("vc-btn-secundario");
        verMeds.setOnAction(e -> navegador.irVista("consultar"));
        HBox cabDetalle = new HBox(10, titulo, Ui.espacio(), verMeds);
        cabDetalle.setAlignment(Pos.CENTER_LEFT);
        detalle.getChildren().addAll(cabDetalle, datos, tablaMedicamentos(v), tituloReceta, receta, botones);
    }

    private Node tablaMedicamentos(VentaDerivada v) {
        VBox caja = new VBox();
        caja.getStyleClass().add("vc-meds-tabla");
        ColumnConstraints cMed = new ColumnConstraints();
        cMed.setPercentWidth(60);
        ColumnConstraints cCant = new ColumnConstraints();
        cCant.setPercentWidth(15);
        ColumnConstraints cSub = new ColumnConstraints();
        cSub.setPercentWidth(25);

        GridPane cab = new GridPane();
        cab.getStyleClass().add("vc-meds-cab");
        cab.setPadding(new Insets(9, 12, 9, 12));
        cab.getColumnConstraints().addAll(cMed, cCant, cSub);
        cab.add(texto("Medicamento", "vc-meds-cab-txt"), 0, 0);
        cab.add(texto("Cant.", "vc-meds-cab-txt"), 1, 0);
        Label lSub = texto("Subtotal", "vc-meds-cab-txt");
        lSub.setMaxWidth(Double.MAX_VALUE);
        lSub.setAlignment(Pos.CENTER_RIGHT);
        cab.add(lSub, 2, 0);
        caja.getChildren().add(cab);

        for (VentaDerivada.Linea l : v.lineas()) {
            GridPane fila = new GridPane();
            fila.getStyleClass().add("vc-meds-fila");
            fila.setPadding(new Insets(9, 12, 9, 12));
            fila.getColumnConstraints().addAll(cMed, cCant, cSub);
            Label badge = texto("Controlado", "vc-badge-controlado");
            HBox nombre = new HBox(8, texto(l.descripcion(), "vc-meds-nombre"), badge);
            nombre.setAlignment(Pos.CENTER_LEFT);
            fila.add(nombre, 0, 0);
            fila.add(texto(String.valueOf(l.cantidad()), "vc-meds-texto"), 1, 0);
            Label sub = texto(Ui.soles(l.cantidad() * l.precioUnitario()), "vc-meds-texto");
            sub.setMaxWidth(Double.MAX_VALUE);
            sub.setAlignment(Pos.CENTER_RIGHT);
            fila.add(sub, 2, 0);
            caja.getChildren().add(fila);
        }
        return caja;
    }

    private Optional<String> pedirMotivo() {
        Dialog<ButtonType> d = new Dialog<>();
        Ui.estilizarDialogo(d);
        d.setTitle("Rechazar receta");
        d.setHeaderText("¿Por qué se rechaza la receta?");
        ButtonType ok = new ButtonType("Rechazar", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);
        TextArea motivo = new TextArea();
        motivo.setPromptText("Ej. Receta vencida, sin firma del médico, dosis no coincide…");
        motivo.setPrefRowCount(3);
        motivo.setWrapText(true);
        Label err = new Label();
        err.setStyle("-fx-text-fill: #b3261e;");
        VBox c = new VBox(8, motivo, err);
        c.setPadding(new Insets(10));
        c.setPrefWidth(380);
        d.getDialogPane().setContent(c);
        Button b = (Button) d.getDialogPane().lookupButton(ok);
        b.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
            if (motivo.getText().isBlank()) {
                err.setText("Escribe el motivo.");
                ev.consume();
            }
        });
        return d.showAndWait().filter(r -> r == ok).map(r -> motivo.getText().trim());
    }

    private Node tarjetaEstado(String titulo, String mensaje) {
        VBox card = new VBox(14);
        card.getStyleClass().add("vc-card");
        Label t = new Label(titulo);
        t.getStyleClass().add("vc-card-titulo");
        Label m = new Label(mensaje);
        m.getStyleClass().add("vc-texto-vacio");
        m.setWrapText(true);
        m.setMaxWidth(Double.MAX_VALUE);
        card.getChildren().addAll(t, m);
        try {
            List<QuimicoTurno> turno = Contexto.derivacion().quimicosEnTurno();
            if (!turno.isEmpty()) {
                StringBuilder sb = new StringBuilder("De turno ahora: ");
                for (int i = 0; i < turno.size(); i++) {
                    sb.append(i > 0 ? ", " : "").append(turno.get(i).nombre());
                }
                card.getChildren().add(texto(sb.toString(), "vc-subtitulo"));
            }
        } catch (RuntimeException ignorado) {
            // si no hay conexión, ya se muestra el mensaje principal
        }
        return card;
    }

    private static VBox dato(String etiqueta, String valor) {
        Label e = texto(etiqueta, "vc-dato-etiqueta");
        Label v = texto(valor, "vc-dato-valor");
        v.setWrapText(true);
        return new VBox(3, e, v);
    }

    private static VBox campo(String etiqueta, Node control) {
        return new VBox(5, texto(etiqueta, "vc-campo-etiqueta"), control);
    }

    private static Label texto(String t, String clase) {
        Label l = new Label(t);
        l.getStyleClass().add(clase);
        return l;
    }

    private static String codigo(VentaDerivada v) {
        return String.format("V-%06d", v.idVenta());
    }

    private static String nvl(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }
}
