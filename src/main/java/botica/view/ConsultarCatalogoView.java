package botica.view;

import botica.util.SegundoPlano;
import botica.Contexto;
import botica.controller.CatalogoController;
import botica.controller.SustitutoController;
import botica.exception.AccesoDatosException;
import botica.model.catalogo.Categoria;
import botica.model.catalogo.DetalleMedicamento;
import botica.model.catalogo.ItemCatalogo;
import botica.model.catalogo.Medicamento;
import botica.model.reporte.Sustituto;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** Pantalla Consultar Catálogo (100% fiel al HTML: tabla de 11 columnas y modal de 3 columnas + Lotes + Sustitutos). */
public class ConsultarCatalogoView {

    private final ComboBox<Integer> filas = new ComboBox<>();
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Navegador nav;
    private final CatalogoController catalogo = Contexto.catalogo();
    private final SustitutoController sustitutos = Contexto.sustituto();

    private final VBox raiz = new VBox(16);
    private final TextField buscador = new TextField();
    private final ComboBox<Categoria> cbCategoria = new ComboBox<>();
    private final ComboBox<String> cbLaboratorio = new ComboBox<>();
    private final ComboBox<String> cbTipoVenta = new ComboBox<>();
    private final ComboBox<String> cbEstadoStock = new ComboBox<>();
    private final GridPane tabla = new GridPane();
    private final Label resumen = Ui.label("", "av-resumen");
    private final HBox paginacion = new HBox(6);
    private final Label mensaje = Ui.label("", "nota-error");

    private List<ItemCatalogo> todos = new ArrayList<>();
    private List<ItemCatalogo> filtrados = new ArrayList<>();
    private int pagina = 1;

    public ConsultarCatalogoView(Navegador nav) {
        this.nav = nav;
        construir();
    }

    public Parent getRaiz() {
        return raiz;
    }

    public void mostrar() {
        mensaje.setVisible(false);
        cargarCategorias();
        recargar();
    }

    private void construir() {
        raiz.getStyleClass().add("vista");

        buscador.setPromptText("Buscar por nombre, principio activo o código");
        buscador.getStyleClass().add("av-buscador");
        buscador.setOnAction(e -> aplicarFiltros());
        HBox.setHgrow(buscador, Priority.ALWAYS);

        Button btnBuscar = Ui.boton("Buscar", "av-btn", "av-blanco");
        btnBuscar.setMinWidth(110);
        btnBuscar.setOnAction(e -> aplicarFiltros());

        HBox filaBuscar = new HBox(12, buscador, btnBuscar);
        filaBuscar.setAlignment(Pos.CENTER_LEFT);

        cbCategoria.getStyleClass().add("av-input");
        cbCategoria.setMaxWidth(Double.MAX_VALUE);
        cbCategoria.setConverter(new StringConverter<>() {
            @Override
            public String toString(Categoria c) {
                return c == null ? "Categoría" : c.getNombre();
            }

            @Override
            public Categoria fromString(String s) {
                return null;
            }
        });

        cbLaboratorio.getItems().add("Laboratorio");
        cbLaboratorio.getSelectionModel().selectFirst();
        cbLaboratorio.getStyleClass().add("av-input");
        cbLaboratorio.setMaxWidth(Double.MAX_VALUE);

        cbTipoVenta.getItems().addAll("Tipo de venta", "Venta libre (sin receta)", "Con receta médica", "Controlado");
        cbTipoVenta.getSelectionModel().selectFirst();
        cbTipoVenta.getStyleClass().add("av-input");
        cbTipoVenta.setMaxWidth(Double.MAX_VALUE);

        cbEstadoStock.getItems().addAll("Estado de stock", "Disponible", "Stock bajo", "Sin stock");
        cbEstadoStock.getSelectionModel().selectFirst();
        cbEstadoStock.getStyleClass().add("av-input");
        cbEstadoStock.setMaxWidth(Double.MAX_VALUE);

        for (ComboBox<?> cb : new ComboBox<?>[]{cbCategoria, cbLaboratorio, cbTipoVenta, cbEstadoStock}) {
            cb.setMinWidth(0);
            cb.setPrefWidth(0);
            HBox.setHgrow(cb, Priority.ALWAYS);
        }

        Button btnFiltrar = Ui.boton("Filtrar", "av-btn", "cat-btn-filtrar");
        btnFiltrar.setMinWidth(90);
        btnFiltrar.setOnAction(e -> aplicarFiltros());

        Button btnLimpiar = Ui.boton("Limpiar", "av-btn", "av-blanco");
        btnLimpiar.setMinWidth(90);
        btnLimpiar.setOnAction(e -> {
            buscador.clear();
            cbCategoria.getSelectionModel().selectFirst();
            cbLaboratorio.getSelectionModel().selectFirst();
            cbTipoVenta.getSelectionModel().selectFirst();
            cbEstadoStock.getSelectionModel().selectFirst();
            aplicarFiltros();
        });

        HBox filaFiltros = new HBox(10, cbCategoria, cbLaboratorio, cbTipoVenta, cbEstadoStock, btnFiltrar, btnLimpiar);
        filaFiltros.setAlignment(Pos.CENTER_LEFT);

        VBox bloqueFiltros = new VBox(6, Ui.label("Filtros", "av-label"), filaFiltros);
        VBox panel = new VBox(12, filaBuscar, bloqueFiltros);
        panel.getStyleClass().add("av-panel");

        tabla.getStyleClass().add("av-tabla");
        double[] col = {7, 13, 12, 13, 10, 15, 7, 7, 5, 11, 10};
        double suma = 0;
        for (double p : col) suma += p;
        for (double p : col) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth((p * 100.0) / suma);
            cc.setMinWidth(0);
            tabla.getColumnConstraints().add(cc);
        }
        ScrollPane tablaScroll = Ui.scrollHorizontalEnZoom(tabla, 1180);

        HBox pie = new HBox(10, resumen, Ui.espacio(),
                Ui.selectorFilas(filas, new int[]{12, 24, 48}, () -> { pagina = 1; pintar(); }), paginacion);
        pie.setAlignment(Pos.CENTER_LEFT);
        pie.getStyleClass().add("av-pie");

        mensaje.setWrapText(true);
        mensaje.managedProperty().bind(mensaje.visibleProperty());
        mensaje.setVisible(false);

        raiz.getChildren().addAll(Ui.label("Consultar Catálogo", "av-titulo"), panel, mensaje, tablaScroll, pie);
    }

    private void cargarCategorias() {
        if (!cbCategoria.getItems().isEmpty()) return;
        cbCategoria.getItems().add(null);
        cbCategoria.getSelectionModel().selectFirst();
        SegundoPlano.ejecutar(() -> catalogo.listarCategorias(), cats -> cbCategoria.getItems().addAll(cats), e -> { });
    }

    private void recargar() {
        SegundoPlano.ejecutar(() -> catalogo.listarCatalogo("", 0), lista -> {
            todos = lista;
            Set<String> labs = new LinkedHashSet<>();
            for (ItemCatalogo it : todos) {
                if (it.getMarca() != null && !it.getMarca().isBlank()) {
                    labs.add(it.getMarca().trim());
                }
            }
            String sel = cbLaboratorio.getValue();
            cbLaboratorio.getItems().clear();
            cbLaboratorio.getItems().add("Laboratorio");
            cbLaboratorio.getItems().addAll(labs);
            if (sel != null && cbLaboratorio.getItems().contains(sel)) {
                cbLaboratorio.setValue(sel);
            } else {
                cbLaboratorio.getSelectionModel().selectFirst();
            }
            aplicarFiltros();
        }, e -> {
            todos = new ArrayList<>();
            mensaje.setText("No se pudo cargar el catálogo. Revisa que MySQL esté encendido.");
            mensaje.setVisible(true);
            aplicarFiltros();
        });
    }

    private void aplicarFiltros() {
        String q = buscador.getText() == null ? "" : buscador.getText().trim().toLowerCase(Locale.ROOT);
        Categoria cat = cbCategoria.getValue();
        String lab = cbLaboratorio.getValue();
        String tipo = cbTipoVenta.getValue();
        String est = cbEstadoStock.getValue();

        filtrados = new ArrayList<>();
        for (ItemCatalogo item : todos) {
            Medicamento m = item.getMedicamento();
            String cod = codigoMed(m);

            if (!q.isEmpty()) {
                String texto = (cod + " " + item.getNombreMostrado() + " " + nz(m.getPrincipioActivo()) + " "
                        + nz(m.getCodigoBarras()) + " " + nz(item.getMarca())).toLowerCase(Locale.ROOT);
                if (!texto.contains(q)) continue;
            }
            if (cat != null) {
                if (m.getCategoria() == null || m.getCategoria().getIdCategoria() != cat.getIdCategoria()) {
                    continue;
                }
            }
            if (lab != null && !"Laboratorio".equals(lab)) {
                if (!lab.equalsIgnoreCase(nz(item.getMarca()))) continue;
            }
            if ("Venta libre (sin receta)".equals(tipo) && m.exigeReceta()) continue;
            if ("Con receta médica".equals(tipo) && !m.exigeReceta()) continue;
            if ("Controlado".equals(tipo) && !m.exigeQuimico()) continue;

            if ("Disponible".equals(est) && (item.isAgotado() || item.isStockBajo())) continue;
            if ("Stock bajo".equals(est) && !item.isStockBajo()) continue;
            if ("Sin stock".equals(est) && !item.isAgotado()) continue;

            filtrados.add(item);
        }
        pagina = 1;
        pintar();
    }

    private int porPagina() {
        return filas.getValue() == null ? 12 : filas.getValue();
    }

    private void pintar() {
        tabla.getChildren().clear();
        String[] cab = {
            "Código", "Medicamento", "Principio Activo", "Presentación",
            "Laboratorio", "Categoría", "Precio (S/)", "Stock actual",
            "Receta", "Estado", "Acción"
        };
        for (int i = 0; i < cab.length; i++) {
            Label th = Ui.label(cab[i], "av-th");
            th.setMinWidth(0);
            th.setMaxWidth(Double.MAX_VALUE);
            if (i == 6) th.setAlignment(Pos.CENTER_RIGHT);
            if (i == 7 || i == 8 || i == 9 || i == 10) th.setAlignment(Pos.CENTER);
            tabla.add(th, i, 0);
        }

        int total = filtrados.size();
        int paginas = Math.max(1, (int) Math.ceil(total / (double) porPagina()));
        if (pagina > paginas) pagina = paginas;
        int ini = (pagina - 1) * porPagina();
        int fin = Math.min(total, ini + porPagina());

        if (total == 0) {
            Label vacio = Ui.label("No se encontraron medicamentos con esos filtros.", "av-vacio");
            vacio.setMaxWidth(Double.MAX_VALUE);
            vacio.setAlignment(Pos.CENTER);
            tabla.add(vacio, 0, 1, cab.length, 1);
        } else {
            int fila = 1;
            for (int idx = ini; idx < fin; idx++) {
                agregarFila(filtrados.get(idx), fila++);
            }
        }

        resumen.setText(total == 0
                ? "Mostrando 0 de 0 medicamentos"
                : "Mostrando " + (ini + 1) + "-" + fin + " de " + total + " medicamentos");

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

    private void agregarFila(ItemCatalogo item, int fila) {
        Medicamento m = item.getMedicamento();

        String catNombre = (m.getCategoria() == null || nz(m.getCategoria().getNombre()).isBlank())
                ? "Sin categoría" : m.getCategoria().getNombre();

        Label badgeEstado = crearBadgeEstado(item);

        Button btnDetalle = Ui.boton("Ver detalle", "cat-btn-det");
        btnDetalle.setMinWidth(Region.USE_PREF_SIZE);
        btnDetalle.setOnAction(e -> abrirDetalle(item));

        Node[] celdas = {
            Ui.label(codigoMed(m), "av-txt"),
            Ui.label(item.getNombreMostrado(), "av-txt"),
            Ui.label(nz(m.getPrincipioActivo()).isBlank() ? "-" : m.getPrincipioActivo(), "av-txt"),
            Ui.label(nz(m.getPresentacion()).isBlank() ? "-" : m.getPresentacion(), "av-txt"),
            Ui.label(nz(item.getMarca()).isBlank() ? "-" : item.getMarca(), "av-txt"),
            Ui.label(catNombre, "av-txt"),
            Ui.label(String.format(Locale.US, "%.2f", m.getPrecio()), "av-txt"),
            Ui.label(String.valueOf(item.getStock()), "av-txt"),
            Ui.label(m.exigeReceta() ? "Sí" : "No", "av-txt"),
            badgeEstado,
            btnDetalle
        };

        for (int i = 0; i < celdas.length; i++) {
            HBox c = new HBox(celdas[i]);
            c.getStyleClass().add("av-td");
            if (i == 6) c.setAlignment(Pos.CENTER_RIGHT);
            else if (i == 7 || i == 8 || i == 9 || i == 10) c.setAlignment(Pos.CENTER);
            else c.setAlignment(Pos.CENTER_LEFT);
            c.setMinWidth(0);
            c.setMaxWidth(Double.MAX_VALUE);
            c.setMinHeight(44);
            tabla.add(c, i, fila);
        }
    }

    private void abrirDetalle(ItemCatalogo item) {
        buscador.clear();   // al abrir un producto, el buscador queda listo para otra búsqueda
        Medicamento m = item.getMedicamento();
        String catNombre = (m.getCategoria() == null || nz(m.getCategoria().getNombre()).isBlank())
                ? "Sin categoría" : m.getCategoria().getNombre();

        GridPane datos = new GridPane();
        datos.setHgap(18);
        datos.setVgap(14);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3.0);
            datos.getColumnConstraints().add(cc);
        }

        datos.add(dato("Código", codigoMed(m)), 0, 0);
        datos.add(dato("Medicamento", item.getNombreMostrado()), 1, 0);
        datos.add(dato("Principio activo", nz(m.getPrincipioActivo()).isBlank() ? "-" : m.getPrincipioActivo()), 2, 0);

        datos.add(dato("Presentación", nz(m.getPresentacion()).isBlank() ? "-" : m.getPresentacion()), 0, 1);
        datos.add(dato("Laboratorio", nz(item.getMarca()).isBlank() ? "-" : item.getMarca()), 1, 1);
        datos.add(dato("Categoría", catNombre), 2, 1);

        datos.add(dato("Precio", "S/ " + String.format(Locale.US, "%.2f", m.getPrecio())), 0, 2);
        datos.add(dato("Stock", String.valueOf(item.getStock())), 1, 2);
        datos.add(dato("Requiere receta", m.exigeReceta() ? "Sí" : "No"), 2, 2);

        HBox filaBadge = new HBox(crearBadgeEstado(item));
        filaBadge.setAlignment(Pos.CENTER_LEFT);

        VBox boxLotes = new VBox(8);
        boxLotes.getChildren().add(Ui.label("Lotes", "cor-seccion"));
        try {
            List<DetalleMedicamento> lotes = catalogo.lotesDisponibles(m);
            if (lotes.isEmpty()) {
                boxLotes.getChildren().add(Ui.label("Sin lotes vigentes registrados.", "rl-sub"));
            } else {
                GridPane gLotes = new GridPane();
                gLotes.getStyleClass().add("av-tabla");
                double[] cl = {30, 50, 20};
                for (double p : cl) {
                    ColumnConstraints cc = new ColumnConstraints();
                    cc.setPercentWidth(p);
                    gLotes.getColumnConstraints().add(cc);
                }

                Label thLote = Ui.label("Lote", "av-th");
                thLote.setMaxWidth(Double.MAX_VALUE);
                Label thVenc = Ui.label("F. vencimiento", "av-th");
                thVenc.setMaxWidth(Double.MAX_VALUE);
                Label thCant = Ui.label("Cantidad", "av-th");
                thCant.setMaxWidth(Double.MAX_VALUE);
                thCant.setAlignment(Pos.CENTER_RIGHT);

                gLotes.add(thLote, 0, 0);
                gLotes.add(thVenc, 1, 0);
                gLotes.add(thCant, 2, 0);

                int row = 1;
                LocalDate hoy = LocalDate.now();
                for (DetalleMedicamento d : lotes) {
                    String venc = d.getFechaVencimiento() == null ? "-" : d.getFechaVencimiento().format(FECHA);
                    if (d.estaVencido(hoy)) venc += " (Vencido)";

                    HBox c0 = new HBox(Ui.label(nz(d.getNroLote()), "av-txt"));
                    c0.getStyleClass().add("av-td");
                    c0.setAlignment(Pos.CENTER_LEFT);

                    HBox c1 = new HBox(Ui.label(venc, "av-txt"));
                    c1.getStyleClass().add("av-td");
                    c1.setAlignment(Pos.CENTER_LEFT);

                    HBox c2 = new HBox(Ui.label(String.valueOf(d.getStockActual()), "av-txt"));
                    c2.getStyleClass().add("av-td");
                    c2.setAlignment(Pos.CENTER_RIGHT);

                    gLotes.add(c0, 0, row);
                    gLotes.add(c1, 1, row);
                    gLotes.add(c2, 2, row);
                    row++;
                }
                boxLotes.getChildren().add(gLotes);
            }
        } catch (AccesoDatosException e) {
            boxLotes.getChildren().add(Ui.label("No se pudieron consultar los lotes.", "nota-error"));
        }

        VBox boxSust = new VBox(8);
        boxSust.getChildren().add(Ui.label("Productos sustitutos", "cor-seccion"));
        try {
            List<Sustituto> listaSust = sustitutos.buscarSustitutos(m.getIdMedicamento());
            if (listaSust.isEmpty()) {
                boxSust.getChildren().add(Ui.label("No hay sustitutos registrados para este medicamento.", "rl-sub"));
            } else {
                GridPane gSust = new GridPane();
                gSust.getStyleClass().add("av-tabla");
                double[] cs = {34, 24, 16, 13, 13};
                for (double p : cs) {
                    ColumnConstraints cc = new ColumnConstraints();
                    cc.setPercentWidth(p);
                    gSust.getColumnConstraints().add(cc);
                }

                String[] hs = {"Medicamento", "Presentación", "Laboratorio", "Precio", "Stock"};
                for (int i = 0; i < hs.length; i++) {
                    Label th = Ui.label(hs[i], "av-th");
                    th.setMaxWidth(Double.MAX_VALUE);
                    if (i >= 3) th.setAlignment(Pos.CENTER_RIGHT);
                    gSust.add(th, i, 0);
                }

                int row = 1;
                for (Sustituto s : listaSust) {
                    String conc = (s.getConcentracion() == null || s.getConcentracion().isBlank()
                            || "N/A".equalsIgnoreCase(s.getConcentracion())) ? "" : " " + s.getConcentracion();
                    String nomS = nz(s.getNombre()) + conc;

                    Node[] celdasS = {
                        Ui.label(nomS, "av-txt"),
                        Ui.label(nz(s.getPresentacion()), "av-txt"),
                        Ui.label(nz(s.getMarca()), "av-txt"),
                        Ui.label("S/ " + String.format(Locale.US, "%.2f", s.getPrecio()), "av-txt"),
                        Ui.label(String.valueOf(s.getStockDisponible()), "av-txt")
                    };
                    for (int i = 0; i < celdasS.length; i++) {
                        HBox c = new HBox(celdasS[i]);
                        c.getStyleClass().add("av-td");
                        c.setAlignment(i >= 3 ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
                        gSust.add(c, i, row);
                    }
                    row++;
                }
                boxSust.getChildren().add(gSust);
            }
        } catch (AccesoDatosException e) {
            boxSust.getChildren().add(Ui.label("No se pudieron cargar los sustitutos.", "nota-error"));
        }

        VBox cuerpo = new VBox(16, datos, filaBadge, boxLotes, boxSust);
        nav.mostrarModal(crearModal("Detalle del medicamento", cuerpo));
    }

    private VBox dato(String etiqueta, String valor) {
        Label lEti = Ui.label(etiqueta, "rl-sub");
        Label lVal = Ui.label(valor, "b");
        lVal.setWrapText(true);
        return new VBox(3, lEti, lVal);
    }

    private Label crearBadgeEstado(ItemCatalogo item) {
        if (item.isAgotado()) {
            return Ui.label("Sin stock", "cat-pill", "cat-sin");
        } else if (item.isStockBajo()) {
            return Ui.label("Stock bajo", "cat-pill", "cat-bajo");
        } else {
            return Ui.label("Disponible", "cat-pill", "cat-disp");
        }
    }

    private Node crearModal(String titulo, VBox cuerpo) {
        Button x = Ui.boton("✕", "x");
        x.setOnAction(e -> nav.cerrarModal());
        HBox cab = new HBox(Ui.label(titulo, "cor-h2"), Ui.espacio(), x);
        cab.setAlignment(Pos.CENTER_LEFT);
        cab.getStyleClass().add("cor-cab");

        cuerpo.getStyleClass().add("cor-cuerpo");
        ScrollPane sp = new ScrollPane(cuerpo);
        sp.setFitToWidth(true);
        sp.setPrefViewportHeight(430);
        sp.getStyleClass().add("sin-fondo");

        Button cerrar = Ui.boton("Cerrar", "cor-btn", "cor-sec");
        cerrar.setOnAction(e -> nav.cerrarModal());
        HBox pie = new HBox(cerrar);
        pie.setAlignment(Pos.CENTER_RIGHT);
        pie.getStyleClass().add("cor-pie");

        VBox m = new VBox(cab, sp, pie);
        m.getStyleClass().add("cor-modal");
        m.setPrefWidth(620);
        m.setMaxWidth(620);
        return m;
    }

    private static String codigoMed(Medicamento m) {
        return String.format("MED-%03d", m.getIdMedicamento());
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}