package botica.view;

import botica.util.Dinero;
import botica.Contexto;
import botica.controller.VentaController;
import botica.exception.AccesoDatosException;
import botica.model.catalogo.TipoDocumento;
import botica.model.contrato.IVendedor;
import botica.model.persona.Cliente;
import botica.util.ReglaDocumento;
import botica.util.TipoEmpresa;
import botica.model.venta.MetodoPago;
import botica.model.venta.Venta;
import botica.util.Configuracion;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

/**
 * Pantalla "Pago" del HTML: método (Efectivo / Tarjeta con POS simulado), comprobante y confirmación.
 * La venta se arma y se guarda en MySQL con la lógica de VentaController.
 * El POS es un caso de uso externo: aquí se simula (Aprobar, Rechazar o No responder).
 */
public class PagoView {
    private static final int POS_LIMITE_SEG = 30;
    private static final double MONTO_DNI_OBLIGATORIO = 700;

    private enum EstadoPos { INACTIVO, ESPERANDO, APROBADO, RECHAZADO, ERROR }

    private final IVendedor usuario;
    private final CarritoVenta carrito;
    private final BarraVentas barra;
    private final Navegador nav;
    private final VentaController ventas = Contexto.venta();

    private final VBox raiz = new VBox();
    private final StackPane slotBarra = new StackPane();

    // Estado
    private String metodo;               // "Efectivo", "Tarjeta" o null
    private EstadoPos pos = EstadoPos.INACTIVO;
    private int segRestantes;
    private boolean cobrado;
    private boolean puntos;
    private int numVenta;
    private double pagoCon = -1;
    private Timeline tRespuesta;
    private Timeline tContador;

    // Izquierda
    private final Button opEfectivo = opcion("Efectivo");
    private final Button opTarjeta = opcion("Tarjeta");
    private final Label posEstado = Ui.label("Elige un método", "estado-box");
    private final VBox infoTarjeta = new VBox();
    private final Label pagoImporte = Ui.label("", "grande");
    private final VBox infoEfectivo = new VBox();
    private final TextField montoRecibido = new TextField();
    private final Label pagoVuelto = Ui.label("S/ 0.00", "grande");
    private final Label posMsg = Ui.label("", "msg-box");
    private final HBox posSimBox = new HBox(10);
    private final ComboBox<String> posSimulador = new ComboBox<>();
    private final Label posContador = Ui.label("", "pos-contador");
    private final VBox posError = new VBox(10);
    private final Label posErrorTit = Ui.label("Error de pago", "pos-error-tit");
    private final Button opBoleta = opcion("Boleta");
    private final Button opFactura = opcion("Factura");
    private final VBox bloqueBoleta = new VBox(10);
    private final CheckBox chkPuntos = new CheckBox("Registrar cliente / acumular puntos");
    private final Label alertaDni = Ui.label("", "alerta");
    private final VBox campoDni;
    private final Label lblDni;
    private final TextField dni = new TextField();
    private final Label clienteVarios = Ui.label("Sin documento: la boleta saldrá como CLIENTE VARIOS.", "nota-pago");
    private final ComboBox<TipoDocumento> tipoDoc = new ComboBox<>();   // tipos de la tabla tipo_documento (sin RUC)
    private final Label errorDoc = Ui.label("", "alerta");
    private final TextField nuevoNombre = new TextField();
    private final TextField nuevoApellido = new TextField();
    private final HBox bloqueNuevo = new HBox(16);
    private Boolean clienteRegistrado;      // null = aún no se sabe
    private String nombreCliente = "";
    private final GridPane bloqueFactura = new GridPane();
    private final TextField ruc = new TextField();
    private final TextField razon = new TextField();
    private final ComboBox<TipoEmpresa> tipoEmpresa = new ComboBox<>();   // las 12 formas de empresa que reciben factura
    private final Label errorRuc = Ui.label("", "alerta");
    private final Label vistaRazon = Ui.label("", "nota-pago");
    private Label lblRuc;
    private Label lblRazon;
    private final Label lineaEfectivo = Ui.label("", "nota-pago");
    private final Button posEnviar = Ui.boton("Enviar al terminal", "pos-enviar");

    // Derecha
    private final Label pagoNum = Ui.label("", "sec-tit");
    private final Label pagoProd = Ui.label("", "b");
    private final VBox listaProductos = new VBox(10);
    private String firmaLista = "";
    private boolean activa;
    private final Label pagoTotal = Ui.label("", "grande-xl");
    private final Label ventaMsg = Ui.label("", "msg-box");
    private final Button confirmar = Ui.boton("Confirmar", "btn-oscuro");
    private final Label ventaEstado = Ui.label("", "estado-box");
    // Venta directa de controlados: datos del cliente y de la receta dentro de esta pantalla
    private final VBox slotControlados = new VBox(10);
    private final Label avisoControlado = Ui.label("", "alerta");
    private final Button cancelarVenta = Ui.boton("Cancelar venta", "btn-cancelar-venta");
    private DatosControladosForm formControlados;
    private Label secControlados;
    private Node secCompNodo;
    private Node opcCompNodo;

    public PagoView(IVendedor usuario, CarritoVenta carrito, BarraVentas barra, Navegador nav) {
        this.usuario = usuario;
        this.carrito = carrito;
        this.barra = barra;
        this.nav = nav;
        carrito.alCambiar(this::alCambiarCarrito);
        campoDni = Ui.campo("Documento", dni);
        lblDni = (Label) campoDni.getChildren().get(0);
        construir();
    }

    public Parent getRaiz() {
        return raiz;
    }

    // ------------------------------------------------------------------
    // Construcción (una sola vez)
    // ------------------------------------------------------------------
    private void construir() {
        raiz.getStyleClass().add("vista");
        VBox.setMargin(slotBarra, new Insets(0, 0, 24, 0));
        Label h1 = Ui.label("Pago", "titulo-vista");
        VBox.setMargin(h1, new Insets(8, 0, 16, 0));

        VBox izq = construirIzquierda();
        VBox der = construirDerecha();
        HBox grid = new HBox(16, izq, der);
        HBox.setHgrow(izq, Priority.ALWAYS);
        der.setPrefWidth(350);
        der.setMinWidth(320);

        raiz.getChildren().addAll(slotBarra, Ui.crumb("Pago", () -> nav.irInicio(false)), h1, grid);
    }

    private VBox construirIzquierda() {
        opEfectivo.setOnAction(e -> elegirMetodo("Efectivo"));
        opTarjeta.setOnAction(e -> elegirMetodo("Tarjeta"));
        HBox.setHgrow(opEfectivo, Priority.ALWAYS);
        HBox.setHgrow(opTarjeta, Priority.ALWAYS);
        HBox.setHgrow(posEstado, Priority.ALWAYS);
        posEstado.setMaxWidth(Double.MAX_VALUE);
        HBox opcMetodo = new HBox(12, opEfectivo, opTarjeta, posEstado);
        opcMetodo.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        // Tarjeta: terminal e importe enviado al POS
        HBox it = new HBox(Ui.dato("Terminal", "POS-02 · Caja 01", "b"), Ui.espacio(),
                new VBox(2, Ui.label("Importe enviado al POS", "small"), pagoImporte), Ui.espacio());
        infoTarjeta.getChildren().add(it);

        // Efectivo: monto recibido y vuelto
        Ui.soloMonto(montoRecibido);
        montoRecibido.setPromptText("S/ 0.00");
        montoRecibido.textProperty().addListener((o, a, n) -> actualizar());
        VBox campoMonto = Ui.campo("Monto recibido", montoRecibido);
        HBox.setHgrow(campoMonto, Priority.ALWAYS);
        campoMonto.setMaxWidth(360);
        VBox vuelto = new VBox(2, Ui.label("Vuelto", "small"), pagoVuelto);
        HBox ie = new HBox(16, campoMonto, vuelto);
        ie.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        infoEfectivo.getChildren().add(ie);

        posMsg.setMaxWidth(Double.MAX_VALUE);
        posMsg.setWrapText(true);

        // Simulador del POS (caso de uso externo)
        posSimulador.getItems().addAll("Aprobar", "Rechazar", "No responder");
        posSimulador.getSelectionModel().selectFirst();
        posSimulador.getStyleClass().add("pos-sim-select");
        posSimBox.getChildren().addAll(Ui.label("SIMULADOR POS", "pos-sim-etiq"), posSimulador);
        posSimBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Button posReintentar = Ui.boton("Reintentar", "btn-claro");
        posReintentar.setOnAction(e -> iniciarPos());
        Button posCancelar = Ui.boton("Cancelar", "btn-claro");
        posCancelar.setOnAction(e -> { limpiarPos(); pos = EstadoPos.INACTIVO; metodo = null; actualizar(); });
        posError.getChildren().addAll(posErrorTit, new HBox(10, posReintentar, posCancelar));
        posError.getStyleClass().add("pos-error");

        // Comprobante
        opBoleta.setOnAction(e -> { if (!cobrado) { carrito.setFactura(false); actualizar(); } });
        opFactura.setOnAction(e -> { if (!cobrado) { carrito.setFactura(true); actualizar(); } });
        HBox.setHgrow(opBoleta, Priority.ALWAYS);
        HBox.setHgrow(opFactura, Priority.ALWAYS);
        HBox opcComp = new HBox(12, opBoleta, opFactura);

        chkPuntos.getStyleClass().add("check");
        chkPuntos.setOnAction(e -> { puntos = chkPuntos.isSelected(); actualizar(); });
        tipoDoc.getStyleClass().add("filtro-select");
        tipoDoc.setMaxWidth(360);
        tipoDoc.setConverter(new StringConverter<>() {
            @Override
            public String toString(TipoDocumento t) {
                return t == null ? "" : ReglaDocumento.de(t.getNombre()).getNombreCorto();
            }

            @Override
            public TipoDocumento fromString(String s) {
                return null;
            }
        });
        tipoDoc.setOnAction(e -> alCambiarTipoDoc());
        // Solo deja escribir lo que el tipo elegido permite (largo y caracteres)
        dni.textProperty().addListener((o, a, n) -> {
            String f = reglaActual().filtrar(n);
            if (!f.equals(n)) {
                dni.setText(f);
                return;
            }
            consultarCliente();
            actualizar();
        });
        campoDni.setMaxWidth(360);
        alertaDni.setWrapText(true);
        alertaDni.setMaxWidth(Double.MAX_VALUE);
        errorDoc.setWrapText(true);
        errorDoc.setMaxWidth(Double.MAX_VALUE);
        Ui.soloLetras(nuevoNombre);
        Ui.soloLetras(nuevoApellido);
        nuevoNombre.textProperty().addListener((o, a, n) -> actualizar());
        nuevoApellido.textProperty().addListener((o, a, n) -> actualizar());
        VBox campoNombre = Ui.campo("Nombres del cliente nuevo", nuevoNombre);
        VBox campoApellido = Ui.campo("Apellidos del cliente nuevo", nuevoApellido);
        HBox.setHgrow(campoNombre, Priority.ALWAYS);
        HBox.setHgrow(campoApellido, Priority.ALWAYS);
        bloqueNuevo.getChildren().addAll(campoNombre, campoApellido);
        bloqueBoleta.getChildren().addAll(chkPuntos, alertaDni, tipoDoc, campoDni, errorDoc, bloqueNuevo, clienteVarios);
        for (Node n : bloqueBoleta.getChildren()) {
            n.managedProperty().bind(n.visibleProperty());
        }

        Ui.soloDigitos(ruc, 11);
        ruc.setPromptText("00000000000");
        razon.setPromptText("Razón social");
        tipoEmpresa.getItems().setAll(TipoEmpresa.todos());
        tipoEmpresa.setPromptText("Elige el tipo de empresa");
        tipoEmpresa.getStyleClass().add("filtro-select");
        tipoEmpresa.setMaxWidth(Double.MAX_VALUE);
        tipoEmpresa.setOnAction(e -> {
            etiquetasTipoEmpresa();
            actualizar();
        });
        errorRuc.setWrapText(true);
        errorRuc.setMaxWidth(Double.MAX_VALUE);
        errorRuc.managedProperty().bind(errorRuc.visibleProperty());
        vistaRazon.setWrapText(true);
        vistaRazon.setMaxWidth(Double.MAX_VALUE);
        vistaRazon.managedProperty().bind(vistaRazon.visibleProperty());
        ruc.textProperty().addListener((o, a, n) -> actualizar());
        // La razón social con sus siglas debe caber en el campo nombre del cliente (60 caracteres)
        razon.textProperty().addListener((o, a, n) -> {
            if (n != null && n.length() > 42) {
                razon.setText(a);
            }
        });
        razon.textProperty().addListener((o, a, n) -> actualizar());
        bloqueFactura.setHgap(16);
        bloqueFactura.setVgap(10);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        bloqueFactura.getColumnConstraints().addAll(c1, c2);
        VBox campoRuc = Ui.campo("RUC", ruc);
        lblRuc = (Label) campoRuc.getChildren().get(0);
        VBox campoRazon = Ui.campo("Razón social", razon);
        lblRazon = (Label) campoRazon.getChildren().get(0);
        VBox campoTipoEmpresa = new VBox(4, Ui.label("Tipo de empresa", "campo-label"), tipoEmpresa);
        bloqueFactura.add(campoTipoEmpresa, 0, 0, 2, 1);
        bloqueFactura.add(campoRuc, 0, 1);
        bloqueFactura.add(campoRazon, 1, 1);
        bloqueFactura.add(errorRuc, 0, 2, 2, 1);
        bloqueFactura.add(vistaRazon, 0, 3, 2, 1);
        etiquetasTipoEmpresa();

        posEnviar.setOnAction(e -> iniciarPos());

        Label secComp = Ui.label("Comprobante", "sec-tit");
        VBox.setMargin(secComp, new Insets(14, 0, 0, 0));
        secControlados = Ui.label("Datos para el Libro de Control", "sec-tit");
        VBox.setMargin(secControlados, new Insets(14, 0, 0, 0));
        slotControlados.getChildren().add(secControlados);
        secCompNodo = secComp;
        opcCompNodo = opcComp;
        VBox izq = new VBox(14, Ui.label("Método de pago", "sec-tit"), opcMetodo, infoTarjeta, infoEfectivo,
                posMsg, posSimBox, posContador, posError, secComp, opcComp, bloqueBoleta,
                bloqueFactura, lineaEfectivo, posEnviar, slotControlados);
        for (Node n : new Node[]{infoTarjeta, infoEfectivo, posSimBox, posContador, posError, bloqueBoleta,
                bloqueFactura, lineaEfectivo, posEnviar, slotControlados, secComp, opcComp}) {
            n.managedProperty().bind(n.visibleProperty());
        }
        izq.getStyleClass().add("pago-card");
        return izq;
    }

    private VBox construirDerecha() {
        confirmar.setMaxWidth(Double.MAX_VALUE);
        avisoControlado.setWrapText(true);
        avisoControlado.setMaxWidth(Double.MAX_VALUE);
        avisoControlado.managedProperty().bind(avisoControlado.visibleProperty());
        avisoControlado.setVisible(false);
        cancelarVenta.managedProperty().bind(cancelarVenta.visibleProperty());
        cancelarVenta.setOnAction(e -> ConfirmarModal.confirmar("Cancelar venta",
                "¿Cancelar esta venta?", "Se vacía el carrito y vuelves al catálogo.", "Cancelar venta",
                () -> carrito.vaciar()));
        confirmar.setOnAction(e -> confirmar());
        ventaMsg.setMaxWidth(Double.MAX_VALUE);
        ventaMsg.setWrapText(true);
        ventaEstado.setMaxWidth(Double.MAX_VALUE);
        Label nota = Ui.envolver(Ui.label("", "nota-pago"));
        nota.setVisible(false);
        nota.setManaged(false);

        ScrollPane spProductos = new ScrollPane(listaProductos);
        spProductos.setFitToWidth(true);
        spProductos.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        spProductos.setMaxHeight(300);
        spProductos.getStyleClass().add("sin-fondo");

        cancelarVenta.setMaxWidth(Region.USE_PREF_SIZE);
        HBox cabeceraVenta = new HBox(10, pagoNum, Ui.espacio(), cancelarVenta);
        cabeceraVenta.setAlignment(Pos.CENTER_LEFT);
        VBox der = new VBox(14, cabeceraVenta,
                new VBox(2, Ui.label("Productos", "small"), pagoProd),
                spProductos,
                new VBox(2, Ui.label("Total a cobrar", "small"), pagoTotal),
                ventaMsg, Ui.espacio(), avisoControlado, confirmar, nota, ventaEstado);
        der.getStyleClass().addAll("pago-card", "resumen");
        return der;
    }

    private static Button opcion(String texto) {
        Circle dot = new Circle(4);
        dot.getStyleClass().add("dot");
        Button b = new Button(texto, dot);
        b.getStyleClass().add("opc");
        b.setMaxWidth(Double.MAX_VALUE);
        return b;
    }

    // ------------------------------------------------------------------
    // Entrar a Pago (desde "Procesar Pago")
    // ------------------------------------------------------------------
    public void iniciar() {
        activa = true;
        slotBarra.getChildren().setAll(barra.getRaiz());
        limpiarPos();
        if (tipoDoc.getItems().isEmpty()) {
            cargarTiposDoc();
        }
        if (!ventas.hayVentaEnCurso()) {
            metodo = null;
            pos = EstadoPos.INACTIVO;
            cobrado = false;
            puntos = false;
            pagoCon = -1;
            cargarTiposDoc();
            ruc.clear();
            razon.clear();
            tipoEmpresa.setValue(null);
            nuevoNombre.clear();
            nuevoApellido.clear();
            montoRecibido.clear();
            try {
                numVenta = ventas.siguienteIdVenta();
            } catch (AccesoDatosException e) {
                numVenta = 0;
            }
            if (carrito.getDerivada() != null && carrito.getDerivada().documentoCliente() != null) {
                dni.setText(carrito.getDerivada().documentoCliente());   // el cliente de la receta
            }
            if (carrito.getReceta() != null) {
                // Venta directa de controlados: el cliente es el de la receta y solo se emite boleta
                carrito.setFactura(false);
                Cliente cr = carrito.getReceta().getCliente();
                for (TipoDocumento t : tipoDoc.getItems()) {
                    if (t.getIdTipoDocumento() == cr.getTipoDocumento().getIdTipoDocumento()) {
                        tipoDoc.setValue(t);
                    }
                }
                dni.setText(cr.getNroDocumento());
            }
            if (carrito.isControladoDirecto() && carrito.getMetodoElegido() != null) {
                metodo = carrito.getMetodoElegido();   // el que se eligió en el panel lateral
            }
        }
        prepararControlados();
        actualizar();
    }

    /** Muestra u oculta el formulario de cliente y receta según el tipo de venta. */
    private void prepararControlados() {
        if (carrito.isControladoDirecto() && usuario instanceof botica.model.persona.Quimico q) {
            if (formControlados == null) {
                formControlados = new DatosControladosForm(q, carrito, this::actualizar);
                slotControlados.getChildren().setAll(secControlados, formControlados.getRaiz());
            }
        } else {
            formControlados = null;
            slotControlados.getChildren().setAll(secControlados);
        }
    }

    /** Al salir de Pago se detiene el POS (igual que el HTML). */
    public void salir() {
        activa = false;
        limpiarPos();
        if (pos == EstadoPos.ESPERANDO) {
            pos = EstadoPos.INACTIVO;
        }
    }

    private void elegirMetodo(String m) {
        if (cobrado) {
            return;
        }
        metodo = m;
        limpiarPos();
        pos = EstadoPos.INACTIVO;
        actualizar();
    }

    // ------------------------------------------------------------------
    // POS simulado
    // ------------------------------------------------------------------
    private void limpiarPos() {
        if (tRespuesta != null) {
            tRespuesta.stop();
        }
        if (tContador != null) {
            tContador.stop();
        }
    }

    private void iniciarPos() {
        limpiarPos();
        pos = EstadoPos.ESPERANDO;
        segRestantes = POS_LIMITE_SEG;
        String resp = posSimulador.getValue();

        if ("Aprobar".equals(resp) || "Rechazar".equals(resp)) {
            boolean aprueba = "Aprobar".equals(resp);
            tRespuesta = new Timeline(new KeyFrame(Duration.seconds(aprueba ? 3 : 4), e -> {
                if (pos != EstadoPos.ESPERANDO) {
                    return;
                }
                tContador.stop();
                if (aprueba) {
                    pos = EstadoPos.APROBADO;
                    actualizar();
                } else {
                    pos = EstadoPos.RECHAZADO;
                    registrarRechazo();
                }
            }));
            tRespuesta.play();
        }
        tContador = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            segRestantes = Math.max(0, segRestantes - 1);
            if (segRestantes == 0 && pos == EstadoPos.ESPERANDO) {
                pos = EstadoPos.ERROR;
                tContador.stop();
            }
            actualizar();
        }));
        tContador.setCycleCount(POS_LIMITE_SEG);
        tContador.play();
        actualizar();
    }

    // El terminal rechazó: es un intento de pago que se registra en la venta
    private void registrarRechazo() {
        String msg = cobrarEnBackend(false);
        actualizar();
        if (msg != null) {
            posMsg.setText(msg);
            return;
        }
        mostrarRechazado();
    }

    // ------------------------------------------------------------------
    // Pintar todo según el estado (como actualizarPago() del HTML)
    // ------------------------------------------------------------------
    // Cambiaron las cantidades (aquí o en el panel Cobrar venta) mientras se está en Pago
    private void alCambiarCarrito() {
        if (!activa || cobrado) {
            return;
        }
        if (carrito.estaVacio()) {
            limpiarPos();
            pos = EstadoPos.INACTIVO;
            metodo = null;
            formControlados = null;
            descartarVenta();
            nav.irInicio(false);
            return;
        }
        if (formControlados != null) {
            formControlados.refrescarLineas();
        }
        // Si ya había una venta armada (pago rechazado), se descarta: el stock vuelve y se rearma al confirmar
        if (ventas.hayVentaEnCurso()) {
            descartarVenta();
            try {
                numVenta = ventas.siguienteIdVenta();
            } catch (AccesoDatosException e) {
                numVenta = 0;
            }
        }
        actualizar();
    }

    // Mientras el POS espera o aprobó el cobro no se puede tocar la cantidad (el monto ya se envió)
    private boolean listaEditable() {
        return !cobrado && pos != EstadoPos.ESPERANDO && pos != EstadoPos.APROBADO;
    }

    private void pintarProductos() {
        boolean editable = listaEditable();
        StringBuilder firma = new StringBuilder(editable ? "E" : "L");
        for (CarritoVenta.Linea l : carrito.getLineas()) {
            firma.append('|').append(l.getItem().getMedicamento().getIdMedicamento()).append(':').append(l.getCantidad());
        }
        if (firma.toString().equals(firmaLista)) {
            return;
        }
        firmaLista = firma.toString();
        listaProductos.getChildren().clear();
        for (CarritoVenta.Linea l : carrito.getLineas()) {
            listaProductos.getChildren().add(CobroPanel.item(carrito, l, editable));
        }
    }

    private void actualizar() {
        double tot = Ui.r2(carrito.getTotal());
        boolean factura = carrito.isFactura();
        int prods = carrito.getLineas().size();
        int unidades = carrito.getUnidades();

        pagoNum.setText("Venta " + numeroVenta());
        pagoProd.setText(prods + " " + (prods == 1 ? "producto" : "productos") + " · "
                + unidades + " " + (unidades == 1 ? "unidad" : "unidades"));
        pagoTotal.setText(Ui.soles(tot));
        pagoImporte.setText(Ui.soles(tot));
        pintarProductos();

        marcar(opEfectivo, "Efectivo".equals(metodo));
        marcar(opTarjeta, "Tarjeta".equals(metodo));
        marcar(opBoleta, !factura);
        marcar(opFactura, factura);

        String est = "Elige un método";
        String msg = "Elige un método de pago para continuar.";
        if ("Efectivo".equals(metodo)) {
            est = "Pago en efectivo";
            msg = "Ingresa el monto recibido. Debe cubrir el total.";
        }
        if ("Tarjeta".equals(metodo)) {
            switch (pos) {
                case INACTIVO -> { est = "Listo para enviar"; msg = "Pulsa Enviar al terminal para cobrar con tarjeta."; }
                case ESPERANDO -> { est = "Esperando POS"; msg = "Esperando respuesta del terminal. No retires la tarjeta hasta finalizar."; }
                case APROBADO -> { est = "Aprobado"; msg = "Pago aprobado por el terminal."; }
                case RECHAZADO -> { est = "Rechazado"; msg = "El terminal rechazó el pago: Fondos insuficientes. Reintenta o cancela."; }
                case ERROR -> { est = "Error del POS"; msg = "Error: no se recibió respuesta del terminal en " + POS_LIMITE_SEG + " s."; }
            }
        }
        if (cobrado) {
            msg = "Pago registrado.";
        }
        posEstado.setText(est);
        posMsg.setText(msg);

        boolean tarjeta = "Tarjeta".equals(metodo);
        posError.setVisible(tarjeta && pos == EstadoPos.ERROR && !cobrado);
        posErrorTit.setText(pos == EstadoPos.RECHAZADO ? "Pago rechazado" : "Error de pago");
        posContador.setVisible(tarjeta && pos == EstadoPos.ESPERANDO && !cobrado);
        posContador.setText("Tiempo restante: " + segRestantes + " s");
        posSimBox.setVisible(tarjeta && !cobrado);
        posEnviar.setVisible(tarjeta && pos == EstadoPos.INACTIVO && !cobrado);
        infoTarjeta.setVisible(tarjeta);
        infoEfectivo.setVisible("Efectivo".equals(metodo));

        // Efectivo
        double rec = Ui.leer(montoRecibido.getText());
        boolean recOk = !Double.isNaN(rec) && tot > 0 && rec >= tot;
        double montoVuelto = recOk ? Dinero.de(rec).restar(Dinero.de(tot)).aDouble() : 0;
        pagoVuelto.setText(Ui.soles(montoVuelto));
        boolean verLinea = "Efectivo".equals(metodo) && !Double.isNaN(rec);
        lineaEfectivo.setVisible(false);
        lineaEfectivo.setText(verLinea ? "Si eliges efectivo: recibido " + Ui.soles(rec) + " · vuelto "
                + Ui.soles(montoVuelto) + "." : "");
        boolean validoPago = "Efectivo".equals(metodo) ? recOk : (tarjeta && pos == EstadoPos.APROBADO);

        // Comprobante
        bloqueBoleta.setVisible(!factura);
        bloqueFactura.setVisible(factura);
        List<String> motivos = new ArrayList<>();
        if (llevaReceta()) {
            motivos.add("la venta incluye medicamento con receta");
        }
        if (tot > MONTO_DNI_OBLIGATORIO) {
            motivos.add("el monto supera " + Ui.soles(MONTO_DNI_OBLIGATORIO));
        }
        boolean dniObl = !motivos.isEmpty();
        boolean mostrarDni = dniObl || puntos;
        chkPuntos.setSelected(dniObl || puntos);
        alertaDni.setVisible(dniObl);
        alertaDni.setText("ALERTA · Documento del cliente obligatorio: " + String.join(" y ", motivos) + ".");
        ReglaDocumento regla = reglaActual();
        tipoDoc.setVisible(mostrarDni);
        campoDni.setVisible(mostrarDni);
        lblDni.setText(regla.etiqueta() + (dniObl ? " · obligatorio" : ""));
        clienteVarios.setVisible(!mostrarDni);

        String nro = dni.getText();
        boolean docOk = regla.esValido(nro);
        String aviso = "";
        String claseAviso = "alerta";
        if (!nro.isEmpty() && !docOk) {
            aviso = regla.mensajeFormato();
        } else if (docOk && Boolean.TRUE.equals(clienteRegistrado)) {
            aviso = "Cliente: " + nombreCliente;
            claseAviso = "nota-pago";
        }
        errorDoc.getStyleClass().removeAll("alerta", "nota-pago");
        errorDoc.getStyleClass().add(claseAviso);
        errorDoc.setText(aviso);
        errorDoc.setVisible(mostrarDni && !aviso.isEmpty());
        boolean clienteNuevo = docOk && Boolean.FALSE.equals(clienteRegistrado);
        bloqueNuevo.setVisible(mostrarDni && clienteNuevo);
        boolean nuevoOk = !clienteNuevo
                || (ReglaDocumento.SOLO_LETRAS.matcher(nuevoNombre.getText().trim()).matches()
                && ReglaDocumento.SOLO_LETRAS.matcher(nuevoApellido.getText().trim()).matches());
        boolean dniOk = docOk && nuevoOk;
        TipoEmpresa te = tipoEmpresa.getValue();
        String txtRuc = ruc.getText();
        String msgRuc = null;
        if (te == null) {
            msgRuc = "Elige el tipo de empresa para validar el RUC.";
        } else if (txtRuc.length() >= 2 && !txtRuc.startsWith(te.getPrefijoRuc())) {
            msgRuc = "Para " + (te.esPersonaNatural() ? "Persona Natural con Negocio" : te.getEtiqueta())
                    + " el RUC debe empezar con " + te.getPrefijoRuc() + ".";
        } else if (txtRuc.length() == 11) {
            msgRuc = te.validarRuc(txtRuc);
        }
        boolean rucOk = te != null && te.validarRuc(txtRuc) == null;
        boolean razonOk = !razon.getText().isBlank();
        errorRuc.setText(msgRuc == null ? "" : msgRuc);
        errorRuc.setVisible(factura && msgRuc != null);
        boolean verVista = factura && te != null && razonOk;
        vistaRazon.setVisible(verVista);
        vistaRazon.setText(verVista ? "Se emitirá a nombre de: " + te.formatearRazonSocial(razon.getText()) : "");
        boolean validoComp = !factura ? (!mostrarDni || dniOk) : (rucOk && razonOk);
        boolean controlado = carrito.isControladoDirecto() && formControlados != null;
        slotControlados.setVisible(controlado);
        for (Node n : new Node[]{secCompNodo, opcCompNodo}) {
            n.setVisible(!controlado);
        }
        if (controlado) {
            bloqueBoleta.setVisible(false);
            bloqueFactura.setVisible(false);
            String falta = formControlados.validar();
            validoComp = falta == null;
            formControlados.bloquear(cobrado);
            avisoControlado.setText(falta == null || cobrado ? "" : falta);
        } else {
            avisoControlado.setText("");
        }
        avisoControlado.setVisible(!avisoControlado.getText().isEmpty());

        // Bloqueo tras cobrar
        for (Node n : new Node[]{opEfectivo, opTarjeta, montoRecibido, opBoleta, opFactura, tipoDoc, dni, nuevoNombre, nuevoApellido, ruc, razon, tipoEmpresa, posEnviar}) {
            n.setDisable(cobrado);
        }
        chkPuntos.setDisable(cobrado || dniObl);
        if (carrito.getReceta() != null && !cobrado) {
            // el cliente y el tipo de comprobante ya quedaron fijados por la receta
            opFactura.setDisable(true);
            tipoDoc.setDisable(true);
            dni.setDisable(true);
        }

        boolean valido = !cobrado && tot > 0 && validoPago && validoComp;
        confirmar.setDisable(!valido);
        cancelarVenta.setVisible(!cobrado);
        ventaMsg.setText(cobrado ? "Venta cobrada correctamente." : "La venta aún no ha sido cobrada.");
        ventaEstado.setText("Estado: " + (cobrado ? "Cobrado" : "Pendiente"));
    }

    private void marcar(Button b, boolean sel) {
        b.getStyleClass().remove("sel");
        if (sel) {
            b.getStyleClass().add("sel");
        }
    }

    private boolean llevaReceta() {
        if (carrito.getReceta() != null) {
            return true;
        }
        for (CarritoVenta.Linea l : carrito.getLineas()) {
            if (l.getItem().getMedicamento().isRequiereReceta()) {
                return true;
            }
        }
        return false;
    }

    private String numeroVenta() {
        Venta v = ventas.getVentaActual();
        int n = (v != null && v.getIdVenta() > 0) ? v.getIdVenta() : numVenta;
        return String.format("V-%06d", n);
    }

    // ------------------------------------------------------------------
    // Confirmar: cliente -> venta -> cobro aprobado
    // ------------------------------------------------------------------
    private void confirmar() {
        if (confirmar.isDisabled()) {
            return;
        }
        if ("Efectivo".equals(metodo)) {
            pagoCon = Ui.leer(montoRecibido.getText());
        }
        List<CarritoVenta.Linea> vendidas = new ArrayList<>(carrito.getLineas());
        String error = cobrarEnBackend(true);
        if (error != null) {
            posMsg.setText(error);
            return;
        }
        cobrado = true;
        limpiarPos();
        actualizar();
        mostrarExitoso();
        avisarStock(vendidas);
    }

    // Tras pagar: sin stock -> rojo; en el mínimo o menos (pero > 0) -> ámbar; por encima del mínimo -> nada
    private void avisarStock(List<CarritoVenta.Linea> lineas) {
        StringBuilder sb = new StringBuilder();
        boolean hayAgotado = false;
        for (CarritoVenta.Linea l : lineas) {
            var it = l.getItem();
            int quedan = it.getStock() - l.getCantidad();
            int min = it.getMedicamento().getStockMinimo();
            if (quedan <= 0) {
                hayAgotado = true;
                sb.append(it.getNombreMostrado()).append(": sin stock (agotado)\n");
            } else if (quedan <= min) {
                sb.append(it.getNombreMostrado()).append(": stock bajo, quedan ")
                  .append(quedan).append(" (mínimo ").append(min).append(")\n");
            }
        }
        if (sb.length() > 0) {
            Aviso.mostrar(confirmar, sb.toString().stripTrailing(),
                    hayAgotado ? Aviso.Tipo.ERROR : Aviso.Tipo.ALERTA);
        }
    }

    /** Arma la venta (si hace falta) y registra el intento de pago. Devuelve el error o null. */
    private String cobrarEnBackend(boolean aprobado) {
        MetodoPago mp = metodoBd(metodo);
        if (mp == null) {
            return "No existe el método de pago \"" + metodo + "\" en la base de datos.";
        }
        try {
            Cliente cliente = carrito.isControladoDirecto() ? null : resolverCliente();
            botica.model.reporte.VentaDerivada derivada = carrito.getDerivada();
            if (carrito.isControladoDirecto() && carrito.getReceta() == null && formControlados != null) {
                // recién ahora se guardan el cliente y la receta: el pago ya está listo para cobrarse
                carrito.setReceta(formControlados.guardar());
            }
            if (carrito.isControladoDirecto() && carrito.getReceta() != null) {
                cliente = carrito.getReceta().getCliente();
            }
            if (!ventas.hayVentaEnCurso()) {
                if (derivada != null) {
                    // Controlado derivado: el Químico ya validó la receta, aquí solo se cobra
                    ventas.nuevaVentaDerivada(derivada.idVenta(), Contexto.derivacion().recetaDe(derivada));
                    if (cliente != null) {
                        ventas.getVentaActual().setCliente(cliente);
                    }
                } else if (carrito.getReceta() != null) {
                    ventas.nuevaVenta(carrito.getReceta().getCliente(), carrito.getReceta());
                } else {
                    ventas.nuevaVenta(cliente, null);
                }
                try {
                    for (CarritoVenta.Linea l : carrito.getLineas()) {
                        ventas.agregarProducto(l.getItem().getMedicamento(), l.getCantidad());
                    }
                } catch (RuntimeException e) {
                    descartarVenta();
                    throw e;
                }
            } else if (cliente != null || derivada == null) {
                ventas.getVentaActual().setCliente(cliente);
            }
            String ref = "Tarjeta".equals(metodo) ? "POS-02 · " + (aprobado ? "Aprobado" : "Código 51") : null;
            ventas.cobrar(mp, ref, aprobado);
            if (aprobado && derivada != null) {
                try {
                    Contexto.derivacion().cerrar(derivada.idVenta());   // ya quedó como venta cobrada
                } catch (RuntimeException ignorado) {
                    // la venta ya se cobró; la derivación vieja se puede quitar después
                }
            }
            return null;
        } catch (AccesoDatosException e) {
            return "No se pudo registrar el pago. Revisa que MySQL esté encendido.";
        } catch (RuntimeException e) {
            return e.getMessage();
        }
    }

    // Boleta: cliente por DNI (si se pidió). Factura: cliente por RUC; si no existe se registra con la razón social
    private Cliente resolverCliente() {
        if (!carrito.isFactura()) {
            if (!campoDni.isVisible() || dni.getText().isBlank()) {
                return null;
            }
            TipoDocumento tDoc = tipoDoc.getValue();
            if (tDoc == null) {
                throw new IllegalStateException("Elige el tipo de documento del cliente.");
            }
            Cliente c = Contexto.cliente().buscar(tDoc, dni.getText());
            if (c == null) {
                c = Contexto.cliente().registrar(tDoc, dni.getText(),
                        nuevoNombre.getText().trim(), nuevoApellido.getText().trim());
            }
            return c;
        }
        TipoDocumento tRuc = tipo("RUC");
        Cliente c = Contexto.cliente().buscar(tRuc, ruc.getText());
        if (c == null) {
            TipoEmpresa te = tipoEmpresa.getValue();
            String razonFinal = te == null ? razon.getText().trim() : te.formatearRazonSocial(razon.getText());
            c = Contexto.cliente().registrar(tRuc, ruc.getText(), razonFinal, null);
        }
        return c;
    }

    // ---- Tipo de documento de la boleta (DNI, Pasaporte, Carnet de extranjería, CPP; el RUC es solo de la factura)
    private ReglaDocumento reglaActual() {
        TipoDocumento t = tipoDoc.getValue();
        return ReglaDocumento.de(t == null ? "dni" : t.getNombre());
    }

    // Al elegir el tipo de empresa cambian el prefijo del RUC (10 o 20) y los textos de los campos
    private void etiquetasTipoEmpresa() {
        TipoEmpresa te = tipoEmpresa.getValue();
        if (te == null) {
            lblRuc.setText("RUC · 11 dígitos");
            lblRazon.setText("Razón social");
            razon.setPromptText("Razón social");
        } else if (te.esPersonaNatural()) {
            lblRuc.setText("RUC · 11 dígitos · empieza con 10");
            lblRazon.setText("Apellidos y nombres");
            razon.setPromptText("Apellidos y nombres");
        } else {
            lblRuc.setText("RUC · 11 dígitos · empieza con 20");
            lblRazon.setText("Razón social (sin las siglas)");
            razon.setPromptText("Ej.: Farmacia Lima");
        }
    }

    private void cargarTiposDoc() {
        try {
            List<TipoDocumento> lista = new ArrayList<>();
            TipoDocumento porDefecto = null;
            for (TipoDocumento t : Contexto.cliente().listarTiposDocumento()) {
                if ("ruc".equalsIgnoreCase(t.getNombre())) {
                    continue;
                }
                lista.add(t);
                if ("dni".equalsIgnoreCase(t.getNombre())) {
                    porDefecto = t;
                }
            }
            tipoDoc.getItems().setAll(lista);
            tipoDoc.setValue(porDefecto != null ? porDefecto : (lista.isEmpty() ? null : lista.get(0)));
        } catch (AccesoDatosException e) {
            tipoDoc.getItems().clear();
        }
        alCambiarTipoDoc();
    }

    private void alCambiarTipoDoc() {
        dni.clear();
        clienteRegistrado = null;
        nombreCliente = "";
        nuevoNombre.clear();
        nuevoApellido.clear();
        dni.setPromptText(reglaActual().getEjemplo());
        actualizar();
    }

    // Cuando el documento ya tiene el formato correcto, se busca al cliente para avisar si no está registrado
    private void consultarCliente() {
        clienteRegistrado = null;
        nombreCliente = "";
        TipoDocumento t = tipoDoc.getValue();
        if (t == null || !reglaActual().esValido(dni.getText())) {
            return;
        }
        try {
            Cliente c = Contexto.cliente().buscar(t, dni.getText());
            clienteRegistrado = c != null;
            if (c != null) {
                nombreCliente = (c.getNombre() + " " + (c.getApellido() == null ? "" : c.getApellido())).trim();
            }
        } catch (RuntimeException e) {
            clienteRegistrado = null;
        }
    }

    private TipoDocumento tipo(String nombre) {
        for (TipoDocumento t : Contexto.cliente().listarTiposDocumento()) {
            if (t.getNombre().equalsIgnoreCase(nombre)) {
                return t;
            }
        }
        throw new IllegalStateException("No existe el tipo de documento " + nombre + " en la base de datos.");
    }

    private MetodoPago metodoBd(String nombre) {
        if (nombre == null) {
            return null;
        }
        try {
            for (MetodoPago m : Contexto.catalogo().listarMetodosPago()) {
                if (m.getNombre() != null && m.getNombre().toLowerCase(Locale.ROOT).contains(nombre.toLowerCase(Locale.ROOT))) {
                    return m;
                }
            }
        } catch (AccesoDatosException e) {
            return null;
        }
        return null;
    }

    private void descartarVenta() {
        try {
            if (ventas.hayVentaEnCurso()) {
                ventas.abandonar();
            }
        } catch (RuntimeException ignorado) {
            // igual se limpia
        }
        ventas.terminarVenta();
    }

    // ------------------------------------------------------------------
    // Ventanas: pago exitoso / pago rechazado / comprobante
    // ------------------------------------------------------------------
    private void mostrarExitoso() {
        try {
            Contexto.reposicion().sincronizar(Contexto.sesion().getUsuarioActual().getId(), true);
        } catch (RuntimeException ignorado) {
            // la venta ya está cobrada: si falla la actualización, las solicitudes se ponen al día después
        }
        Venta v = ventas.getVentaActual();
        int id = v == null ? numVenta : v.getIdVenta();
        double total = v == null ? carrito.getTotal() : v.getTotal();

        Button volver = Ui.boton("Volver al inicio", "pe-btn", "pe-oscuro");
        Button registro = Ui.boton("Ver registro de ventas", "pe-btn");
        Button comprobante = Ui.boton("Ver comprobante", "pe-btn");
        volver.setOnAction(e -> terminar(() -> nav.irInicio(true)));
        registro.setOnAction(e -> terminar(() -> nav.irVista("anular")));
        comprobante.setOnAction(e -> verComprobante(id));
        for (Button b : new Button[]{volver, registro, comprobante}) {
            b.setMaxWidth(Double.MAX_VALUE);
        }
        HBox.setHgrow(volver, Priority.ALWAYS);
        HBox.setHgrow(registro, Priority.ALWAYS);

        Button cerrar = Ui.boton("✕", "x");
        cerrar.setOnAction(e -> terminar(() -> nav.irInicio(true)));
        HBox filaCab = new HBox(Ui.label("Pago exitoso", "pe-etiqueta"), Ui.espacio(), cerrar);
        filaCab.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        VBox t = new VBox(10,
                filaCab,
                Ui.label("Venta cobrada correctamente", "pe-titulo"),
                Ui.label("El pago se registró y el comprobante fue emitido.", "pe-sub"),
                datos3(Ui.dato("Venta", String.format("V-%06d", id), "b"),
                        Ui.dato("Total cobrado", Ui.soles(total), "b"),
                        Ui.dato("Método de pago", metodo, "b")),
                new HBox(10, volver, registro), comprobante);
        t.getStyleClass().add("pe-tarjeta");
        nav.mostrarModal(t);
    }

    private void terminar(Runnable despues) {
        ventas.terminarVenta();
        carrito.vaciar();
        formControlados = null;
        cobrado = false;
        nav.cerrarModal();
        despues.run();
    }

    private void verComprobante(int idVenta) {
        nav.mostrarModal(ComprobanteDoc.crear(idVenta, this::mostrarExitoso, pagoCon));
    }

    private void mostrarRechazado() {
        Venta v = ventas.getVentaActual();
        boolean sigue = ventas.hayVentaEnCurso();
        double importe = v == null ? carrito.getTotal() : v.getTotal();

        Button reintentar = Ui.boton("Reintentar", "pr-btn", "pr-oscuro");
        Button cambiar = Ui.boton("Cambiar método", "pr-btn");
        Button cancelar = Ui.boton("Cancelar venta", "pr-btn");
        reintentar.setOnAction(e -> { nav.cerrarModal(); iniciarPos(); });
        cambiar.setOnAction(e -> { nav.cerrarModal(); limpiarPos(); pos = EstadoPos.INACTIVO; metodo = null; actualizar(); });
        cancelar.setOnAction(e -> {
            nav.cerrarModal();
            limpiarPos();
            pos = EstadoPos.INACTIVO;
            metodo = null;
            descartarVenta();
            nav.irInicio(false);
        });
        reintentar.setDisable(!sigue);
        cambiar.setDisable(!sigue);
        for (Button b : new Button[]{reintentar, cambiar, cancelar}) {
            b.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(b, Priority.ALWAYS);
        }

        String sub = sigue ? "El POS informó fondos insuficientes. La venta no se ha cobrado."
                : "Se alcanzó el máximo de " + Configuracion.MAX_INTENTOS_PAGO + " intentos. La venta quedó rechazada.";
        String aviso = sigue ? "Los lotes reservados se conservan para reintentar." : "Los lotes reservados se liberaron.";
        Label avisoL = Ui.label(aviso, "pr-aviso");
        avisoL.setMaxWidth(Double.MAX_VALUE);

        VBox t = new VBox(10,
                Ui.label("Pago rechazado", "pe-etiqueta"),
                Ui.label("No se pudo completar el pago", "pe-titulo"),
                Ui.envolver(Ui.label(sub, "pe-sub")),
                datos3(Ui.dato("Venta", numeroVenta(), "b"),
                        Ui.dato("Importe", Ui.soles(importe), "b"),
                        Ui.dato("Respuesta del terminal", "Código 51 · POS-02", "b")),
                avisoL, new HBox(10, reintentar, cambiar, cancelar),
                Ui.label("Al cancelar se liberan los lotes reservados y se registra el motivo.", "pr-nota"));
        t.getStyleClass().add("pe-tarjeta");
        nav.mostrarModal(t);
    }

    private GridPane datos3(Node a, Node b, Node c) {
        GridPane g = new GridPane();
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3);
            g.getColumnConstraints().add(cc);
        }
        g.add(a, 0, 0);
        g.add(b, 1, 0);
        g.add(c, 2, 0);
        g.setPadding(new Insets(8, 0, 4, 0));
        return g;
    }
}
