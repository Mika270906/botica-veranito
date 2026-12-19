package botica.view;

import botica.Contexto;
import botica.model.catalogo.ItemCatalogo;
import botica.model.catalogo.TipoDocumento;
import botica.model.persona.Cliente;
import botica.model.reporte.QuimicoTurno;
import botica.model.reporte.VentaDerivada;
import botica.util.ReglaDocumento;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.IntFunction;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * Ventanas del Técnico y del Administrador para los medicamentos controlados:
 * derivar la venta al Químico de turno y ver sus ventas derivadas (para cobrar las autorizadas).
 */
final class Derivaciones {

    private static final DateTimeFormatter FH = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private Derivaciones() {
    }

    /** Ventana para derivar un controlado al Químico de turno. */
    static void derivar(Node origen, ItemCatalogo item, int cantidadInicial, Runnable alDerivar) {
        List<QuimicoTurno> turno;
        try {
            turno = Contexto.derivacion().quimicosEnTurno();
        } catch (RuntimeException e) {
            Aviso.mostrar(origen, "No se pudo saber qué Químico está de turno: " + e.getMessage(), Aviso.Tipo.ERROR);
            return;
        }
        if (turno.isEmpty()) {
            Aviso.mostrar(origen, "No hay un Químico de turno. El Químico debe marcar su asistencia "
                    + "para recibir ventas de controlados.", Aviso.Tipo.ERROR);
            return;
        }

        Dialog<ButtonType> d = new Dialog<>();
        Ui.estilizarDialogo(d);
        d.setTitle("Derivar al Químico");
        d.setHeaderText(item.getNombreMostrado() + " es un medicamento controlado.\n"
                + "Solo el Químico Farmacéutico puede autorizar su venta.");
        ButtonType derivar = new ButtonType("Derivar al Químico", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(derivar, ButtonType.CANCEL);

        ComboBox<TipoDocumento> tipo = new ComboBox<>();
        tipo.setConverter(new StringConverter<>() {
            @Override public String toString(TipoDocumento t) {
                return t == null ? "" : ReglaDocumento.de(t.getNombre()).getNombreCorto();
            }
            @Override public TipoDocumento fromString(String s) { return null; }
        });
        try {
            for (TipoDocumento t : Contexto.cliente().listarTiposDocumento()) {
                if (!ReglaDocumento.de(t.getNombre()).getNombreCorto().equalsIgnoreCase("RUC")) {
                    tipo.getItems().add(t);
                }
            }
        } catch (RuntimeException ignorado) {
            // se avisa al buscar
        }
        if (!tipo.getItems().isEmpty()) {
            tipo.setValue(tipo.getItems().get(0));
        }
        TextField nro = new TextField();
        nro.setPromptText("N° de documento del paciente");
        Button buscar = new Button("Buscar");
        Label lblCliente = new Label("Busca al paciente: debe estar registrado.");
        lblCliente.setWrapText(true);
        TextField cant = new TextField(String.valueOf(Math.max(1, cantidadInicial)));
        Ui.soloDigitos(cant, 3);
        Label quimicos = new Label("Químico de turno: " + nombres(turno));
        quimicos.setWrapText(true);
        Label error = new Label();
        error.setStyle("-fx-text-fill: #b3261e;");
        error.setWrapText(true);

        Cliente[] cliente = new Cliente[1];
        Runnable buscarCliente = () -> {
            cliente[0] = null;
            error.setText("");
            try {
                if (tipo.getValue() == null || nro.getText().isBlank()) {
                    lblCliente.setText("Elige el tipo y escribe el número de documento.");
                    return;
                }
                cliente[0] = Contexto.cliente().buscar(tipo.getValue(), nro.getText().trim());
                lblCliente.setText(cliente[0] == null
                        ? "Ese paciente no está registrado. Regístralo en \"Clientes registrados\"."
                        : "Paciente: " + cliente[0].getNombreCompleto());
            } catch (RuntimeException ex) {
                lblCliente.setText("No se pudo buscar el paciente: " + ex.getMessage());
            }
        };
        buscar.setOnAction(e -> buscarCliente.run());
        nro.setOnAction(e -> buscarCliente.run());
        nro.textProperty().addListener((o, a, n) -> cliente[0] = null);

        HBox doc = new HBox(8, tipo, nro, buscar);
        HBox.setHgrow(nro, Priority.ALWAYS);
        doc.setAlignment(Pos.CENTER_LEFT);
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(10);
        g.setPadding(new Insets(10));
        g.addRow(0, new Label("Paciente"), doc);
        g.add(lblCliente, 1, 1);
        g.addRow(2, new Label("Cantidad"), cant);
        g.add(quimicos, 0, 3, 2, 1);
        g.add(error, 0, 4, 2, 1);
        g.setPrefWidth(470);
        d.getDialogPane().setContent(g);

        int[] idVenta = new int[1];
        Button btnDerivar = (Button) d.getDialogPane().lookupButton(derivar);
        btnDerivar.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
            if (cliente[0] == null) {
                buscarCliente.run();
            }
            if (cliente[0] == null) {
                error.setText("Busca un paciente registrado antes de derivar.");
                ev.consume();
                return;
            }
            try {
                int n = cant.getText().isBlank() ? 0 : Integer.parseInt(cant.getText());
                idVenta[0] = Contexto.derivacion().derivar(cliente[0], item.getMedicamento(), n);
            } catch (RuntimeException ex) {
                error.setText(ex.getMessage());
                ev.consume();
            }
        });
        d.showAndWait();
        if (idVenta[0] > 0) {
            Aviso.mostrar(origen, "Venta V-" + String.format("%06d", idVenta[0]) + " derivada a "
                    + nombres(turno) + ". Cuando valide la receta podrás cobrarla en \"Derivadas\".",
                    Aviso.Tipo.OK);
            if (alDerivar != null) {
                alDerivar.run();
            }
        }
    }

    /**
     * Ventas que derivó el usuario: esperando al Químico, autorizadas (para cobrar) o rechazadas.
     * "Cobrar" pasa los productos al carrito y abre el cobro.
     */
    static void misDerivadas(IntFunction<ItemCatalogo> buscarItem, CarritoVenta carrito, Runnable abrirCobro,
                             Runnable alCambiar) {
        Dialog<ButtonType> d = new Dialog<>();
        Ui.estilizarDialogo(d);
        d.setTitle("Ventas derivadas al Químico");
        d.setHeaderText("Ventas de controlados que derivaste al Químico de turno");
        d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        VBox lista = new VBox(10);
        lista.setPadding(new Insets(6));
        ScrollPane sp = new ScrollPane(lista);
        sp.setFitToWidth(true);
        sp.setPrefSize(620, 380);
        d.getDialogPane().setContent(sp);
        Runnable[] pintar = new Runnable[1];
        pintar[0] = () -> {
            lista.getChildren().clear();
            List<VentaDerivada> mias;
            try {
                mias = Contexto.derivacion().listarMias();
            } catch (RuntimeException e) {
                lista.getChildren().add(new Label("No se pudieron cargar: " + e.getMessage()));
                return;
            }
            if (mias.isEmpty()) {
                lista.getChildren().add(new Label("No tienes ventas derivadas."));
            }
            for (VentaDerivada v : mias) {
                lista.getChildren().add(fila(v, d, buscarItem, carrito, abrirCobro, pintar, alCambiar));
            }
        };
        pintar[0].run();
        d.showAndWait();
        if (alCambiar != null) {
            alCambiar.run();
        }
    }

    private static Node fila(VentaDerivada v, Dialog<ButtonType> d, IntFunction<ItemCatalogo> buscarItem,
                             CarritoVenta carrito, Runnable abrirCobro, Runnable[] repintar, Runnable alCambiar) {
        Label cab = new Label(String.format("V-%06d", v.idVenta()) + " · " + v.fecha().format(FH)
                + " · " + (v.cliente() == null ? "-" : v.cliente()));
        cab.setStyle("-fx-font-weight: bold;");
        Label prods = new Label(v.resumen() + " · " + Ui.soles(v.total()));
        prods.setWrapText(true);
        Label estado = new Label(v.estadoTexto());
        String color = v.rechazada() ? "#b3261e" : v.autorizada() ? "#1e6b3a" : "#8a5a00";
        estado.setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
        VBox info = new VBox(3, cab, prods, estado);
        HBox.setHgrow(info, Priority.ALWAYS);

        Node accion;
        if (v.autorizada()) {
            // los controlados los cobra el Químico en su caja
            Label pase = new Label("Autorizada. El cliente pasa a la caja del Químico.");
            pase.setWrapText(true);
            pase.setMaxWidth(190);
            pase.setStyle("-fx-text-fill: #1e6b3a; -fx-font-weight: bold;");
            accion = pase;
        } else {
            Button quitar = new Button(v.rechazada() ? "Quitar" : "Cancelar");
            quitar.setOnAction(e -> {
                try {
                    Contexto.derivacion().quitar(v.idVenta());
                    repintar[0].run();
                } catch (RuntimeException ex) {
                    Aviso.mostrar(quitar, ex.getMessage(), Aviso.Tipo.ERROR);
                }
            });
            accion = quitar;
        }
        HBox fila = new HBox(12, info, accion);
        fila.setAlignment(Pos.CENTER_LEFT);
        fila.setPadding(new Insets(10));
        fila.setStyle("-fx-background-color: #f3f5f4; -fx-background-radius: 10;");
        return fila;
    }

    private static String nombres(List<QuimicoTurno> turno) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < turno.size(); i++) {
            sb.append(i == 0 ? "" : ", ").append("Q.F. ").append(turno.get(i).nombre());
        }
        return sb.toString();
    }
}
