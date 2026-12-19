package botica.controller;

import botica.model.contrato.IVendedor;
import botica.model.reporte.ReporteCierre;
import botica.model.venta.Caja;
import botica.service.CajaService;

public class CajaController {

    private final CajaService cajaService;
    private Caja cajaActual;

    public CajaController(CajaService cajaService) {
        this.cajaService = cajaService;
    }

    public Caja abrirCaja(IVendedor vendedor, double efectivoInicial) {
        cajaActual = cajaService.abrirCaja(vendedor, efectivoInicial);
        return cajaActual;
    }

    public Caja cerrarCaja(double efectivoDeclarado, String observacion) {
        Caja cerrada = cajaService.cerrarCaja(cajaActual, efectivoDeclarado, observacion);
        cajaActual = null;
        return cerrada;
    }

    public ReporteCierre generarReporteCierre() {
        return cajaService.generarReporteCierre();
    }

    public Caja recuperarCajaAbierta(IVendedor vendedor) {
        cajaActual = cajaService.buscarCajaAbierta(vendedor);
        return cajaActual;
    }

    public double efectivoCobrado() {
        return cajaActual == null ? 0 : cajaService.efectivoCobrado(cajaActual);
    }

    public Caja getCajaActual() {
        return cajaActual;
    }
}