package botica.util;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.application.Platform;

/**
 * Ejecuta trabajo pesado (consultas a la base de datos) fuera del hilo de la interfaz para que la ventana
 * no se congele, y entrega el resultado de vuelta en el hilo de la interfaz.
 */
public final class SegundoPlano {

    private static final ExecutorService EJECUTOR = Executors.newFixedThreadPool(3, r -> {
        Thread t = new Thread(r, "segundo-plano");
        t.setDaemon(true);
        return t;
    });

    private SegundoPlano() {
    }

    public static <T> void ejecutar(Supplier<T> trabajo, Consumer<T> alTerminar, Consumer<RuntimeException> alFallar) {
        EJECUTOR.execute(() -> {
            try {
                T resultado = trabajo.get();
                Platform.runLater(() -> alTerminar.accept(resultado));
            } catch (RuntimeException e) {
                Platform.runLater(() -> alFallar.accept(e));
            }
        });
    }
}
