package botica.view;

import botica.util.SegundoPlano;
import botica.Contexto;
import botica.controller.VentaController;
import botica.exception.AccesoDatosException;
import botica.model.catalogo.TipoDocumento;
import botica.model.contrato.IVendedor;
import botica.model.persona.Administrador;
import botica.model.persona.Quimico;
import botica.model.persona.Cliente;
import botica.model.reporte.VentaResumen;
import botica.model.venta.MetodoPago;
import botica.model.venta.MotivoAnulacion;
import botica.model.venta.Venta;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** "Anular o Corregir Venta" del HTML, con las ventas reales de MySQL. */
public class AnularView {
    private final ComboBox<Integer> filas = new ComboBox<>();
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Navegador nav;
    private final VentaController ventas = Contexto.venta();
    private final VBox raiz = new VBox();

    private final TextField buscador = new TextField();
    private final DatePicker desde = new DatePicker();
    private final DatePicker hasta = new DatePicker();
    private final TextField empleado = new TextField();
    private final ComboBox<String> estado = new ComboBox<>();
    private final ComboBox<String> comprobante = new ComboBox<>();
    private final GridPane tabla = new GridPane();
    private final Label resumen = Ui.label("", "av-resumen");
    private final HBox paginacion = new HBox(8);
    private final Label mensaje = Ui.label("", "nota-error");

    private List<VentaResumen> todas = new ArrayList<>();
    private List<VentaResumen> lista = new ArrayList<>();
    private int pagina = 1;

    public AnularView(Navegador nav) {
        this.nav = nav;
        construir();
    }

    public Parent getRaiz() {
        return raiz;
    }

    private void construir() {
        raiz.getStyleClass().add("vista");

        buscador.setPromptText("Buscar por N° Boleta, Código, DNI o RUC del Cliente");
        buscador.getStyleClass().add("av-buscador");
        buscador.setOnAction(e -> aplicar());

        for (DatePicker dp : new DatePicker[]{desde, hasta}) {
            dp.setPromptText("dd/mm/aaaa");
            dp.getStyleClass().add("av-input");
            dp.setMaxWidth(Double.MAX_VALUE);
        }
        empleado.setPromptText("Buscar empleado");
        empleado.getStyleClass().add("av-input");
        empleado.setMaxWidth(Double.MAX_VALUE);
        estado.getItems().addAll("Todas / Emitidas / Anuladas", "Emitidas", "Anuladas");
        comprobante.getItems().addAll("Comprobante: Todos / Boleta / Factura", "Boleta", "Factura");
        estado.getSelectionModel().selectFirst();
        comprobante.getSelectionModel().selectFirst();
        estado.getStyleClass().add("av-input");
        comprobante.getStyleClass().add("av-input");
        estado.setMaxWidth(Double.MAX_VALUE);
        comprobante.setMaxWidth(Double.MAX_VALUE);

        Button filtrar = Ui.boton("Buscar / Filtrar", "av-btn", "av-oscuro");
        filtrar.setMinWidth(Region.USE_PREF_SIZE);
        filtrar.setOnAction(e -> aplicar());
        Button limpiar = Ui.boton("Limpiar", "av-btn", "av-blanco");
        limpiar.setMinWidth(Region.USE_PREF_SIZE);
        limpiar.setOnAction(e -> {
            buscador.clear();
            desde.setValue(null);
            hasta.setValue(null);
            empleado.clear();
            estado.getSelectionModel().selectFirst();
            comprobante.getSelectionModel().selectFirst();
            aplicar();
        });

        VBox cDesde = campo("Desde", desde);
        VBox cHasta = campo("Hasta", hasta);
        VBox cEmp = campo("Empleado", empleado);
        VBox cEst = campo("Estado", estado);
        VBox cComp = campo("Comprobante", comprobante);
        for (VBox c : new VBox[]{cDesde, cHasta, cEmp, cEst, cComp}) {
            c.setMinWidth(0);
            c.setPrefWidth(0);
            HBox.setHgrow(c, Priority.ALWAYS);
        }

        HBox filtros = new HBox(10, cDesde, cHasta, cEmp, cEst, cComp, filtrar, limpiar);
        filtros.setAlignment(Pos.BOTTOM_LEFT);

        VBox panel = new VBox(12, buscador, filtros);
        panel.getStyleClass().add("av-panel");
        VBox.setMargin(panel, new Insets(20, 0, 0, 0));

        tabla.getStyleClass().add("av-tabla");
        double[] col = {16, 9, 16, 11, 10, 8, 8, 22};
        for (double p : col) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(p);
            cc.setMinWidth(0);
            tabla.getColumnConstraints().add(cc);
        }
        ScrollPane tablaScroll = Ui.scrollHorizontalEnZoom(tabla, 1180);
        VBox.setMargin(tablaScroll, new Insets(20, 0, 0, 0));

        HBox pie = new HBox(10, resumen, Ui.espacio(),
                Ui.selectorFilas(filas, new int[]{10, 20, 50}, () -> { pagina = 1; pintar(); }), paginacion);
        pie.setAlignment(Pos.CENTER_LEFT);
        pie.getStyleClass().add("av-pie");

        mensaje.setWrapText(true);
        mensaje.managedProperty().bind(mensaje.visibleProperty());
        mensaje.setVisible(false);
        VBox.setMargin(mensaje, new Insets(10, 0, 0, 0));

        raiz.getChildren().addAll(Ui.label("Anular o Corregir Venta", "av-titulo"), panel, mensaje, tablaScroll, pie);
    }

    private VBox campo(String etiqueta, Node control) {
        return new VBox(4, Ui.label(etiqueta, "av-label"), control);
    }

    /** Se llama al entrar a la pantalla. */
    public void mostrar() {
        mensaje.setVisible(false);
        SegundoPlano.ejecutar(() -> ventas.listarResumen(), lista -> {
            todas = lista;
            aplicar();
        }, e -> {
            todas = new ArrayList<>();
            avisar("No se pudieron cargar las ventas. Revisa que MySQL esté encendido.");
            aplicar();
        });
    }

    private void avisar(String t) {
        mensaje.setText(t);
        mensaje.setVisible(true);
    }

    private void aplicar() {
        String q = buscador.getText().trim().toLowerCase(Locale.ROOT);
        String emp = empleado.getText().trim().toLowerCase(Locale.ROOT);
        LocalDate d = desde.getValue();
        LocalDate h = hasta.getValue();
        String est = estado.getValue();
        String comp = comprobante.getValue();
        lista = new ArrayList<>();
        for (VentaResumen r : todas) {
            String texto = (codigo(r) + " " + r.getComprobante() + " " + nz(r.getDocumento()) + " " + nz(r.getCliente()))
                    .toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !texto.contains(q)) continue;
            LocalDate f = r.getFecha() == null ? null : r.getFecha().toLocalDate();
            if (d != null && (f == null || f.isBefore(d))) continue;
            if (h != null && (f == null || f.isAfter(h))) continue;
            if (!emp.isEmpty() && !nz(r.getEmpleado()).toLowerCase(Locale.ROOT).contains(emp)) continue;
            if ("Emitidas".equals(est) && r.isAnulada()) continue;
            if ("Anuladas".equals(est) && !r.isAnulada()) continue;
            if ("Boleta".equals(comp) && !r.getComprobante().startsWith("B")) continue;
            if ("Factura".equals(comp) && !r.isFactura()) continue;
            lista.add(r);
        }
        pagina = 1;
        pintar();
    }

    private void pintar() {
        tabla.getChildren().clear();
        String[] cab = {"Cód. Venta / Comprobante", "Fecha", "Cliente", "Empleado", "Tipo Pago", "Total", "Estado", "Acciones"};
        for (int i = 0; i < cab.length; i++) {
            Label th = Ui.label(cab[i], "av-th");
            th.setMinWidth(0);
            th.setMaxWidth(Double.MAX_VALUE);
            if (i == 5) th.setAlignment(Pos.CENTER_RIGHT);
            tabla.add(th, i, 0);
        }
        int paginas = Math.max(1, (int) Math.ceil(lista.size() / (double) porPagina()));
        pagina = Math.min(pagina, paginas);
        int ini = (pagina - 1) * porPagina();
        int fin = Math.min(lista.size(), ini + porPagina());
        double suma = 0;
        int fila = 1;
        for (int k = ini; k < fin; k++) {
            VentaResumen r = lista.get(k);
            suma += r.getTotal();
            boolean anul = r.isAnulada();
            String clase = anul ? "av-td-anulada" : "av-td";

            Node cli;
            if (r.getCliente() == null) {
                cli = Ui.label("Cliente varios", "av-cli");
            } else {
                VBox v = new VBox(2, Ui.label(r.getCliente(), "av-cli"));
                if (r.getDocumento() != null) v.getChildren().add(Ui.label(r.getDocumento(), "av-doc"));
                cli = v;
            }
            Label badge = Ui.label(anul ? "Anulada" : "Emitida", "av-badge");
            Button ver = Ui.boton("Ver detalle", "av-acc");
            Button anular = Ui.boton("Anular", "av-acc");
            Button corregir = Ui.boton("Corregir", "av-acc");
            for (Button btnAcc : new Button[]{ver, anular, corregir}) {
                btnAcc.setMinWidth(Region.USE_PREF_SIZE);
            }
            anular.setDisable(anul);
            corregir.setDisable(anul);
            ver.setOnAction(e -> nav.mostrarModal(ComprobanteDoc.crear(r.getIdVenta(), nav::cerrarModal)));
            anular.setOnAction(e -> abrirAnular(r));
            corregir.setOnAction(e -> abrirCorregir(r));

            HBox accBox = new HBox(5, ver, anular, corregir);
            accBox.setAlignment(Pos.CENTER_LEFT);
            accBox.setMinWidth(Region.USE_PREF_SIZE);
            Node[] celdas = {
                Ui.label(codigo(r) + " / " + r.getComprobante(), "av-txt"),
                Ui.label(r.getFecha() == null ? "-" : r.getFecha().format(FECHA), "av-txt"),
                cli,
                Ui.label(nz(r.getEmpleado()), "av-txt"),
                Ui.label(r.getTipoPago() == null ? "-" : r.getTipoPago(), "av-txt"),
                Ui.label(Ui.soles(r.getTotal()), "av-txt"),
                badge,
                accBox
            };
            for (int i = 0; i < celdas.length; i++) {
                HBox c = new HBox(celdas[i]);
                c.getStyleClass().add(clase);
                c.setAlignment(i == 5 ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
                c.setMinWidth(i == 7 ? Region.USE_PREF_SIZE : 0);
                c.setMaxWidth(Double.MAX_VALUE);
                c.setMinHeight(46);
                tabla.add(c, i, fila);
            }
            fila++;
        }
        if (lista.isEmpty()) {
            Label vacio = Ui.label("No se encontraron ventas.", "av-vacio");
            vacio.setMaxWidth(Double.MAX_VALUE);
            vacio.setAlignment(Pos.CENTER);
            tabla.add(vacio, 0, 1, 8, 1);
        }
        resumen.setText("Mostrando " + (fin - ini) + " de " + lista.size() + " ventas | Suma Total: "
                + String.format(Locale.US, "S/ %,.2f", suma));

        paginacion.getChildren().clear();
        paginacion.setAlignment(Pos.CENTER_LEFT);
        Button ant = Ui.boton("< Anterior", "av-pg");
        ant.setDisable(pagina == 1);
        ant.setOnAction(e -> Ui.conservarScroll(paginacion, () -> { pagina--; pintar(); }));
        paginacion.getChildren().add(ant);
        List<Integer> nums = new ArrayList<>();
        for (int i = 1; i <= paginas; i++) {
            if (i <= 2 || i > paginas - 2 || Math.abs(i - pagina) <= 1) {
                nums.add(i);
            }
        }
        int previo = 0;
        for (int i : nums) {
            if (i - previo > 1) {
                paginacion.getChildren().add(Ui.label("...", "av-resumen"));
            }
            Button b = Ui.boton(String.valueOf(i), "av-pg");
            if (i == pagina) b.getStyleClass().add("act");
            int p = i;
            b.setOnAction(e -> Ui.conservarScroll(paginacion, () -> { pagina = p; pintar(); }));
            paginacion.getChildren().add(b);
            previo = i;
        }
        Button sig = Ui.boton("Siguiente >", "av-pg");
        sig.setDisable(pagina >= paginas);
        sig.setOnAction(e -> Ui.conservarScroll(paginacion, () -> { pagina++; pintar(); }));
        paginacion.getChildren().add(sig);
    }

    private int porPagina() {
        return filas.getValue() == null ? 10 : filas.getValue();
    }

    // Lista de quién puede autorizar: nombre y usuario (el usuario no se repite)
    private ComboBox<IVendedor> comboAutorizadores() {
        ComboBox<IVendedor> cb = new ComboBox<>();
        cb.setPromptText("Elige quién autoriza");
        cb.setMaxWidth(Double.MAX_VALUE);
        try {
            cb.getItems().setAll(ventas.listarAutorizadores());
        } catch (AccesoDatosException ex) {
            // la lista queda vacía; al guardar saldrá el aviso
        }
        cb.setConverter(new StringConverter<IVendedor>() {
            @Override public String toString(IVendedor v) { return v == null ? "" : etiquetaAutorizador(v); }
            @Override public IVendedor fromString(String s) { return null; }
        });
        return cb;
    }

    private String etiquetaAutorizador(IVendedor v) {
        if (v instanceof Quimico q) {
            return q.getNombre() + " " + q.getApellido() + " (" + q.getUsuario() + ")";
        }
        if (v instanceof Administrador a) {
            return a.getNombre() + " " + a.getApellido() + " (" + a.getUsuario() + ")";
        }
        return "";
    }

    // Campo del PIN: solo dígitos, máximo 6
    private PasswordField campoPin() {
        PasswordField pin = new PasswordField();
        pin.setPromptText("PIN (4 a 6 dígitos)");
        pin.setTextFormatter(new javafx.scene.control.TextFormatter<String>(
                c -> c.getControlNewText().matches("\\d{0,6}") ? c : null));
        return pin;
    }

    // ------------------------------------------------------------------
    // Ventana: Anular (motivo + quién autoriza con su PIN, RF32)
    // ------------------------------------------------------------------
    private void abrirAnular(VentaResumen r) {
        ComboBox<MotivoAnulacion> motivo = comboMotivos();
        ComboBox<IVendedor> autoriza = comboAutorizadores();
        PasswordField pin = campoPin();
        Label error = errorLabel();

        VBox cuerpo = new VBox(12,
                datosVenta(r), Ui.separador(),
                Ui.label("Motivo de la anulación", "cor-seccion"), corCampo("Motivo", motivo),
                Ui.separador(),
                Ui.label("Autorización", "cor-seccion"),
                fila2(corCampo("Quién autoriza", autoriza), corCampo("PIN (4 a 6 dígitos)", pin)),
                Ui.envolver(Ui.label("Solo un Químico Farmacéutico o el Administrador puede autorizar la anulación, con su propio PIN.", "cor-ayuda")),
                aviso("La venta quedará anulada y los productos vuelven al stock de su lote."),
                error);

        Button guardar = Ui.boton("Anular venta", "cor-btn", "cor-pri");
        guardar.setOnAction(e -> {
            if (motivo.getValue() == null) {
                mostrarError(error, "Selecciona un motivo.");
                return;
            }
            if (autoriza.getValue() == null) {
                mostrarError(error, "Elige quién autoriza la anulación.");
                return;
            }
            try {
                ventas.anularVenta(r.getIdVenta(), autoriza.getValue().getId(), pin.getText(), motivo.getValue());
                nav.cerrarModal();
                mostrar();
            } catch (AccesoDatosException ex) {
                mostrarError(error, "No se pudo anular. Revisa que MySQL esté encendido.");
            } catch (RuntimeException ex) {
                mostrarError(error, ex.getMessage());
            }
        });
        nav.mostrarModal(modal("Anular Venta - " + codigo(r) + " / " + r.getComprobante(), cuerpo, guardar));
    }

    // ------------------------------------------------------------------
    // Ventana: Corregir Comprobante (corregir-comprobante.html)
    // La venta original se anula y se emite una nueva con los mismos productos, total y medio de pago
    // ------------------------------------------------------------------
    private void abrirCorregir(VentaResumen r) {
        boolean[] factura = {r.isFactura()};
        Button opBoleta = Ui.boton("Boleta", "cor-op");
        Button opFactura = Ui.boton("Factura", "cor-op");
        HBox.setHgrow(opBoleta, Priority.ALWAYS);
        HBox.setHgrow(opFactura, Priority.ALWAYS);
        opBoleta.setMaxWidth(Double.MAX_VALUE);
        opFactura.setMaxWidth(Double.MAX_VALUE);

        TextField ruc = new TextField();
        TextField razon = new TextField();
        TextField dni = new TextField();
        Ui.soloDigitos(ruc, 11);
        Ui.soloDigitos(dni, 8);
        ruc.setPromptText("20123456786");
        razon.setPromptText("Razón Social");
        dni.setPromptText("74859621");
        if (r.getDocumento() != null) {
            String nro = r.getDocumento().replaceAll("\\D", "");
            if (r.getDocumento().startsWith("RUC")) {
                ruc.setText(nro);
                razon.setText(nz(r.getCliente()));
            } else {
                dni.setText(nro);
            }
        }
        Node grupoFactura = fila2(corCampo("RUC - 11 dígitos", ruc), corCampo("Razón Social", razon));
        VBox grupoBoleta = new VBox(6, corCampo("DNI - 8 dígitos", dni), Ui.envolver(Ui.label(
                "Obligatorio si la venta tuvo receta o medicamento controlado. Si no, déjalo vacío y saldrá como Cliente varios.",
                "cor-ayuda")));
        grupoFactura.managedProperty().bind(grupoFactura.visibleProperty());
        grupoBoleta.managedProperty().bind(grupoBoleta.visibleProperty());
        Runnable pintarTipo = () -> {
            opBoleta.getStyleClass().remove("sel");
            opFactura.getStyleClass().remove("sel");
            (factura[0] ? opFactura : opBoleta).getStyleClass().add("sel");
            grupoFactura.setVisible(factura[0]);
            grupoBoleta.setVisible(!factura[0]);
        };
        opBoleta.setOnAction(e -> { factura[0] = false; pintarTipo.run(); });
        opFactura.setOnAction(e -> { factura[0] = true; pintarTipo.run(); });
        pintarTipo.run();

        ComboBox<MotivoAnulacion> motivo = comboMotivos();
        TextArea obs = new TextArea();
        obs.setPromptText("Detalle adicional");
        obs.setPrefRowCount(2);
        obs.getStyleClass().add("cor-textarea");
        ComboBox<IVendedor> autoriza = comboAutorizadores();
        PasswordField pin = campoPin();
        Label error = errorLabel();

        VBox cuerpo = new VBox(12,
                datosVenta(r), Ui.separador(),
                Ui.label("Tipo de comprobante", "cor-seccion"), new HBox(10, opBoleta, opFactura), grupoFactura, grupoBoleta,
                Ui.separador(),
                Ui.label("Motivo de la corrección", "cor-seccion"), corCampo("Motivo", motivo),
                corCampo("Observación (opcional)", obs),
                Ui.separador(),
                Ui.label("Autorización", "cor-seccion"),
                fila2(corCampo("Quién autoriza", autoriza), corCampo("PIN (4 a 6 dígitos)", pin)),
                Ui.envolver(Ui.label("Solo un Químico Farmacéutico o el Administrador puede autorizar la corrección, con su propio PIN.", "cor-ayuda")),
                aviso("El comprobante anterior quedará anulado y se emitirá uno nuevo. La venta, los productos y el total no cambian."),
                error);

        Button guardar = Ui.boton("Guardar cambios", "cor-btn", "cor-pri");
        guardar.setOnAction(e -> corregir(r, factura[0], dni.getText(), ruc.getText(), razon.getText(),
                motivo.getValue(), autoriza.getValue(), pin.getText(), error));
        nav.mostrarModal(modal("Corregir Comprobante - Venta " + r.getComprobante(), cuerpo, guardar));
    }

    private void corregir(VentaResumen r, boolean factura, String dni, String ruc, String razon,
                          MotivoAnulacion motivo, IVendedor autoriza, String pin, Label error) {
        if (autoriza == null) {
            mostrarError(error, "Elige quién autoriza la corrección.");
            return;
        }
        if (factura && (!ruc.matches("\\d{11}") || razon.isBlank())) {
            mostrarError(error, "Ingresa el RUC (11 dígitos) y la razón social.");
            return;
        }
        if (!factura && !dni.isBlank() && !dni.matches("\\d{8}")) {
            mostrarError(error, "El DNI debe tener 8 dígitos.");
            return;
        }
        if (motivo == null) {
            mostrarError(error, "Selecciona un motivo.");
            return;
        }
        MetodoPago mp = metodo(r.getTipoPago());
        if (mp == null) {
            mostrarError(error, "No se encontró el medio de pago de la venta original.");
            return;
        }
        Cliente cliente;
        try {
            cliente = resolverCliente(factura, dni, ruc, razon);
        } catch (AccesoDatosException ex) {
            mostrarError(error, "No se pudo buscar el cliente. Revisa que MySQL esté encendido.");
            return;
        } catch (RuntimeException ex) {
            mostrarError(error, ex.getMessage());
            return;
        }
        // 1) se anula la original y se abre la nueva con los mismos productos (lógica de VentaService)
        try {
            ventas.corregirVenta(r.getIdVenta(), autoriza.getId(), pin, motivo, true);
        } catch (AccesoDatosException ex) {
            mostrarError(error, "No se pudo corregir. Revisa que MySQL esté encendido.");
            return;
        } catch (RuntimeException ex) {
            mostrarError(error, ex.getMessage());
            return;
        }
        // 2) se emite el nuevo comprobante con el mismo medio de pago
        try {
            Venta nueva = ventas.getVentaActual();
            nueva.setCliente(cliente);
            ventas.cobrar(mp, "Corrección de " + codigo(r), true);
            int idNueva = ventas.getVentaActual().getIdVenta();
            ventas.terminarVenta();
            mostrar();
            nav.mostrarModal(ComprobanteDoc.crear(idNueva, nav::cerrarModal));
        } catch (RuntimeException ex) {
            try {
                if (ventas.hayVentaEnCurso()) ventas.abandonar();
            } catch (RuntimeException ignorado) {
                // igual se limpia
            }
            ventas.terminarVenta();
            mostrar();
            mostrarError(error, "La venta " + codigo(r) + " quedó anulada, pero no se pudo emitir el nuevo comprobante: "
                    + ex.getMessage());
        }
    }

    private Cliente resolverCliente(boolean factura, String dni, String ruc, String razon) {
        if (factura) {
            TipoDocumento t = tipo("RUC");
            Cliente c = Contexto.cliente().buscar(t, ruc);
            return c != null ? c : Contexto.cliente().registrar(t, ruc, razon.trim(), null);
        }
        if (dni.isBlank()) {
            return null;
        }
        Cliente c = Contexto.cliente().buscar(tipo("DNI"), dni);
        if (c == null) {
            throw new IllegalStateException("El DNI " + dni + " no está registrado. Regístralo en Clientes registrados.");
        }
        return c;
    }

    private TipoDocumento tipo(String nombre) {
        for (TipoDocumento t : Contexto.cliente().listarTiposDocumento()) {
            if (t.getNombre().equalsIgnoreCase(nombre)) return t;
        }
        throw new IllegalStateException("No existe el tipo de documento " + nombre + " en la base de datos.");
    }

    private MetodoPago metodo(String nombre) {
        if (nombre == null) return null;
        for (MetodoPago m : Contexto.catalogo().listarMetodosPago()) {
            if (nombre.equalsIgnoreCase(m.getNombre())) return m;
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Piezas de las ventanas (estilo .cor-* del HTML)
    // ------------------------------------------------------------------
    private Node modal(String titulo, VBox cuerpo, Button principal) {
        Button x = Ui.boton("✕", "x");
        x.setOnAction(e -> nav.cerrarModal());
        HBox cab = new HBox(Ui.label(titulo, "cor-h2"), Ui.espacio(), x);
        cab.setAlignment(Pos.CENTER_LEFT);
        cab.getStyleClass().add("cor-cab");

        cuerpo.getStyleClass().add("cor-cuerpo");
        ScrollPane sp = new ScrollPane(cuerpo);
        sp.setFitToWidth(true);
        sp.setPrefViewportHeight(470);
        sp.getStyleClass().add("sin-fondo");

        Button cancelar = Ui.boton("Cancelar", "cor-btn", "cor-sec");
        cancelar.setOnAction(e -> nav.cerrarModal());
        HBox pie = new HBox(10, cancelar, principal);
        pie.setAlignment(Pos.CENTER_RIGHT);
        pie.getStyleClass().add("cor-pie");

        VBox m = new VBox(cab, sp, pie);
        m.getStyleClass().add("cor-modal");
        m.setPrefWidth(560);
        m.setMaxWidth(560);
        return m;
    }

    private Node datosVenta(VentaResumen r) {
        GridPane g = new GridPane();
        g.setHgap(12);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3);
            g.getColumnConstraints().add(cc);
        }
        g.add(Ui.dato("Fecha de emisión", r.getFecha() == null ? "-" : r.getFecha().format(FECHA), "cor-span"), 0, 0);
        g.add(Ui.dato("Empleado que atendió", nz(r.getEmpleado()), "cor-span"), 1, 0);
        g.add(Ui.dato("Total de la venta", "Total: " + Ui.soles(r.getTotal()), "b"), 2, 0);
        return g;
    }

    private VBox corCampo(String etiqueta, Node control) {
        if (control instanceof TextField t) t.getStyleClass().add("cor-input");
        if (control instanceof Region reg) reg.setMaxWidth(Double.MAX_VALUE);
        VBox v = new VBox(4, Ui.label(etiqueta, "small"), control);
        v.getStyleClass().add("cor-campo");
        return v;
    }

    private Node fila2(Node a, Node b) {
        GridPane g = new GridPane();
        g.setHgap(12);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        g.getColumnConstraints().addAll(c1, c2);
        g.add(a, 0, 0);
        g.add(b, 1, 0);
        return g;
    }

    private Label aviso(String t) {
        Label l = Ui.envolver(Ui.label(t, "cor-aviso"));
        l.setMaxWidth(Double.MAX_VALUE);
        return l;
    }

    private ComboBox<MotivoAnulacion> comboMotivos() {
        ComboBox<MotivoAnulacion> c = new ComboBox<>();
        try {
            c.getItems().addAll(Contexto.catalogo().listarMotivosAnulacion());
        } catch (AccesoDatosException e) {
            // lista vacía
        }
        c.setPromptText("Seleccione un motivo");
        c.setConverter(new StringConverter<>() {
            @Override public String toString(MotivoAnulacion m) { return m == null ? "" : m.getDescripcion(); }
            @Override public MotivoAnulacion fromString(String s) { return null; }
        });
        c.getStyleClass().add("cor-input");
        return c;
    }

    private Label errorLabel() {
        Label l = Ui.label("", "nota-error");
        l.setWrapText(true);
        l.managedProperty().bind(l.visibleProperty());
        l.setVisible(false);
        return l;
    }

    private void mostrarError(Label l, String t) {
        l.setText(t);
        l.setVisible(true);
    }

    private static String codigo(VentaResumen r) {
        return String.format("V-%05d", r.getIdVenta());
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}