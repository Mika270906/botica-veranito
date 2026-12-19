package botica.view;

import botica.Contexto;
import botica.model.catalogo.Proveedor;
import botica.service.ProveedorService;
import java.util.List;
import java.util.Optional;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

/**
 * Lista desplegable de proveedores con búsqueda (por razón social o RUC) y un botón "+ Nuevo"
 * para registrar un proveedor sin salir de la pantalla. La usan Recepción y Reposición.
 */
final class ProveedorSelector extends HBox {

    private final ObservableList<Proveedor> todos = FXCollections.observableArrayList();
    private final FilteredList<Proveedor> filtrados = new FilteredList<>(todos, p -> true);
    private final TextField txtBuscar = new TextField();
    private final ComboBox<Proveedor> combo = new ComboBox<>(filtrados);

    ProveedorSelector() {
        super(8);
        setAlignment(Pos.CENTER_LEFT);
        txtBuscar.setPromptText("Buscar por nombre o RUC");
        txtBuscar.setPrefWidth(190);
        txtBuscar.textProperty().addListener((o, a, texto) -> {
            String q = texto == null ? "" : texto.trim().toLowerCase();
            Proveedor elegido = combo.getValue();
            filtrados.setPredicate(p -> q.isEmpty()
                    || p.razonSocial().toLowerCase().contains(q) || p.ruc().contains(q));
            if (elegido != null && filtrados.contains(elegido)) {
                combo.setValue(elegido);
            } else if (filtrados.size() == 1) {
                combo.setValue(filtrados.get(0));
            }
            if (!q.isEmpty() && filtrados.size() > 1 && combo.getScene() != null) {
                combo.show();
            }
        });
        combo.setPromptText("Elige el proveedor");
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setVisibleRowCount(10);
        HBox.setHgrow(combo, Priority.ALWAYS);
        Button btnNuevo = new Button("+ Nuevo");
        btnNuevo.getStyleClass().add("gs-btn-secundario");
        btnNuevo.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);   // que no se corte el texto
        btnNuevo.setOnAction(e -> nuevoProveedor().ifPresent(p -> {
            todos.add(p);
            txtBuscar.clear();
            combo.setValue(p);
        }));
        getChildren().addAll(txtBuscar, combo, btnNuevo);
        recargar();
    }

    void recargar() {
        try {
            todos.setAll(Contexto.proveedores().listarActivos());
            combo.setPromptText(todos.isEmpty()
                    ? "No hay proveedores activos: registra uno con \"+ Nuevo\""
                    : "Elige el proveedor (" + todos.size() + ")");
            combo.setStyle("");
        } catch (RuntimeException e) {
            todos.clear();
            // Antes el error se ocultaba y la lista quedaba vacía sin explicación
            Throwable causa = e.getCause() != null ? e.getCause() : e;
            combo.setPromptText("No se pudieron cargar los proveedores: " + causa.getMessage());
            combo.setStyle("-fx-border-color: #b3261e;");
        }
    }

    Proveedor getValue() {
        return combo.getValue();
    }

    void limpiar() {
        txtBuscar.clear();
        combo.setValue(null);
    }

    List<Proveedor> getProveedores() {
        return todos;
    }

    /** Ventana pequeña para registrar un proveedor. Devuelve el proveedor guardado (o vacío si se cancela). */
    static Optional<Proveedor> nuevoProveedor() {
        Dialog<ButtonType> d = new Dialog<>();
        Ui.estilizarDialogo(d);
        d.setTitle("Nuevo proveedor");
        d.setHeaderText("Registrar proveedor");
        ButtonType guardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(guardar, ButtonType.CANCEL);

        TextField razon = new TextField();
        razon.setPromptText("Ej. Droguería Andina S.A.C.");
        TextField ruc = new TextField();
        ruc.setPromptText("11 dígitos");
        Ui.soloDigitos(ruc, 11);
        TextField tel = new TextField();
        tel.setPromptText("9 dígitos");
        Ui.soloDigitos(tel, 9);
        TextField correo = new TextField();
        correo.setPromptText("ventas@proveedor.pe");
        TextField dir = new TextField();
        dir.setPromptText("Dirección");
        Label error = new Label();
        error.setStyle("-fx-text-fill: #b3261e;");
        error.setWrapText(true);

        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(8);
        g.setPadding(new Insets(10));
        g.addRow(0, new Label("Razón social"), razon);
        g.addRow(1, new Label("RUC"), ruc);
        g.addRow(2, new Label("Teléfono"), tel);
        g.addRow(3, new Label("Correo"), correo);
        g.addRow(4, new Label("Dirección"), dir);
        g.add(error, 0, 5, 2, 1);
        razon.setPrefWidth(320);
        d.getDialogPane().setContent(g);

        Proveedor[] resultado = new Proveedor[1];
        Button btnGuardar = (Button) d.getDialogPane().lookupButton(guardar);
        btnGuardar.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
            try {
                ProveedorService.validar(razon.getText(), ruc.getText(), tel.getText(), correo.getText(), dir.getText());
                resultado[0] = Contexto.proveedores().registrar(razon.getText(), ruc.getText(), tel.getText(),
                        correo.getText(), dir.getText());
            } catch (RuntimeException ex) {
                error.setText(ex.getMessage());
                ev.consume();   // no cierra la ventana
            }
        });
        d.showAndWait();
        if (resultado[0] != null) {
            Alert ok = new Alert(Alert.AlertType.INFORMATION, "Proveedor registrado: " + resultado[0].razonSocial());
            ok.setHeaderText(null);
            ok.showAndWait();
        }
        return Optional.ofNullable(resultado[0]);
    }
}
