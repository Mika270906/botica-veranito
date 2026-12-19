package botica.view;

import botica.util.SegundoPlano;
import botica.Contexto;
import botica.exception.AccesoDatosException;
import botica.model.catalogo.TipoDocumento;
import botica.util.ReglaDocumento;
import botica.model.persona.Cliente;
import botica.model.reporte.ClientePuntos;
import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.util.StringConverter;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

/** "Clientes registrados": vista Clientes y puntos del HTML, con los clientes de MySQL. */
public class ClientesView {
    private static final NumberFormat MILES = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-ES"));

    private final Navegador nav;
    private final VBox raiz = new VBox();

    private final Label statClientes = Ui.label("0", "cp-card-num");
    private final Label statPuntos = Ui.label("0", "cp-card-num");
    private final Label statConPuntos = Ui.label("0", "cp-card-num");
    private final Label statPct = Ui.label("", "cp-card-span");

    private final TextField buscar = new TextField();
    private final ComboBox<String> filtroPuntos = new ComboBox<>();
    private final Label contador = Ui.label("", "cp-contador");
    private final GridPane tabla = new GridPane();
    private final Label mostrando = Ui.label("", "cp-contador");
    private final ComboBox<Integer> filas = new ComboBox<>();
    private final HBox paginacion = new HBox(6);

    private List<ClientePuntos> todos = new ArrayList<>();
    private List<ClientePuntos> filtrados = new ArrayList<>();
    private int pagina = 1;

    public ClientesView(Navegador nav) {
        this.nav = nav;
        construir();
    }

    public Parent getRaiz() {
        return raiz;
    }

    private void construir() {
        raiz.getStyleClass().add("vista");

        Button nuevo = Ui.boton("+ Nuevo cliente", "cp-btn", "cp-btn-oscuro");
        nuevo.setOnAction(e -> abrirFormulario(null, false));
        VBox tit = new VBox(6, Ui.label("Clientes y puntos", "cp-titulo"),
                Ui.label("Consulta los clientes registrados y el saldo de su programa de fidelidad.", "cp-sub"));
        HBox cab = new HBox(tit, Ui.espacio(), nuevo);
        cab.setAlignment(Pos.TOP_LEFT);

        GridPane resumen = new GridPane();
        resumen.setHgap(14);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3);
            resumen.getColumnConstraints().add(cc);
        }
        resumen.add(tarjeta("Clientes registrados", statClientes, Ui.label("En tu programa de fidelidad", "cp-card-span")), 0, 0);
        resumen.add(tarjeta("Puntos acumulados", statPuntos, Ui.label("Saldo total disponible", "cp-card-span")), 1, 0);
        resumen.add(tarjeta("Clientes con puntos", statConPuntos, statPct), 2, 0);
        VBox.setMargin(resumen, new Insets(18, 0, 16, 0));

        // Barra: buscar, filtro, contador y exportar
        buscar.setPromptText("Buscar por nombre, apellido, teléfono o DNI");
        buscar.getStyleClass().add("cp-buscar-input");
        buscar.textProperty().addListener((o, a, n) -> { pagina = 1; filtrar(); });
        HBox caja = new HBox(8, Ui.icono("M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14z M21 21l-5-5", "cp-lupa"), buscar);
        caja.setAlignment(Pos.CENTER_LEFT);
        caja.getStyleClass().add("cp-buscar");
        HBox.setHgrow(buscar, Priority.ALWAYS);
        HBox.setHgrow(caja, Priority.ALWAYS);
        filtroPuntos.getItems().addAll("Todos los puntos", "Con puntos", "Sin puntos");
        filtroPuntos.getSelectionModel().selectFirst();
        filtroPuntos.getStyleClass().add("cp-select");
        filtroPuntos.setOnAction(e -> { pagina = 1; filtrar(); });
        Button exportar = Ui.boton("Exportar", "cp-btn");
        exportar.setOnAction(e -> exportar());
        HBox barra = new HBox(10, caja, filtroPuntos, contador, exportar);
        barra.setAlignment(Pos.CENTER_LEFT);
        barra.getStyleClass().add("cp-barra");

        tabla.getStyleClass().add("cp-tabla");
        double[] pct = {15, 17, 21, 15, 21, 11};
        for (double p : pct) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(p);
            tabla.getColumnConstraints().add(cc);
        }
        ScrollPane tablaScroll = Ui.scrollHorizontalEnZoom(tabla, 960);

        filas.getItems().addAll(8, 16, 24);
        filas.setValue(8);
        filas.getStyleClass().add("cp-select");
        filas.setOnAction(e -> { pagina = 1; pintarTabla(); });
        HBox der = new HBox(10, Ui.label("Filas por página:", "cp-contador"), filas, paginacion);
        der.setAlignment(Pos.CENTER_RIGHT);
        HBox pie = new HBox(mostrando, Ui.espacio(), der);
        pie.setAlignment(Pos.CENTER_LEFT);
        pie.getStyleClass().add("cp-pie");

        VBox panel = new VBox(barra, tablaScroll, pie);
        panel.getStyleClass().add("cp-panel");

        raiz.getChildren().addAll(cab, resumen, panel);
    }

    private VBox tarjeta(String titulo, Label numero, Label sub) {
        VBox v = new VBox(4, Ui.label(titulo, "cp-card-small"), numero, sub);
        v.getStyleClass().add("cp-card");
        return v;
    }

    /** Se llama al entrar a Clientes registrados. */
    public void mostrar() {
        SegundoPlano.ejecutar(() -> Contexto.cliente().listarConPuntos(""), lista -> {
            todos = lista;
            mostrarDatos();
        }, e -> {
            todos = new ArrayList<>();
            mostrarDatos();
            mostrando.setText("No se pudieron cargar los clientes. Revisa que MySQL esté encendido.");
        });
    }

    private void mostrarDatos() {
        int total = todos.size();
        long puntos = todos.stream().mapToLong(ClientePuntos::getPuntos).sum();
        long con = todos.stream().filter(c -> c.getPuntos() > 0).count();
        statClientes.setText(MILES.format(total));
        statPuntos.setText(MILES.format(puntos));
        statConPuntos.setText(MILES.format(con));
        statPct.setText((total == 0 ? 0 : Math.round(con * 100.0 / total)) + " % del total de clientes");
        filtrar();
    }

    private void filtrar() {
        String q = buscar.getText().trim().toLowerCase(Locale.ROOT);
        String f = filtroPuntos.getValue();
        filtrados = new ArrayList<>();
        for (ClientePuntos cp : todos) {
            Cliente c = cp.getCliente();
            String texto = (nz(c.getNombre()) + " " + nz(c.getApellido()) + " " + nz(c.getTelefono()) + " "
                    + nz(c.getNroDocumento())).toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !texto.contains(q)) {
                continue;
            }
            if ("Con puntos".equals(f) && cp.getPuntos() <= 0) {
                continue;
            }
            if ("Sin puntos".equals(f) && cp.getPuntos() > 0) {
                continue;
            }
            filtrados.add(cp);
        }
        contador.setText(filtrados.size() + " clientes");
        pintarTabla();
    }

    private void pintarTabla() {
        tabla.getChildren().clear();
        String[] cab = {"Nombre", "Apellido", "Teléfono", "DNI", "Puntos acumulados ↓", ""};
        for (int i = 0; i < cab.length; i++) {
            Label th = Ui.label(cab[i], "cp-th");
            th.setMaxWidth(Double.MAX_VALUE);
            tabla.add(th, i, 0);
        }
        int porPagina = filas.getValue() == null ? 8 : filas.getValue();
        int paginas = Math.max(1, (int) Math.ceil(filtrados.size() / (double) porPagina));
        pagina = Math.min(pagina, paginas);
        int ini = (pagina - 1) * porPagina;
        int fin = Math.min(filtrados.size(), ini + porPagina);
        int fila = 1;
        for (int k = ini; k < fin; k++) {
            ClientePuntos cp = filtrados.get(k);
            Cliente c = cp.getCliente();
            tabla.add(celda(nz(c.getNombre())), 0, fila);
            tabla.add(celda(nz(c.getApellido())), 1, fila);
            tabla.add(celda(telefono(c.getTelefono())), 2, fila);
            tabla.add(celda(nz(c.getNroDocumento())), 3, fila);
            HBox pts = new HBox(Ui.label(MILES.format(cp.getPuntos()) + " pts", "cp-pts"));
            pts.getStyleClass().add("cp-td");
            pts.setAlignment(Pos.CENTER_LEFT);
            tabla.add(pts, 4, fila);
            Label ver = Ui.label("Ver ficha  ›", "cp-ver");
            ver.setOnMouseClicked(e -> abrirFormulario(cp, true));
            HBox h = new HBox(ver);
            h.getStyleClass().add("cp-td");
            h.setAlignment(Pos.CENTER_LEFT);
            tabla.add(h, 5, fila);
            fila++;
        }
        if (filtrados.isEmpty()) {
            Label vacio = Ui.label("No se encontraron clientes.", "cp-td", "cp-vacio");
            vacio.setMaxWidth(Double.MAX_VALUE);
            vacio.setAlignment(Pos.CENTER);
            tabla.add(vacio, 0, 1, 6, 1);
        }
        mostrando.setText(filtrados.isEmpty() ? "Mostrando 0 de 0 clientes"
                : "Mostrando " + (ini + 1) + "–" + fin + " de " + filtrados.size() + " clientes");
        pintarPaginacion(paginas);
    }

    private void pintarPaginacion(int paginas) {
        paginacion.getChildren().clear();
        Button ant = Ui.boton("Anterior", "cp-btn", "cp-pg");
        ant.setDisable(pagina == 1);
        ant.setOnAction(e -> Ui.conservarScroll(paginacion, () -> { pagina--; pintarTabla(); }));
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
                paginacion.getChildren().add(Ui.label("...", "cp-contador"));
            }
            Button b = Ui.boton(String.valueOf(i), "cp-btn", "cp-pg");
            if (i == pagina) {
                b.getStyleClass().add("act");
            }
            b.setOnAction(e -> Ui.conservarScroll(paginacion, () -> { pagina = i; pintarTabla(); }));
            paginacion.getChildren().add(b);
            previo = i;
        }
        Button sig = Ui.boton("Siguiente", "cp-btn", "cp-pg");
        sig.setDisable(pagina >= paginas);
        sig.setOnAction(e -> Ui.conservarScroll(paginacion, () -> { pagina++; pintarTabla(); }));
        paginacion.getChildren().add(sig);
        paginacion.setAlignment(Pos.CENTER_LEFT);
    }

    private Label celda(String t) {
        Label l = Ui.label(t, "cp-td");
        l.setMaxWidth(Double.MAX_VALUE);
        return l;
    }

    private void abrirFormulario(ClientePuntos cp, boolean soloLectura) {
        Cliente c = cp == null ? null : cp.getCliente();
        String titulo = c == null ? "Nuevo cliente" : (soloLectura ? "Ficha de Cliente" : "Editar Datos");

        TextField nombre = new TextField(c == null ? "" : nz(c.getNombre()));
        TextField apellido = new TextField(c == null ? "" : nz(c.getApellido()));
        TextField dni = new TextField(c == null ? "" : nz(c.getNroDocumento()));
        TextField telefono = new TextField(c == null ? "" : nz(c.getTelefono()));
        Ui.soloDigitos(telefono, 9);
        if (c == null) {
            Ui.soloLetras(nombre);
            Ui.soloLetras(apellido);
        }

        ComboBox<TipoDocumento> cmbTipo = new ComboBox<>();
        cmbTipo.getStyleClass().add("filtro-select");
        cmbTipo.setMaxWidth(Double.MAX_VALUE);
        cmbTipo.setConverter(new StringConverter<>() {
            @Override
            public String toString(TipoDocumento t) {
                return t == null ? "" : ReglaDocumento.de(t.getNombre()).getNombreCorto();
            }

            @Override
            public TipoDocumento fromString(String s) {
                return null;
            }
        });
        TipoDocumento tipoFijo = c == null ? null : c.getTipoDocumento();
        if (c == null) {
            try {
                for (TipoDocumento td : Contexto.cliente().listarTiposDocumento()) {
                    if (!"ruc".equalsIgnoreCase(td.getNombre())) {
                        cmbTipo.getItems().add(td);
                        if ("dni".equalsIgnoreCase(td.getNombre())) {
                            cmbTipo.setValue(td);
                        }
                    }
                }
                if (cmbTipo.getValue() == null && !cmbTipo.getItems().isEmpty()) {
                    cmbTipo.setValue(cmbTipo.getItems().get(0));
                }
            } catch (RuntimeException ex) {
                // sin conexión: el mensaje saldrá al guardar
            }
        }
        java.util.function.Supplier<ReglaDocumento> reglaDoc = () -> ReglaDocumento.de(
                (c == null ? cmbTipo.getValue() : tipoFijo) == null ? "dni"
                        : (c == null ? cmbTipo.getValue() : tipoFijo).getNombre());
        dni.textProperty().addListener((o, a, n) -> {
            String f = reglaDoc.get().filtrar(n);
            if (!f.equals(n)) {
                dni.setText(f);
            }
        });
        cmbTipo.setOnAction(e -> {
            dni.clear();
            dni.setPromptText(reglaDoc.get().getEjemplo());
        });
        dni.setPromptText(reglaDoc.get().getEjemplo());

        GridPane g = new GridPane();
        g.setHgap(16);
        g.setVgap(14);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        g.getColumnConstraints().addAll(c1, c2);
        String etiquetaDoc = c != null ? reglaDoc.get().getNombreCorto().toUpperCase() : "NÚMERO DE DOCUMENTO";
        g.add(campoFicha("NOMBRE", nombre, soloLectura), 0, 0);
        g.add(campoFicha("APELLIDO", apellido, soloLectura), 1, 0);
        if (c == null) {
            g.add(new VBox(4, Ui.label("TIPO DE DOCUMENTO", "cp-modal-lbl"), cmbTipo), 0, 1);
            g.add(campoFicha(etiquetaDoc, dni, false), 0, 2);
            g.add(campoFicha("TELÉFONO", telefono, false), 1, 2);
        } else {
            g.add(campoFicha(etiquetaDoc, dni, soloLectura), 0, 1);
        }
        if (c != null) {
            g.add(campoFicha("TELÉFONO", soloLectura ? new TextField(telefono(c.getTelefono())) : telefono, soloLectura), 1, 1);
        }

        Label pts = new Label();
        pts.setText("Puntos acumulados: ");
        Label ptsB = Ui.label(MILES.format(cp == null ? 0 : cp.getPuntos()) + " pts", "b");
        HBox puntos = new HBox(pts, ptsB);
        puntos.setAlignment(Pos.CENTER_LEFT);
        puntos.getStyleClass().add("cp-puntos-box");

        Label error = Ui.label("", "nota-error");
        error.setWrapText(true);
        error.managedProperty().bind(error.visibleProperty());
        error.setVisible(false);

        Button x = Ui.boton("✕", "x");
        x.setOnAction(e -> nav.cerrarModal());
        HBox cab = new HBox(Ui.label(titulo, "cp-modal-h2"), Ui.espacio(), x);
        cab.setAlignment(Pos.CENTER_LEFT);
        cab.getStyleClass().add("cp-modal-cab");

        Button sec;
        Button pri;
        if (soloLectura) {
            sec = Ui.boton("Cerrar", "cp-btn");
            sec.setOnAction(e -> nav.cerrarModal());
            pri = Ui.boton("Editar Datos", "cp-btn", "cp-btn-oscuro");
            pri.setOnAction(e -> abrirFormulario(cp, false));
        } else {
            sec = Ui.boton("Cancelar", "cp-btn");
            sec.setOnAction(e -> nav.cerrarModal());
            pri = Ui.boton("Guardar", "cp-btn", "cp-btn-oscuro");
            pri.setOnAction(e -> {
                try {
                    if (c == null) {
                        Contexto.cliente().registrar(cmbTipo.getValue(), dni.getText(), nombre.getText(), apellido.getText(),
                                telefono.getText().isBlank() ? null : telefono.getText(), null);
                    } else {
                        Contexto.cliente().actualizar(c, dni.getText(), nombre.getText(), apellido.getText(), telefono.getText());
                    }
                    nav.cerrarModal();
                    mostrar();
                } catch (AccesoDatosException ex) {
                    error.setText("No se pudo guardar. Revisa que MySQL esté encendido.");
                    error.setVisible(true);
                } catch (RuntimeException ex) {
                    error.setText(ex.getMessage());
                    error.setVisible(true);
                }
            });
        }
        HBox botones = new HBox(10, sec, pri);
        botones.setAlignment(Pos.CENTER_RIGHT);
        botones.getStyleClass().add("cp-modal-pie");

        VBox cuerpo = new VBox(14, g, puntos, error);
        cuerpo.getStyleClass().add("cp-modal-cuerpo");
        VBox modal = new VBox(cab, cuerpo, botones);
        modal.getStyleClass().add("cp-modal");
        modal.setPrefWidth(460);
        modal.setMaxWidth(460);
        nav.mostrarModal(modal);
    }

    private Node campoFicha(String etiqueta, TextField t, boolean soloLectura) {
        if (soloLectura) {
            return new VBox(4, Ui.label(etiqueta, "cp-modal-lbl"), Ui.label(t.getText().isBlank() ? "-" : t.getText(), "cp-modal-val"));
        }
        t.getStyleClass().add("cp-modal-input");
        return new VBox(4, Ui.label(etiqueta, "cp-modal-lbl"), t);
    }

    private TipoDocumento tipo(String nombre) {
        for (TipoDocumento t : Contexto.cliente().listarTiposDocumento()) {
            if (t.getNombre().equalsIgnoreCase(nombre)) {
                return t;
            }
        }
        throw new IllegalStateException("No existe el tipo de documento " + nombre + " en la base de datos.");
    }

    private void exportar() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Exportar clientes");
        fc.setInitialFileName("clientes_puntos.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File f = fc.showSaveDialog(raiz.getScene() == null ? null : raiz.getScene().getWindow());
        if (f == null) {
            return;
        }
        try (PrintWriter w = new PrintWriter(f, StandardCharsets.UTF_8)) {
            w.print('\ufeff');
            w.println("Nombre;Apellido;Teléfono;Documento;Puntos");
            for (ClientePuntos cp : filtrados) {
                Cliente c = cp.getCliente();
                w.println(nz(c.getNombre()) + ";" + nz(c.getApellido()) + ";" + nz(c.getTelefono()) + ";"
                        + nz(c.getNroDocumento()) + ";" + cp.getPuntos());
            }
        } catch (Exception e) {
            mostrando.setText("No se pudo exportar: " + e.getMessage());
        }
    }

    private static String telefono(String t) {
        if (t == null || t.isBlank()) {
            return "-";
        }
        String d = t.replaceAll("\\D", "");
        return d.length() == 9 ? d.substring(0, 3) + " " + d.substring(3, 6) + " " + d.substring(6) : t;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}