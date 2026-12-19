package botica.view;

import botica.Contexto;
import botica.model.catalogo.ProductoRecepcion;
import botica.model.persona.Administrador;
import botica.model.reporte.ItemRecepcion;
import botica.model.reporte.RecepcionRegistrada;
import botica.service.RecepcionService;
import botica.service.RecepcionService.LecturaPrecios;
import botica.util.Dinero;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

/**
 * RF20: el Administrador registra la mercadería que llega del proveedor (comprobante, lote, vencimiento,
 * cantidad, costo, precio de venta y registro sanitario). Todo se guarda en MySQL y el kardex anota la Entrada.
 * También permite cargar precios desde un Excel (CSV), como recomendó la Q.F.
 */
public class RecepcionMercaderiaView {

    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Administrador usuario;
    private final Runnable alVolver;
    private final VBox raiz = new VBox(16);

    // Comprobante
    private final ProveedorSelector selProveedor = new ProveedorSelector();
    private final ComboBox<String> cbTipo = new ComboBox<>();
    private final TextField txtNroComprobante = new TextField();

    // Producto
    private final TextField txtBuscar = new TextField();
    private final ComboBox<ProductoRecepcion> cbProducto = new ComboBox<>();
    private final TextField txtLote = new TextField();
    private final DatePicker dpVence = new DatePicker();
    private final TextField txtCantidad = new TextField();
    private final TextField txtCosto = new TextField();
    private final TextField txtVenta = new TextField();
    private final TextField txtRegistro = new TextField();

    private final ObservableList<ItemRecepcion> items = FXCollections.observableArrayList();
    private final ObservableList<RecepcionRegistrada> historial = FXCollections.observableArrayList();
    private final Label lblMensaje = new Label();
    private final Label lblTotal = new Label();
    private TableView<ItemRecepcion> tablaItems;
    private TableView<RecepcionRegistrada> tablaHistorial;

    public RecepcionMercaderiaView(Administrador usuario, Runnable alVolver) {
        this.usuario = usuario;
        this.alVolver = alVolver;
        construirVista();
        cargarHistorial();
    }

    public Parent getRaiz() {
        return raiz;
    }

    private void construirVista() {
        raiz.getStyleClass().add("gs-root");
        raiz.setPadding(new Insets(22, 26, 26, 26));
        lblMensaje.setWrapText(true);
        lblMensaje.setMaxWidth(Double.MAX_VALUE);
        lblMensaje.managedProperty().bind(lblMensaje.visibleProperty());
        lblMensaje.setVisible(false);
        raiz.getChildren().addAll(
                construirCabecera(),
                construirTarjetaIngreso(),
                construirTarjetaHistorial(),
                construirTarjetaPrecios());
    }

    private Node construirCabecera() {
        Button btnVolver = new Button("‹");
        btnVolver.getStyleClass().add("gs-btn-back");
        btnVolver.setOnAction(e -> {
            if (alVolver != null) {
                alVolver.run();
            }
        });
        Label titulo = new Label("Recepción de mercadería");
        titulo.getStyleClass().add("gs-titulo");
        HBox filaTitulo = new HBox(12, btnVolver, titulo);
        filaTitulo.setAlignment(Pos.CENTER_LEFT);

        Label subtitulo = new Label("Registra lo que llega del proveedor. Al guardar, el stock y el Kardex se actualizan "
                + "y las alertas de stock mínimo se recalculan.");
        subtitulo.getStyleClass().add("gs-subtitulo");
        subtitulo.setWrapText(true);

        VBox izquierda = new VBox(4, filaTitulo, subtitulo);
        HBox.setHgrow(izquierda, Priority.ALWAYS);
        Label rol = new Label(usuario != null ? usuario.getCargo() : "Administrador");
        rol.getStyleClass().add("gs-rol");
        rol.setMinWidth(Region.USE_PREF_SIZE);
        HBox fila = new HBox(16, izquierda, rol);
        fila.setAlignment(Pos.TOP_LEFT);
        return fila;
    }

    // ------------------------------------------------------------------ Ingreso
    private Node construirTarjetaIngreso() {
        VBox card = new VBox(14);
        card.getStyleClass().add("gs-section-card");

        // 1. Comprobante del proveedor
        Label paso1 = new Label("1. Comprobante del proveedor");
        paso1.getStyleClass().add("gs-section-titulo");
        cbTipo.getItems().setAll(RecepcionService.TIPOS_COMPROBANTE);
        cbTipo.setValue("Factura");
        cbTipo.setMaxWidth(Double.MAX_VALUE);
        txtNroComprobante.setPromptText("Ej. F001-000123");
        Label lblProv = new Label("Proveedor");
        lblProv.getStyleClass().add("gs-input-etiqueta");
        VBox boxProv = new VBox(2, lblProv, selProveedor);
        GridPane gridComp = grilla(2);
        gridComp.add(campo("Tipo de comprobante", cbTipo), 0, 0);
        gridComp.add(campo("N° de comprobante", txtNroComprobante), 1, 0);

        // 2. Producto
        Label paso2 = new Label("2. Agregar productos");
        paso2.getStyleClass().add("gs-section-titulo");
        txtBuscar.setPromptText("Código, nombre comercial o genérico");
        txtBuscar.setOnAction(e -> buscar());
        HBox.setHgrow(txtBuscar, Priority.ALWAYS);
        Button btnBuscar = new Button("Buscar");
        btnBuscar.getStyleClass().add("gs-btn-secundario");
        btnBuscar.setOnAction(e -> buscar());
        cbProducto.setPromptText("Elige el producto");
        cbProducto.setMaxWidth(Double.MAX_VALUE);
        cbProducto.valueProperty().addListener((o, a, p) -> {
            if (p != null) {
                txtVenta.setText(Dinero.de(p.precioVenta()).aBigDecimal().toPlainString());
                txtRegistro.setText(p.registroSanitario() == null ? "" : p.registroSanitario());
                txtBuscar.clear();   // el buscador queda listo para el siguiente producto
                txtLote.requestFocus();
            }
        });
        HBox filaBuscar = new HBox(10, txtBuscar, btnBuscar);
        filaBuscar.setAlignment(Pos.CENTER_LEFT);

        txtLote.setPromptText("Ej. L-2026A");
        dpVence.setPromptText("dd/mm/aaaa");
        dpVence.setMaxWidth(Double.MAX_VALUE);
        txtCantidad.setPromptText("Ej. 50");
        Ui.soloDigitos(txtCantidad, 6);
        txtCosto.setPromptText("0.00");
        Ui.soloMonto(txtCosto);
        txtVenta.setPromptText("0.00");
        Ui.soloMonto(txtVenta);
        txtRegistro.setPromptText("Ej. EN-01234");

        GridPane gridLote = grilla(3);
        gridLote.add(campo("Número de lote", txtLote), 0, 0);
        gridLote.add(campo("Fecha de vencimiento", dpVence), 1, 0);
        gridLote.add(campo("Cantidad (unidades)", txtCantidad), 2, 0);
        gridLote.add(campo("Precio de costo (S/)", txtCosto), 0, 1);
        gridLote.add(campo("Precio de venta (S/)", txtVenta), 1, 1);
        gridLote.add(campo("Registro sanitario", txtRegistro), 2, 1);
        gridLote.setVgap(10);

        Button btnAgregar = new Button("Agregar al ingreso");
        btnAgregar.getStyleClass().add("gs-btn-primario");
        btnAgregar.setOnAction(e -> agregarItem());
        HBox filaAgregar = new HBox(btnAgregar);
        filaAgregar.setAlignment(Pos.CENTER_RIGHT);

        // 3. Productos del ingreso
        Label paso3 = new Label("3. Productos de este ingreso");
        paso3.getStyleClass().add("gs-section-titulo");
        tablaItems = new TableView<>(items);
        tablaItems.getStyleClass().add("gs-tabla");
        tablaItems.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tablaItems.setPlaceholder(new Label("Todavía no agregaste productos."));
        tablaItems.setFixedCellSize(42);
        tablaItems.getColumns().add(texto("Producto", i -> i.producto().descripcion()));
        tablaItems.getColumns().add(texto("Lote", ItemRecepcion::nroLote));
        tablaItems.getColumns().add(texto("Vence", i -> i.vencimiento().format(FMT_FECHA)));
        tablaItems.getColumns().add(numero("Cantidad", i -> String.valueOf(i.cantidad())));
        tablaItems.getColumns().add(numero("Costo", i -> Dinero.de(i.precioCosto()).toString()));
        tablaItems.getColumns().add(numero("Venta", i -> Dinero.de(i.precioVenta()).toString()));
        TableColumn<ItemRecepcion, Void> cQuitar = new TableColumn<>("");
        cQuitar.setCellFactory(tc -> new TableCell<>() {
            private final Button b = new Button("Quitar");
            {
                b.getStyleClass().add("gs-btn-secundario-sm");
                b.setOnAction(e -> {
                    items.remove(getTableView().getItems().get(getIndex()));
                    actualizarItems();
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : b);
            }
        });
        tablaItems.getColumns().add(cQuitar);

        lblTotal.getStyleClass().add("gs-subtitulo");
        Button btnRegistrar = new Button("Registrar ingreso");
        btnRegistrar.getStyleClass().add("gs-btn-primario");
        btnRegistrar.setOnAction(e -> registrar());
        Region esp = new Region();
        HBox.setHgrow(esp, Priority.ALWAYS);
        HBox filaRegistrar = new HBox(12, lblTotal, esp, btnRegistrar);
        filaRegistrar.setAlignment(Pos.CENTER_LEFT);

        actualizarItems();
        card.getChildren().addAll(paso1, boxProv, gridComp, paso2, filaBuscar, cbProducto, gridLote, filaAgregar,
                paso3, tablaItems, filaRegistrar, lblMensaje);
        return card;
    }

    private void buscar() {
        try {
            List<ProductoRecepcion> lista = Contexto.recepcion().buscarProductos(txtBuscar.getText());
            cbProducto.getItems().setAll(lista);
            if (lista.isEmpty()) {
                mensaje("No se encontró ese producto. Si es nuevo, primero regístralo en el catálogo.", true);
            } else {
                ocultarMensaje();
                cbProducto.setValue(lista.get(0));
                if (lista.size() > 1) {
                    cbProducto.show();
                }
            }
        } catch (RuntimeException e) {
            mensaje(e.getMessage(), true);
        }
    }

    private void agregarItem() {
        try {
            int cantidad = txtCantidad.getText().isBlank() ? 0 : Integer.parseInt(txtCantidad.getText());
            double costo = txtCosto.getText().isBlank() ? -1 : Ui.leer(txtCosto.getText());
            double venta = txtVenta.getText().isBlank() ? 0 : Ui.leer(txtVenta.getText());
            ItemRecepcion item = RecepcionService.validarItem(cbProducto.getValue(), txtLote.getText(),
                    dpVence.getValue(), cantidad, costo, venta, txtRegistro.getText(), LocalDate.now());
            for (ItemRecepcion i : items) {
                if (i.producto().idMedicamento() == item.producto().idMedicamento()
                        && i.nroLote().equalsIgnoreCase(item.nroLote())) {
                    throw new IllegalArgumentException("Ese lote ya está en la lista; quítalo y vuelve a agregarlo.");
                }
            }
            items.add(item);
            actualizarItems();
            Aviso.mostrar(raiz, "✓ " + item.producto().nombre() + " ×" + item.cantidad() + " agregado al ingreso",
                    Aviso.Tipo.OK);
            limpiarProducto();
            ocultarMensaje();
        } catch (RuntimeException e) {
            mensaje(e.getMessage(), true);
        }
    }

    private void registrar() {
        try {
            Contexto.recepcion().registrar(selProveedor.getValue(), cbTipo.getValue(), txtNroComprobante.getText(),
                    List.copyOf(items));
            int productos = items.size();
            items.clear();
            actualizarItems();
            selProveedor.limpiar();
            txtNroComprobante.clear();
            cargarHistorial();
            // la mercadería nueva puede cerrar solicitudes de reposición (pasan a Recibido)
            try {
                Contexto.reposicion().sincronizar(usuario == null ? null : usuario.getId(), true);
            } catch (RuntimeException ignorado) {
                // se recalcula al abrir Reposición
            }
            mensaje("Ingreso registrado: " + productos + " producto(s). El stock y el Kardex ya están actualizados.", false);
        } catch (RuntimeException e) {
            mensaje(e.getMessage(), true);
        }
    }

    private void limpiarProducto() {
        txtBuscar.clear();
        cbProducto.getItems().clear();
        cbProducto.setValue(null);
        txtLote.clear();
        dpVence.setValue(null);
        txtCantidad.clear();
        txtCosto.clear();
        txtVenta.clear();
        txtRegistro.clear();
        txtBuscar.requestFocus();
    }

    private void actualizarItems() {
        Dinero total = Dinero.CERO;
        int unidades = 0;
        for (ItemRecepcion i : items) {
            total = total.sumar(Dinero.de(i.precioCosto()).multiplicar(i.cantidad()));
            unidades += i.cantidad();
        }
        lblTotal.setText(items.size() + " producto(s) · " + unidades + " unidades · costo total " + total);
        ajustarAltura(tablaItems, items.size());
    }

    // ------------------------------------------------------------------ Historial
    private Node construirTarjetaHistorial() {
        VBox card = new VBox(12);
        card.getStyleClass().add("gs-section-card");
        Label titulo = new Label("Recepciones registradas");
        titulo.getStyleClass().add("gs-section-titulo");

        tablaHistorial = new TableView<>(historial);
        tablaHistorial.getStyleClass().add("gs-tabla");
        tablaHistorial.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tablaHistorial.setPlaceholder(new Label("Aún no hay recepciones."));
        tablaHistorial.setFixedCellSize(42);
        tablaHistorial.getColumns().add(textoH("Fecha", r -> r.fecha().format(FMT_FECHA_HORA)));
        tablaHistorial.getColumns().add(textoH("Proveedor", RecepcionRegistrada::proveedor));
        tablaHistorial.getColumns().add(textoH("Comprobante", RecepcionRegistrada::comprobante));
        tablaHistorial.getColumns().add(textoH("Medicamento", RecepcionRegistrada::medicamento));
        tablaHistorial.getColumns().add(textoH("Lote", RecepcionRegistrada::lote));
        tablaHistorial.getColumns().add(textoH("Vence", r -> r.vencimiento().format(FMT_FECHA)));
        tablaHistorial.getColumns().add(textoH("Cantidad", r -> String.valueOf(r.cantidad())));
        tablaHistorial.getColumns().add(textoH("Costo", r -> Dinero.de(r.precioCosto()).toString()));

        card.getChildren().addAll(titulo, tablaHistorial);
        return card;
    }

    private void cargarHistorial() {
        try {
            historial.setAll(Contexto.recepcion().listarRecientes());
        } catch (RuntimeException e) {
            historial.clear();
        }
        ajustarAltura(tablaHistorial, historial.size());
    }

    // ------------------------------------------------------------------ Carga de precios
    private Node construirTarjetaPrecios() {
        VBox card = new VBox(12);
        card.getStyleClass().add("gs-section-card");
        Label titulo = new Label("Cargar precios desde Excel (CSV)");
        titulo.getStyleClass().add("gs-section-titulo");
        Label sub = new Label("Actualiza el precio de venta de muchos productos a la vez. El archivo debe tener dos "
                + "columnas: código del producto y precio (ej. 7750182000123;12.50). Guárdalo en Excel como CSV.");
        sub.getStyleClass().add("gs-subtitulo");
        sub.setWrapText(true);

        Button btnCargar = new Button("Elegir archivo y cargar precios");
        btnCargar.getStyleClass().add("gs-btn-primario");
        btnCargar.setOnAction(e -> cargarPrecios());
        card.getChildren().addAll(titulo, sub, btnCargar);
        return card;
    }

    private void cargarPrecios() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Archivo de precios");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivo Excel (CSV)", "*.csv", "*.txt"));
        File archivo = fc.showOpenDialog(raiz.getScene() != null ? raiz.getScene().getWindow() : null);
        if (archivo == null) {
            return;
        }
        List<String> lineas;
        try {
            lineas = Files.readAllLines(archivo.toPath(), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            try {
                lineas = Files.readAllLines(archivo.toPath(), StandardCharsets.ISO_8859_1);
            } catch (Exception ex2) {
                Csv.avisar(Alert.AlertType.ERROR, "No se pudo leer el archivo.");
                return;
            }
        }
        LecturaPrecios lectura = RecepcionService.leerPrecios(lineas);
        String detalle = lectura.precios().size() + " precio(s) válidos.";
        if (!lectura.errores().isEmpty()) {
            detalle += "\n" + lectura.errores().size() + " línea(s) con error (no se cargan):\n"
                    + String.join("\n", lectura.errores().subList(0, Math.min(8, lectura.errores().size())));
        }
        Alert confirmar = new Alert(Alert.AlertType.CONFIRMATION, detalle + "\n\n¿Actualizar los precios?");
        confirmar.setHeaderText(null);
        if (confirmar.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        try {
            int n = Contexto.recepcion().actualizarPrecios(lectura.precios());
            int noEncontrados = lectura.precios().size() - n;
            Csv.avisar(Alert.AlertType.INFORMATION, n + " precio(s) actualizados."
                    + (noEncontrados > 0 ? "\n" + noEncontrados + " código(s) no existen en el catálogo." : ""));
        } catch (RuntimeException ex) {
            Csv.avisar(Alert.AlertType.ERROR, ex.getMessage());
        }
    }

    // ------------------------------------------------------------------ Apoyo
    private void mensaje(String texto, boolean esError) {
        lblMensaje.setText(texto);
        lblMensaje.setStyle(esError ? "-fx-text-fill: #b3261e; -fx-font-weight: bold;"
                : "-fx-text-fill: #1f7a4d; -fx-font-weight: bold;");
        lblMensaje.setVisible(true);
    }

    private void ocultarMensaje() {
        lblMensaje.setVisible(false);
    }

    private static GridPane grilla(int columnas) {
        GridPane g = new GridPane();
        g.setHgap(12);
        for (int i = 0; i < columnas; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / columnas);
            g.getColumnConstraints().add(cc);
        }
        return g;
    }

    private static VBox campo(String etiqueta, Region control) {
        Label lbl = new Label(etiqueta);
        lbl.getStyleClass().add("gs-input-etiqueta");
        control.setMaxWidth(Double.MAX_VALUE);
        if (control instanceof TextField t) {
            t.getStyleClass().add("gs-input");
        }
        VBox box = new VBox(2, lbl, control);
        box.getStyleClass().add("gs-input-box");
        return box;
    }

    private static TableColumn<ItemRecepcion, String> texto(String titulo, Function<ItemRecepcion, String> valor) {
        TableColumn<ItemRecepcion, String> c = new TableColumn<>(titulo);
        c.setCellValueFactory(d -> new SimpleStringProperty(valor.apply(d.getValue())));
        return c;
    }

    private static TableColumn<ItemRecepcion, String> numero(String titulo, Function<ItemRecepcion, String> valor) {
        TableColumn<ItemRecepcion, String> c = texto(titulo, valor);
        c.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
        return c;
    }

    private static TableColumn<RecepcionRegistrada, String> textoH(String titulo,
                                                                    Function<RecepcionRegistrada, String> valor) {
        TableColumn<RecepcionRegistrada, String> c = new TableColumn<>(titulo);
        c.setCellValueFactory(d -> new SimpleStringProperty(valor.apply(d.getValue())));
        return c;
    }

    private static void ajustarAltura(TableView<?> tabla, int filas) {
        if (tabla == null) {
            return;
        }
        double alto = 38 + Math.max(1, Math.min(filas, 12)) * 42 + 2;
        tabla.setPrefHeight(alto);
        tabla.setMinHeight(alto);
        tabla.setMaxHeight(alto);
    }
}
