package botica.model.reporte;

import botica.tipo.TipoMovimiento;
import java.time.LocalDateTime;

public class MovimientoKardex {
    private int idKardex;
    private LocalDateTime fecha;
    private TipoMovimiento tipo;
    private int cantidad;
    private int saldo;
    private int idLote;
    private Integer idVenta;     // solo en las salidas y en las devoluciones por anulación
    private int idEmpleado;

    public MovimientoKardex(int idKardex, LocalDateTime fecha, TipoMovimiento tipo, int cantidad,
                            int saldo, int idLote, Integer idVenta, int idEmpleado) {
        this.idKardex = idKardex;
        this.fecha = fecha;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.saldo = saldo;
        this.idLote = idLote;
        this.idVenta = idVenta;
        this.idEmpleado = idEmpleado;
    }

    public int getIdKardex() { return idKardex; }
    public LocalDateTime getFecha() { return fecha; }
    public TipoMovimiento getTipo() { return tipo; }
    public int getCantidad() { return cantidad; }
    public int getSaldo() { return saldo; }
    public int getIdLote() { return idLote; }
    public Integer getIdVenta() { return idVenta; }
    public int getIdEmpleado() { return idEmpleado; }
}