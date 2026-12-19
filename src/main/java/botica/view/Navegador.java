package botica.view;

import javafx.scene.Node;

/** Lo que las pantallas le piden al marco principal (cambiar de vista y mostrar ventanas encima). */
interface Navegador {
    void irInicio(boolean refrescarStock);

    void irVista(String vista);

    void mostrarModal(Node contenido);

    void cerrarModal();

    /** El Químico cobra en su caja una venta de controlados que ya autorizó. */
    void cobrarDerivada(botica.model.reporte.VentaDerivada venta);

    /** El Químico ya armó la venta directa de controlados (carrito y receta guardada): pasa a cobrarla. */
    void cobrarControlado();
}
