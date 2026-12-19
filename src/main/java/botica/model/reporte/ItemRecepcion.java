package botica.model.reporte;

import botica.model.catalogo.ProductoRecepcion;
import java.time.LocalDate;

/** Un producto dentro de un ingreso de mercadería (RF20). */
public record ItemRecepcion(ProductoRecepcion producto, String nroLote, LocalDate vencimiento, int cantidad,
                            double precioCosto, double precioVenta, String registroSanitario) {
}
