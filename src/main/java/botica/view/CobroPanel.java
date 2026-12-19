package botica.view;

import java.net.URL;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

/** Ventana emergente "Cobrar venta" que sale por la derecha (igual que el HTML). */
class CobroPanel {
    private final CarritoVenta carrito;
    private final Runnable alCerrar;
    private final Runnable alProcesar;

    private final VBox raiz = new VBox();
    private final Label titulo = Ui.label("", "cobro-h2");
    private final Label sub = Ui.label("", "cobro-sub");
    private final VBox lista = new VBox(12);
    private final Button boleta = Ui.boton("Boleta", "comp-btn");
    private final Button factura = Ui.boton("Factura", "comp-btn");
    private final Button efectivo = Ui.boton("Efectivo", "comp-btn");
    private final Button tarjeta = Ui.boton("Tarjeta", "comp-btn");
    private final Label lblComp = Ui.label("Tipo de comprobante", "comp-tit");
    private final HBox comp = new HBox(10);
    private final Label lblSub = Ui.label("", "fila-txt");
    private final Label lblTot = Ui.label("", "total-num");

    CobroPanel(CarritoVenta carrito, Runnable alCerrar, Runnable alProcesar) {
        this.carrito = carrito;
        this.alCerrar = alCerrar;
        this.alProcesar = alProcesar;
        construir();
        carrito.alCambiar(this::pintar);
        pintar();
    }

    Node getRaiz() {
        return raiz;
    }

    private void construir() {
        raiz.getStyleClass().add("cobro");
        raiz.setPrefWidth(340);
        raiz.setMaxWidth(340);

        Button x = Ui.boton("X", "x-cuadro");
        x.setOnAction(e -> alCerrar.run());
        HBox cab = new HBox(titulo, Ui.espacio(), x);
        cab.setAlignment(Pos.CENTER_LEFT);
        cab.getStyleClass().add("cobro-cab");

        VBox cuerpo = new VBox(12, sub, lista);
        cuerpo.getStyleClass().add("cobro-cuerpo");
        ScrollPane sp = new ScrollPane(cuerpo);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("sin-fondo");
        VBox.setVgrow(sp, Priority.ALWAYS);

        boleta.setOnAction(e -> { carrito.setFactura(false); pintar(); });
        factura.setOnAction(e -> { carrito.setFactura(true); pintar(); });
        boleta.setMaxWidth(Double.MAX_VALUE);
        factura.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(boleta, Priority.ALWAYS);
        HBox.setHgrow(factura, Priority.ALWAYS);
        efectivo.setOnAction(e -> { carrito.setMetodoElegido("Efectivo"); pintar(); });
        tarjeta.setOnAction(e -> { carrito.setMetodoElegido("Tarjeta"); pintar(); });
        efectivo.setMaxWidth(Double.MAX_VALUE);
        tarjeta.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(efectivo, Priority.ALWAYS);
        HBox.setHgrow(tarjeta, Priority.ALWAYS);

        HBox filaSub = new HBox(Ui.label("Subtotal", "fila-txt"), Ui.espacio(), lblSub);
        HBox filaTot = new HBox(Ui.label("Total a Pagar", "total-txt"), Ui.espacio(), lblTot);
        filaTot.setAlignment(Pos.CENTER_LEFT);

        Button procesar = Ui.boton("Procesar Pago", "procesar");
        procesar.setMaxWidth(Double.MAX_VALUE);
        procesar.setOnAction(e -> {
            if (carrito.isControladoDirecto() && carrito.getMetodoElegido() == null) {
                Aviso.mostrar(raiz, "Elige el método de pago.", Aviso.Tipo.ERROR);
                return;
            }
            if (!carrito.estaVacio()) {
                alProcesar.run();
            }
        });

        VBox pie = new VBox(10, lblComp, comp, Ui.separador(), filaSub, filaTot, procesar);
        VBox.setMargin(procesar, new Insets(6, 0, 0, 0));
        pie.getStyleClass().add("cobro-pie");

        raiz.getChildren().addAll(cab, sp, pie);
    }

    private void pintar() {
        int u = carrito.getUnidades();
        titulo.setText("Cobrar venta (" + u + ")");
        sub.setText("Productos seleccionados (" + carrito.getLineas().size() + ")");
        lista.getChildren().clear();
        for (CarritoVenta.Linea l : carrito.getLineas()) {
            lista.getChildren().add(item(carrito, l, true));
        }
        boleta.getStyleClass().remove("sel");
        factura.getStyleClass().remove("sel");
        efectivo.getStyleClass().remove("sel");
        tarjeta.getStyleClass().remove("sel");
        if (carrito.isControladoDirecto()) {
            lblComp.setText("Método de pago");
            comp.getChildren().setAll(efectivo, tarjeta);
            if ("Efectivo".equals(carrito.getMetodoElegido())) {
                efectivo.getStyleClass().add("sel");
            } else if ("Tarjeta".equals(carrito.getMetodoElegido())) {
                tarjeta.getStyleClass().add("sel");
            }
        } else {
            lblComp.setText("Tipo de comprobante");
            comp.getChildren().setAll(boleta, factura);
            (carrito.isFactura() ? factura : boleta).getStyleClass().add("sel");
        }
        lblSub.setText(Ui.soles(carrito.getTotal()));
        lblTot.setText(Ui.soles(carrito.getTotal()));
    }

    /** Fila de producto (foto, nombre, cantidad, subtotal). Reusada por la pantalla Pago; sin editar no hay −/+/x. */
    static Node item(CarritoVenta carrito, CarritoVenta.Linea l, boolean editable) {
        int id = l.getItem().getMedicamento().getIdMedicamento();

        StackPane img = new StackPane();
        img.getStyleClass().add("mini-img");
        img.setMinSize(44, 44);
        img.setMaxSize(44, 44);
        URL url = l.getItem().getUrlImagen() == null ? null : CobroPanel.class.getResource("/botica/" + l.getItem().getUrlImagen());
        if (url != null) {
            ImageView iv = new ImageView(CatalogoVentasView.imagenCache(url.toExternalForm(), 40));
            img.setClip(new Circle(22, 22, 22));
            img.getChildren().add(iv);
        } else {
            img.getChildren().add(Ui.icono("M0 9h18M9 0v18", "mas"));
        }

        TextField cant = new TextField(String.valueOf(l.getCantidad()));
        cant.getStyleClass().add("cant-input");
        Ui.soloDigitos(cant, 4);
        cant.setOnAction(e -> carrito.cambiarCantidad(id, entero(cant.getText())));
        cant.focusedProperty().addListener((o, a, n) -> {
            if (!n) {
                carrito.cambiarCantidad(id, Math.max(1, entero(cant.getText())));
            }
        });
        Button menos = Ui.boton("−", "cant-btn");
        Button mas = Ui.boton("+", "cant-btn");
        menos.setOnAction(e -> carrito.cambiarCantidad(id, Math.max(1, l.getCantidad() - 1)));
        mas.setOnAction(e -> carrito.cambiarCantidad(id, l.getCantidad() + 1));
        HBox qty = new HBox(6, menos, cant, mas);
        qty.getStyleClass().add("cantidad-mini");
        qty.setAlignment(Pos.CENTER_LEFT);
        Node cantidadNodo = editable ? qty : Ui.label("Cantidad: " + l.getCantidad(), "cu");

        Label nombre = Ui.envolver(Ui.label(l.getItem().getNombreMostrado(), "cn"));
        VBox txt = new VBox(2, nombre,
                Ui.label(Ui.soles(l.getItem().getMedicamento().getPrecio()) + " / unidad", "cu"), cantidadNodo);
        HBox.setHgrow(txt, Priority.ALWAYS);
        txt.setMinWidth(0);

        Button x = Ui.boton("x", "x-chico");
        x.setOnAction(e -> carrito.quitar(id));
        Label subtotal = Ui.label(Ui.soles(l.getSubtotal()), "ct");
        subtotal.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        x.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        VBox der = editable ? new VBox(x, Ui.espacio(), subtotal) : new VBox(Ui.espacio(), subtotal);
        der.setAlignment(Pos.TOP_RIGHT);

        HBox h = new HBox(12, img, txt, der);
        h.getStyleClass().add("cobro-item");
        return h;
    }

    private static int entero(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
