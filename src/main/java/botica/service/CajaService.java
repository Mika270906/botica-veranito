package botica.service;

import botica.exception.DatosInvalidosException;
import botica.model.contrato.IVendedor;
import botica.model.reporte.LineaVencimiento;
import botica.model.reporte.ReporteCierre;
import botica.model.venta.Caja;
import botica.repository.CajaRepository;
import botica.repository.ReporteRepository;
import java.util.ArrayList;
import java.util.List;

public class CajaService {

    private static final int DIAS_ANTICIPACION_VENCIMIENTO = 90;

    private final CajaRepository cajaRepository;
    private final ReporteRepository reporteRepository;

    public CajaService(CajaRepository cajaRepository, ReporteRepository reporteRepository) {
        this.cajaRepository = cajaRepository;
        this.reporteRepository = reporteRepository;
    }

    // CU22: abrir caja
    public Caja abrirCaja(IVendedor vendedor, double efectivoInicial) {
        if (cajaRepository.buscarAbiertaDe(vendedor.getId()) != null) {
            throw new DatosInvalidosException("Ya tienes una caja abierta");
        }
        Caja caja = new Caja(vendedor, efectivoInicial);
        cajaRepository.guardarApertura(caja);
        return caja;
    }

    // CU23 y CU24: cerrar caja y calcular el descuadre
    public Caja cerrarCaja(Caja caja, double efectivoDeclarado, String observacion) {
        cajaRepository.vincularVentasDelTurno(caja);
        if (cajaRepository.contarVentasPendientes(caja.getIdCaja()) > 0) {
            throw new DatosInvalidosException("Hay ventas en proceso. Completalas o cancelalas antes de cerrar");
        }
        double cobrado = cajaRepository.efectivoCobrado(caja.getIdCaja());
        caja.cerrar(cobrado, efectivoDeclarado, observacion);
        cajaRepository.guardarCierre(caja);
        return caja;
    }

    // Sobrecarga: cierre sin observacion
    public Caja cerrarCaja(Caja caja, double efectivoDeclarado) {
        return cerrarCaja(caja, efectivoDeclarado, null);
    }

    // Ventas en efectivo del turno abierto (se muestra antes de cerrar)
    public double efectivoCobrado(Caja caja) {
        cajaRepository.vincularVentasDelTurno(caja);
        return cajaRepository.efectivoCobrado(caja.getIdCaja());
    }

    public Caja buscarCajaAbierta(IVendedor vendedor) {
        return cajaRepository.buscarAbiertaDe(vendedor.getId());
    }

    // CU21, CU18 y CU19: reporte que se muestra al cerrar caja
    public ReporteCierre generarReporteCierre() {
        List<LineaVencimiento> todos = reporteRepository.listarVencimientos(DIAS_ANTICIPACION_VENCIMIENTO);
        List<LineaVencimiento> vencidos = new ArrayList<>();
        List<LineaVencimiento> porVencer = new ArrayList<>();
        for (LineaVencimiento linea : todos) {
            if (linea.getDiasRestantes() < 0) {
                vencidos.add(linea);
            } else {
                porVencer.add(linea);
            }
        }
        return new ReporteCierre(vencidos, porVencer, reporteRepository.listarStockMinimo());
    }
}