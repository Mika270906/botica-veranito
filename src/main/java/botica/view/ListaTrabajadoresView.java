package botica.view;

import botica.model.persona.Administrador;
import botica.util.ReglaDocumento;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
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
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

public class ListaTrabajadoresView {

    public static class TrabajadorItem {
        private final String id;
        private String nombres;
        private String apellidos;
        private String dni;
        private String telefono;
        private String correo;
        private String rol;
        private String cqfp;
        private String tipoContrato;
        private String tipoDoc = "Dni";
        private final StringProperty nombreCompleto = new SimpleStringProperty();
        private final StringProperty rolContrato = new SimpleStringProperty();
        private final StringProperty estado = new SimpleStringProperty();

        public TrabajadorItem(String id, String nombres, String apellidos, String dni,
                String telefono, String correo, String rol, String cqfp, String tipoContrato, String estado) {
            this.id = id;
            this.nombres = nombres;
            this.apellidos = apellidos;
            this.dni = dni;
            this.telefono = telefono;
            this.correo = correo;
            this.rol = rol;
            this.cqfp = cqfp;
            this.tipoContrato = tipoContrato;
            this.estado.set(estado);
            actualizarDerivados();
        }

        public void actualizarDerivados() {
            this.nombreCompleto.set((nombres + " " + apellidos).trim());
            String sufijoContrato = tipoContrato != null && tipoContrato.contains(" - ")
                    ? tipoContrato.substring(tipoContrato.lastIndexOf(" - ") + 3)
                    : (tipoContrato != null ? tipoContrato : "Indefinido");
            this.rolContrato.set(rol + " / " + sufijoContrato);
        }

        public String getId() { return id; }
        public String getNombres() { return nombres; }
        public void setNombres(String v) { nombres = v; actualizarDerivados(); }
        public String getApellidos() { return apellidos; }
        public void setApellidos(String v) { apellidos = v; actualizarDerivados(); }
        public String getTipoDoc() { return tipoDoc; }
        public void setTipoDoc(String v) { tipoDoc = v; }
        public String getDni() { return dni; }
        public void setDni(String v) { dni = v; }
        public String getTelefono() { return telefono; }
        public void setTelefono(String v) { telefono = v; }
        public String getCorreo() { return correo; }
        public void setCorreo(String v) { correo = v; }
        public String getRol() { return rol; }
        public void setRol(String v) { rol = v; actualizarDerivados(); }
        public String getCqfp() { return cqfp; }
        public void setCqfp(String v) { cqfp = v; }
        public String getTipoContrato() { return tipoContrato; }
        public void setTipoContrato(String v) { tipoContrato = v; actualizarDerivados(); }

        public String getNombreCompleto() { return nombreCompleto.get(); }
        public StringProperty nombreCompletoProperty() { return nombreCompleto; }
        public String getRolContrato() { return rolContrato.get(); }
        public StringProperty rolContratoProperty() { return rolContrato; }
        public String getEstado() { return estado.get(); }
        public void setEstado(String v) { estado.set(v); }
        public StringProperty estadoProperty() { return estado; }
    }

    private final Administrador propietario;
    private final Runnable alVolver;

    private final StackPane contenedorRaiz = new StackPane();
    private final VBox vistaLista = new VBox(14);
    private final VBox vistaRegistro = new VBox(16);

    private final List<TrabajadorItem> baseTrabajadores = new ArrayList<>();
    private final ObservableList<TrabajadorItem> filtrados = FXCollections.observableArrayList();

    private TextField txtBuscar;
    private TableView<TrabajadorItem> tabla;
    private Label lblContador;

    private Label lblTituloRegistro;
    private TextField txtNombres;
    private TextField txtApellidos;
    private static final Pattern CORREO = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)*\\.[A-Za-z]{2,}$");

    /** Un correo real no pasa de 100 caracteres. Se corta antes de validar para que un texto larguísimo no congele la pantalla. */
    private static boolean correoValido(String correo) {
        return correo != null && correo.length() <= 100 && CORREO.matcher(correo).matches();
    }
    private ComboBox<String> cbTipoDoc;
    private Label lblError;
    private TextField txtDni;
    private TextField txtTelefono;
    private TextField txtCorreo;
    private ComboBox<String> cbRol;
    private TextField txtCqfp;
    private ComboBox<String> cbContrato;
    private TrabajadorItem trabajadorEnEdicion;

    public ListaTrabajadoresView(Administrador propietario, Runnable alVolver) {
        this.propietario = propietario;
        this.alVolver = alVolver;
        cargarDatosIniciales();
        construirVistas();
        mostrarLista();
    }

    public Parent getRaiz() {
        return contenedorRaiz;
    }

    private void cargarDatosIniciales() {
        baseTrabajadores.clear();
        baseTrabajadores.add(new TrabajadorItem(
                "001", "María Fernanda", "López", "41236587", "987654321", "mlopez@boticaveranito.pe",
                "Administradora", "", "Planilla - Tiempo completo - Indefinido", "Activo"));
        baseTrabajadores.add(new TrabajadorItem(
                "002", "José Antonio", "Ramírez", "73215469", "912345678", "jramirez@boticaveranito.pe",
                "Vendedor", "", "Planilla - Tiempo completo - Plazo fijo", "Activo"));
        baseTrabajadores.add(new TrabajadorItem(
                "003", "Ana Lucía", "Torres", "45891234", "956781234", "atorres@boticaveranito.pe",
                "Cajera", "", "Planilla - Tiempo completo - Indefinido", "Activo"));
        baseTrabajadores.add(new TrabajadorItem(
                "004", "Carlos Alberto", "Mendoza", "40128765", "934567812", "cmendoza@boticaveranito.pe",
                "Almacenero", "", "Planilla - Tiempo parcial", "Inactivo"));
        filtrados.setAll(baseTrabajadores);
    }

    private void construirVistas() {
        contenedorRaiz.getStyleClass().add("gs-root");
        cargarHojaCss();
        construirVistaLista();
        construirVistaRegistro();
        contenedorRaiz.getChildren().addAll(vistaLista, vistaRegistro);
    }

    private void mostrarLista() {
        vistaRegistro.setVisible(false);
        vistaRegistro.setManaged(false);
        vistaLista.setVisible(true);
        vistaLista.setManaged(true);
    }

    private void mostrarRegistro(TrabajadorItem editar) {
        trabajadorEnEdicion = editar;
        if (editar == null) {
            lblTituloRegistro.setText("Registrar Nuevo Trabajador");
            txtNombres.clear();
            txtApellidos.clear();
            cbTipoDoc.setValue("Dni");
            lblError.setVisible(false);
            txtDni.clear();
            txtTelefono.clear();
            txtCorreo.clear();
            cbRol.setValue(null);
            txtCqfp.clear();
            txtCqfp.setDisable(true);
            cbContrato.setValue("Planilla - Tiempo completo - Indefinido");
        } else {
            lblTituloRegistro.setText("Editar Trabajador (" + editar.getId() + ")");
            txtNombres.setText(editar.getNombres());
            txtApellidos.setText(editar.getApellidos());
            lblError.setVisible(false);
            cbTipoDoc.setValue(editar.getTipoDoc());
            txtDni.setText(editar.getDni());
            txtTelefono.setText(editar.getTelefono());
            txtCorreo.setText(editar.getCorreo());
            cbRol.setValue(editar.getRol());
            txtCqfp.setText(editar.getCqfp());
            txtCqfp.setDisable(!"Químico Farmacéutico".equals(editar.getRol()));
            cbContrato.setValue(editar.getTipoContrato());
        }
        vistaLista.setVisible(false);
        vistaLista.setManaged(false);
        vistaRegistro.setVisible(true);
        vistaRegistro.setManaged(true);
    }

    private void construirVistaLista() {
        vistaLista.setPadding(new Insets(22, 26, 26, 26));

        Button btnVolver = new Button("‹");
        btnVolver.getStyleClass().add("gs-btn-back");
        btnVolver.setOnAction(e -> {
            if (alVolver != null) {
                alVolver.run();
            }
        });

        Label titulo = new Label("Lista de Trabajadores");
        titulo.getStyleClass().add("gs-titulo");

        HBox filaTitulo = new HBox(12, btnVolver, titulo);
        filaTitulo.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(filaTitulo, Priority.ALWAYS);

        String rolTexto = (propietario != null && propietario.getCargo() != null && !propietario.getCargo().isBlank())
                ? propietario.getCargo()
                : "Administrador";
        Label rol = new Label(rolTexto);
        rol.getStyleClass().add("gs-rol");
        rol.setMinWidth(Region.USE_PREF_SIZE);

        HBox cabecera = new HBox(16, filaTitulo, rol);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        Button btnAgregar = new Button("+ Agregar nuevo trabajador");
        btnAgregar.getStyleClass().add("gs-btn-primario");
        btnAgregar.setOnAction(e -> mostrarRegistro(null));

        txtBuscar = new TextField();
        txtBuscar.setPromptText("Buscar por nombre o DNI...");
        txtBuscar.getStyleClass().add("gs-search-pill");
        txtBuscar.textProperty().addListener((obs, o, n) -> filtrar());

        tabla = new TableView<>(filtrados);
        tabla.getStyleClass().add("gs-tabla");
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tabla.setFocusTraversable(false);
        tabla.setFixedCellSize(48);

        TableColumn<TrabajadorItem, String> cId = new TableColumn<>("ID");
        cId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getId()));
        cId.setMinWidth(70);
        cId.setMaxWidth(90);

        TableColumn<TrabajadorItem, String> cNom = new TableColumn<>("Nombre completo");
        cNom.setCellValueFactory(c -> c.getValue().nombreCompletoProperty());

        TableColumn<TrabajadorItem, String> cRol = new TableColumn<>("Rol / Tipo de contrato");
        cRol.setCellValueFactory(c -> c.getValue().rolContratoProperty());

        TableColumn<TrabajadorItem, String> cEst = new TableColumn<>("Estado");
        cEst.setCellValueFactory(c -> c.getValue().estadoProperty());
        cEst.setMinWidth(120);
        cEst.setMaxWidth(150);
        cEst.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    Label pill = new Label(item);
                    pill.getStyleClass().add("gs-pill-outline");
                    setGraphic(pill);
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        TableColumn<TrabajadorItem, Void> cAcc = new TableColumn<>("Acciones");
        cAcc.setMinWidth(110);
        cAcc.setMaxWidth(130);
        cAcc.setCellFactory(col -> new TableCell<>() {
            private final Button btnEditar = new Button("✎");
            private final Button btnEliminar = new Button("🗑");
            private final HBox box = new HBox(8, btnEditar, btnEliminar);

            {
                btnEditar.getStyleClass().add("gs-btn-circle");
                btnEliminar.getStyleClass().add("gs-btn-circle");
                box.setAlignment(Pos.CENTER_LEFT);

                btnEditar.setOnAction(e -> {
                    TrabajadorItem t = getTableView().getItems().get(getIndex());
                    mostrarRegistro(t);
                });
                btnEliminar.setOnAction(e -> {
                    TrabajadorItem t = getTableView().getItems().get(getIndex());
                    baseTrabajadores.remove(t);
                    filtrar();
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        tabla.getColumns().addAll(cId, cNom, cRol, cEst, cAcc);

        lblContador = new Label();
        lblContador.getStyleClass().add("gs-nota-pie");
        actualizarTablaYContador();

        vistaLista.getChildren().addAll(cabecera, btnAgregar, txtBuscar, tabla, lblContador);
    }

    private void construirVistaRegistro() {
        vistaRegistro.setPadding(new Insets(22, 26, 26, 26));

        Button btnVolver = new Button("‹");
        btnVolver.getStyleClass().add("gs-btn-back");
        btnVolver.setOnAction(e -> mostrarLista());

        lblTituloRegistro = new Label("Registrar Nuevo Trabajador");
        lblTituloRegistro.getStyleClass().add("gs-titulo");

        HBox cabecera = new HBox(12, btnVolver, lblTituloRegistro);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        GridPane grid = new GridPane();
        grid.setHgap(24);
        ColumnConstraints colIzq = new ColumnConstraints();
        colIzq.setPercentWidth(50);
        ColumnConstraints colDer = new ColumnConstraints();
        colDer.setPercentWidth(50);
        grid.getColumnConstraints().addAll(colIzq, colDer);

        Label secPersonal = new Label("Datos Personales");
        secPersonal.getStyleClass().add("gs-section-titulo");

        txtNombres = crearInput("Ingrese los nombres");
        txtApellidos = crearInput("Ingrese los apellidos");
        txtDni = crearInput("Ingrese el DNI");
        txtTelefono = crearInput("Ingrese el teléfono");
        txtCorreo = crearInput("correo@ejemplo.com");

        Ui.soloLetras(txtNombres);
        Ui.soloLetras(txtApellidos);
        Ui.soloDigitos(txtTelefono, 9);

        cbTipoDoc = new ComboBox<>();
        cbTipoDoc.getStyleClass().add("gs-select-pill");
        cbTipoDoc.getItems().addAll("Dni", "Pasaporte", "Carnet de extranjeria", "Cpp");
        cbTipoDoc.setConverter(new StringConverter<>() {
            @Override
            public String toString(String s) {
                return s == null ? "" : ReglaDocumento.de(s).getNombreCorto();
            }

            @Override
            public String fromString(String s) {
                return null;
            }
        });
        cbTipoDoc.setValue("Dni");
        cbTipoDoc.setPrefWidth(190);
        cbTipoDoc.setOnAction(e -> {
            txtDni.clear();
            txtDni.setPromptText(ReglaDocumento.de(cbTipoDoc.getValue()).getEjemplo());
        });
        txtDni.setPromptText(ReglaDocumento.de("Dni").getEjemplo());
        txtDni.textProperty().addListener((o, a, n) -> {
            String f = ReglaDocumento.de(cbTipoDoc.getValue()).filtrar(n);
            if (!f.equals(n)) {
                txtDni.setText(f);
            }
        });
        HBox filaDoc = new HBox(8, cbTipoDoc, txtDni);
        HBox.setHgrow(txtDni, Priority.ALWAYS);

        lblError = new Label();
        lblError.setStyle("-fx-text-fill:#b3261e;-fx-font-size:13px;");
        lblError.setWrapText(true);
        lblError.managedProperty().bind(lblError.visibleProperty());
        lblError.setVisible(false);
        txtCorreo.focusedProperty().addListener((o, a, foc) -> {
            if (!foc && !txtCorreo.getText().isBlank() && !correoValido(txtCorreo.getText().trim())) {
                lblError.setText("Ingrese una dirección de correo electrónico válida");
                lblError.setVisible(true);
            }
        });

        VBox boxPersonal = new VBox(12,
                secPersonal,
                campoVertical("Nombres", txtNombres),
                campoVertical("Apellidos", txtApellidos),
                campoVertical("Documento", filaDoc),
                campoVertical("Teléfono", txtTelefono),
                campoVertical("Correo electrónico personal", txtCorreo));

        Label secLaboral = new Label("Datos Laborales");
        secLaboral.getStyleClass().add("gs-section-titulo");

        cbRol = new ComboBox<>();
        cbRol.getStyleClass().add("gs-select-pill");
        cbRol.setPromptText("Seleccione un rol");
        cbRol.getItems().addAll(
                "Técnico de Farmacia",
                "Químico Farmacéutico");
        cbRol.setMaxWidth(Double.MAX_VALUE);

        txtCqfp = crearInput("Solo si el rol es Químico");
        txtCqfp.setDisable(true);

        cbRol.valueProperty().addListener((obs, o, n) -> {
            boolean esQuim = "Químico Farmacéutico".equals(n);
            txtCqfp.setDisable(!esQuim);
            if (!esQuim) {
                txtCqfp.clear();
            }
        });

        cbContrato = new ComboBox<>();
        cbContrato.getStyleClass().add("gs-select-pill");
        cbContrato.getItems().addAll(
                "Planilla - Tiempo completo - Indefinido",
                "Planilla - Tiempo completo - Plazo fijo",
                "Planilla - Tiempo parcial",
                "Locación de servicios");
        cbContrato.setValue("Planilla - Tiempo completo - Indefinido");
        cbContrato.setMaxWidth(Double.MAX_VALUE);

        VBox boxLaboral = new VBox(12,
                secLaboral,
                campoVertical("Rol", cbRol),
                campoVertical("Número de Colegiatura (CQFP)", txtCqfp),
                campoVertical("Tipo de contrato", cbContrato));

        grid.add(boxPersonal, 0, 0);
        grid.add(boxLaboral, 1, 0);

        Label nota = new Label(
                "Nota: el usuario y la contraseña temporal se generarán automáticamente y se enviarán al correo del trabajador. El sistema le pedirá cambiar su contraseña en el primer inicio de sesión.");
        nota.getStyleClass().add("gs-nota-card");
        nota.setMaxWidth(Double.MAX_VALUE);
        nota.setWrapText(true);

        Button btnCancelar = new Button("Cancelar");
        btnCancelar.getStyleClass().add("gs-btn-secundario");
        btnCancelar.setOnAction(e -> mostrarLista());

        Button btnGuardar = new Button("Guardar registro");
        btnGuardar.getStyleClass().add("gs-btn-primario");
        btnGuardar.setOnAction(e -> guardarRegistro());

        HBox filaBotones = new HBox(12, btnCancelar, btnGuardar);
        filaBotones.setAlignment(Pos.CENTER_RIGHT);

        vistaRegistro.getChildren().addAll(cabecera, grid, nota, lblError, filaBotones);
    }

    private TextField crearInput(String prompt) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.getStyleClass().add("gs-search-pill");
        return tf;
    }

    private VBox campoVertical(String etiqueta, Node control) {
        Label lbl = new Label(etiqueta);
        lbl.getStyleClass().add("gs-field-label");
        return new VBox(6, lbl, control);
    }

    private void guardarRegistro() {
        String nom = txtNombres.getText() == null ? "" : txtNombres.getText().trim();
        String ape = txtApellidos.getText() == null ? "" : txtApellidos.getText().trim();
        String dni = txtDni.getText() == null ? "" : txtDni.getText().trim();
        String tel = txtTelefono.getText() == null ? "" : txtTelefono.getText().trim();
        String cor = txtCorreo.getText() == null ? "" : txtCorreo.getText().trim();
        String rol = cbRol.getValue();
        String cqfp = txtCqfp.getText() == null ? "" : txtCqfp.getText().trim();
        String contrato = cbContrato.getValue();

        ReglaDocumento regla = ReglaDocumento.de(cbTipoDoc.getValue());
        String err = null;
        if (nom.isEmpty() || ape.isEmpty() || rol == null) {
            err = "Completa nombres, apellidos y rol.";
        } else if (!ReglaDocumento.SOLO_LETRAS.matcher(nom).matches()
                || !ReglaDocumento.SOLO_LETRAS.matcher(ape).matches()) {
            err = "Nombres y apellidos: solo letras.";
        } else if (!regla.esValido(dni)) {
            err = regla.mensajeFormato();
        } else if (!tel.isEmpty() && !tel.matches("\\d{9}")) {
            err = "El teléfono debe tener 9 dígitos.";
        } else if (!correoValido(cor)) {
            err = "Ingrese una dirección de correo electrónico válida";
        }
        if (err != null) {
            lblError.setText(err);
            lblError.setVisible(true);
            return;
        }
        lblError.setVisible(false);
        dni = regla.normalizar(dni);

        if (trabajadorEnEdicion == null) {
            String nuevoId = String.format("%03d", baseTrabajadores.size() + 1);
            TrabajadorItem nuevo = new TrabajadorItem(
                    nuevoId, nom, ape, dni,
                    tel, cor, rol, cqfp, contrato, "Activo");
            nuevo.setTipoDoc(cbTipoDoc.getValue());
            baseTrabajadores.add(nuevo);
        } else {
            trabajadorEnEdicion.setNombres(nom);
            trabajadorEnEdicion.setApellidos(ape);
            trabajadorEnEdicion.setTipoDoc(cbTipoDoc.getValue());
            trabajadorEnEdicion.setDni(dni);
            trabajadorEnEdicion.setTelefono(tel);
            trabajadorEnEdicion.setCorreo(cor);
            trabajadorEnEdicion.setRol(rol);
            trabajadorEnEdicion.setCqfp(cqfp);
            trabajadorEnEdicion.setTipoContrato(contrato);
        }

        filtrar();
        mostrarLista();
    }

    private void filtrar() {
        String q = txtBuscar.getText() == null ? "" : txtBuscar.getText().trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            filtrados.setAll(baseTrabajadores);
        } else {
            List<TrabajadorItem> res = new ArrayList<>();
            for (TrabajadorItem t : baseTrabajadores) {
                if (t.getNombreCompleto().toLowerCase(Locale.ROOT).contains(q)
                        || t.getDni().toLowerCase(Locale.ROOT).contains(q)
                        || t.getRolContrato().toLowerCase(Locale.ROOT).contains(q)) {
                    res.add(t);
                }
            }
            filtrados.setAll(res);
        }
        actualizarTablaYContador();
    }

    private void actualizarTablaYContador() {
        int filas = Math.max(1, filtrados.size());
        double alto = 38 + (filas * 48) + 2;
        tabla.setPrefHeight(alto);
        tabla.setMinHeight(alto);
        tabla.setMaxHeight(alto);
        lblContador.setText(filtrados.size() + " trabajadores registrados");
    }

    private void cargarHojaCss() {
        var url = getClass().getResource("/gestion-propietario.css");
        if (url != null) {
            String hoja = url.toExternalForm();
            if (!contenedorRaiz.getStylesheets().contains(hoja)) {
                contenedorRaiz.getStylesheets().add(hoja);
            }
        }
    }
}