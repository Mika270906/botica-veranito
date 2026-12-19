package botica.view;

import botica.Contexto;
import botica.model.catalogo.TipoDocumento;
import botica.model.persona.Cliente;
import botica.model.persona.Quimico;
import botica.model.receta.Receta;
import botica.util.ReglaDocumento;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * Datos del cliente y de la receta que exige el Libro de Control.
 * Va dentro de la pantalla Pago: no guarda nada hasta que se confirma el cobro.
 */
final class DatosControladosForm {
    private final Quimico quimico;
    private final CarritoVenta carrito;
    private final Runnable alCambiar;
    private final VBox raiz = new VBox(12);
    private final VBox lineas = new VBox(8);
    private final ComboBox<TipoDocumento> tipo = new ComboBox<>();
    private final TextField nro = new TextField();
    private final TextField nombres = new TextField();
    private final TextField apellidos = new TextField();
    private final TextField telefono = new TextField();
    private final TextField direccion = new TextField();
    private final TextField medico = new TextField();
    private final TextField cmp = new TextField();
    private final DatePicker fecha = new DatePicker(LocalDate.now());
    private final CheckBox firma = new CheckBox("Tiene firma y sello del médico");
    private final CheckBox sinTachaduras = new CheckBox("No tiene tachaduras ni enmendaduras");
    private final CheckBox datosCompletos = new CheckBox("Trae diagnóstico, dosis y datos del paciente");
    private final CheckBox sinAtencionPrevia = new CheckBox("No se atendió antes en otro establecimiento");
    private final Label avisoFecha = new Label();
    private final Label faltante = new Label();
    private final Map<Integer, String> dosisPorMedicamento = new HashMap<>();
    private final Map<Integer, TextField> camposDosis = new HashMap<>();
    private Cliente encontrado;
    private boolean autocompletado;
    private boolean buscando;

    DatosControladosForm(Quimico quimico, CarritoVenta carrito, Runnable alCambiar) {
        this.quimico = quimico;
        this.carrito = carrito;
        this.alCambiar = alCambiar;
        construir();
    }

    Node getRaiz() {
        return raiz;
    }

    private void avisarCambio() {
        if (alCambiar != null) {
            alCambiar.run();
        }
    }

    private void construir() {
        VBox cliente = new VBox(10, Ui.label("Cliente", "dc-seccion-titulo"));
        try {
            for (TipoDocumento t : Contexto.cliente().listarTiposDocumento()) {
                if (!"ruc".equalsIgnoreCase(t.getNombre().trim())) {
                    tipo.getItems().add(t);
                }
            }
        } catch (RuntimeException ex) {
            faltante.setText("No se pudieron leer los tipos de documento.");
        }
        tipo.setConverter(new StringConverter<>() {
            @Override
            public String toString(TipoDocumento documento) {
                return documento == null ? "" : documento.getNombre();
            }

            @Override
            public TipoDocumento fromString(String texto) {
                return null;
            }
        });
        if (!tipo.getItems().isEmpty()) {
            tipo.getSelectionModel().selectFirst();
        }
        tipo.setMaxWidth(Double.MAX_VALUE);
        tipo.getStyleClass().add("dc-control");
        nro.setPromptText("Número de documento");
        nombres.setPromptText("Nombres");
        apellidos.setPromptText("Apellidos");
        telefono.setPromptText("Teléfono");
        direccion.setPromptText("Dirección");
        for (TextField campo : new TextField[]{nro, nombres, apellidos, telefono, direccion}) {
            campo.getStyleClass().add("dc-control");
            campo.textProperty().addListener((o, a, n) -> avisarCambio());
        }
        Ui.soloDigitos(telefono, 9);
        tipo.setMinWidth(130);
        tipo.setPrefWidth(130);
        tipo.setMaxWidth(130);
        HBox doc = new HBox(8, tipo, nro);
        HBox.setHgrow(nro, Priority.ALWAYS);
        HBox nms = new HBox(8, nombres, apellidos);
        HBox.setHgrow(nombres, Priority.ALWAYS);
        HBox.setHgrow(apellidos, Priority.ALWAYS);
        cliente.getChildren().addAll(doc, nms, telefono, direccion);
        tipo.setOnAction(e -> {
            nro.clear();
            consultarCliente();
            avisarCambio();
        });
        nro.textProperty().addListener((o, a, n) -> {
            if (buscando || tipo.getValue() == null) {
                return;
            }
            String f = ReglaDocumento.de(tipo.getValue().getNombre()).filtrar(n);
            if (!f.equals(n)) {
                buscando = true;
                nro.setText(f);
                buscando = false;
                return;
            }
            consultarCliente();
        });

        VBox receta = new VBox(10, Ui.label("Receta", "dc-seccion-titulo"));
        medico.setPromptText("Nombre del médico");
        cmp.setPromptText("CMP (solo dígitos)");
        Ui.soloDigitos(cmp, 6);
        medico.getStyleClass().add("dc-control");
        cmp.getStyleClass().add("dc-control");
        medico.textProperty().addListener((o, a, n) -> avisarCambio());
        cmp.textProperty().addListener((o, a, n) -> avisarCambio());
        fecha.setMaxWidth(Double.MAX_VALUE);
        fecha.valueProperty().addListener((o, a, n) -> {
            evaluarFecha();
            avisarCambio();
        });
        fecha.getStyleClass().add("dc-control");
        for (CheckBox c : new CheckBox[]{firma, sinTachaduras, datosCompletos, sinAtencionPrevia}) {
            c.getStyleClass().add("dc-firma");
            c.setOnAction(e -> avisarCambio());
        }
        VBox verificacion = new VBox(6, Ui.label("Verificación de la receta", "dc-linea-producto"),
                firma, sinTachaduras, datosCompletos, sinAtencionPrevia);
        cmp.setPrefWidth(120);
        fecha.setPrefWidth(150);
        HBox med = new HBox(8, cmp, fecha);
        HBox.setHgrow(cmp, Priority.ALWAYS);
        HBox.setHgrow(fecha, Priority.ALWAYS);
        cmp.setMaxWidth(Double.MAX_VALUE);
        avisoFecha.setWrapText(true);
        avisoFecha.setStyle("-fx-text-fill: #b26a00;");
        avisoFecha.textProperty().addListener((o, a, n) -> {
            boolean hay = n != null && !n.isEmpty();
            avisoFecha.setVisible(hay);
            avisoFecha.setManaged(hay);
        });
        avisoFecha.setVisible(false);
        avisoFecha.setManaged(false);
        receta.getChildren().addAll(medico, med, avisoFecha, verificacion);

        refrescarLineas();

        faltante.setWrapText(true);
        HBox columnas = new HBox(24, cliente, receta);
        HBox.setHgrow(cliente, Priority.ALWAYS);
        HBox.setHgrow(receta, Priority.ALWAYS);
        cliente.setMaxWidth(Double.MAX_VALUE);
        receta.setMaxWidth(Double.MAX_VALUE);
        cliente.setPrefWidth(10);
        receta.setPrefWidth(10);
        raiz.getChildren().addAll(Ui.separador(), columnas, Ui.separador(), lineas);
        consultarCliente();
        evaluarFecha();
    }

    /** Vuelve a armar la lista de indicaciones cuando cambian las cantidades o los productos del carrito. */
    void refrescarLineas() {
        for (Map.Entry<Integer, TextField> e : camposDosis.entrySet()) {
            dosisPorMedicamento.put(e.getKey(), e.getValue().getText());
        }
        camposDosis.clear();
        lineas.getChildren().setAll(Ui.label("Indicaciones por medicamento", "dc-seccion-titulo"));
        for (CarritoVenta.Linea linea : carrito.getLineas()) {
            int id = linea.getItem().getMedicamento().getIdMedicamento();
            Label nombreLinea = Ui.label(linea.getItem().getNombreMostrado() + " × " + linea.getCantidad(),
                    "dc-linea-producto");
            TextField d = new TextField(dosisPorMedicamento.getOrDefault(id, ""));
            d.setPromptText("Dosis e indicaciones indicadas en la receta");
            d.getStyleClass().add("dc-control");
            d.textProperty().addListener((o, a, n) -> avisarCambio());
            camposDosis.put(id, d);
            lineas.getChildren().add(new VBox(5, nombreLinea, d));
        }
    }

    void bloquear(boolean bloqueado) {
        raiz.setDisable(bloqueado);
    }

    private void consultarCliente() {
        TipoDocumento t = tipo.getValue();
        encontrado = null;
        if (t != null && ReglaDocumento.de(t.getNombre()).esValido(nro.getText())) {
            try {
                encontrado = Contexto.cliente().buscar(t, nro.getText());
            } catch (RuntimeException ex) {
                faltante.setText("No se pudo buscar al cliente: " + ex.getMessage());
                return;
            }
        }
        if (encontrado != null) {
            nombres.setText(encontrado.getNombre());
            apellidos.setText(nz(encontrado.getApellido()));
            telefono.setText(nz(encontrado.getTelefono()));
            direccion.setText(nz(encontrado.getDireccion()));
        } else if (autocompletado) {
            nombres.clear();
            apellidos.clear();
            telefono.clear();
            direccion.clear();
        }
        autocompletado = encontrado != null;
        nombres.setDisable(autocompletado);
        apellidos.setDisable(autocompletado);
        telefono.setDisable(autocompletado);
        direccion.setDisable(autocompletado);
    }

    private String evaluarFecha() {
        LocalDate f = fecha.getValue();
        if (f == null) {
            avisoFecha.setText("Indica la fecha de emisión.");
            return "Indica la fecha de emisión de la receta.";
        }
        long dias = ChronoUnit.DAYS.between(f, LocalDate.now());
        if (dias < 0) {
            avisoFecha.setStyle("-fx-text-fill: #b3261e;");
            avisoFecha.setText("La fecha no puede ser futura.");
            return "La fecha de la receta no puede ser futura.";
        }
        if (dias > 3) {
            avisoFecha.setStyle("-fx-text-fill: #b3261e; -fx-font-weight: bold;");
            avisoFecha.setText("La receta tiene más de 3 días: no se puede cobrar.");
            return "La receta tiene más de 3 días. Devuélvela al cliente sin dispensar.";
        }
        avisoFecha.setText("");
        return null;
    }

    /** Devuelve lo que falta completar, o null si todo está bien. También lo muestra bajo el formulario. */
    String validar() {
        String msg = revisar();
        faltante.setText(msg == null ? "" : msg);
        faltante.setVisible(msg != null);
        faltante.setManaged(msg != null);
        return msg;
    }

    private String revisar() {
        TipoDocumento t = tipo.getValue();
        if (t == null) {
            return "Elige el tipo de documento del cliente.";
        }
        if (!ReglaDocumento.de(t.getNombre()).esValido(nro.getText())) {
            return ReglaDocumento.de(t.getNombre()).mensajeFormato();
        }
        if (nombres.getText().isBlank() || apellidos.getText().isBlank()) {
            return "Completa los nombres y apellidos del cliente.";
        }
        if (medico.getText().isBlank() || cmp.getText().isBlank()) {
            return "Completa el nombre del médico y el CMP.";
        }
        String f = evaluarFecha();
        if (f != null) {
            return f;
        }
        if (!(firma.isSelected() && sinTachaduras.isSelected() && datosCompletos.isSelected()
                && sinAtencionPrevia.isSelected())) {
            return "Marca las 4 casillas de verificación de la receta. "
                    + "Si alguna no se cumple, devuélvela al cliente sin dispensar.";
        }
        if (carrito.estaVacio()) {
            return "Agrega medicamentos al carrito.";
        }
        for (CarritoVenta.Linea l : carrito.getLineas()) {
            TextField d = camposDosis.get(l.getItem().getMedicamento().getIdMedicamento());
            if (d == null || d.getText().isBlank()) {
                return "Completa las indicaciones de cada medicamento.";
            }
        }
        return null;
    }

    /** Guarda el cliente (si es nuevo) y la receta. Se llama recién al confirmar el cobro. */
    Receta guardar() {
        String falta = revisar();
        if (falta != null) {
            throw new IllegalStateException(falta);
        }
        TipoDocumento t = tipo.getValue();
        try {
            Cliente c = encontrado;
            if (c == null) {
                c = Contexto.cliente().registrar(t, nro.getText(), nombres.getText().trim(),
                        apellidos.getText().trim(), telefono.getText().trim(), direccion.getText().trim());
            }
            Contexto.receta().nuevaReceta(c, quimico, medico.getText().trim(), cmp.getText().trim(),
                    fecha.getValue(), firma.isSelected());
            List<CarritoVenta.Linea> ls = carrito.getLineas();
            for (CarritoVenta.Linea l : ls) {
                Contexto.receta().agregarMedicamento(l.getItem().getMedicamento(), l.getCantidad(),
                        camposDosis.get(l.getItem().getMedicamento().getIdMedicamento()).getText().trim());
            }
            return Contexto.receta().guardarReceta();
        } catch (RuntimeException ex) {
            Contexto.receta().descartarReceta();
            throw ex;
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
