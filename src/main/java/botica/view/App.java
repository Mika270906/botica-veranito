package botica.view;

import botica.Contexto;
import botica.controller.SesionController;
import botica.model.contrato.IVendedor;
import java.io.InputStream;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

public class App extends Application {
    public static boolean bajaSaturacion = false;

    private final SesionController sesion = Contexto.sesion();
    private Stage ventana;
    private Scene escena;

    @Override
    public void start(Stage stage) {
        botica.util.Conexion.precalentar();   // la conexión a MySQL se abre mientras se muestra el login
        ventana = stage;
        ventana.setTitle("Botica Veranito");
        cargarIcono();

        LoginView login = new LoginView(sesion, this::abrirSistema);
        escena = new Scene(login.getRaiz(), 1200, 720);
        escena.getStylesheets().add(App.class.getResource("/botica/estilos.css").toExternalForm());

        ventana.setScene(escena);
        ventana.setMaximized(true);
        ventana.show();
    }

    private void abrirSistema() {
        IVendedor usuario = sesion.getUsuarioActual();
        MarcoView marco = new MarcoView(usuario, this::volverLogin);
        if (bajaSaturacion) {
            marco.getRaiz().getStyleClass().add("baja-sat");
        }
        escena.setRoot(marco.getRaiz());
    }

    private void volverLogin() {
        LoginView login = new LoginView(sesion, this::abrirSistema);
        if (bajaSaturacion) {
            login.getRaiz().getStyleClass().add("baja-sat");
        }
        escena.setRoot(login.getRaiz());
    }

    private void cargarIcono() {
        try (InputStream is = App.class.getResourceAsStream("/botica/img/logo.png")) {
            if (is != null) {
                ventana.getIcons().add(new Image(is));
            }
        } catch (Exception ignorado) {
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}