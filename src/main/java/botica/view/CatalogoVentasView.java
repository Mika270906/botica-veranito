package botica.view;

import botica.Contexto;
import botica.model.persona.Quimico;
import botica.util.SegundoPlano;
import botica.exception.AccesoDatosException;
import botica.model.catalogo.DetalleMedicamento;
import botica.model.catalogo.ItemCatalogo;
import botica.model.catalogo.Medicamento;
import botica.model.contrato.IVendedor;
import botica.model.reporte.Sustituto;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.CacheHint;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/** Inicio: Catálogo de Ventas + Detalle de medicamento (igual que el HTML), con datos de MySQL. */
public class CatalogoVentasView {
    private final IVendedor usuario;
    private final CarritoVenta carrito;
    private final BarraVentas barra;

    private final VBox raiz = new VBox();
    private final StackPane slotBarra = new StackPane();
    private final Label sinResultados = Ui.label("No hay medicamentos para esa búsqueda o categoría.", "sin-resultados");
    private final GridPane grilla = new GridPane();
    private final VBox detalle = new VBox();

    private final Map<Integer, ItemCatalogo> todos = new HashMap<>();
    private final Button btnDerivadas = new Button("Derivadas al Químico");
    private boolean soloControlados;
    private Runnable cobrarPendiente;
    private Runnable descartarPendiente;
    private final HBox avisoPendiente = new HBox(10);
    private List<ItemCatalogo> ultimosItems = List.of();
    private int columnasActuales = 5;

    private static final int PRIMERA_TANDA = 20;
    private static final int TANDA = 10;
    private static final Map<String, Image> CACHE_IMAGENES = new HashMap<>();
    private Timeline pintor;
    private int tandaActual = 0;
    private int busquedaActual = 0;
    private int paginaCat = 1;
    private static final int FILAS_POR_PAGINA = 3;   // 3 filas de tarjetas por página (15, 12 o 9 según el zoom)
    private final HBox pie = new HBox(8);
    private final Label resumenCat = Ui.label("", "av-resumen");
    private final HBox botonesPag = new HBox(6);
    private final javafx.beans.property.SimpleBooleanProperty hayPaginas = new javafx.beans.property.SimpleBooleanProperty(false);   // para ignorar resultados de una búsqueda vieja

    private record ResultadoCatalogo(List<ItemCatalogo> items, List<ItemCatalogo> base) {
    }

    public CatalogoVentasView(IVendedor usuario, CarritoVenta carrito, BarraVentas barra) {
        this.usuario = usuario;
        this.carrito = carrito;
        this.barra = barra;
        carrito.alCambiar(this::actualizarAvisoPendiente);
        construir();
    }

    public Parent getRaiz() {
        return raiz;
    }

    public void setSoloControlados(boolean solo) {
        if (soloControlados == solo) return;
        soloControlados = solo;
        buscar();
    }

    public void setAccionesPendiente(Runnable cobrar, Runnable descartar) {
        cobrarPendiente = cobrar;
        descartarPendiente = descartar;
    }

    private void construir() {
        raiz.getStyleClass().add("vista");

        HBox encabezado = new HBox(Ui.label("Catálogo de Ventas", "h1"), Ui.espacio());
        if (!(usuario instanceof Quimico)) {
            // Ventas de controlados derivadas al Químico: aquí se cobran las que ya autorizó
            btnDerivadas.getStyleClass().add("btn-derivadas");
            btnDerivadas.setStyle("-fx-background-color: transparent; -fx-border-color: #2f4f3f; "
                    + "-fx-border-radius: 8; -fx-background-radius: 8; -fx-text-fill: #2f4f3f; -fx-cursor: hand;");
            btnDerivadas.setOnAction(e -> Derivaciones.misDerivadas(this::itemPorId, carrito, barra::cobrar,
                    this::actualizarDerivadas));
            HBox.setMargin(btnDerivadas, new Insets(0, 16, 0, 0));
            encabezado.getChildren().add(btnDerivadas);
        }
        encabezado.getChildren().add(Ui.label(usuario.getCargo(), "rol"));
        encabezado.setAlignment(Pos.CENTER_LEFT);
        encabezado.getStyleClass().add("encabezado");

        VBox.setMargin(slotBarra, new Insets(20, 0, 0, 0));
        sinResultados.managedProperty().bind(sinResultados.visibleProperty());
        sinResultados.setVisible(false);
        VBox.setMargin(sinResultados, new Insets(20, 0, 0, 0));

        grilla.getStyleClass().add("grilla");
        grilla.setHgap(16);
        grilla.setVgap(20);
        aplicarColumnasGrilla(5);

        grilla.managedProperty().bind(grilla.visibleProperty());
        detalle.managedProperty().bind(detalle.visibleProperty());
        detalle.setVisible(false);
        VBox.setMargin(grilla, new Insets(20, 0, 0, 0));
        VBox.setMargin(detalle, new Insets(20, 0, 0, 0));

        botonesPag.setAlignment(Pos.CENTER_RIGHT);
        pie.setAlignment(Pos.CENTER_LEFT);
        pie.getChildren().addAll(resumenCat, Ui.espacio(), botonesPag);
        pie.visibleProperty().bind(grilla.visibleProperty().and(hayPaginas));
        pie.managedProperty().bind(pie.visibleProperty());
        VBox.setMargin(pie, new Insets(16, 0, 0, 0));

        avisoPendiente.setVisible(false);
        avisoPendiente.setManaged(false);
        raiz.getChildren().addAll(encabezado, avisoPendiente, slotBarra, sinResultados, grilla, pie, detalle);
    }

    private void aplicarColumnasGrilla(int cols) {
        columnasActuales = cols;
        grilla.getColumnConstraints().clear();
        double pct = 100.0 / cols;
        for (int i = 0; i < cols; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(pct);
            grilla.getColumnConstraints().add(cc);
        }
    }

    /** Ajusta las columnas (5 -> 4 -> 3) cuando cambia el zoom para que las tarjetas bajen en vertical. */
    public void setColumnas(int cols) {
        int validas = Math.max(2, Math.min(5, cols));
        if (validas == columnasActuales) {
            return;
        }
        int primero = (paginaCat - 1) * porPagina();   // se conserva la tarjeta de arriba a la izquierda
        aplicarColumnasGrilla(validas);
        if (!ultimosItems.isEmpty() && grilla.isVisible()) {
            paginaCat = primero / porPagina() + 1;
            pintarPagina();
        }
    }

    /** Se llama cada vez que se entra a Inicio: la barra vuelve a esta pantalla y se busca. */
    public void mostrar(boolean limpiarBusqueda) {
        slotBarra.getChildren().setAll(barra.getRaiz());
        actualizarAvisoPendiente();
        actualizarDerivadas();
        if (limpiarBusqueda) {
            barra.limpiarTexto();
        }
        buscar();
    }

    public void buscar() {
        cerrarDetalle();
        final String texto = barra.getTexto();
        final int idCategoria = barra.getIdCategoria();
        final boolean sinFiltro = texto.isBlank() && idCategoria == 0;
        final boolean cargarTodos = todos.isEmpty() || sinFiltro;
        final int esta = ++busquedaActual;
        if (grilla.getChildren().isEmpty()) {
            sinResultados.setText("Cargando catálogo…");
            sinResultados.setVisible(true);
        }
        // La consulta corre en segundo plano: la ventana no se congela mientras se carga
        SegundoPlano.ejecutar(() -> {
            List<ItemCatalogo> items = Contexto.catalogo().listarCatalogo(texto, idCategoria);
            List<ItemCatalogo> base = null;
            if (cargarTodos) {
                base = sinFiltro ? items : Contexto.catalogo().listarCatalogo("", 0);
            }
            if (soloControlados) {
                items = items.stream().filter(i -> i.getMedicamento().isControlado()).toList();
                if (base != null) base = base.stream().filter(i -> i.getMedicamento().isControlado()).toList();
            }
            return new ResultadoCatalogo(items, base);
        }, r -> {
            if (esta != busquedaActual) {
                return;   // ya se pidió otra búsqueda más nueva
            }
            if (r.base() != null) {
                todos.clear();
                for (ItemCatalogo i : r.base()) {
                    todos.put(i.getMedicamento().getIdMedicamento(), i);
                }
            }
            ultimosItems = r.items();
            sinResultados.setText("No hay medicamentos para esa búsqueda o categoría.");
            sinResultados.setVisible(r.items().isEmpty());
            paginaCat = 1;
            pintarPagina();
        }, e -> {
            if (esta != busquedaActual) {
                return;
            }
            ultimosItems = List.of();
            grilla.getChildren().clear();
            hayPaginas.set(false);
            sinResultados.setText("No se pudo cargar el catálogo. Revisa que MySQL esté encendido.");
            sinResultados.setVisible(true);
        });
    }

    private void actualizarAvisoPendiente() {
        avisoPendiente.getChildren().clear();
        var receta = carrito.getReceta();
        boolean visible = soloControlados && receta != null;
        avisoPendiente.setVisible(visible);
        avisoPendiente.setManaged(visible);
        if (!visible) return;
        Label texto = Ui.label("Venta pendiente de cobro · receta R-" + String.format("%04d", receta.getIdReceta()), "b");
        HBox.setHgrow(texto, Priority.ALWAYS);
        Button descartar = Ui.boton("Descartar", "btn", "btn-buscar");
        descartar.setOnAction(e -> { if (descartarPendiente != null) descartarPendiente.run(); actualizarAvisoPendiente(); });
        Button cobrar = Ui.boton("Cobrar ahora", "btn", "btn-buscar");
        cobrar.setOnAction(e -> { if (cobrarPendiente != null) cobrarPendiente.run(); });
        avisoPendiente.getChildren().setAll(texto, descartar, cobrar);
        avisoPendiente.setAlignment(Pos.CENTER_LEFT);
        avisoPendiente.setPadding(new Insets(12));
        avisoPendiente.setStyle("-fx-background-color: #fff4dc; -fx-background-radius: 12; -fx-border-color: #e8c97a; -fx-border-radius: 12;");
    }

    private int porPagina() {
        return columnasActuales * FILAS_POR_PAGINA;
    }

    // Solo se arman las tarjetas de la página actual (antes se armaban las 150 y eso hacía pesado el catálogo)
    private void pintarPagina() {
        int total = ultimosItems.size();
        int por = porPagina();
        int paginas = Math.max(1, (total + por - 1) / por);
        paginaCat = Math.max(1, Math.min(paginaCat, paginas));
        int ini = (paginaCat - 1) * por;
        int fin = Math.min(total, ini + por);

        tandaActual++;
        if (pintor != null) {
            pintor.stop();
        }
        grilla.getChildren().clear();
        for (int k = ini; k < fin; k++) {
            Node t = tarjeta(ultimosItems.get(k));
            GridPane.setFillHeight(t, true);
            grilla.add(t, (k - ini) % columnasActuales, (k - ini) / columnasActuales);
        }
        resumenCat.setText(total == 0 ? "" : "Mostrando " + (ini + 1) + "-" + fin + " de " + total + " medicamentos");
        pintarBotonesPagina(paginas);
        hayPaginas.set(paginas > 1);
    }

    private void pintarBotonesPagina(int paginas) {
        botonesPag.getChildren().clear();
        Button ant = Ui.boton("< Anterior", "av-pg");
        ant.setDisable(paginaCat == 1);
        ant.setOnAction(e -> { paginaCat--; pintarPagina(); });
        botonesPag.getChildren().add(ant);
        int previo = 0;
        for (int i = 1; i <= paginas; i++) {
            if (i <= 2 || i > paginas - 2 || Math.abs(i - paginaCat) <= 1) {
                if (i - previo > 1) {
                    botonesPag.getChildren().add(Ui.label("...", "av-resumen"));
                }
                Button b = Ui.boton(String.valueOf(i), "av-pg");
                if (i == paginaCat) {
                    b.getStyleClass().add("act");
                }
                int p = i;
                b.setOnAction(e -> { paginaCat = p; pintarPagina(); });
                botonesPag.getChildren().add(b);
                previo = i;
            }
        }
        Button sig = Ui.boton("Siguiente >", "av-pg");
        sig.setDisable(paginaCat >= paginas);
        sig.setOnAction(e -> { paginaCat++; pintarPagina(); });
        botonesPag.getChildren().add(sig);
    }

    private void pintarPorPartes(List<ItemCatalogo> items) {
        int tanda = ++tandaActual;
        int cols = columnasActuales;
        if (pintor != null) {
            pintor.stop();
        }
        grilla.getChildren().clear();
        int[] k = {0};
        Runnable agregarTanda = () -> {
            int fin = Math.min(items.size(), k[0] + (k[0] == 0 ? PRIMERA_TANDA : TANDA));
            for (; k[0] < fin; k[0]++) {
                Node t = tarjeta(items.get(k[0]));
                GridPane.setFillHeight(t, true);
                grilla.add(t, k[0] % cols, k[0] / cols);
            }
        };
        agregarTanda.run();
        if (k[0] >= items.size()) {
            return;
        }
        pintor = new Timeline(new KeyFrame(Duration.millis(16), e -> {
            if (tanda != tandaActual || k[0] >= items.size()) {
                pintor.stop();
                return;
            }
            agregarTanda.run();
        }));
        pintor.setCycleCount(Timeline.INDEFINITE);
        pintor.play();
    }

    // ------------------------------------------------------------------
    // Tarjeta del catálogo
    // ------------------------------------------------------------------
    private Node tarjeta(ItemCatalogo item) {
        Medicamento m = item.getMedicamento();
        Label h2 = Ui.label(item.getNombreMostrado(), "tarjeta-h2");
        h2.setWrapText(true);

        Node img = Ui.centrado(imagen(item, 144, "imagen"));
        VBox.setMargin(img, new Insets(14, 0, 0, 0));

        Label precio = Ui.label(Ui.soles(m.getPrecio()), "precio");
        VBox.setMargin(precio, new Insets(12, 0, 0, 0));
        Label stock = Ui.label("Stock disponible: " + item.getStock(), "stock");
        VBox.setMargin(stock, new Insets(4, 0, 0, 0));
        Label est = estado(item);
        VBox.setMargin(est, new Insets(8, 0, 0, 0));

        VBox t = new VBox(h2, img, precio, stock, est);
        t.getStyleClass().add("tarjeta");
        t.setMaxWidth(Double.MAX_VALUE);
        t.setMinWidth(0);
        t.setCursor(Cursor.HAND);
        t.setCache(true);
        t.setCacheHint(CacheHint.SPEED);

        t.setOnMouseClicked(e -> {
            if (!esControlDeCompra(e)) {
                abrirDetalle(item);
            }
        });

        if (item.isAgotado()) {
            Button no = Ui.boton("No disponible", "agregar", "no-disponible");
            no.setDisable(true);
            no.setMaxWidth(Double.MAX_VALUE);
            VBox.setMargin(no, new Insets(16, 0, 0, 0));
            t.getChildren().addAll(Ui.espacio(), no);
        } else {
            TextField cant = new TextField("1");
            HBox qty = cantidad(cant, item, "cantidad");
            VBox.setMargin(qty, new Insets(12, 0, 16, 0));
            Button agregar = Ui.boton(textoAgregar(item), "agregar");
            agregar.setMaxWidth(Double.MAX_VALUE);
            agregar.setOnAction(e -> agregar(item, cant));
            t.getChildren().addAll(qty, Ui.espacio(), agregar);
        }
        return t;
    }

    private static boolean esControlDeCompra(MouseEvent e) {
        Object target = e.getTarget();
        if (target instanceof Node nodo) {
            for (Node actual = nodo; actual != null; actual = actual.getParent()) {
                if (actual instanceof Button || actual instanceof TextField
                        || actual.getStyleClass().contains("cantidad")
                        || actual.getStyleClass().contains("cantidad-mini")
                        || actual.getStyleClass().contains("cantidad-grande")) {
                    return true;
                }
                if (actual.getStyleClass().contains("tarjeta")) {
                    break;
                }
            }
        }
        return false;
    }

    private Label estado(ItemCatalogo item) {
        if (item.isAgotado()) {
            return Ui.label("Agotado", "est", "est-agotado");
        }
        if (item.isStockBajo()) {
            return Ui.label("Stock bajo", "est", "est-bajo");
        }
        return Ui.label("Disponible", "est", "est-ok");
    }

    private HBox cantidad(TextField cant, ItemCatalogo item, String clase) {
        Ui.soloDigitos(cant, 4);
        cant.getStyleClass().add("cant-input");
        Button menos = Ui.boton("−", "cant-btn");
        Button mas = Ui.boton("+", "cant-btn");
        menos.setOnAction(e -> cant.setText(String.valueOf(Math.max(1, leerCant(cant) - 1))));
        mas.setOnAction(e -> cant.setText(String.valueOf(Math.min(maximo(item), leerCant(cant) + 1))));
        HBox h = new HBox(6, menos, cant, mas);
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add(clase);
        return h;
    }

    private int maximo(ItemCatalogo item) {
        return Math.max(1, item.getStock() - carrito.cantidadDe(item.getMedicamento().getIdMedicamento()));
    }

    // Técnico y Administrador no venden controlados: los derivan al Químico de turno
    private boolean debeDerivar(ItemCatalogo item) {
        return item != null && item.getMedicamento().isControlado() && !(usuario instanceof Quimico);
    }

    private String textoAgregar(ItemCatalogo item) {
        return debeDerivar(item) ? "Derivar al Químico" : "Agregar a la venta";
    }

    private void agregar(ItemCatalogo item, TextField cant) {
        if (debeDerivar(item)) {
            Derivaciones.derivar(cant, item, leerCant(cant), this::actualizarDerivadas);
            cant.setText("1");
            return;
        }
        int id = item.getMedicamento().getIdMedicamento();
        int libre = item.getStock() - carrito.cantidadDe(id);
        int pedido = leerCant(cant);
        int n = Math.min(pedido, libre);
        String nombre = item.getNombreMostrado();
        if (n < 1) {
            Aviso.mostrar(cant, "No hay más unidades disponibles de " + nombre
                    + " (ya están todas en el carrito).", Aviso.Tipo.ERROR);
        } else {
            carrito.agregar(item, n);
            String texto = "✓ " + nombre + " ×" + n + " agregado a la venta";
            if (n < pedido) {
                texto += " (solo había " + n + " disponibles)";
            }
            // El stock no se descuenta hasta pagar: aquí solo la confirmación normal del carrito
            Aviso.mostrar(cant, texto, Aviso.Tipo.OK);
        }
        cant.setText("1");
    }

    private static int leerCant(TextField t) {
        try {
            return Math.max(1, Integer.parseInt(t.getText()));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    // ------------------------------------------------------------------
    // Imagen del producto
    // ------------------------------------------------------------------
    private Node imagen(ItemCatalogo item, double lado, String clase) {
        StackPane caja = new StackPane();
        caja.getStyleClass().add(clase);
        caja.setMinSize(lado, lado);
        caja.setPrefSize(lado, lado);
        caja.setMaxSize(lado, lado);
        if (item != null && item.isAgotado() && clase.equals("imagen")) {
            caja.getStyleClass().add("sin-stock");
            caja.getChildren().add(Ui.label("SIN STOCK", "sin-stock-txt"));
            return caja;
        }
        URL url = (item == null || item.getUrlImagen() == null) ? null
                : getClass().getResource("/botica/" + item.getUrlImagen());
        if (url == null) {
            double c = Math.min(32, lado * 0.32);
            caja.getChildren().add(Ui.icono("M0 " + c / 2 + "h" + c + "M" + c / 2 + " 0v" + c, "mas"));
            return caja;
        }
        ImageView foto = new ImageView(imagenCache(url.toExternalForm(), lado - 8));
        foto.setPreserveRatio(true);
        caja.getStyleClass().add("con-foto");
        Rectangle recorte = new Rectangle(lado, lado);
        recorte.setArcWidth(20);
        recorte.setArcHeight(20);
        caja.setClip(recorte);
        caja.getChildren().add(foto);
        return caja;
    }

    // ------------------------------------------------------------------
    // Detalle de medicamento
    // ------------------------------------------------------------------
    private int detalleActual = 0;

    private record DatosDetalle(List<DetalleMedicamento> lotes, List<Sustituto> subs) {
    }

    /** Cuántas ventas derivadas tiene el usuario y cuántas ya puede cobrar. */
    private void actualizarDerivadas() {
        if (usuario instanceof Quimico) {
            return;
        }
        try {
            List<botica.model.reporte.VentaDerivada> mias = Contexto.derivacion().listarMias();
            long listas = mias.stream().filter(botica.model.reporte.VentaDerivada::autorizada).count();
            btnDerivadas.setText("Derivadas al Químico (" + mias.size() + ")"
                    + (listas > 0 ? " · " + listas + " autorizadas" : ""));
        } catch (RuntimeException e) {
            btnDerivadas.setText("Derivadas al Químico");
        }
    }

    private ItemCatalogo itemPorId(int idMedicamento) {
        ItemCatalogo it = todos.get(idMedicamento);
        if (it == null) {
            for (ItemCatalogo i : Contexto.catalogo().listarCatalogo("", 0)) {
                todos.put(i.getMedicamento().getIdMedicamento(), i);
            }
            it = todos.get(idMedicamento);
        }
        return it;
    }

    private void abrirDetalle(ItemCatalogo item) {
        barra.limpiarTexto();   // al elegir un producto, el buscador queda listo para la siguiente búsqueda
        if (pintor != null) {
            pintor.stop();
        }
        final int esta = ++detalleActual;
        final int id = item.getMedicamento().getIdMedicamento();
        // Los lotes y los sustitutos se consultan en segundo plano para que el clic no congele la ventana
        SegundoPlano.ejecutar(() -> {
            List<DetalleMedicamento> lotes = new ArrayList<>();
            List<Sustituto> subs = new ArrayList<>();
            try {
                lotes = Contexto.catalogo().lotesDisponibles(item.getMedicamento());
            } catch (RuntimeException e) {
                // tabla de lotes vacía
            }
            try {
                subs = Contexto.sustituto().buscarSustitutos(id);
            } catch (RuntimeException e) {
                // sin sustitutos
            }
            return new DatosDetalle(lotes, subs);
        }, datos -> {
            if (esta != detalleActual) {
                return;   // ya se cerró o se abrió otro detalle
            }
            pintarDetalle(item, datos);
            grilla.setVisible(false);
            sinResultados.setVisible(false);
            detalle.setVisible(true);
            for (javafx.scene.Parent p = raiz.getParent(); p != null; p = p.getParent()) {
                if (p instanceof ScrollPane sp) {
                    sp.setVvalue(0);
                    break;
                }
            }
        }, e -> { });
    }

    private void cerrarDetalle() {
        detalleActual++;
        detalle.setVisible(false);
        grilla.setVisible(true);
    }

    private void pintarDetalle(ItemCatalogo item, DatosDetalle d) {
        Medicamento m = item.getMedicamento();

        VBox tit = new VBox(4, Ui.label(item.getNombreMostrado(), "det-h2"),
                Ui.label("SKU: " + m.getCodigoBarras(), "sku"),
                tags(m));
        HBox.setHgrow(tit, Priority.ALWAYS);
        VBox precio = new VBox(2, Ui.label(Ui.soles(m.getPrecio()), "det-precio"), Ui.label("Precio unitario", "small"));
        precio.setAlignment(Pos.TOP_RIGHT);
        HBox top = new HBox(20, imagen(item, 100, "det-img"), tit, precio);

        String categoria = m.getCategoria() == null ? "-" : m.getCategoria().getNombre();
        VBox stockL = new VBox(6, Ui.label("Stock disponible: " + item.getStock(), "stock-l"), estado(item));
        GridPane info1 = grid3(Ui.dato("Categoría", categoria, "b"), Ui.dato("Marca", vacio(item.getMarca()), "b"), stockL);
        info1.setPadding(new Insets(0, 0, 0, 121));
        GridPane info2 = grid3(Ui.dato("Principio activo", vacio(m.getPrincipioActivo()), "det-span"),
                Ui.dato("Concentración", vacio(m.getConcentracion()), "det-span"),
                Ui.dato("Presentación", vacio(m.getPresentacion()), "det-span"));

        HBox accion = new HBox(16);
        accion.setAlignment(Pos.TOP_LEFT);
        Label lbl = Ui.label("Cantidad", "lbl");
        lbl.setPadding(new Insets(8, 0, 0, 0));
        Button volver = Ui.boton("Volver al catálogo", "volver");
        volver.setOnAction(e -> cerrarDetalle());
        if (item.isAgotado()) {
            Button no = Ui.boton("No disponible", "agregar", "no-disponible", "det-agregar");
            no.setDisable(true);
            accion.getChildren().addAll(lbl, no, volver);
        } else {
            TextField cant = new TextField("1");
            VBox cantWrap = new VBox(6, cantidad(cant, item, "cantidad-grande"),
                    Ui.label("Máx. " + item.getStock(), "small"));
            Button ag = Ui.boton(textoAgregar(item), "agregar", "det-agregar");
            ag.setOnAction(e -> agregar(item, cant));
            accion.getChildren().addAll(lbl, cantWrap, ag, volver);
        }

        VBox detCard = new VBox(12, top, info1, info2, Ui.separador(), accion);
        detCard.getStyleClass().add("det-card");

        HBox loteCab = new HBox(Ui.label("Stock por Lote", "h3"), Ui.espacio(), Ui.label("Total: " + item.getStock(), "small"));
        loteCab.setAlignment(Pos.BOTTOM_LEFT);
        VBox.setMargin(loteCab, new Insets(16, 0, 6, 0));

        HBox.setHgrow(detCard, Priority.ALWAYS);
        detCard.setMaxWidth(Double.MAX_VALUE);
        // La ficha y los sustitutos van lado a lado y terminan a la misma altura
        HBox grid = new HBox(18, detCard, sustitutos(item, d.subs()));

        Label crumb1 = Ui.label("Catálogo de Ventas", "crumb", "crumb-link");
        crumb1.setOnMouseClicked(e -> cerrarDetalle());
        HBox crumb = new HBox(6, crumb1, Ui.label("/", "crumb"), Ui.label("Detalle de medicamento", "crumb"));
        VBox.setMargin(grid, new Insets(8, 0, 0, 0));

        // La tabla de lotes ocupa todo el ancho
        VBox bloqueLotes = new VBox(loteCab, tablaLotes(item, d.lotes()),
                Ui.label("Priorizar el lote con vencimiento más próximo (FEFO).", "nota"));

        Label consTit = Ui.label("Complementarios", "h3");
        VBox.setMargin(consTit, new Insets(14, 0, 10, 0));

        detalle.getChildren().setAll(crumb, grid, bloqueLotes, consTit, complementarios(item));
    }

    private HBox tags(Medicamento m) {
        HBox h = new HBox(8, Ui.label("Receta: " + (m.isRequiereReceta() ? "Sí" : "No"), "tag"),
                Ui.label("Controlado: " + (m.isControlado() ? "Sí" : "No"), "tag"));
        VBox.setMargin(h, new Insets(8, 0, 0, 0));
        return h;
    }

    private GridPane grid3(Node a, Node b, Node c) {
        GridPane g = new GridPane();
        g.setHgap(16);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3);
            g.getColumnConstraints().add(cc);
        }
        g.add(a, 0, 0);
        g.add(b, 1, 0);
        g.add(c, 2, 0);
        return g;
    }

    private Node tablaLotes(ItemCatalogo item, List<DetalleMedicamento> lotes) {
        GridPane t = new GridPane();
        t.getStyleClass().add("tabla");
        String[] cab = {"Lote", "F. Vencimiento", "Ubicación / Anaquel", "Cantidad"};
        double[] pct = {24, 25, 34, 17};
        for (int i = 0; i < 4; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(pct[i]);
            t.getColumnConstraints().add(cc);
            Label th = Ui.label(cab[i], "th");
            th.setMaxWidth(Double.MAX_VALUE);
            t.add(th, i, 0);
        }
        int fila = 1;
        for (DetalleMedicamento l : lotes) {
            String[] v = {l.getNroLote(), l.getFechaVencimiento() == null ? "-" : l.getFechaVencimiento().format(Ui.FECHA),
                    item.getUbicacion(), String.valueOf(l.getStockActual())};
            for (int i = 0; i < 4; i++) {
                Label td = Ui.label(v[i], "td");
                td.setMaxWidth(Double.MAX_VALUE);
                t.add(td, i, fila);
            }
            fila++;
        }
        if (lotes.isEmpty()) {
            Label td = Ui.label("Sin lotes disponibles.", "td");
            td.setMaxWidth(Double.MAX_VALUE);
            t.add(td, 0, 1, 4, 1);
        }
        return t;
    }

    // Medicamentos sustitutos (con foto real del medicamento)
    private Node sustitutos(ItemCatalogo item, List<Sustituto> subs) {
        Medicamento m = item.getMedicamento();
        VBox lista = new VBox(10);
        for (Sustituto s : subs) {
            ItemCatalogo si = todos.get(s.getIdMedicamento());
            Node miniatura = (si != null && si.getUrlImagen() != null
                    && getClass().getResource("/botica/" + si.getUrlImagen()) != null)
                    ? imagen(si, 48, "mini-img")
                    : Ui.label("Rx", "rx");

            VBox txt = new VBox(2, Ui.label(s.getNombre(), "sn"),
                    Ui.label(vacio(s.getConcentracion()) + " · " + vacio(s.getPresentacion()), "sd"),
                    Ui.label("En stock: " + s.getStockDisponible(), "sd"));
            HBox arriba = new HBox(10, miniatura, txt);
            arriba.setAlignment(Pos.CENTER_LEFT);

            HBox precioFila = new HBox(Ui.label(Ui.soles(s.getPrecio()), "sp"), Ui.espacio());
            precioFila.setAlignment(Pos.CENTER_LEFT);
            Button ag;
            if (si != null && !si.isAgotado()) {
                TextField cant = new TextField("1");
                precioFila.getChildren().add(cantidad(cant, si, "cantidad-mini"));
                ag = Ui.boton(textoAgregar(si), "agregar-mini");
                ag.setOnAction(e -> agregar(si, cant));
            } else {
                ag = Ui.boton("No disponible", "agregar-mini");
                ag.setDisable(true);
            }
            ag.setMaxWidth(Double.MAX_VALUE);
            VBox card = new VBox(8, arriba, precioFila, ag);
            card.getStyleClass().add("sust-item");
            if (si != null) {
                card.setCursor(Cursor.HAND);
                card.setOnMouseClicked(e -> {
                    if (!esControlDeCompra(e)) {
                        abrirDetalle(si);
                    }
                });
            }
            lista.getChildren().add(card);
        }
        if (subs.isEmpty()) {
            lista.getChildren().add(Ui.envolver(Ui.label("No hay sustitutos registrados para este medicamento.", "sd")));
        }
        ScrollPane sp = new ScrollPane(lista);
        sp.setFitToWidth(true);
        sp.setPrefViewportHeight(120);
        VBox.setVgrow(sp, Priority.ALWAYS);
        sp.getStyleClass().add("sin-fondo");

        Label todas = Ui.label("Ver todas las alternativas", "ver-todas");
        todas.setCursor(Cursor.HAND);
        todas.setOnMouseClicked(e -> {
            String pa = m.getPrincipioActivo();
            if (pa != null && !pa.isBlank() && !"N/A".equalsIgnoreCase(pa.trim())) {
                barra.setTexto(pa.trim());
            } else {
                barra.setTexto(m.getNombre());
            }
            buscar();
        });

        VBox v = new VBox(4, Ui.label("Medicamentos sustitutos", "h3"),
                Ui.label("Mismo principio activo y concentración", "sust-sub"), sp, todas,
                Ui.label("Verificar la presentación antes de sustituir.", "sust-nota"));
        VBox.setMargin(sp, new Insets(10, 0, 10, 0));
        v.getStyleClass().add("sust");
        v.setPrefWidth(374);
        v.setMinWidth(320);
        v.setMaxWidth(374);
        v.setMaxHeight(Double.MAX_VALUE);   // se estira hasta donde termina la tabla de lotes
        return v;
    }

    // Complementarios: productos que se llevan junto según la dolencia ({disparadores}, {complementos})
    private static final String[][][] GRUPOS = {
        {{"paracetamol", "panadol", "tylenol", "kitadol", "ibuprofeno", "aspirina", "antalgina", "dayquil", "nyquil"},
         {"termometro", "vitamina c", "redoxon"}},
        {{"bisolvon", "mucosolvan", "fluimucil", "ambroxol", "dextrometorfano", "cortafriol", "vick"},
         {"vick", "cortafriol", "fluimucil", "bisolvon", "mucosolvan", "vitamina c", "mascarilla"}},
        {{"loperamida", "enterogermina", "bismutol", "buscapina", "simeticona", "sal de andrews"},
         {"enterogermina", "loperamida", "bismutol", "buscapina", "simeticona"}},
        {{"alcohol", "agua oxigenada", "povidona", "violeta", "suero fisiologico"},
         {"gasa", "esparadrapo", "curitas", "algodon", "venda", "povidona", "agua oxigenada"}}
    };

    private static String norm(String s) {
        return java.text.Normalizer.normalize(s == null ? "" : s, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(java.util.Locale.ROOT);
    }

    private Node complementarios(ItemCatalogo actual) {
        int idActual = actual.getMedicamento().getIdMedicamento();
        String base = norm(actual.getNombreMostrado() + " " + actual.getMedicamento().getPrincipioActivo());
        List<ItemCatalogo> lista = new ArrayList<>();
        for (String[][] g : GRUPOS) {
            boolean aplica = false;
            for (String d : g[0]) {
                if (base.contains(d)) {
                    aplica = true;
                    break;
                }
            }
            if (!aplica) {
                continue;
            }
            for (ItemCatalogo i : todos.values()) {
                if (i.getMedicamento().getIdMedicamento() == idActual || lista.contains(i)) {
                    continue;
                }
                String n = norm(i.getNombreMostrado());
                for (String c : g[1]) {
                    if (n.contains(c)) {
                        lista.add(i);
                        break;
                    }
                }
            }
        }
        lista.sort(java.util.Comparator.comparing(ItemCatalogo::isAgotado));
        HBox track = new HBox(16);
        for (int k = 0; k < Math.min(4, lista.size()); k++) {
            track.getChildren().add(consItem(lista.get(k)));
        }
        if (lista.isEmpty()) {
            track.getChildren().add(Ui.label("Sin complementarios sugeridos para este producto.", "sd"));
        }
        return track;
    }

    private Node consItem(ItemCatalogo i) {
        Label nombreCons = Ui.label(i.getNombreMostrado(), "cn");
        nombreCons.setWrapText(true);
        VBox txt = new VBox(4, nombreCons, Ui.label(Ui.soles(i.getMedicamento().getPrecio()), "cp"));
        HBox.setHgrow(txt, Priority.ALWAYS);
        HBox arriba = new HBox(12, imagen(i, 72, "mini-img"), txt);
        arriba.setAlignment(Pos.CENTER_LEFT);
        Button ag;
        Node qty;
        if (i.isAgotado()) {
            TextField cero = new TextField("0");
            cero.setDisable(true);
            qty = cantidadDeshabilitada(cero);
            ag = Ui.boton("No disponible", "agregar-mini");
            ag.setDisable(true);
        } else {
            TextField cant = new TextField("1");
            qty = cantidad(cant, i, "cantidad-mini");
            ag = Ui.boton(textoAgregar(i), "agregar-mini");
            ag.setOnAction(e -> agregar(i, cant));
        }
        ag.setMaxWidth(Double.MAX_VALUE);
        HBox fq = new HBox(Ui.espacio(), qty);
        VBox v = new VBox(10, arriba, fq, Ui.label(i.isAgotado() ? "Sin stock" : "En stock", "ce"), ag);
        v.getStyleClass().add("cons-item");
        v.setPrefWidth(250);
        v.setMaxWidth(340);
        HBox.setHgrow(v, Priority.ALWAYS);
        v.setCursor(Cursor.HAND);
        v.setOnMouseClicked(e -> {
            if (!esControlDeCompra(e)) {
                abrirDetalle(i);
            }
        });
        return v;
    }

    private Node cantidadDeshabilitada(TextField t) {
        Button a = Ui.boton("−", "cant-btn");
        Button b = Ui.boton("+", "cant-btn");
        a.setDisable(true);
        b.setDisable(true);
        t.getStyleClass().add("cant-input");
        HBox h = new HBox(6, a, t, b);
        h.getStyleClass().add("cantidad-mini");
        return h;
    }

    static Image imagenCache(String url, double lado) {
        return CACHE_IMAGENES.computeIfAbsent(url + "@" + (int) lado,
                k -> new Image(url, lado, lado, true, true, true));
    }

    private static String vacio(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }
}
