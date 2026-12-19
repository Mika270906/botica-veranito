package botica.view;

import botica.Contexto;
import botica.controller.VentaController;
import botica.exception.AccesoDatosException;
import botica.model.catalogo.TipoDocumento;
import botica.model.contrato.IVendedor;
import botica.model.persona.Cliente;
import botica.model.venta.Comprobante;
import botica.model.venta.MetodoPago;
import botica.model.venta.Venta;
import botica.util.Configuracion;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Cobrar venta: revisa los productos, elige comprobante y cliente, elige método de pago y confirma.
 * La venta se crea en la base de datos recién al confirmar (así el stock no queda reservado si el cliente se va).
 * Pantallas: abrir caja -> cobro -> pago exitoso / pago rechazado.
 */
public class CobroView {
    private final IVendedor usuario;
    private final CarritoVenta carrito;
    private final Runnable alVolver;        // regresar al catálogo (venta sin terminar)
    private final Runnable alTerminar;      // venta cerrada: vaciar carrito y recargar catálogo
    private final VentaController ventas = Contexto.venta();

    private final StackPane raiz = new StackPane();

    // Estado del cobro
    private boolean esFactura = false;
    private Cliente cliente;
    private MetodoPago metodo;

    // Controles que se leen al confirmar
    private final TextField txtDoc = new TextField();
    private final Label lblCliente = new Label();
    private final TextField txtRecibido = new TextField();
    private final TextField txtReferencia = new TextField();
    private final Label lblVuelto = new Label();
    private final Label lblError = new Label();

    public CobroView(IVendedor usuario, CarritoVenta carrito, Runnable alVolver, Runnable alTerminar) {
        this.usuario = usuario;
        this.carrito = carrito;
        this.alVolver = alVolver;
        this.alTerminar = alTerminar;
        raiz.getStyleClass().add("cv-raiz");
        // Los campos se reutilizan al redibujar: sus reglas se registran una sola vez
        txtDoc.textProperty().addListener((o, v, n) -> {
            int max = esFactura ? 11 : 8;
            if (!n.matches("\\d{0," + max + "}")) {
                txtDoc.setText(v);
            }
        });
        txtDoc.setOnAction(e -> buscarCliente());
        soloMonto(txtRecibido);
        txtRecibido.textProperty().addListener((o, a, n) -> actualizarVuelto());
        inicio();
    }

    public Parent getRaiz() {
        return raiz;
    }

    // ------------------------------------------------------------------
    // 0. ¿Tiene caja abierta? Sin caja no se puede vender
    // ------------------------------------------------------------------
    private void inicio() {
        if (ventas.hayVentaEnCurso()) {          // volvió a la pantalla con un pago rechazado pendiente
            pantallaRechazado();
            return;
        }
        try {
            if (Contexto.caja().recuperarCajaAbierta(usuario) == null) {
                pantallaAbrirCaja();
                return;
            }
        } catch (AccesoDatosException e) {
            pantallaMensaje("No se pudo revisar la caja", "Revisa que MySQL esté encendido.");
            return;
        }
        pantallaCobro();
    }

    private void pantallaAbrirCaja() {
        Label etiqueta = etiqueta("Caja cerrada");
        Label titulo = titulo("Abre tu caja para vender");
        Label sub = texto("Ingresa el efectivo con el que empiezas el turno.");

        TextField txtInicial = new TextField();
        txtInicial.setPromptText("0.00");
        txtInicial.getStyleClass().add("cb-campo");
        soloMonto(txtInicial);

        Label error = new Label();
        error.getStyleClass().add("login-error");
        error.setWrapText(true);

        Button abrir = new Button("Abrir caja");
        abrir.getStyleClass().add("cv-btn-primario");
        abrir.setOnAction(e -> {
            try {
                double monto = txtInicial.getText().isBlank() ? 0 : Double.parseDouble(txtInicial.getText());
                Contexto.caja().abrirCaja(usuario, monto);
                pantallaCobro();
            } catch (NumberFormatException ex) {
                error.setText("Monto no válido.");
            } catch (AccesoDatosException ex) {
                error.setText("No se pudo abrir la caja. Revisa que MySQL esté encendido.");
            } catch (RuntimeException ex) {
                error.setText(ex.getMessage());
            }
        });
        Button volver = new Button("Volver al catálogo");
        volver.getStyleClass().add("cv-btn-borde");
        volver.setOnAction(e -> alVolver.run());

        VBox tarjeta = tarjetaCentrada(etiqueta, titulo, sub, campo("Efectivo inicial (S/)", txtInicial),
                error, new HBox(12, abrir, volver));
        raiz.getChildren().setAll(tarjeta);
    }

    // ------------------------------------------------------------------
    // 1. Pantalla de cobro
    // ------------------------------------------------------------------
    private void pantallaCobro() {
        if (carrito.estaVacio()) {
            alVolver.run();
            return;
        }
        lblError.getStyleClass().setAll("label", "login-error");
        lblError.setWrapText(true);
        lblError.setText("");

        // Cabecera
        Label titulo = new Label("Cobrar venta (" + carrito.getUnidades() + ")");
        titulo.getStyleClass().add("cv-titulo");
        Button volver = new Button("← Volver al catálogo");
        volver.getStyleClass().add("cv-btn-borde");
        volver.setOnAction(e -> alVolver.run());
        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);
        HBox cabecera = new HBox(titulo, esp, volver);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        // Izquierda: productos + comprobante
        VBox izquierda = new VBox(14, subtitulo("Productos seleccionados (" + carrito.getLineas().size() + ")"),
                listaProductos(), separador(), bloqueComprobante());
        izquierda.getStyleClass().add("cv-tarjeta");
        izquierda.setPadding(new Insets(22));
        HBox.setHgrow(izquierda, Priority.ALWAYS);

        // Derecha: resumen + pago
        VBox derecha = bloquePago();
        derecha.getStyleClass().add("cv-tarjeta");
        derecha.setPadding(new Insets(22));
        derecha.setPrefWidth(360);
        derecha.setMinWidth(320);

        HBox cuerpo = new HBox(20, izquierda, derecha);
        cuerpo.setAlignment(Pos.TOP_LEFT);

        VBox todo = new VBox(20, cabecera, cuerpo);
        todo.setPadding(new Insets(24, 38, 32, 32));
        raiz.getChildren().setAll(envolver(todo));
    }

    private Node listaProductos() {
        VBox lista = new VBox(10);
        for (CarritoVenta.Linea l : carrito.getLineas()) {
            int id = l.getItem().getMedicamento().getIdMedicamento();

            Label nombre = new Label(l.getItem().getNombreMostrado());
            nombre.getStyleClass().add("cb-prod-nombre");
            Label unit = new Label(soles(l.getItem().getMedicamento().getPrecio()) + " c/u");
            unit.getStyleClass().add("cv-stock");
            VBox datos = new VBox(2, nombre, unit);
            HBox.setHgrow(datos, Priority.ALWAYS);

            Button menos = new Button("−");
            menos.getStyleClass().add("cv-btn-cant");
            menos.setOnAction(e -> { carrito.cambiarCantidad(id, l.getCantidad() - 1); pantallaCobro(); });
            Label cant = new Label(String.valueOf(l.getCantidad()));
            cant.getStyleClass().add("cb-cant");
            Button mas = new Button("+");
            mas.getStyleClass().add("cv-btn-cant");
            mas.setOnAction(e -> { carrito.cambiarCantidad(id, l.getCantidad() + 1); pantallaCobro(); });

            Label sub = new Label(soles(l.getSubtotal()));
            sub.getStyleClass().add("cb-prod-sub");
            sub.setMinWidth(80);
            sub.setAlignment(Pos.CENTER_RIGHT);

            Button quitar = new Button("✕");
            quitar.getStyleClass().add("cb-quitar");
            quitar.setOnAction(e -> { carrito.quitar(id); pantallaCobro(); });

            HBox fila = new HBox(10, datos, menos, cant, mas, sub, quitar);
            fila.setAlignment(Pos.CENTER_LEFT);
            fila.getStyleClass().add("cb-fila");
            lista.getChildren().add(fila);
        }
        return lista;
    }

    private Node bloqueComprobante() {
        Label tit = subtitulo("Tipo de comprobante");

        Button boleta = new Button("Boleta");
        Button factura = new Button("Factura");
        boleta.getStyleClass().add("cb-opcion");
        factura.getStyleClass().add("cb-opcion");
        (esFactura ? factura : boleta).getStyleClass().add("sel");
        boleta.setOnAction(e -> { esFactura = false; cliente = null; txtDoc.clear(); pantallaCobro(); });
        factura.setOnAction(e -> { esFactura = true; cliente = null; txtDoc.clear(); pantallaCobro(); });
        HBox opciones = new HBox(10, boleta, factura);

        txtDoc.getStyleClass().setAll("text-input", "text-field", "cb-campo");
        txtDoc.setPromptText(esFactura ? "00000000000" : "00000000");
        HBox.setHgrow(txtDoc, Priority.ALWAYS);
        Button buscar = new Button("Buscar");
        buscar.getStyleClass().add("cv-btn-borde");
        buscar.setOnAction(e -> buscarCliente());
        HBox filaDoc = new HBox(10, txtDoc, buscar);
        filaDoc.setAlignment(Pos.CENTER_LEFT);

        lblCliente.getStyleClass().setAll("label", "cb-nota");
        lblCliente.setWrapText(true);
        if (cliente != null) {
            lblCliente.setText("Cliente: " + cliente.getNombreCompleto());
        } else if (esFactura) {
            lblCliente.setText("La factura necesita un cliente con RUC registrado.");
        } else {
            lblCliente.setText("Sin DNI: la boleta saldrá como CLIENTE VARIOS.");
        }

        String etiquetaDoc = esFactura ? "RUC · 11 dígitos" : "DNI · 8 dígitos (opcional)";
        return new VBox(10, tit, opciones, campo(etiquetaDoc, filaDoc), lblCliente);
    }

    private void buscarCliente() {
        String nro = txtDoc.getText().trim();
        int largo = esFactura ? 11 : 8;
        if (nro.isEmpty()) {
            cliente = null;
            pantallaCobro();
            return;
        }
        if (nro.length() != largo) {
            lblCliente.setText((esFactura ? "El RUC" : "El DNI") + " debe tener " + largo + " dígitos.");
            return;
        }
        try {
            TipoDocumento tipo = tipoDocumento(esFactura ? "RUC" : "DNI");
            if (tipo == null) {
                lblCliente.setText("No existe el tipo de documento " + (esFactura ? "RUC" : "DNI") + " en la base de datos.");
                return;
            }
            cliente = Contexto.cliente().buscar(tipo, nro);
            if (cliente == null) {
                lblCliente.setText(esFactura
                        ? "RUC no registrado. Regístralo en Clientes registrados para emitir factura."
                        : "DNI no registrado: la boleta saldrá como CLIENTE VARIOS.");
            } else {
                lblCliente.setText("Cliente: " + cliente.getNombreCompleto());
            }
        } catch (AccesoDatosException e) {
            lblCliente.setText("No se pudo buscar el cliente. Revisa que MySQL esté encendido.");
        } catch (RuntimeException e) {
            lblCliente.setText(e.getMessage());
        }
    }

    private TipoDocumento tipoDocumento(String nombre) {
        for (TipoDocumento t : Contexto.cliente().listarTiposDocumento()) {
            if (t.getNombre().equalsIgnoreCase(nombre)) {
                return t;
            }
        }
        return null;
    }

    private VBox bloquePago() {
        Label tit = subtitulo("Resumen");
        HBox filaSub = filaMonto("Subtotal", soles(carrito.getTotal()), false);
        HBox filaTot = filaMonto("Total a pagar", soles(carrito.getTotal()), true);

        // Métodos de pago desde la base de datos
        Label titMetodo = subtitulo("Método de pago");
        FlowPaneSimple metodos = new FlowPaneSimple();
        List<MetodoPago> lista = new ArrayList<>();
        try {
            lista = Contexto.catalogo().listarMetodosPago();
        } catch (AccesoDatosException e) {
            lblError.setText("No se pudieron cargar los métodos de pago.");
        }
        if (metodo == null && !lista.isEmpty()) {
            metodo = lista.get(0);
        }
        for (MetodoPago mp : lista) {
            Button b = new Button(mp.getNombre());
            b.getStyleClass().add("cb-opcion");
            if (metodo != null && metodo.getIdMetodoPago() == mp.getIdMetodoPago()) {
                b.getStyleClass().add("sel");
            }
            b.setOnAction(e -> { metodo = mp; pantallaCobro(); });
            metodos.add(b);
        }

        VBox v = new VBox(12, tit, filaSub, filaTot, separador(), titMetodo, metodos.getNodo());

        if (metodo != null && esEfectivo(metodo)) {
            txtRecibido.getStyleClass().setAll("text-input", "text-field", "cb-campo");
            txtRecibido.setPromptText("0.00");
            lblVuelto.getStyleClass().setAll("label", "cb-nota");
            actualizarVuelto();

            Button confirmar = new Button("Confirmar pago");
            confirmar.getStyleClass().add("cv-btn-cobrar");
            confirmar.setMaxWidth(Double.MAX_VALUE);
            confirmar.setOnAction(e -> confirmarEfectivo());
            v.getChildren().addAll(campo("Monto recibido (S/)", txtRecibido), lblVuelto, lblError, confirmar);
        } else if (metodo != null) {
            txtReferencia.getStyleClass().setAll("text-input", "text-field", "cb-campo");
            txtReferencia.setPromptText("Código de operación o voucher");
            Label nota = new Label("Cobra en el terminal y registra lo que respondió.");
            nota.getStyleClass().add("cb-nota");
            nota.setWrapText(true);

            Button aprobado = new Button("Pago aprobado");
            aprobado.getStyleClass().add("cv-btn-cobrar");
            aprobado.setMaxWidth(Double.MAX_VALUE);
            aprobado.setOnAction(e -> cobrar(true, -1));
            Button rechazado = new Button("Pago rechazado");
            rechazado.getStyleClass().add("cb-btn-rechazo");
            rechazado.setMaxWidth(Double.MAX_VALUE);
            rechazado.setOnAction(e -> cobrar(false, -1));

            v.getChildren().addAll(campo("Referencia (opcional)", txtReferencia), nota, lblError, aprobado, rechazado);
        } else {
            v.getChildren().add(lblError);
        }
        return v;
    }

    private void actualizarVuelto() {
        double total = redondear(carrito.getTotal());
        double recibido = leerMonto(txtRecibido.getText());
        if (txtRecibido.getText().isBlank()) {
            lblVuelto.setText("Ingresa el monto recibido. Debe cubrir el total.");
        } else if (recibido < total) {
            lblVuelto.setText("Falta " + soles(total - recibido));
        } else {
            lblVuelto.setText("Vuelto: " + soles(recibido - total));
        }
    }

    private void confirmarEfectivo() {
        double recibido = leerMonto(txtRecibido.getText());
        if (recibido < redondear(carrito.getTotal())) {
            lblError.setText("El monto recibido no cubre el total.");
            return;
        }
        cobrar(true, recibido);
    }

    // Arma la venta (si aún no existe) y registra un intento de pago
    private void cobrar(boolean aprobado, double pagoCon) {
        lblError.setText("");
        if (metodo == null) {
            lblError.setText("Elige el método de pago.");
            return;
        }
        if (esFactura && cliente == null) {
            lblError.setText("Busca un cliente con RUC registrado para emitir factura.");
            return;
        }
        if (!ventas.hayVentaEnCurso() && !armarVenta(lblError)) {
            return;
        }
        try {
            ventas.cobrar(metodo, txtReferencia.getText(), aprobado);
        } catch (AccesoDatosException e) {
            lblError.setText("No se pudo registrar el pago. Revisa que MySQL esté encendido.");
            return;
        } catch (RuntimeException e) {
            lblError.setText(e.getMessage());
            return;
        }
        Venta v = ventas.getVentaActual();
        if (aprobado) {
            pantallaExitoso(v, pagoCon);
        } else {
            pantallaRechazado();
        }
    }

    private boolean armarVenta(Label destinoError) {
        try {
            ventas.nuevaVenta(cliente, null);
            for (CarritoVenta.Linea l : carrito.getLineas()) {
                ventas.agregarProducto(l.getItem().getMedicamento(), l.getCantidad());
            }
            return true;
        } catch (AccesoDatosException e) {
            descartarVenta();
            destinoError.setText("No se pudo armar la venta. Revisa que MySQL esté encendido.");
        } catch (RuntimeException e) {
            descartarVenta();
            destinoError.setText(e.getMessage());
        }
        return false;
    }

    private void descartarVenta() {
        try {
            if (ventas.hayVentaEnCurso()) {
                ventas.abandonar();
            }
        } catch (RuntimeException ignorado) {
            // si falla al guardar el abandono, igual se limpia la venta en memoria
        }
        ventas.terminarVenta();
    }

    // ------------------------------------------------------------------
    // 2. Pago exitoso
    // ------------------------------------------------------------------
    private void pantallaExitoso(Venta v, double pagoCon) {
        Label etiqueta = etiqueta("Pago exitoso");
        etiqueta.getStyleClass().add("cb-etiqueta-ok");
        Label titulo = titulo("Venta cobrada correctamente");
        Label sub = texto("El pago se registró y el comprobante fue emitido.");

        Comprobante c = v.getComprobante();
        String numero = c == null ? "-" : String.format("%s-%08d", c.getSerie(), c.getNumero());
        HBox datos = new HBox(28,
                dato("Venta", String.format("V-%06d", v.getIdVenta())),
                dato("Total cobrado", soles(v.getTotal())),
                dato("Método", metodo.getNombre()),
                dato("Comprobante", numero));

        TextArea ticket = new TextArea();
        ticket.getStyleClass().add("cb-ticket");
        ticket.setEditable(false);
        ticket.setPrefRowCount(16);
        try {
            ticket.setText(Contexto.comprobante().generarTexto(v.getIdVenta(), pagoCon));
        } catch (RuntimeException e) {
            ticket.setText("No se pudo generar el comprobante: " + e.getMessage());
        }

        Button nueva = new Button("Nueva venta");
        nueva.getStyleClass().add("cv-btn-primario");
        nueva.setOnAction(e -> {
            ventas.terminarVenta();
            alTerminar.run();
        });

        VBox tarjeta = tarjetaCentrada(etiqueta, titulo, sub, datos, ticket, nueva);
        tarjeta.setMaxWidth(640);
        raiz.getChildren().setAll(envolver(centrar(tarjeta)));
    }

    // ------------------------------------------------------------------
    // 3. Pago rechazado: reintentar, cambiar método o cancelar
    // ------------------------------------------------------------------
    private void pantallaRechazado() {
        Venta v = ventas.getVentaActual();
        boolean sigue = ventas.hayVentaEnCurso();
        int rechazos = v == null ? 0 : v.contarPagosRechazados();
        int quedan = Math.max(0, Configuracion.MAX_INTENTOS_PAGO - rechazos);

        Label etiqueta = etiqueta("Pago rechazado");
        etiqueta.getStyleClass().add("cb-etiqueta-error");
        Label titulo = titulo(sigue ? "No se pudo completar el pago" : "Venta rechazada");
        Label sub = texto(sigue
                ? "Te quedan " + quedan + " intento(s). Los productos siguen reservados para reintentar."
                : "Se alcanzó el máximo de " + Configuracion.MAX_INTENTOS_PAGO
                        + " intentos. La venta quedó rechazada y el stock se liberó.");
        HBox datos = new HBox(28,
                dato("Importe", soles(v == null ? carrito.getTotal() : v.getTotal())),
                dato("Método", metodo == null ? "-" : metodo.getNombre()),
                dato("Intentos rechazados", String.valueOf(rechazos)));

        Label error = new Label();
        error.getStyleClass().add("login-error");
        error.setWrapText(true);

        HBox botones = new HBox(12);
        if (sigue) {
            Button reintentar = new Button("Reintentar");
            reintentar.getStyleClass().add("cv-btn-primario");
            reintentar.setOnAction(e -> pantallaCobroBloqueada());
            Button cancelar = new Button("Cancelar venta");
            cancelar.getStyleClass().add("cv-btn-borde");
            cancelar.setOnAction(e -> {
                descartarVenta();
                alTerminar.run();
            });
            botones.getChildren().addAll(reintentar, cancelar);
        } else {
            Button volver = new Button("Volver al catálogo");
            volver.getStyleClass().add("cv-btn-primario");
            volver.setOnAction(e -> {
                ventas.terminarVenta();
                alTerminar.run();
            });
            botones.getChildren().add(volver);
        }

        VBox tarjeta = tarjetaCentrada(etiqueta, titulo, sub, datos, error, botones);
        raiz.getChildren().setAll(centrar(tarjeta));
    }

    // Reintento: la venta ya existe, solo se puede cambiar el método de pago
    private void pantallaCobroBloqueada() {
        Label titulo = new Label("Reintentar pago");
        titulo.getStyleClass().add("cv-titulo");
        Label nota = texto("Los productos y el cliente ya están fijados. Puedes cambiar el método de pago.");
        VBox derecha = bloquePago();
        derecha.getStyleClass().add("cv-tarjeta");
        derecha.setPadding(new Insets(22));
        derecha.setMaxWidth(420);

        Button cancelar = new Button("Cancelar venta");
        cancelar.getStyleClass().add("cv-btn-borde");
        cancelar.setOnAction(e -> {
            descartarVenta();
            alTerminar.run();
        });

        VBox todo = new VBox(16, titulo, nota, derecha, cancelar);
        todo.setPadding(new Insets(24, 38, 32, 32));
        raiz.getChildren().setAll(envolver(todo));
    }

    private void pantallaMensaje(String tit, String msg) {
        Button volver = new Button("Volver al catálogo");
        volver.getStyleClass().add("cv-btn-primario");
        volver.setOnAction(e -> alVolver.run());
        raiz.getChildren().setAll(centrar(tarjetaCentrada(titulo(tit), texto(msg), volver)));
    }

    // ------------------------------------------------------------------
    // Ayudas de diseño
    // ------------------------------------------------------------------
    private VBox tarjetaCentrada(Node... hijos) {
        VBox v = new VBox(14, hijos);
        v.getStyleClass().add("cv-tarjeta");
        v.setPadding(new Insets(32));
        v.setMaxWidth(560);
        v.setMaxHeight(Region.USE_PREF_SIZE);
        return v;
    }

    private Node centrar(Node n) {
        StackPane s = new StackPane(n);
        s.setPadding(new Insets(32));
        s.setAlignment(Pos.CENTER);
        return s;
    }

    private ScrollPane envolver(Node n) {
        ScrollPane sp = new ScrollPane(n);
        sp.setFitToWidth(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.getStyleClass().add("cv-scroll");
        return sp;
    }

    private Label etiqueta(String t) {
        Label l = new Label(t.toUpperCase());
        l.getStyleClass().add("cb-etiqueta");
        return l;
    }

    private Label titulo(String t) {
        Label l = new Label(t);
        l.getStyleClass().add("cb-titulo");
        l.setWrapText(true);
        return l;
    }

    private Label subtitulo(String t) {
        Label l = new Label(t);
        l.getStyleClass().add("cb-subtitulo");
        return l;
    }

    private Label texto(String t) {
        Label l = new Label(t);
        l.getStyleClass().add("cb-nota");
        l.setWrapText(true);
        return l;
    }

    private VBox campo(String etiqueta, Node control) {
        Label l = new Label(etiqueta);
        l.getStyleClass().add("campo-etiqueta");
        return new VBox(6, l, control);
    }

    private VBox dato(String etiqueta, String valor) {
        Label e = new Label(etiqueta);
        e.getStyleClass().add("cv-stock");
        Label v = new Label(valor);
        v.getStyleClass().add("cb-dato");
        return new VBox(2, e, v);
    }

    private HBox filaMonto(String etiqueta, String valor, boolean grande) {
        Label e = new Label(etiqueta);
        Label v = new Label(valor);
        e.getStyleClass().add(grande ? "cb-total" : "cb-nota");
        v.getStyleClass().add(grande ? "cb-total" : "cb-nota");
        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);
        HBox h = new HBox(e, esp, v);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    private Region separador() {
        Region r = new Region();
        r.getStyleClass().add("cb-separador");
        r.setPrefHeight(1);
        r.setMinHeight(1);
        return r;
    }

    private void soloMonto(TextField t) {
        t.textProperty().addListener((o, v, n) -> {
            if (!n.matches("\\d{0,6}(\\.\\d{0,2})?")) {
                t.setText(v);
            }
        });
    }

    private static boolean esEfectivo(MetodoPago m) {
        return m.getNombre() != null && m.getNombre().toLowerCase(Locale.ROOT).contains("efectivo");
    }

    private static double leerMonto(String s) {
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static double redondear(double x) {
        return Math.round(x * 100.0) / 100.0;
    }

    private static String soles(double x) {
        return String.format(Locale.US, "S/ %.2f", x);
    }

    /** Fila de botones que salta de línea si no entra. */
    private static class FlowPaneSimple {
        private final javafx.scene.layout.FlowPane pane = new javafx.scene.layout.FlowPane(8, 8);
        void add(Node n) { pane.getChildren().add(n); }
        Node getNodo() { return pane; }
    }
}
