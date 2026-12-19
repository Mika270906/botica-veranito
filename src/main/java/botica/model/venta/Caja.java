package botica.model.venta;

import botica.util.Dinero;
import botica.exception.DatosInvalidosException;
import botica.model.contrato.IVendedor;
import botica.tipo.EstadoCaja;
import java.time.LocalDateTime;

public class Caja {

    private int idCaja;
    private IVendedor vendedor;
    private LocalDateTime fechaApertura;
    private double efectivoInicial;
    private LocalDateTime fechaCierre;
    private double efectivoDeclarado;
    private double efectivoEsperado;
    private double diferencia;
    private String observacion;
    private EstadoCaja estado;

    // Constructor completo (para lo que viene de la base de datos)
    public Caja(int idCaja, IVendedor vendedor, LocalDateTime fechaApertura,
                double efectivoInicial, LocalDateTime fechaCierre,
                double efectivoDeclarado, double efectivoEsperado,
                double diferencia, String observacion, EstadoCaja estado) {
        this.idCaja = idCaja;
        this.vendedor = vendedor;
        this.fechaApertura = fechaApertura;
        this.efectivoInicial = efectivoInicial;
        this.fechaCierre = fechaCierre;
        this.efectivoDeclarado = efectivoDeclarado;
        this.efectivoEsperado = efectivoEsperado;
        this.diferencia = diferencia;
        this.observacion = observacion;
        this.estado = estado;
    }

    // Constructor para abrir una caja nueva
    public Caja(IVendedor vendedor, double efectivoInicial) {
        if (efectivoInicial < 0) {
            throw new DatosInvalidosException("El efectivo inicial no puede ser negativo");
        }
        this.vendedor = vendedor;
        this.efectivoInicial = efectivoInicial;
        this.fechaApertura = LocalDateTime.now();
        this.estado = EstadoCaja.ABIERTA;
    }

    // Cierra la caja: calcula lo esperado y la diferencia (CU23 y CU24)
    public void cerrar(double efectivoCobrado, double efectivoDeclarado, String observacion) {
        if (estado == EstadoCaja.CERRADA) {
            throw new DatosInvalidosException("La caja ya esta cerrada");
        }
        if (efectivoDeclarado < 0) {
            throw new DatosInvalidosException("El efectivo declarado no puede ser negativo");
        }
        // Se opera en centimos (enteros) y se vuelve a decimal solo al guardar el resultado
        Dinero esperado = Dinero.de(efectivoInicial).sumar(Dinero.de(efectivoCobrado));
        Dinero declarado = Dinero.de(efectivoDeclarado);
        this.efectivoEsperado = esperado.aDouble();
        this.efectivoDeclarado = declarado.aDouble();
        this.diferencia = declarado.restar(esperado).aDouble();
        this.observacion = observacion;
        this.fechaCierre = LocalDateTime.now();
        this.estado = EstadoCaja.CERRADA;
    }

    public String getResultadoCuadre() {
        if (Math.abs(diferencia) < 0.005) {
            return "Cuadrada";
        }
        return diferencia < 0 ? "Faltante" : "Sobrante";
    }

    public int getIdCaja() { return idCaja; }
    public void setIdCaja(int idCaja) { this.idCaja = idCaja; }

    public IVendedor getVendedor() { return vendedor; }
    public void setVendedor(IVendedor vendedor) { this.vendedor = vendedor; }

    public LocalDateTime getFechaApertura() { return fechaApertura; }
    public void setFechaApertura(LocalDateTime fechaApertura) { this.fechaApertura = fechaApertura; }

    public double getEfectivoInicial() { return efectivoInicial; }
    public void setEfectivoInicial(double efectivoInicial) { this.efectivoInicial = efectivoInicial; }

    public LocalDateTime getFechaCierre() { return fechaCierre; }
    public void setFechaCierre(LocalDateTime fechaCierre) { this.fechaCierre = fechaCierre; }

    public double getEfectivoDeclarado() { return efectivoDeclarado; }
    public void setEfectivoDeclarado(double efectivoDeclarado) { this.efectivoDeclarado = efectivoDeclarado; }

    public double getEfectivoEsperado() { return efectivoEsperado; }
    public void setEfectivoEsperado(double efectivoEsperado) { this.efectivoEsperado = efectivoEsperado; }

    public double getDiferencia() { return diferencia; }
    public void setDiferencia(double diferencia) { this.diferencia = diferencia; }

    public String getObservacion() { return observacion; }
    public void setObservacion(String observacion) { this.observacion = observacion; }

    public EstadoCaja getEstado() { return estado; }
    public void setEstado(EstadoCaja estado) { this.estado = estado; }
}