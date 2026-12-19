package botica.view;

import botica.model.catalogo.ItemCatalogo;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Productos elegidos en el catálogo, antes de cobrar. La venta real se arma al confirmar el pago. */
public class CarritoVenta {

    public static class Linea {
        private final ItemCatalogo item;
        private int cantidad;

        Linea(ItemCatalogo item, int cantidad) {
            this.item = item;
            this.cantidad = cantidad;
        }

        public ItemCatalogo getItem() { return item; }
        public int getCantidad() { return cantidad; }
        public double getSubtotal() { return cantidad * item.getMedicamento().getPrecio(); }
    }

    private final Map<Integer, Linea> lineas = new LinkedHashMap<>();
    private boolean factura = false;   // Tipo de comprobante elegido en "Cobrar venta"
    // Venta derivada al Químico que ya tiene la receta validada y se está cobrando (null si no hay)
    private botica.model.reporte.VentaDerivada derivada;

    // Receta ya guardada de una venta directa de controlados hecha por el Químico (null si no hay)
    private botica.model.receta.Receta receta;

    public botica.model.receta.Receta getReceta() { return receta; }
    public void setReceta(botica.model.receta.Receta receta) { this.receta = receta; }

    public botica.model.reporte.VentaDerivada getDerivada() { return derivada; }
    public void setDerivada(botica.model.reporte.VentaDerivada derivada) { this.derivada = derivada; }

    // Venta directa de controlados del Químico: los datos de cliente y receta se piden en la pantalla Pago
    private boolean controladoDirecto;
    // Método elegido en el panel lateral ("Efectivo" o "Tarjeta"); null si aún no se elige
    private String metodoElegido;

    public boolean isControladoDirecto() { return controladoDirecto; }
    public void setControladoDirecto(boolean controladoDirecto) {
        if (this.controladoDirecto != controladoDirecto) {
            this.controladoDirecto = controladoDirecto;
            avisar();
        }
    }
    public String getMetodoElegido() { return metodoElegido; }
    public void setMetodoElegido(String metodoElegido) { this.metodoElegido = metodoElegido; }

    public boolean isFactura() { return factura; }
    public void setFactura(boolean factura) { this.factura = factura; }
    private final List<Runnable> alCambiar = new ArrayList<>();

    public int cantidadDe(int idMedicamento) {
        Linea l = lineas.get(idMedicamento);
        return l == null ? 0 : l.cantidad;
    }

    public void agregar(ItemCatalogo item, int cantidad) {
        int id = item.getMedicamento().getIdMedicamento();
        Linea l = lineas.get(id);
        if (l == null) {
            lineas.put(id, new Linea(item, cantidad));
        } else {
            l.cantidad += cantidad;
        }
        avisar();
    }

    public void cambiarCantidad(int idMedicamento, int cantidad) {
        Linea l = lineas.get(idMedicamento);
        if (l == null) {
            return;
        }
        if (cantidad <= 0) {
            lineas.remove(idMedicamento);
        } else {
            l.cantidad = Math.min(cantidad, l.item.getStock());
        }
        avisar();
    }

    public void quitar(int idMedicamento) {
        lineas.remove(idMedicamento);
        avisar();
    }

    public void vaciar() {
        lineas.clear();
        factura = false;
        derivada = null;
        receta = null;
        controladoDirecto = false;
        metodoElegido = null;
        avisar();
    }

    public List<Linea> getLineas() {
        return new ArrayList<>(lineas.values());
    }

    public boolean estaVacio() {
        return lineas.isEmpty();
    }

    public int getUnidades() {
        return lineas.values().stream().mapToInt(Linea::getCantidad).sum();
    }

    public double getTotal() {
        return lineas.values().stream().mapToDouble(Linea::getSubtotal).sum();
    }

    public void alCambiar(Runnable r) {
        alCambiar.add(r);
    }

    private void avisar() {
        alCambiar.forEach(Runnable::run);
    }
}
