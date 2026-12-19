package botica.view;

import botica.model.persona.Quimico;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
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
import javafx.scene.shape.Rectangle;

public class RecetasRetenidasView {

    private static final int RECETAS_POR_PAGINA = 10;

    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_AUDITORIA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy, h:mm:ss a", Locale.of("es", "PE"));

    public static class RecetaRetenidaItem {
        private final int idReceta;
        private final String numeroReceta;
        private final String paciente;
        private final String dni;
        private final String emision;
        private final String medico;
        private final String cmp;
        private final String estado;

        public RecetaRetenidaItem(int idReceta, String numeroReceta, String paciente, String dni, String emision,
                String medico, String cmp, String estado) {
            this.idReceta = idReceta;
            this.numeroReceta = numeroReceta;
            this.paciente = paciente;
            this.dni = dni;
            this.emision = emision;
            this.medico = medico;
            this.cmp = cmp;
            this.estado = estado;
        }

        public int getIdReceta() { return idReceta; }
        public String getNumeroReceta() { return numeroReceta; }
        public String getPaciente() { return paciente; }
        public String getDni() { return dni; }
        public String getEmision() { return emision; }
        public String getMedico() { return medico; }
        public String getCmp() { return cmp; }
        public String getMedicoCmpTabla() { return medico + "\nCMP " + cmp; }
        public String getEstado() { return estado; }
    }

    public static class RegistroAuditoria {
        private final String fechaHora;
        private final String usuario;
        private final String accion;

        public RegistroAuditoria(String fechaHora, String usuario, String accion) {
            this.fechaHora = fechaHora;
            this.usuario = usuario;
            this.accion = accion;
        }

        public String getFechaHora() { return fechaHora; }
        public String getUsuario() { return usuario; }
        public String getAccion() { return accion; }
    }

    private final Quimico quimico;
    private final Navegador navegador;

    private final VBox raiz = new VBox(16);
    private final List<RecetaRetenidaItem> recetasBase = new ArrayList<>();
    private final ObservableList<RecetaRetenidaItem> recetasFiltradas = FXCollections.observableArrayList();
    private final ObservableList<RecetaRetenidaItem> recetasPagina = FXCollections.observableArrayList();
    private final ObservableList<RegistroAuditoria> registrosAuditoria = FXCollections.observableArrayList();

    private TextField txtBuscar;
    private VBox tarjetaDetalle;
    private TableView<RegistroAuditoria> tablaAuditoria;
    private TableView<RecetaRetenidaItem> tablaRecetas;
    private final Label resumenRecetas = new Label();
    private final HBox botonesPaginaRecetas = new HBox(6);
    private int paginaRecetas = 1;

    public RecetasRetenidasView(Quimico quimico, Navegador navegador) {
        this.quimico = quimico;
        this.navegador = navegador;
        cargarDatosIniciales();
        construirVista();
    }

    public Parent getRaiz() {
        return raiz;
    }

    private void cargarDatosIniciales() {
        recetasBase.clear();
        try {
            for (botica.model.receta.RecetaRetenida r : botica.Contexto.recetas().listarTodas()) {
                recetasBase.add(new RecetaRetenidaItem(r.getIdReceta(),
                        String.format("R-%04d", r.getIdReceta()), r.getCliente(), r.getDocumentoCliente(),
                        r.getFechaEmision().format(FMT_FECHA), r.getMedico(), r.getCmpMedico(), r.getEstado()));
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
        }
        recetasFiltradas.setAll(recetasBase);
    }

    private void construirVista() {
        raiz.getStyleClass().add("rr-root");
        raiz.setPadding(new Insets(22, 26, 26, 26));
        cargarHojaCss();

        Node cabecera = construirCabecera();
        Node tarjetaBusquedaTabla = construirTarjetaBusquedaTabla();

        tarjetaDetalle = new VBox(14);
        tarjetaDetalle.getStyleClass().add("rr-card");
        tarjetaDetalle.setVisible(false);
        tarjetaDetalle.setManaged(false);

        Node tarjetaAuditoria = construirTarjetaAuditoria();

        raiz.getChildren().addAll(cabecera, tarjetaBusquedaTabla, tarjetaDetalle, tarjetaAuditoria);
    }

    private void cargarHojaCss() {
        var url = getClass().getResource("/recetas-retenidas.css");
        if (url != null) {
            String hoja = url.toExternalForm();
            if (!raiz.getStylesheets().contains(hoja)) {
                raiz.getStylesheets().add(hoja);
            }
        }
    }

    private String obtenerNombreRol() {
        return (quimico != null && quimico.getCargo() != null && !quimico.getCargo().isBlank())
                ? quimico.getCargo()
                : "Químico Farmacéutico";
    }

    private Node construirCabecera() {
        Label titulo = new Label("Recetas retenidas");
        titulo.getStyleClass().add("rr-titulo");

        Label subtitulo = new Label(
                "Consulta el estado de una receta retenida por ser de medicamento controlado, para auditoría o reclamo del cliente.");
        subtitulo.getStyleClass().add("rr-subtitulo");

        VBox izquierda = new VBox(4, titulo, subtitulo);
        HBox.setHgrow(izquierda, Priority.ALWAYS);

        Label rol = new Label(obtenerNombreRol());
        rol.getStyleClass().add("rr-rol");
        rol.setMinWidth(Region.USE_PREF_SIZE);

        HBox fila = new HBox(16, izquierda, rol);
        fila.setAlignment(Pos.TOP_LEFT);
        return fila;
    }

    private Node construirTarjetaBusquedaTabla() {
        VBox card = new VBox(14);
        card.getStyleClass().add("rr-card");

        Label lblInput = new Label("Buscar por DNI, N° de receta o fecha (dd/mm/aaaa)");
        lblInput.getStyleClass().add("rr-input-etiqueta");

        txtBuscar = new TextField();
        txtBuscar.setPromptText("Ej. 45871236, R-0001 o 12/11/2026");
        txtBuscar.getStyleClass().add("rr-input");
        txtBuscar.setOnAction(e -> filtrarRecetas());

        VBox cajaInput = new VBox(2, lblInput, txtBuscar);
        cajaInput.getStyleClass().add("rr-input-box");
        HBox.setHgrow(cajaInput, Priority.ALWAYS);

        Button btnBuscar = new Button("Buscar");
        btnBuscar.getStyleClass().add("rr-btn-primario");
        btnBuscar.setOnAction(e -> filtrarRecetas());

        Button btnLimpiar = new Button("Limpiar");
        btnLimpiar.getStyleClass().add("rr-btn-secundario");
        btnLimpiar.setOnAction(e -> limpiarBusqueda());

        HBox filaBuscador = new HBox(10, cajaInput, btnBuscar, btnLimpiar);
        filaBuscador.setAlignment(Pos.CENTER_LEFT);

        TableView<RecetaRetenidaItem> tabla = new TableView<>(recetasPagina);
        tablaRecetas = tabla;
        tabla.getStyleClass().add("rr-tabla");
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        tabla.setFixedCellSize(52);
        tabla.setPlaceholder(new Label("Aún no hay recetas con medicamentos controlados."));
        ajustarAlturaTabla(tabla, RECETAS_POR_PAGINA);

        TableColumn<RecetaRetenidaItem, String> colReceta = new TableColumn<>("N° receta");
        colReceta.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNumeroReceta()));

        TableColumn<RecetaRetenidaItem, String> colPaciente = new TableColumn<>("Paciente");
        colPaciente.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPaciente()));

        TableColumn<RecetaRetenidaItem, String> colDni = new TableColumn<>("DNI");
        colDni.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDni()));

        TableColumn<RecetaRetenidaItem, String> colEmision = new TableColumn<>("Emisión");
        colEmision.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmision()));

        TableColumn<RecetaRetenidaItem, String> colMedico = new TableColumn<>("Médico / CMP");
        colMedico.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMedicoCmpTabla()));

        TableColumn<RecetaRetenidaItem, String> colEstado = new TableColumn<>("Estado");
        colEstado.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEstado()));
        colEstado.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    Label pill = new Label(item);
                    pill.getStyleClass().add("rr-pill-estado");
                    setGraphic(pill);
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        TableColumn<RecetaRetenidaItem, Void> colAccion = new TableColumn<>("");
        colAccion.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("Ver detalle");
            {
                btn.getStyleClass().add("rr-btn-detalle");
                btn.setOnAction(e -> {
                    RecetaRetenidaItem item = getTableView().getItems().get(getIndex());
                    verDetalleReceta(item);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(btn);
                    setAlignment(Pos.CENTER_RIGHT);
                }
            }
        });

        colReceta.setPrefWidth(90);
        colPaciente.setPrefWidth(210);
        colDni.setPrefWidth(110);
        colEmision.setPrefWidth(110);
        colMedico.setPrefWidth(230);
        colEstado.setPrefWidth(170);
        colAccion.setPrefWidth(120);
        tabla.getColumns().addAll(
                colReceta, colPaciente, colDni, colEmision, colMedico, colEstado, colAccion);

        Rectangle clip = new Rectangle();
        clip.setArcWidth(18);
        clip.setArcHeight(18);
        clip.widthProperty().bind(tabla.widthProperty());
        clip.heightProperty().bind(tabla.heightProperty());
        tabla.setClip(clip);
        StackPane marcoTabla = new StackPane(tabla);
        marcoTabla.getStyleClass().add("rr-tabla-marco");

        Region separadorPie = new Region();
        separadorPie.getStyleClass().add("rr-separador-pie");
        resumenRecetas.getStyleClass().add("rr-resumen");
        botonesPaginaRecetas.setAlignment(Pos.CENTER_RIGHT);
        HBox pie = new HBox(12, resumenRecetas, Ui.espacio(), botonesPaginaRecetas);
        pie.getStyleClass().add("rr-pie-paginacion");
        pie.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().addAll(filaBuscador, marcoTabla, separadorPie, pie);
        pintarPaginaRecetas();
        return card;
    }

    private void ajustarAlturaTabla(TableView<?> tabla, int filas) {
        int visibles = RECETAS_POR_PAGINA;
        double alto = 38 + (visibles * 52) + 4;
        tabla.setPrefHeight(alto);
        tabla.setMinHeight(alto);
        tabla.setMaxHeight(alto);
    }

    private void filtrarRecetas() {
        String q = txtBuscar.getText() == null ? "" : txtBuscar.getText().trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            recetasFiltradas.setAll(recetasBase);
            paginaRecetas = 1;
            pintarPaginaRecetas();
            return;
        }
        List<RecetaRetenidaItem> filtradas = new ArrayList<>();
        for (RecetaRetenidaItem r : recetasBase) {
            String texto = (r.getNumeroReceta() + " " + r.getDni() + " " + r.getEmision() + " " + r.getPaciente())
                    .toLowerCase(Locale.ROOT);
            if (texto.contains(q)) {
                filtradas.add(r);
            }
        }
        recetasFiltradas.setAll(filtradas);
        paginaRecetas = 1;
        pintarPaginaRecetas();
    }

    private void limpiarBusqueda() {
        txtBuscar.clear();
        recetasFiltradas.setAll(recetasBase);
        paginaRecetas = 1;
        pintarPaginaRecetas();
        tarjetaDetalle.setVisible(false);
        tarjetaDetalle.setManaged(false);
    }

    private void pintarPaginaRecetas() {
        int total = recetasFiltradas.size();
        int paginas = Math.max(1, (total + RECETAS_POR_PAGINA - 1) / RECETAS_POR_PAGINA);
        paginaRecetas = Math.max(1, Math.min(paginaRecetas, paginas));
        int ini = (paginaRecetas - 1) * RECETAS_POR_PAGINA;
        int fin = Math.min(total, ini + RECETAS_POR_PAGINA);
        recetasPagina.setAll(recetasFiltradas.subList(ini, fin));
        if (tablaRecetas != null) ajustarAlturaTabla(tablaRecetas, RECETAS_POR_PAGINA);
        resumenRecetas.setText("Mostrando " + (total == 0 ? 0 : ini + 1) + "–" + fin + " de " + total);
        botonesPaginaRecetas.getChildren().clear();
        Button ant = Ui.boton("‹ Anterior", "cp-btn", "cp-pg");
        ant.setDisable(paginaRecetas == 1);
        ant.setOnAction(e -> { paginaRecetas--; pintarPaginaRecetas(); });
        botonesPaginaRecetas.getChildren().add(ant);
        int previo = 0;
        for (int i = 1; i <= paginas; i++) {
            if (i <= 2 || i > paginas - 2 || Math.abs(i - paginaRecetas) <= 1) {
                if (i - previo > 1) botonesPaginaRecetas.getChildren().add(Ui.label("…", "rr-puntos"));
                Button b = Ui.boton(String.valueOf(i), "cp-btn", "cp-pg");
                if (i == paginaRecetas) b.getStyleClass().add("act");
                int destino = i;
                b.setOnAction(e -> { paginaRecetas = destino; pintarPaginaRecetas(); });
                botonesPaginaRecetas.getChildren().add(b);
                previo = i;
            }
        }
        Button sig = Ui.boton("Siguiente ›", "cp-btn", "cp-pg");
        sig.setDisable(paginaRecetas >= paginas);
        sig.setOnAction(e -> { paginaRecetas++; pintarPaginaRecetas(); });
        botonesPaginaRecetas.getChildren().add(sig);
    }

    private void verDetalleReceta(RecetaRetenidaItem item) {
        GridPane grid = new GridPane();
        grid.setHgap(24);
        grid.setVgap(14);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(34);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(33);
        ColumnConstraints c3 = new ColumnConstraints();
        c3.setPercentWidth(33);
        grid.getColumnConstraints().addAll(c1, c2, c3);

        grid.add(campoDetalle("Estado", item.getEstado()), 0, 0);
        grid.add(campoDetalle("Paciente", item.getPaciente()), 1, 0);
        grid.add(campoDetalle("DNI", item.getDni()), 2, 0);

        grid.add(campoDetalle("Emisión", item.getEmision()), 0, 1);
        grid.add(campoDetalle("Médico", item.getMedico()), 1, 1);
        grid.add(campoDetalle("CMP", item.getCmp()), 2, 1);

        String[] extra = {"-", "-"};
        try {
            extra = botica.Contexto.recetas().detalle(item.getIdReceta());
        } catch (RuntimeException e) {
            e.printStackTrace();
        }
        grid.add(campoDetalle("Venta asociada", extra[1]), 0, 2);
        VBox medicamentos = campoDetalle("Medicamentos", extra[0]);
        for (Node n : medicamentos.getChildren()) {
            if (n instanceof Label l) {
                l.setWrapText(true);
            }
        }
        GridPane.setColumnSpan(medicamentos, 2);
        grid.add(medicamentos, 1, 2);

        Label nota = new Label(
                "Una receta queda \"Retenida\" cuando el Químico valida la venta. "
                + "Si la venta se anula, la receta pasa a \"Devuelta al cliente\".");
        nota.getStyleClass().add("rr-nota");
        nota.setWrapText(true);

        Button x = Ui.boton("✕", "x");
        x.setOnAction(e -> navegador.cerrarModal());
        HBox cab = new HBox(Ui.label("Receta " + item.getNumeroReceta(), "cor-h2"), Ui.espacio(), x);
        cab.setAlignment(Pos.CENTER_LEFT);
        cab.getStyleClass().add("cor-cab");

        VBox cuerpo = new VBox(16, grid, nota);
        cuerpo.getStyleClass().add("cor-cuerpo");

        Button cerrar = Ui.boton("Cerrar", "cor-btn", "cor-sec");
        cerrar.setOnAction(e -> navegador.cerrarModal());
        HBox pie = new HBox(cerrar);
        pie.setAlignment(Pos.CENTER_RIGHT);
        pie.getStyleClass().add("cor-pie");

        VBox modal = new VBox(cab, cuerpo, pie);
        modal.getStyleClass().add("cor-modal");
        modal.setPrefWidth(620);
        modal.setMaxWidth(620);

        registrarAuditoria(item);
        navegador.mostrarModal(modal);
    }

    private VBox campoDetalle(String etiqueta, String valor) {
        Label lblEtiqueta = new Label(etiqueta);
        lblEtiqueta.getStyleClass().add("rr-dato-etiqueta");
        Label lblValor = new Label(valor);
        lblValor.getStyleClass().add("rr-dato-valor");
        return new VBox(2, lblEtiqueta, lblValor);
    }

    private void registrarAuditoria(RecetaRetenidaItem item) {
        String ahora = LocalDateTime.now().format(FMT_AUDITORIA);
        registrosAuditoria.add(0, new RegistroAuditoria(
                ahora,
                obtenerNombreRol(),
                "Consulta de receta retenida " + item.getNumeroReceta()));
        ajustarAlturaAuditoria();
    }

    private Node construirTarjetaAuditoria() {
        VBox card = new VBox(12);
        card.getStyleClass().add("rr-card");

        Label lblTitulo = new Label("Registro de auditoría");
        lblTitulo.getStyleClass().add("rr-card-titulo");

        tablaAuditoria = new TableView<>(registrosAuditoria);
        tablaAuditoria.getStyleClass().add("rr-tabla");
        tablaAuditoria.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tablaAuditoria.setPlaceholder(new Label("Sin accesos registrados."));
        tablaAuditoria.setFixedCellSize(42);
        ajustarAlturaAuditoria();

        TableColumn<RegistroAuditoria, String> colFecha = new TableColumn<>("Fecha y hora");
        colFecha.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFechaHora()));

        TableColumn<RegistroAuditoria, String> colUsuario = new TableColumn<>("Usuario");
        colUsuario.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUsuario()));

        TableColumn<RegistroAuditoria, String> colAccion = new TableColumn<>("Acción");
        colAccion.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAccion()));

        tablaAuditoria.getColumns().addAll(colFecha, colUsuario, colAccion);

        card.getChildren().addAll(lblTitulo, tablaAuditoria);
        return card;
    }

    private void ajustarAlturaAuditoria() {
        if (tablaAuditoria == null) {
            return;
        }
        int filas = Math.max(1, registrosAuditoria.size());
        double alto = 38 + (filas * 42) + 4;
        tablaAuditoria.setPrefHeight(alto);
        tablaAuditoria.setMinHeight(alto);
        tablaAuditoria.setMaxHeight(alto);
    }
}
