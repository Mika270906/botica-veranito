package botica.view;

import botica.controller.SesionController;
import botica.exception.AccesoDatosException;
import botica.exception.DatosInvalidosException;
import botica.exception.VendedorNoAutorizadoException;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

public class LoginView {
    private final SesionController sesion;
    private final Runnable alIngresar;

    private final StackPane raiz = new StackPane();
    private final TextField txtUsuario = new TextField();
    private final PasswordField txtClave = new PasswordField();
    private final TextField txtClaveVisible = new TextField();
    private final Button btnVerClave = new Button();
    private final SVGPath tachado = new SVGPath();
    private final Label lblError = new Label();
    private final Button btnIngresar = new Button("Ingresar");

    // Igual que el HTML: 3 intentos fallidos bloquean el ingreso 60 segundos
    private static final int MAX_INTENTOS = 3;
    private static final int ESPERA_SEG = 60;
    private int fallos = 0;
    private long bloqueadoHasta = 0;
    private Timeline relojBloqueo;

    public LoginView(SesionController sesion, Runnable alIngresar) {
        this.sesion = sesion;
        this.alIngresar = alIngresar;
        construir();
    }

    public Parent getRaiz() {
        return raiz;
    }

    private void construir() {
        raiz.getStyleClass().add("login-fondo");

        // Arriba a la izquierda: logo + nombre
        ImageView logo = new ImageView(new Image(getClass().getResource("/botica/img/logo.png").toExternalForm()));
        logo.setFitHeight(76);
        logo.setPreserveRatio(true);
        logo.setSmooth(true);
        Label nombre = new Label("Botica Veranito");
        nombre.getStyleClass().add("login-nombre");
        HBox marca = new HBox(14, logo, nombre);
        marca.setAlignment(Pos.CENTER_LEFT);
        marca.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        marca.setPickOnBounds(false);
        StackPane.setAlignment(marca, Pos.TOP_LEFT);
        StackPane.setMargin(marca, new Insets(20, 0, 0, 28));

        // Centro: tarjeta con el formulario
        Label eyebrow = new Label("ACCESO AL SISTEMA");
        eyebrow.getStyleClass().add("eyebrow");
        Label titulo = new Label("Inicio de sesión");
        titulo.getStyleClass().add("login-titulo");
        Separator linea = new Separator();
        linea.getStyleClass().add("login-linea");

        Label lblUsuario = new Label("Usuario");
        lblUsuario.getStyleClass().add("campo-etiqueta");
        txtUsuario.setPromptText("Ingrese su usuario");
        txtUsuario.getStyleClass().add("login-campo");
        txtUsuario.setOnAction(e -> campoClaveActivo().requestFocus());

        Label lblClave = new Label("Contraseña");
        lblClave.getStyleClass().add("campo-etiqueta");
        StackPane campoClave = construirCampoClave();

        lblError.getStyleClass().add("login-error");
        lblError.setWrapText(true);
        lblError.managedProperty().bind(lblError.visibleProperty());
        lblError.setVisible(false);

        btnIngresar.getStyleClass().add("login-boton");
        btnIngresar.setMaxWidth(Double.MAX_VALUE);
        btnIngresar.setOnAction(e -> ingresar());

        VBox tarjeta = new VBox(eyebrow, titulo, linea, lblUsuario, txtUsuario, lblClave, campoClave, btnIngresar, lblError);
        tarjeta.getStyleClass().add("login-tarjeta");
        tarjeta.setPrefWidth(460);
        tarjeta.setMaxSize(460, Region.USE_PREF_SIZE);
        VBox.setMargin(titulo, new Insets(8, 0, 0, 0));
        VBox.setMargin(linea, new Insets(20, 0, 0, 0));
        VBox.setMargin(lblUsuario, new Insets(30, 0, 0, 0));
        VBox.setMargin(txtUsuario, new Insets(8, 0, 0, 0));
        VBox.setMargin(lblClave, new Insets(22, 0, 0, 0));
        VBox.setMargin(campoClave, new Insets(8, 0, 0, 0));
        VBox.setMargin(btnIngresar, new Insets(30, 0, 0, 0));
        VBox.setMargin(lblError, new Insets(12, 0, 0, 0));

        StackPane formulario = new StackPane(tarjeta);
        formulario.setPadding(new Insets(96, 16, 32, 16));
        formulario.setAlignment(Pos.CENTER);

        raiz.getChildren().addAll(formulario, marca);
    }

    /** Campo de contraseña con el "ojito" para mostrar u ocultar lo escrito. */
    private StackPane construirCampoClave() {
        txtClave.setPromptText("Ingrese su contraseña");
        txtClave.getStyleClass().addAll("login-campo", "login-campo-clave");
        txtClave.setOnAction(e -> ingresar());

        txtClaveVisible.setPromptText("Ingrese su contraseña");
        txtClaveVisible.getStyleClass().addAll("login-campo", "login-campo-clave");
        txtClaveVisible.textProperty().bindBidirectional(txtClave.textProperty());
        txtClaveVisible.setOnAction(e -> ingresar());
        txtClaveVisible.setVisible(false);

        SVGPath ojo = new SVGPath();
        ojo.setContent("M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z "
                + "M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6z");
        ojo.getStyleClass().add("ver-clave-icono");
        tachado.setContent("M4 20L20 4");
        tachado.getStyleClass().add("ver-clave-icono");
        tachado.setVisible(false);
        StackPane icono = new StackPane(ojo, tachado);
        icono.setMaxSize(24, 24);

        btnVerClave.setGraphic(icono);
        btnVerClave.getStyleClass().add("ver-clave");
        btnVerClave.setFocusTraversable(false);
        btnVerClave.setTooltip(new Tooltip("Mostrar contraseña"));
        btnVerClave.setOnAction(e -> alternarClave());

        StackPane campo = new StackPane(txtClave, txtClaveVisible, btnVerClave);
        StackPane.setAlignment(btnVerClave, Pos.CENTER_RIGHT);
        StackPane.setMargin(btnVerClave, new Insets(0, 6, 0, 0));
        return campo;
    }

    private void alternarClave() {
        boolean mostrar = !txtClaveVisible.isVisible();
        txtClaveVisible.setVisible(mostrar);
        txtClave.setVisible(!mostrar);
        tachado.setVisible(mostrar);
        btnVerClave.getTooltip().setText(mostrar ? "Ocultar contraseña" : "Mostrar contraseña");
        TextField activo = campoClaveActivo();
        activo.requestFocus();
        activo.positionCaret(activo.getText().length());
    }

    private TextField campoClaveActivo() {
        return txtClaveVisible.isVisible() ? txtClaveVisible : txtClave;
    }

    private boolean ingresando = false;

    private void ingresar() {
        if (ingresando || System.currentTimeMillis() < bloqueadoHasta) {
            return;
        }
        lblError.setVisible(false);
        btnIngresar.setDisable(true);
        try {
            sesion.iniciarSesion(txtUsuario.getText(), txtClave.getText());
            fallos = 0;
            // Se muestra "Ingresando…" y recién después se arma el sistema, para que la ventana no parezca congelada
            ingresando = true;
            btnIngresar.setText("Ingresando…");
            Timeline abrir = new Timeline(new KeyFrame(Duration.millis(60), ev -> {
                try {
                    alIngresar.run();
                } catch (AccesoDatosException ex) {
                    ingresando = false;
                    btnIngresar.setText("Ingresar");
                    btnIngresar.setDisable(false);
                    ex.printStackTrace();
                    mostrarError("No se pudo conectar a la base de datos. " + causaReal(ex));
                }
            }));
            abrir.play();
        } catch (VendedorNoAutorizadoException e) {
            fallos++;
            if (fallos >= MAX_INTENTOS) {
                bloquear();
                return;
            }
            mostrarError("Usuario o contraseña incorrectos. Intentos restantes: " + (MAX_INTENTOS - fallos) + ".");
        } catch (DatosInvalidosException e) {
            mostrarError(e.getMessage());
        } catch (AccesoDatosException e) {
            e.printStackTrace();
            mostrarError("No se pudo conectar a la base de datos. " + causaReal(e));
        } finally {
            if (!ingresando && System.currentTimeMillis() >= bloqueadoHasta) {
                btnIngresar.setDisable(false);
            }
        }
    }

    private void bloquear() {
        bloqueadoHasta = System.currentTimeMillis() + ESPERA_SEG * 1000L;
        btnIngresar.setDisable(true);
        txtClave.clear();
        relojBloqueo = new Timeline(new KeyFrame(Duration.millis(500), e -> tickBloqueo()));
        relojBloqueo.setCycleCount(Timeline.INDEFINITE);
        relojBloqueo.play();
        tickBloqueo();
    }

    private void tickBloqueo() {
        long resta = (long) Math.ceil((bloqueadoHasta - System.currentTimeMillis()) / 1000.0);
        if (resta <= 0) {
            relojBloqueo.stop();
            fallos = 0;
            btnIngresar.setDisable(false);
            lblError.setText("Ya puedes intentarlo de nuevo.");
            lblError.setVisible(true);
            return;
        }
        lblError.setText("Superaste los 3 intentos. Espera " + resta + " s para volver a intentar.");
        lblError.setVisible(true);
    }

    private void mostrarError(String mensaje) {
        lblError.setText(mensaje);
        lblError.setVisible(true);
        txtClave.clear();
        campoClaveActivo().requestFocus();
    }

    /** Texto de la causa real (la que viene de MySQL) para que el error no sea siempre el mismo mensaje. */
    private static String causaReal(Throwable e) {
        Throwable raiz = e;
        while (raiz.getCause() != null && raiz.getCause() != raiz) {
            raiz = raiz.getCause();
        }
        String texto = raiz.getMessage();
        if (texto == null || texto.isBlank()) {
            texto = raiz.getClass().getSimpleName();
        }
        return texto.length() > 140 ? texto.substring(0, 140) + "…" : texto;
    }
}
