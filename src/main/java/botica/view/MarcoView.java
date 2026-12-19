package botica.view;

import botica.Contexto;
import botica.util.SegundoPlano;
import botica.model.contrato.IVendedor;
import botica.model.persona.Persona;
import botica.model.persona.Administrador;
import botica.model.persona.Quimico;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.TextAlignment;
import javafx.scene.transform.Scale;

public class MarcoView implements Navegador {
    private static final double ANCHO_SIDEBAR = 72;

    private static final String IC_MENU = "M1 5h22M1 12h22M1 19h22";
    private static final String IC_CUENTA = "M12 4a4 4 0 1 0 0 8a4 4 0 1 0 0-8z M4 21c0-4.5 3.5-7 8-7s8 2.5 8 7";
    private static final String IC_INICIO = "M3 11l9-8 9 8v10H3z M9 21v-7h6v7";
    private static final String IC_CONSULTAR = "M3 3h18v18H3z M8 3v18 M11 8h6 M11 12h6 M11 16h6";
    private static final String IC_REGISTRAR = "M10 4a4 4 0 1 0 0 8a4 4 0 1 0 0-8z M2 21c0-4.5 3.5-7 8-7s8 2.5 8 7 M19 3v6 M16 6h6";
    private static final String IC_ANULAR = "M5 3h14v15l-3 3H5z M8 8h8 M8 12h8 M8 16h5";
    private static final String IC_CAJA = "M3 3h18v6H3z M5 9v12h14V9 M9 13h6";
    private static final String IC_LIBRO = "M5 3h12a2 2 0 0 1 2 2v16H7a2 2 0 0 1 -2-2z M9 8h6 M9 12h6 M9 16h4";
    private static final String IC_GESTION = "M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z";
    private static final String IC_FARMACIA = "M10 3h4v7h7v4h-7v7h-4v-7H3v-4h7z";
    private static final String IC_VENDER = "M3 4h3l2 11h10l2-8H7 M9 20h.01 M17 20h.01";
    private static final String IC_CONTROLADAS = "M4 20V10 M10 20V4 M16 20v-8 M22 20H2";
    private static final String IC_RECETAS = "M6 3h9l4 4v14H6z M14 3v5h5 M9 13h7 M9 17h5";
    private static final String IC_VENCER = "M12 5a8 8 0 1 0 0 16a8 8 0 1 0 0-16z M12 8v5l3 2 M9 2h6";
    private static final String IC_BAJA = "M4 8h16v13H4z M2 4h20v4H2z M10 13h4";
    private static final String IC_BALANCE = "M3 3h18v18H3z M3 9h18 M9 9v12 M13 14h5 M13 17h5";

    // Cada cuántos segundos se revisan los avisos nuevos (por ejemplo, una mercadería recién recibida)
    private static final int REFRESCO_AVISOS_SEG = 60;

    private static final List<String> VISTAS_CON_CAJA = List.of("inicio", "registrar", "anular");

    private static final Map<String, String> TITULOS = Map.ofEntries(
            Map.entry("consultar", "Consultar Catálogo"), Map.entry("registrar", "Clientes registrados"),
            Map.entry("anular", "Anular / Corregir Venta"), Map.entry("gestion", "Gestión"),
            Map.entry("recepcion", "Recepción de Mercadería"), Map.entry("reposicion", "Reposición y Reportes"),
            Map.entry("empleados", "Lista de Trabajadores"), Map.entry("asistencia", "Control de Asistencia"),
            Map.entry("reportes_envios", "Reportes y envíos"),
            Map.entry("vender", "Vender Controlados"), Map.entry("libro", "Libro de Control"), Map.entry("controladas", "Ventas Controladas"),
            Map.entry("recetas", "Recetas Retenidas"), Map.entry("vencer", "Próximos a Vencer"),
            Map.entry("baja", "Baja de Vencidos"), Map.entry("balance", "Balance de Controlados"),
            Map.entry("gestion_f", "Gestión Farmacéutica"), Map.entry("notif", "Notificaciones"), Map.entry("perfil", "Perfil"),
            Map.entry("config", "Configuraciones"));

    private final IVendedor usuario;
    private final Runnable alCerrarSesion;
    private final boolean esQuimico;

    private final BorderPane raiz = new BorderPane();
    private final StackPane capas = new StackPane();
    private final ScrollPane scroll = new ScrollPane();
    private final Group grupoZoom = new Group();
    private final Scale escalaZoom = new Scale(1.0, 1.0, 0, 0);
    private final Map<String, Button> items = new LinkedHashMap<>();
    private Button btnCuenta;
    private Label badgeCuenta;
    private Label badgeGestion;
    private final Label badgeControladas = new Label();
    private int derivadasAntes = -1;   // para avisar al Químico cuando llega una venta derivada nueva
    private Button btnZoomNivel;
    private Button btnVolverFlotante;
    private Runnable accionVolverActual;
    private double factorZoom = 1.0;
    private Node paginaActual;

    private final CarritoVenta carrito = new CarritoVenta();
    private final BarraVentas barra;
    // Estas pantallas se crean la primera vez que se abren, no todas al iniciar sesión
    private final Perezoso<CatalogoVentasView> catalogo;
    private final Perezoso<ConsultarCatalogoView> consultarCatalogo;
    private final Perezoso<CajaView> caja;
    private final Perezoso<PagoView> pago;
    private final Perezoso<CobroPanel> cobro;
    private final Perezoso<ClientesView> clientes;
    private final Perezoso<AnularView> anular;
    private int columnasCatalogo = -1;
    private int pendientesRepos = 0;
    private final java.util.Set<String> ingresosYaAvisados = new java.util.HashSet<>();
    private boolean primeraRevisionAvisos = true;
    private javafx.animation.Timeline refrescoAvisos;
    private final CuentaView cuenta;
    private int secuenciaBadgeCuenta;

    private BajaVencidosView bajaVencidos;
    private GestionView gestionView;
    private GestionFarmaceuticaView gestionFarmView;
    private Label badgeGestionF;
    private RecepcionMercaderiaView recepcionView;
    private ReposicionReportesView reposicionView;
    private ListaTrabajadoresView trabajadoresView;
    private ControlAsistenciaView asistenciaView;
    private ReportesEnviosView reportesEnviosView;

    private String vistaActual = "";
    private boolean cajaAbierta;
    private Node capaActual;

    public MarcoView(IVendedor usuario, Runnable alCerrarSesion) {
        this.usuario = usuario;
        this.alCerrarSesion = alCerrarSesion;
        this.esQuimico = usuario instanceof Quimico;
        ConfirmarModal.nav = this;   // para las confirmaciones con ventana flotante

        barra = new BarraVentas(null, this::buscarDesdeBarra, this::abrirCobro);
        SegundoPlano.ejecutar(BarraVentas::cargarCategorias, cats -> barra.setCategorias(cats), e -> { });
        catalogo = new Perezoso<>(() -> {
            CatalogoVentasView v = new CatalogoVentasView(usuario, carrito, barra);
            v.setAccionesPendiente(this::cobrarControlado, carrito::vaciar);
            if (columnasCatalogo > 0) {
                v.setColumnas(columnasCatalogo);
            }
            return v;
        });
        consultarCatalogo = new Perezoso<>(() -> new ConsultarCatalogoView(this));
        caja = new Perezoso<>(() -> new CajaView(usuario, () -> irVista(esQuimico ? "controladas" : "inicio"), this::actualizarBloqueo));
        pago = new Perezoso<>(() -> new PagoView(usuario, carrito, barra, this));
        cobro = new Perezoso<>(() -> new CobroPanel(carrito, this::cerrarCapa, this::procesarPago));
        clientes = new Perezoso<>(() -> new ClientesView(this));
        anular = new Perezoso<>(() -> new AnularView(this));
        cuenta = new CuentaView(usuario, this, raiz, this::actualizarBadgeCuenta);
        carrito.alCambiar(() -> barra.setUnidades(carrito.getUnidades()));

        if (usuario instanceof Administrador prop) {
            // Las pantallas de Gestión se crean al abrirlas; el contador de Reposición se calcula en segundo plano
            gestionView = new GestionView(destino -> irVista(destino), this::contarPendientesRepos);
            SegundoPlano.ejecutar(() -> {
                try {
                    Contexto.reposicion().sincronizar(prop.getId(), false);
                    // RF16: primer ingreso del día del Administrador -> se genera el reporte consolidado
                    Contexto.reposicion().generarReporteDiarioSiFalta(prop.getId());
                } catch (RuntimeException ignorado) {
                    // si falla, se cuenta lo que ya estaba guardado
                }
                return (int) Contexto.reposicion().listarAbiertas().stream()
                        .filter(s -> "Pendiente".equals(s.estado())).count();
            }, n -> {
                pendientesRepos = n;
                actualizarBadgesGestion();
            }, e -> { });
        }

        construir();
        actualizarBadgeCuenta();
        iniciarRefrescoAvisos();
        actualizarBadgesGestion();
        cajaAbierta = CajaView.hayCajaAbierta(usuario);
        actualizarBloqueo();
        if (esQuimico) {
            BajaVencidosView.alCambiarStock = this::actualizarBadgeGestionF;
            gestionFarmView = new GestionFarmaceuticaView(destino -> irVista(destino),
                    () -> 0, ProximosVencerView::contarProximos);
            actualizarBadgeGestionF();
        }
        irVista("caja");
        precargarPantallas();
    }

    // Después de mostrar la primera pantalla se van armando las demás, una por una, para que al hacer clic ya estén listas
    private void precargarPantallas() {
        java.util.List<Runnable> pasos = java.util.List.of(
                () -> consultarCatalogo.get(), () -> clientes.get(), () -> anular.get(), () -> catalogo.get());
        javafx.animation.Timeline linea = new javafx.animation.Timeline();
        double ms = 700;
        for (Runnable paso : pasos) {
            linea.getKeyFrames().add(new javafx.animation.KeyFrame(javafx.util.Duration.millis(ms), e -> paso.run()));
            ms += 500;
        }
        linea.play();
    }

    public Parent getRaiz() {
        return raiz;
    }

    private void construir() {
        VBox barraLateral = new VBox();
        barraLateral.getStyleClass().add("sidebar");
        if (esQuimico) {
            barraLateral.getStyleClass().add("sidebar-quimico");
        }
        barraLateral.setMinWidth(ANCHO_SIDEBAR);
        barraLateral.setPrefWidth(ANCHO_SIDEBAR);
        barraLateral.setMaxWidth(ANCHO_SIDEBAR);

        StackPane menu = new StackPane(Ui.icono(IC_MENU, "ico-menu"));
        menu.getStyleClass().add("menu");

        barraLateral.getChildren().add(menu);
        btnCuenta = crearBotonCuenta();
        barraLateral.getChildren().add(btnCuenta);

        if (esQuimico) {
            barraLateral.getChildren().addAll(
                    item("caja", "Gestión\nCaja", IC_CAJA, 72),
                    item("vender", "Vender\nControlados", IC_VENDER, 72),
                    item("controladas", "Ventas\nControladas", IC_CONTROLADAS, 72),
                    item("consultar", "Consultar\nCatálogo", IC_CONSULTAR, 70),
                    item("libro", "Libro de\nControl", IC_LIBRO, 72),
                    crearBotonGestionFarmaceutica());
        } else {
            barraLateral.getChildren().addAll(
                    item("inicio", "Inicio", IC_INICIO, 70),
                    item("consultar", "Consultar\nCatálogo", IC_CONSULTAR, 70),
                    item("registrar", "Clientes\nregistrados", IC_REGISTRAR, 72),
                    item("anular", "Anular /\nCorregir\nVenta", IC_ANULAR, 82),
                    item("caja", "Gestión\nCaja", IC_CAJA, 72));
            if (usuario instanceof Administrador) {
                barraLateral.getChildren().add(crearBotonGestion());
            }
        }

        ScrollPane sp = new ScrollPane(barraLateral);
        sp.setFitToWidth(true);
        sp.setFitToHeight(false);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.getStyleClass().add("sidebar-scroll");
        sp.setMinWidth(ANCHO_SIDEBAR);
        sp.setPrefWidth(ANCHO_SIDEBAR);
        sp.setMaxWidth(ANCHO_SIDEBAR);
        sp.setStyle("-fx-background-color: transparent; -fx-background-insets: 0; -fx-padding: 0;");

        sp.setOnScroll(e -> {
            double deltaY = e.getDeltaY();
            double contentHeight = barraLateral.getBoundsInLocal().getHeight();
            double viewportHeight = sp.getViewportBounds().getHeight();
            if (contentHeight > viewportHeight && viewportHeight > 0) {
                double nuevoV = sp.getVvalue() - (deltaY / (contentHeight - viewportHeight));
                sp.setVvalue(Math.max(0.0, Math.min(1.0, nuevoV)));
            }
        });

        grupoZoom.getTransforms().add(escalaZoom);
        scroll.setContent(new Group(grupoZoom));
        scroll.vvalueProperty().addListener((obs, o, n) -> actualizarBarraFija());
        scroll.viewportBoundsProperty().addListener((obs, o, n) -> actualizarBarraFija());
        scroll.getContent().layoutBoundsProperty().addListener((obs, o, n) -> actualizarBarraFija());
        scroll.setFitToWidth(false);
        scroll.setFitToHeight(false);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.getStyleClass().add("contenido-scroll");

        scroll.viewportBoundsProperty().addListener((obs, oldV, newV) -> ajustarAnchoPagina());

        btnVolverFlotante = new Button("<");
        btnVolverFlotante.setStyle(
                "-fx-background-color: rgba(255,255,255,0.96);"
                + "-fx-text-fill: #1f2d27;"
                + "-fx-font-size: 16px;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 10px;"
                + "-fx-border-color: #cfd9d4;"
                + "-fx-border-radius: 10px;"
                + "-fx-padding: 6 13 6 13;"
                + "-fx-cursor: hand;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.14), 12, 0, 0, 3);");
        btnVolverFlotante.setVisible(false);
        btnVolverFlotante.managedProperty().bind(btnVolverFlotante.visibleProperty());
        btnVolverFlotante.setOnAction(e -> {
            if (accionVolverActual != null) {
                accionVolverActual.run();
            }
        });

        HBox barraZoom = crearBarraZoom();
        capas.getChildren().addAll(scroll, btnVolverFlotante, barraZoom);
        StackPane.setAlignment(btnVolverFlotante, Pos.TOP_LEFT);
        StackPane.setMargin(btnVolverFlotante, new Insets(16, 0, 0, 18));
        StackPane.setAlignment(barraZoom, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(barraZoom, new Insets(0, 18, 16, 0));

        raiz.getStyleClass().add("app");
        raiz.setLeft(sp);
        raiz.setCenter(capas);
    }

    // La barra de búsqueda / filtro / cobrar queda fija arriba al bajar por la pantalla
    private void actualizarBarraFija() {
        if (!(barra.getRaiz().getParent() instanceof StackPane slot)) {
            return;
        }
        if (slot.getParent() != paginaActual) {
            slot.setTranslateY(0);
            return;
        }
        if (slot.getViewOrder() != -1) {
            slot.setViewOrder(-1);
            slot.setStyle("-fx-background-color: #F4F6F5; -fx-background-insets: -10 -38 -12 -32;");
        }
        double vpH = scroll.getViewportBounds().getHeight();
        double contH = scroll.getContent().getLayoutBounds().getHeight();
        double desplazamiento = scroll.getVvalue() * Math.max(0, contH - vpH);
        double y = desplazamiento / factorZoom - slot.getLayoutY() + 10;
        slot.setTranslateY(Math.max(0, y));
    }

    private void configurarBotonVolver(Runnable accion) {
        accionVolverActual = accion;
        if (btnVolverFlotante != null) {
            btnVolverFlotante.setVisible(accion != null);
        }
    }

    private HBox crearBarraZoom() {
        String estiloBtn = "-fx-background-color: #ffffff; -fx-text-fill: #1f2d27; -fx-font-size: 12px; "
                + "-fx-font-weight: bold; -fx-border-color: #cfd9d4; -fx-border-radius: 8px; "
                + "-fx-background-radius: 8px; -fx-padding: 4 10 4 10; -fx-cursor: hand;";

        Button btnMenos = new Button("−");
        btnMenos.setStyle(estiloBtn);
        btnMenos.setOnAction(e -> cambiarZoom(-0.10));

        btnZoomNivel = new Button("100%");
        btnZoomNivel.setStyle(estiloBtn);
        btnZoomNivel.setOnAction(e -> {
            factorZoom = 1.0;
            aplicarZoom();
        });

        Button btnMas = new Button("+");
        btnMas.setStyle(estiloBtn);
        btnMas.setOnAction(e -> cambiarZoom(0.10));

        HBox box = new HBox(4, btnMenos, btnZoomNivel, btnMas);
        box.setAlignment(Pos.CENTER);
        box.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        box.setStyle("-fx-background-color: rgba(255,255,255,0.95); -fx-background-radius: 10px; "
                + "-fx-border-color: #d6dfdb; -fx-border-radius: 10px; -fx-padding: 4; "
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 10, 0, 0, 2);");
        return box;
    }

    private void cambiarZoom(double delta) {
        factorZoom = Math.max(0.80, Math.min(1.40, Math.round((factorZoom + delta) * 100.0) / 100.0));
        aplicarZoom();
    }

    private void ajustarAnchoPagina() {
        if (paginaActual instanceof Region reg) {
            double vpW = scroll.getViewportBounds().getWidth();
            double vpH = scroll.getViewportBounds().getHeight();
            double anchoBase = vpW > 0 ? Math.max(900.0, vpW / factorZoom) : 1150.0;
            double altoBase = vpH > 0 ? (vpH / factorZoom) : 650.0;
            reg.setMinWidth(anchoBase);
            reg.setPrefWidth(anchoBase);
            reg.setMinHeight(altoBase);
        }
    }

    private void aplicarZoom() {
        if (btnZoomNivel != null) {
            btnZoomNivel.setText(Math.round(factorZoom * 100) + "%");
        }
        escalaZoom.setX(factorZoom);
        escalaZoom.setY(factorZoom);
        ajustarAnchoPagina();

        int cols = factorZoom >= 1.25 ? 3 : (factorZoom >= 1.10 ? 4 : 5);
        columnasCatalogo = cols;
        if (catalogo.creado()) {
            catalogo.get().setColumnas(cols);
        }
        grupoZoom.requestLayout();
    }

    private Button crearBotonCuenta() {
        SVGPath svg = Ui.icono(IC_CUENTA, "item-ico");
        Label lbl = Ui.label("Cuenta", "item-txt");
        lbl.setTextAlignment(TextAlignment.CENTER);
        VBox cajaCuenta = new VBox(5, svg, lbl);
        cajaCuenta.setAlignment(Pos.CENTER);

        badgeCuenta = Ui.label("", "nb-badge");
        badgeCuenta.setStyle("-fx-background-color: #dc2626; -fx-text-fill: #ffffff; -fx-font-size: 10px; "
                + "-fx-font-weight: bold; -fx-padding: 1 5 1 5; -fx-background-radius: 999;");
        badgeCuenta.setMouseTransparent(true);
        badgeCuenta.setVisible(false);

        StackPane cont = new StackPane(cajaCuenta, badgeCuenta);
        StackPane.setAlignment(badgeCuenta, Pos.TOP_RIGHT);
        StackPane.setMargin(badgeCuenta, new Insets(6, 6, 0, 0));

        Button b = new Button();
        b.setGraphic(cont);
        b.getStyleClass().add("item");
        b.setMinHeight(74);
        b.setPrefHeight(74);
        b.setMinWidth(ANCHO_SIDEBAR);
        b.setPrefWidth(ANCHO_SIDEBAR);
        b.setMaxWidth(ANCHO_SIDEBAR);
        b.setOnAction(e -> abrirCuenta());
        items.put("cuenta", b);
        return b;
    }

    private Button crearBotonGestion() {
        SVGPath svg = Ui.icono(IC_GESTION, "item-ico");
        Label lbl = Ui.label("Gestión", "item-txt");
        lbl.setTextAlignment(TextAlignment.CENTER);
        VBox caja = new VBox(5, svg, lbl);
        caja.setAlignment(Pos.CENTER);

        badgeGestion = Ui.label("", "nb-badge");
        badgeGestion.setStyle("-fx-background-color: #dc2626; -fx-text-fill: #ffffff; -fx-font-size: 10px; "
                + "-fx-font-weight: bold; -fx-padding: 1 5 1 5; -fx-background-radius: 999;");
        badgeGestion.setMouseTransparent(true);
        badgeGestion.setVisible(false);

        StackPane cont = new StackPane(caja, badgeGestion);
        StackPane.setAlignment(badgeGestion, Pos.TOP_RIGHT);
        StackPane.setMargin(badgeGestion, new Insets(6, 6, 0, 0));

        Button b = new Button();
        b.setGraphic(cont);
        b.getStyleClass().add("item");
        b.setMinHeight(70);
        b.setPrefHeight(70);
        b.setMinWidth(ANCHO_SIDEBAR);
        b.setPrefWidth(ANCHO_SIDEBAR);
        b.setMaxWidth(ANCHO_SIDEBAR);
        b.setOnAction(e -> irVista("gestion"));
        items.put("gestion", b);
        return b;
    }

    private int contarPendientesRepos() {
        return reposicionView != null ? reposicionView.contarPendientes() : pendientesRepos;
    }

    private void actualizarBadgesGestion() {
        int pendientes = contarPendientesRepos();
        if (badgeGestion != null) {
            if (pendientes > 0) {
                badgeGestion.setText(String.valueOf(pendientes));
                badgeGestion.setVisible(true);
            } else {
                badgeGestion.setVisible(false);
            }
        }
        if (gestionView != null) {
            gestionView.refrescarAlertas();
        }
    }

    private void actualizarBadgeCuenta() {
        // Las consultas de los avisos se hacen en segundo plano para no congelar la ventana
        int solicitud = ++secuenciaBadgeCuenta;
        SegundoPlano.ejecutar(cuenta::calcularNotificaciones, avisos -> {
            if (solicitud != secuenciaBadgeCuenta) return;
            int pendientes = cuenta.contarSinLeer(avisos);
            if (pendientes > 0) {
                badgeCuenta.setText(pendientes > 99 ? "99+" : String.valueOf(pendientes));
                badgeCuenta.setVisible(true);
            } else {
                badgeCuenta.setVisible(false);
            }
            avisarIngresosNuevos(avisos);
            avisarDerivadas(avisos);
        }, e -> { });
    }

    // Químico de turno: número rojo en "Ventas Controladas" y un aviso cuando llega una venta derivada nueva
    private void avisarDerivadas(List<CuentaView.AvisoItem> avisos) {
        if (!(usuario instanceof Quimico)) {
            return;
        }
        int n = 0;
        for (CuentaView.AvisoItem a : avisos) {
            if (a.clave.startsWith("deriv-")) {
                n++;
            }
        }
        badgeControladas.setText(String.valueOf(n));
        badgeControladas.setVisible(n > 0);
        if (derivadasAntes >= 0 && n > derivadasAntes) {
            Aviso.mostrar(badgeCuenta, "Tienes " + (n - derivadasAntes) + " venta(s) derivada(s) nueva(s) "
                    + "de medicamentos controlados. Revisa \"Ventas Controladas\".", Aviso.Tipo.ALERTA);
        }
        derivadasAntes = n;
    }

    /**
     * Si llegó una mercadería nueva mientras el usuario trabajaba, muestra un aviso flotante.
     * La primera revisión (al iniciar sesión) solo recuerda lo que ya existía, para no avisar de ingresos viejos.
     */
    private void avisarIngresosNuevos(List<CuentaView.AvisoItem> avisos) {
        List<CuentaView.AvisoItem> nuevos = new java.util.ArrayList<>();
        for (CuentaView.AvisoItem a : avisos) {
            if (a.clave.startsWith("recep-") && ingresosYaAvisados.add(a.clave)) {
                nuevos.add(a);
            }
        }
        if (primeraRevisionAvisos) {
            primeraRevisionAvisos = false;
            return;
        }
        if (nuevos.size() == 1) {
            Aviso.mostrar(raiz, "Mercadería recibida: " + nuevos.get(0).detalle, Aviso.Tipo.ALERTA);
        } else if (nuevos.size() > 1) {
            Aviso.mostrar(raiz, nuevos.size() + " ingresos de mercadería nuevos. Revisa tus notificaciones.",
                    Aviso.Tipo.ALERTA);
        }
    }

    // Así los demás colaboradores se enteran sin tener que cerrar sesión y volver a entrar
    private void iniciarRefrescoAvisos() {
        refrescoAvisos = new javafx.animation.Timeline(new javafx.animation.KeyFrame(
                javafx.util.Duration.seconds(REFRESCO_AVISOS_SEG), e -> actualizarBadgeCuenta()));
        refrescoAvisos.setCycleCount(javafx.animation.Animation.INDEFINITE);
        refrescoAvisos.play();
    }

    private Button item(String vista, String texto, String icono, double alto) {
        SVGPath svg = Ui.icono(icono, "item-ico");
        Label lbl = Ui.label(texto, "item-txt");
        lbl.setTextAlignment(TextAlignment.CENTER);
        VBox caja = new VBox(5, svg, lbl);
        caja.setAlignment(Pos.CENTER);
        Button b = new Button();
        if (vista.equals("controladas")) {
            // número rojo: ventas derivadas que esperan al Químico de turno
            badgeControladas.setStyle("-fx-background-color: #dc2626; -fx-text-fill: #ffffff; -fx-font-size: 10px; "
                    + "-fx-font-weight: bold; -fx-padding: 1 5 1 5; -fx-background-radius: 999;");
            badgeControladas.setMouseTransparent(true);
            badgeControladas.setVisible(false);
            StackPane cont = new StackPane(caja, badgeControladas);
            StackPane.setAlignment(badgeControladas, Pos.TOP_RIGHT);
            StackPane.setMargin(badgeControladas, new Insets(4, 6, 0, 0));
            b.setGraphic(cont);
        } else {
            b.setGraphic(caja);
        }
        b.getStyleClass().add("item");
        b.setMinHeight(alto);
        b.setPrefHeight(alto);
        b.setMinWidth(ANCHO_SIDEBAR);
        b.setPrefWidth(ANCHO_SIDEBAR);
        b.setMaxWidth(ANCHO_SIDEBAR);
        if (!vista.equals("cuenta")) {
            b.setOnAction(e -> irVista(vista));
        }
        items.put(vista, b);
        return b;
    }

    private Button crearBotonGestionFarmaceutica() {
        SVGPath svg = Ui.icono(IC_FARMACIA, "item-ico");
        Label lbl = Ui.label("Gestión\nFarmacéutica", "item-txt");
        lbl.setTextAlignment(TextAlignment.CENTER);
        VBox caja = new VBox(5, svg, lbl);
        caja.setAlignment(Pos.CENTER);

        badgeGestionF = Ui.label("", "nb-badge");
        badgeGestionF.setStyle("-fx-background-color: #dc2626; -fx-text-fill: #ffffff; -fx-font-size: 10px; "
                + "-fx-font-weight: bold; -fx-padding: 1 5 1 5; -fx-background-radius: 999;");
        badgeGestionF.setMouseTransparent(true);
        badgeGestionF.setVisible(false);

        StackPane cont = new StackPane(caja, badgeGestionF);
        StackPane.setAlignment(badgeGestionF, Pos.TOP_RIGHT);
        StackPane.setMargin(badgeGestionF, new Insets(6, 6, 0, 0));

        Button b = new Button();
        b.setGraphic(cont);
        b.getStyleClass().add("item");
        b.setMinHeight(82);
        b.setPrefHeight(82);
        b.setMinWidth(ANCHO_SIDEBAR);
        b.setPrefWidth(ANCHO_SIDEBAR);
        b.setMaxWidth(ANCHO_SIDEBAR);
        b.setOnAction(e -> irVista("gestion_f"));
        items.put("gestion_f", b);
        return b;
    }

    // Número rojo del botón: suma de las alertas de sus tarjetas (recetas retenidas + lotes por vencer)
    private void actualizarBadgeGestionF() {
        if (badgeGestionF == null) {
            return;
        }
        int n = ProximosVencerView.contarProximos();
        badgeGestionF.setText(n > 99 ? "99+" : String.valueOf(n));
        badgeGestionF.setVisible(n > 0);
        if (gestionFarmView != null) {
            gestionFarmView.refrescarAlertas();
        }
    }

    private void marcar(String vista) {
        String claveSidebar = switch (vista) {
            case "recepcion", "reposicion", "vencer_prop", "empleados", "asistencia", "reportes_envios" -> "gestion";
            case "gestion_f", "recetas", "vencer", "baja", "balance" -> "gestion_f";
            default -> vista;
        };
        items.forEach((k, b) -> {
            b.getStyleClass().remove("activo");
            if (k.equals(claveSidebar)) {
                b.getStyleClass().add("activo");
            }
        });
    }

    private void actualizarBloqueo() {
        cajaAbierta = CajaView.hayCajaAbierta(usuario);
        items.forEach((k, b) -> {
            boolean bloq = !esQuimico && !cajaAbierta && VISTAS_CON_CAJA.contains(k);
            b.getStyleClass().remove("bloqueado");
            if (bloq) {
                b.getStyleClass().add("bloqueado");
            }
        });
        barra.setCajaAbierta(cajaAbierta);
    }

    @Override
    public void irVista(String vista) {
        if (!esQuimico && !cajaAbierta && VISTAS_CON_CAJA.contains(vista)) {
            return;
        }
        cerrarCapa();
        actualizarBadgeGestionF();
        if ("pago".equals(vistaActual) && !"pago".equals(vista)) {
            if (pago.creado()) {
                pago.get().salir();
            }
        }
        vistaActual = vista;
        marcar(vista);
        configurarBotonVolver(null);

        switch (vista) {
            case "inicio" -> {
                catalogo.get().setSoloControlados(false);
                catalogo.get().mostrar(true);
                mostrarPagina(catalogo.get().getRaiz());
            }
            case "consultar" -> {
                consultarCatalogo.get().mostrar();
                mostrarPagina(consultarCatalogo.get().getRaiz());
            }
            case "gestion" -> {
                if (gestionView != null) {
                    if (reposicionView != null) {
                        reposicionView.recargar();
                    }
                    actualizarBadgesGestion();
                    mostrarPagina(gestionView.getRaiz());
                } else {
                    mostrarPagina(pantallaProvisional("Gestión"));
                }
            }
            case "recepcion" -> {
                configurarBotonVolver(() -> irVista("gestion"));
                if (recepcionView == null && usuario instanceof Administrador prop) {
                    recepcionView = new RecepcionMercaderiaView(prop, () -> irVista("gestion"));
                }
                if (recepcionView != null) {
                    mostrarPagina(recepcionView.getRaiz());
                }
            }
            case "reposicion" -> {
                configurarBotonVolver(() -> irVista("gestion"));
                if (reposicionView == null && usuario instanceof Administrador prop) {
                    reposicionView = new ReposicionReportesView(
                            prop, () -> irVista("gestion"), this::actualizarBadgesGestion);
                }
                if (reposicionView != null) {
                    reposicionView.recargar();
                    actualizarBadgesGestion();
                    mostrarPagina(reposicionView.getRaiz());
                }
            }
            case "vencer_prop" -> {
                configurarBotonVolver(() -> irVista("gestion"));
                mostrarPagina(new ProximosVencerView(null, () -> irVista("gestion"),
                        "Administrador", lote -> {
                            irVista("baja");
                            if (bajaVencidos != null) {
                                bajaVencidos.preseleccionarLote(lote.getMedicamento(), lote.getLote());
                            }
                        }).getRaiz());
            }
            case "empleados" -> {
                configurarBotonVolver(() -> irVista("gestion"));
                if (trabajadoresView == null && usuario instanceof Administrador prop) {
                    trabajadoresView = new ListaTrabajadoresView(prop, () -> irVista("gestion"));
                }
                if (trabajadoresView != null) {
                    mostrarPagina(trabajadoresView.getRaiz());
                }
            }
            case "asistencia" -> {
                configurarBotonVolver(() -> irVista("gestion"));
                if (asistenciaView == null && usuario instanceof Administrador prop) {
                    asistenciaView = new ControlAsistenciaView(prop, () -> irVista("gestion"));
                }
                if (asistenciaView != null) {
                    mostrarPagina(asistenciaView.getRaiz());
                }
            }
            case "reportes_envios" -> {
                configurarBotonVolver(() -> irVista("gestion"));
                if (reportesEnviosView == null && usuario instanceof Administrador prop) {
                    reportesEnviosView = new ReportesEnviosView(prop, () -> irVista("gestion"));
                }
                if (reportesEnviosView != null) {
                    mostrarPagina(reportesEnviosView.getRaiz());
                }
            }
            case "gestion_f" -> {
                if (gestionFarmView != null) {
                    actualizarBadgeGestionF();
                    mostrarPagina(gestionFarmView.getRaiz());
                } else {
                    mostrarPagina(pantallaProvisional("Gestión Farmacéutica"));
                }
            }
            case "libro" -> {
                Quimico q = usuario instanceof Quimico quim ? quim : null;
                mostrarPagina(new LibroControlView(q, this).getRaiz());
            }
            case "vender" -> {
                if (usuario instanceof Quimico) {
                    catalogo.get().setSoloControlados(true);
                    catalogo.get().mostrar(false);
                    mostrarPagina(catalogo.get().getRaiz());
                } else {
                    mostrarPagina(pantallaProvisional("Vender Controlados"));
                }
            }
            case "controladas" -> {
                Quimico q = usuario instanceof Quimico quim ? quim : null;
                mostrarPagina(new VentasControladasView(q, this).getRaiz());
            }
            case "recetas" -> {
                configurarBotonVolver(() -> irVista("gestion_f"));
                Quimico q = usuario instanceof Quimico quim ? quim : null;
                mostrarPagina(new RecetasRetenidasView(q, this).getRaiz());
            }
            case "vencer" -> {
                configurarBotonVolver(() -> irVista("gestion_f"));
                Quimico q = usuario instanceof Quimico quim ? quim : null;
                mostrarPagina(new ProximosVencerView(q, () -> irVista("gestion_f"), null, lote -> {
                    irVista("baja");
                    if (bajaVencidos != null) {
                        bajaVencidos.preseleccionarLote(lote.getMedicamento(), lote.getLote());
                    }
                }).getRaiz());
            }
            case "baja" -> {
                configurarBotonVolver(() -> irVista("gestion_f"));
                Quimico q = usuario instanceof Quimico quim ? quim : null;
                if (bajaVencidos == null) {
                    bajaVencidos = new BajaVencidosView(q);
                }
                bajaVencidos.refrescar();
                mostrarPagina(bajaVencidos.getRaiz());
            }
            case "balance" -> {
                configurarBotonVolver(() -> irVista("gestion_f"));
                Quimico q = usuario instanceof Quimico quim ? quim : null;
                mostrarPagina(new BalanceTrimestralView(q).getRaiz());
            }
            case "caja" -> {
                caja.get().mostrar();
                mostrarPagina(caja.get().getRaiz());
            }
            case "pago" -> {
                configurarBotonVolver(() -> irVista(esQuimico ? "controladas" : "inicio"));
                pago.get().iniciar();
                mostrarPagina(pago.get().getRaiz());
                marcar("");
            }
            case "registrar" -> {
                clientes.get().mostrar();
                mostrarPagina(clientes.get().getRaiz());
            }
            case "anular" -> {
                anular.get().mostrar();
                mostrarPagina(anular.get().getRaiz());
            }
            default -> mostrarPagina(pantallaProvisional(TITULOS.getOrDefault(vista, vista)));
        }
    }

    @Override
    public void irInicio(boolean refrescarStock) {
        irVista(esQuimico ? "controladas" : "inicio");
    }

    @Override
    public void cobrarControlado() {
        if (!CajaView.hayCajaAbierta(usuario)) {
            Aviso.mostrar(raiz, "Abre tu caja en \"Gestión Caja\" para cobrar esta venta.", Aviso.Tipo.ERROR);
            irVista("caja");
            return;
        }
        cajaAbierta = true;
        abrirCobro();
    }

    @Override
    public void cobrarDerivada(botica.model.reporte.VentaDerivada v) {
        if (!CajaView.hayCajaAbierta(usuario)) {
            Aviso.mostrar(raiz, "Abre tu caja en \"Gestión Caja\" para cobrar esta venta.", Aviso.Tipo.ERROR);
            irVista("caja");
            return;
        }
        java.util.Map<Integer, botica.model.catalogo.ItemCatalogo> porId = new java.util.HashMap<>();
        try {
            for (botica.model.catalogo.ItemCatalogo i : Contexto.catalogo().listarCatalogo("", 0)) {
                porId.put(i.getMedicamento().getIdMedicamento(), i);
            }
        } catch (RuntimeException e) {
            Aviso.mostrar(raiz, "No se pudo leer el catálogo: " + e.getMessage(), Aviso.Tipo.ERROR);
            return;
        }
        carrito.vaciar();
        for (botica.model.reporte.VentaDerivada.Linea l : v.lineas()) {
            botica.model.catalogo.ItemCatalogo it = porId.get(l.idMedicamento());
            if (it == null) {
                carrito.vaciar();
                Aviso.mostrar(raiz, "No se encontró " + l.descripcion() + " en el catálogo.", Aviso.Tipo.ERROR);
                return;
            }
            carrito.agregar(it, l.cantidad());
        }
        carrito.setDerivada(v);
        cajaAbierta = true;
        abrirCobro();
    }

    private void mostrarPagina(Node pagina) {
        if (accionVolverActual != null && pagina instanceof Region) {
            // deja sitio arriba para la flecha "<" y no tape el título
            Region hueco = new Region();
            hueco.setMinHeight(40);
            hueco.setPrefHeight(40);
            VBox env = new VBox(hueco, pagina);
            VBox.setVgrow(pagina, Priority.ALWAYS);
            pagina = env;
        }
        paginaActual = pagina;
        grupoZoom.getChildren().setAll(pagina);
        ajustarAnchoPagina();
        scroll.setVvalue(0);
        scroll.setHvalue(0);
        javafx.application.Platform.runLater(() -> {
            scroll.setVvalue(0);
            javafx.application.Platform.runLater(() -> scroll.setVvalue(0));
        });
    }

    private void buscarDesdeBarra() {
        if (!cajaAbierta) {
            return;
        }
        if (!"inicio".equals(vistaActual) && !(esQuimico && "vender".equals(vistaActual))) {
            String q = barra.getTexto();
            irVista("inicio");
            barra.setTexto(q);
        }
        catalogo.get().buscar();
    }

    private void procesarPago() {
        cerrarCapa();
        irVista("pago");
    }

    private Node pantallaProvisional(String titulo) {
        VBox v = new VBox(12, Ui.label(titulo, "titulo-vista"),
                Ui.label("Esta pantalla se construye en una de las siguientes partes.", "nota-pago"));
        v.getStyleClass().add("vista");
        return v;
    }

    private void abrirCobro() {
        if (!cajaAbierta) {
            return;
        }
        boolean controladoDirecto = esQuimico && "vender".equals(vistaActual)
                && carrito.getReceta() == null && carrito.getDerivada() == null;
        if (controladoDirecto && carrito.estaVacio()) {
            Aviso.mostrar(raiz, "Agrega medicamentos controlados antes de cobrar.", Aviso.Tipo.ERROR);
            return;
        }
        // los datos del cliente y de la receta se piden en la pantalla Pago, junto al método de pago
        carrito.setControladoDirecto(controladoDirecto);
        Region fondo = new Region();
        fondo.getStyleClass().add("overlay");
        fondo.setOnMouseClicked(e -> cerrarCapa());
        StackPane capa = new StackPane(fondo, cobro.get().getRaiz());
        StackPane.setAlignment(cobro.get().getRaiz(), Pos.CENTER_RIGHT);
        ponerCapa(capa);
    }

    @Override
    public void mostrarModal(Node contenido) {
        Region fondo = new Region();
        fondo.getStyleClass().add("overlay");
        StackPane capa = new StackPane(fondo, contenido);
        StackPane.setAlignment(contenido, Pos.CENTER);
        if (contenido instanceof Region r) {
            double anchoMaximo = r.getStyleClass().contains("dc-modal") ? 760 : 660;
            r.setMaxSize(anchoMaximo, Region.USE_PREF_SIZE);
        }
        ponerCapa(capa);
    }

    @Override
    public void cerrarModal() {
        cerrarCapa();
    }

    private void abrirCuenta() {
        Region fondo = new Region();
        fondo.setOnMouseClicked(e -> cerrarCapa());
        Node panel = panelCuenta();
        StackPane capa = new StackPane(fondo, panel);
        StackPane.setAlignment(panel, Pos.TOP_LEFT);
        StackPane.setMargin(panel, new Insets(72, 0, 0, 2));
        ponerCapa(capa);
        btnCuenta.getStyleClass().add("activo");
    }

    private Node panelCuenta() {
        Button x = Ui.boton("x", "x");
        x.setOnAction(e -> cerrarCapa());
        HBox cab = new HBox(Ui.label("Cuenta", "panel-cab"), Ui.espacio(), x);
        cab.setAlignment(Pos.CENTER_LEFT);

        String nombre = usuario instanceof Persona p ? p.getNombreCompleto() : usuario.getCargo();
        Label avatar = Ui.label(iniciales(nombre), "avatar");
        avatar.setMinSize(64, 64);
        avatar.setMaxSize(64, 64);
        avatar.setAlignment(Pos.CENTER);

        Button cerrarSesion = Ui.boton("Cerrar sesión", "btn-cerrar-sesion");
        cerrarSesion.setMaxWidth(Double.MAX_VALUE);
        cerrarSesion.setOnAction(e -> salir());

        int pendientes = cuenta.contarSinLeer();
        HBox notif = new HBox(10, enlace("Notificaciones", "notif"));
        notif.setAlignment(Pos.CENTER_LEFT);
        if (pendientes > 0) {
            Label badgePanel = Ui.label(String.valueOf(pendientes), "nb-badge");
            badgePanel.setStyle("-fx-background-color: #dc2626; -fx-text-fill: #ffffff;");
            notif.getChildren().add(badgePanel);
        }

        VBox v = new VBox(8, cab, Ui.centrado(avatar), Ui.centrado(Ui.label(nombre, "nombre")),
                Ui.centrado(Ui.label(usuario.getCargo(), "cta-rol")), cerrarSesion, Ui.separador(),
                notif, enlace("Perfil", "perfil"), enlace("Asistencia", "asistencia"), enlace("Configuraciones", "config"));
        v.getStyleClass().add("panel-cuenta");
        v.setPrefWidth(230);
        v.setMaxWidth(230);
        v.setMaxHeight(Region.USE_PREF_SIZE);
        return v;
    }

    private Label enlace(String texto, String vista) {
        Label l = Ui.label(texto, "enlace-panel");
        l.setOnMouseClicked(e -> {
            cerrarCapa();
            switch (vista) {
                case "notif" -> cuenta.abrirNotificaciones();
                case "perfil" -> cuenta.abrirPerfil();
                case "asistencia" -> cuenta.abrirAsistencia();
                case "config" -> cuenta.abrirConfiguraciones();
                default -> {
                    vistaActual = vista;
                    marcar("");
                    mostrarPagina(pantallaProvisional(TITULOS.getOrDefault(vista, texto)));
                }
            }
        });
        return l;
    }

    private static String iniciales(String nombre) {
        StringBuilder sb = new StringBuilder();
        for (String p : nombre.trim().split("\\s+")) {
            if (!p.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(p.charAt(0)));
            }
        }
        return sb.toString();
    }

    private void ponerCapa(Node capa) {
        cerrarCapa();
        capaActual = capa;
        capas.getChildren().add(capa);
    }

    private void cerrarCapa() {
        if (capaActual != null) {
            capas.getChildren().remove(capaActual);
            capaActual = null;
        }
        btnCuenta.getStyleClass().remove("activo");
    }

    private void salir() {
        if (refrescoAvisos != null) {
            refrescoAvisos.stop();
        }
        if (pago.creado()) {
            pago.get().salir();
        }
        try {
            if (Contexto.venta().hayVentaEnCurso()) {
                Contexto.venta().abandonar();
            }
        } catch (RuntimeException ignorado) {
        }
        Contexto.venta().terminarVenta();
        alCerrarSesion.run();
    }
}
