package botica.model.venta;

import botica.tipo.EstadoPago;
import java.time.LocalDateTime;

public class Pago {
    private int idPago;
    private double monto;
    private EstadoPago estado;
    private String referenciaPos;     // solo para pagos con tarjeta, si no es null
    private LocalDateTime fecha;
    private MetodoPago metodoPago;

    public Pago(int idPago, double monto, EstadoPago estado, String referenciaPos,
                LocalDateTime fecha, MetodoPago metodoPago) {
        this.idPago = idPago;
        this.monto = monto;
        this.estado = estado;
        this.referenciaPos = referenciaPos;
        this.fecha = fecha;
        this.metodoPago = metodoPago;
    }

    public int getIdPago() { return idPago; }
    public void setIdPago(int idPago) { this.idPago = idPago; }

    public double getMonto() { return monto; }
    public void setMonto(double monto) { this.monto = monto; }

    public EstadoPago getEstado() { return estado; }
    public void setEstado(EstadoPago estado) { this.estado = estado; }

    public String getReferenciaPos() { return referenciaPos; }
    public void setReferenciaPos(String referenciaPos) { this.referenciaPos = referenciaPos; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public MetodoPago getMetodoPago() { return metodoPago; }
    public void setMetodoPago(MetodoPago metodoPago) { this.metodoPago = metodoPago; }
}