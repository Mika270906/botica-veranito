package botica.view;

import java.util.function.Supplier;

/** Crea una pantalla recién la primera vez que se necesita, para no construir todo al iniciar sesión. */
final class Perezoso<T> {

    private final Supplier<T> fabrica;
    private T valor;

    Perezoso(Supplier<T> fabrica) {
        this.fabrica = fabrica;
    }

    T get() {
        if (valor == null) {
            valor = fabrica.get();
        }
        return valor;
    }

    boolean creado() {
        return valor != null;
    }
}
