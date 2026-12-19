package botica.view;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;

/** Piezas pequeñas que se repiten en todas las pantallas (mismas clases CSS que el HTML). */
final class Ui {
    static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static boolean ajustandoScroll = false;

    private Ui() {
    }

    static Label label(String texto, String... clases) {
        Label l = new Label(texto);
        l.getStyleClass().addAll(clases);
        return l;
    }

    static Label envolver(Label l) {
        l.setWrapText(true);
        return l;
    }

    static Button boton(String texto, String... clases) {
        Button b = new Button(texto);
        b.getStyleClass().addAll(clases);
        return b;
    }

    static SVGPath icono(String trazo, String clase) {
        SVGPath p = new SVGPath();
        p.setContent(trazo);
        p.getStyleClass().add(clase);
        return p;
    }

    /** Selector "Filas por página": llena el combo, lo deja en la primera opción y avisa al cambiar. */
    static HBox selectorFilas(ComboBox<Integer> combo, int[] opciones, Runnable alCambiar) {
        for (int o : opciones) {
            combo.getItems().add(o);
        }
        combo.setValue(opciones[0]);
        combo.getStyleClass().add("cp-select");
        combo.setOnAction(e -> alCambiar.run());
        HBox caja = new HBox(8, label("Filas por página:", "cp-contador"), combo);
        caja.setAlignment(Pos.CENTER_LEFT);
        return caja;
    }

    /** Le pasa a un cuadro de diálogo (ventana aparte) el CSS del sistema para que se vea como el resto. */
    static void estilizarDialogo(javafx.scene.control.Dialog<?> d) {
        d.getDialogPane().getStylesheets().add(Ui.class.getResource("/botica/estilos.css").toExternalForm());
        d.getDialogPane().getStyleClass().add("app-dialogo");
        // Se amarra a la ventana del sistema: queda centrado sobre ella y no flota sobre otros programas
        javafx.stage.Window dueno = ventanaActiva();
        if (dueno != null && d.getOwner() == null) {
            d.initOwner(dueno);
        }
    }

    /** La ventana del sistema que está en uso (si hay un cuadro abierto, ese cuadro), para usarla como dueña. */
    private static javafx.stage.Window ventanaActiva() {
        for (javafx.stage.Window w : javafx.stage.Window.getWindows()) {
            if (w.isShowing() && w.isFocused()) {
                return w;
            }
        }
        for (javafx.stage.Window w : javafx.stage.Window.getWindows()) {
            if (w.isShowing()) {
                return w;
            }
        }
        return null;
    }

    static Region espacio() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        VBox.setVgrow(r, Priority.ALWAYS);
        return r;
    }

    static Region separador() {
        Region r = new Region();
        r.getStyleClass().add("sep");
        r.setMinHeight(1);
        r.setPrefHeight(1);
        r.setMaxHeight(1);
        return r;
    }

    /** "small" gris arriba y valor en negrita abajo (como los <div><small>..</small><b>..</b></div>). */
    static VBox dato(String etiqueta, String valor, String claseValor) {
        VBox v = new VBox(2, label(etiqueta, "small"), label(valor, claseValor));
        return v;
    }

    /** Campo con etiqueta pequeña dentro del recuadro (estilo .campo del HTML). */
    static VBox campo(String etiqueta, TextField input) {
        input.getStyleClass().add("campo-input");
        VBox v = new VBox(0, label(etiqueta, "campo-label"), input);
        v.getStyleClass().add("campo");
        return v;
    }

    /** Miga de pan: "Catálogo de Ventas / Pago". */
    static HBox crumb(String actual, Runnable alIrCatalogo) {
        Label link = label("Catálogo de Ventas", "crumb", "crumb-link");
        link.setOnMouseClicked(e -> alIrCatalogo.run());
        HBox h = new HBox(6, link, label("/", "crumb"), label(actual, "crumb"));
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    static String soles(double x) {
        return String.format(Locale.US, "S/ %.2f", x);
    }

    static double r2(double x) {
        return Math.round(x * 100.0) / 100.0;
    }

    static String turno() {
        return LocalTime.now().getHour() < 13 ? "mañana" : "tarde";
    }

    static String hoy() {
        return LocalDate.now().format(FECHA);
    }

    /** Solo letras (incluye tildes, diéresis, ñ y espacios), sin números ni símbolos. */
    static void soloLetras(TextField t, int max) {
        t.textProperty().addListener((o, v, n) -> {
            if (n == null) return;
            if (n.startsWith(" ") || !n.matches("[a-zA-ZáéíóúÁÉÍÓÚüÜñÑ\\s]{0," + max + "}")) {
                t.setText(v == null ? "" : v);
            }
        });
    }

    /** Solo dígitos, hasta "max" caracteres. */
    static void soloDigitos(TextField t, int max) {
        t.textProperty().addListener((o, v, n) -> {
            if (!n.matches("\\d{0," + max + "}")) {
                t.setText(v);
            }
        });
    }

    /** Montos tipo 123.45 */
    static void soloMonto(TextField t) {
        t.textProperty().addListener((o, v, n) -> {
            if (!n.matches("\\d{0,6}(\\.\\d{0,2})?")) {
                t.setText(v);
            }
        });
    }

    static double leer(String s) {
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    static Node centrado(Node n) {
        HBox h = new HBox(n);
        h.setAlignment(Pos.CENTER);
        return h;
    }

    /**
     * Mantiene la tabla intacta al 100% de zoom y activa el scroll horizontal
     * solo cuando la pantalla/zoom reduce el ancho disponible por debajo del ancho de referencia.
     */
    static ScrollPane scrollHorizontalEnZoom(Region tabla, double anchoBase100) {
        ScrollPane sp = new ScrollPane(tabla);
        sp.setFitToWidth(true);
        sp.setFitToHeight(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.getStyleClass().add("sin-fondo");

        Runnable evaluarZoom = () -> {
            Scene sc = sp.getScene();
            double anchoVentana = sc != null ? sc.getWidth() : 0.0;
            double disp = sp.getViewportBounds().getWidth();
            boolean zoomAumentado = anchoVentana > 0 && anchoVentana < anchoBase100;
            boolean necesitaScroll = zoomAumentado || (disp > 0 && anchoBase100 > disp + 4);

            if (necesitaScroll) {
                sp.setFitToWidth(false);
                sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
                tabla.setMinWidth(anchoBase100);
                tabla.setPrefWidth(anchoBase100);
            } else {
                sp.setFitToWidth(true);
                sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
                tabla.setMinWidth(0);
                tabla.setPrefWidth(Region.USE_COMPUTED_SIZE);
            }
        };

        sp.viewportBoundsProperty().addListener((o, a, n) -> evaluarZoom.run());
        sp.sceneProperty().addListener((o, a, sc) -> {
            if (sc != null) {
                sc.widthProperty().addListener((obs, oldW, newW) -> evaluarZoom.run());
            }
            evaluarZoom.run();
        });
        Platform.runLater(evaluarZoom);
        return sp;
    }

    /** Repinta la lista (paginación) y sube al inicio de la pantalla. */
    static void conservarScroll(Node desde, Runnable repintar) {
        repintar.run();
        subirAlInicio(desde);
    }

    static void subirAlInicio(Node desde) {
        ScrollPane sp = null;
        for (Node n = desde; n != null; n = n.getParent()) {
            if (n instanceof ScrollPane s && s.getVbarPolicy() != ScrollPane.ScrollBarPolicy.NEVER) {
                sp = s;
                break;
            }
        }
        if (sp == null) {
            return;
        }
        final ScrollPane scroll = sp;
        scroll.setVvalue(0);
        Platform.runLater(() -> {
            scroll.setVvalue(0);
            Platform.runLater(() -> scroll.setVvalue(0));
        });
    }

    static boolean isAjustandoScroll() {
        return ajustandoScroll;
    }

    static void soloLetras(TextField t) {
        t.textProperty().addListener((o, a, n) -> {
            String f = n.replaceAll("[^\\p{L} ]", "").replaceAll(" {2,}", " ").replaceAll("^ ", "");
            if (!f.equals(n)) {
                t.setText(f);
            }
        });
    }
}