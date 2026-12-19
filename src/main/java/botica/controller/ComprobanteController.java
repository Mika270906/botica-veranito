package botica.controller;

import botica.service.ComprobanteService;

public class ComprobanteController {

    private final ComprobanteService comprobanteService;

    public ComprobanteController(ComprobanteService comprobanteService) {
        this.comprobanteService = comprobanteService;
    }

    public String generarTexto(int idVenta) {
        return comprobanteService.generarTexto(idVenta);
    }

    public String generarTexto(int idVenta, double pagoCon) {
        return comprobanteService.generarTexto(idVenta, pagoCon);
    }

    public botica.model.reporte.DatosComprobante datos(int idVenta) {
        return comprobanteService.datos(idVenta);
    }
}
