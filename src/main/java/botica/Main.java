package botica;

import botica.controller.CajaController;
import botica.controller.CatalogoController;
import botica.controller.ClienteController;
import botica.controller.ComprobanteController;
import botica.controller.InventarioController;
import botica.controller.LibroControlController;
import botica.controller.RecetaConsultaController;
import botica.controller.RecetaController;
import botica.controller.SesionController;
import botica.controller.SustitutoController;
import botica.controller.VentaController;
import botica.model.reporte.ReporteCierre;
import botica.repository.CajaRepository;
import botica.repository.ClienteRepository;
import botica.repository.ComprobanteRepository;
import botica.repository.EmpleadoRepository;
import botica.repository.InventarioRepository;
import botica.repository.LibroControlRepository;
import botica.repository.LoteRepository;
import botica.repository.MedicamentoRepository;
import botica.repository.MetodoPagoRepository;
import botica.repository.MotivoAnulacionRepository;
import botica.repository.RecetaConsultaRepository;
import botica.repository.RecetaRepository;
import botica.repository.ReporteRepository;
import botica.repository.SustitutoRepository;
import botica.repository.TipoDocumentoRepository;
import botica.repository.VentaRepository;
import botica.service.CajaService;
import botica.service.CatalogoService;
import botica.service.ClienteService;
import botica.service.ComprobanteService;
import botica.service.EmpleadoService;
import botica.service.InventarioService;
import botica.service.LibroControlService;
import botica.service.RecetaConsultaService;
import botica.service.RecetaService;
import botica.service.SustitutoService;
import botica.service.VentaService;
import botica.util.Conexion;
import java.sql.Connection;
import java.time.LocalDate;

public class Main {
    public static void main(String[] args) {
        // 1. Repositories (hablan con MySQL)
        EmpleadoRepository empleadoRepository = new EmpleadoRepository();
        ClienteRepository clienteRepository = new ClienteRepository();
        TipoDocumentoRepository tipoDocumentoRepository = new TipoDocumentoRepository();
        MedicamentoRepository medicamentoRepository = new MedicamentoRepository();
        LoteRepository loteRepository = new LoteRepository();
        MetodoPagoRepository metodoPagoRepository = new MetodoPagoRepository();
        MotivoAnulacionRepository motivoAnulacionRepository = new MotivoAnulacionRepository();
        RecetaRepository recetaRepository = new RecetaRepository();
        VentaRepository ventaRepository = new VentaRepository();
        CajaRepository cajaRepository = new CajaRepository(empleadoRepository);
        ReporteRepository reporteRepository = new ReporteRepository();
        SustitutoRepository sustitutoRepository = new SustitutoRepository();
        LibroControlRepository libroControlRepository = new LibroControlRepository();
        InventarioRepository inventarioRepository = new InventarioRepository();
        RecetaConsultaRepository recetaConsultaRepository = new RecetaConsultaRepository();
        ComprobanteRepository comprobanteRepository = new ComprobanteRepository();

        // 2. Services (las reglas de la botica)
        EmpleadoService empleadoService = new EmpleadoService(empleadoRepository);
        ClienteService clienteService = new ClienteService(clienteRepository, tipoDocumentoRepository);
        CatalogoService catalogoService = new CatalogoService(medicamentoRepository, loteRepository,
                metodoPagoRepository, motivoAnulacionRepository);
        RecetaService recetaService = new RecetaService(recetaRepository);
        CajaService cajaService = new CajaService(cajaRepository, reporteRepository);
        VentaService ventaService = new VentaService(ventaRepository, loteRepository, empleadoService,
                cajaService, recetaConsultaRepository);
        SustitutoService sustitutoService = new SustitutoService(sustitutoRepository);
        LibroControlService libroControlService = new LibroControlService(libroControlRepository);
        InventarioService inventarioService = new InventarioService(inventarioRepository);
        RecetaConsultaService recetaConsultaService = new RecetaConsultaService(recetaConsultaRepository);
        ComprobanteService comprobanteService = new ComprobanteService(comprobanteRepository);

        // 3. Controllers (coordinan la vista con los services)
        SesionController sesionController = new SesionController(empleadoService);
        CatalogoController catalogoController = new CatalogoController(catalogoService);
        ClienteController clienteController = new ClienteController(clienteService);
        RecetaController recetaController = new RecetaController(recetaService);
        VentaController ventaController = new VentaController(ventaService, sesionController);
        CajaController cajaController = new CajaController(cajaService);
        SustitutoController sustitutoController = new SustitutoController(sustitutoService);
        LibroControlController libroControlController = new LibroControlController(libroControlService, sesionController);
        InventarioController inventarioController = new InventarioController(inventarioService, sesionController);
        RecetaConsultaController recetaConsultaController = new RecetaConsultaController(recetaConsultaService, sesionController);
        ComprobanteController comprobanteController = new ComprobanteController(comprobanteService);

        // 4. Aquí se arrancará la vista, pasándole los controllers

        // Pruebas temporales: solo leen, no escriben nada
        try (Connection con = Conexion.obtener()) {
            System.out.println("Conexión exitosa a " + con.getCatalog());
        } catch (Exception e) {
            System.out.println("No se pudo conectar: " + e.getMessage());
        }

        ReporteCierre r = cajaService.generarReporteCierre();
        System.out.println("Vencidos: " + r.getVencidos().size());
        System.out.println("Por vencer: " + r.getPorVencer().size());
        System.out.println("A reponer: " + r.getAReponer().size());

        System.out.println("Sustitutos del medicamento 1: "
                + sustitutoController.buscarSustitutos(1).size());
        System.out.println("Registros del libro de control: "
                + libroControlController.consultar(LocalDate.of(2026, 1, 1), LocalDate.now()).size());

        System.out.println("---- Boleta de prueba ----");
        try {
            System.out.println(comprobanteController.generarTexto(1, 100));
        } catch (RuntimeException e) {
            System.out.println("No se pudo generar: " + e.getMessage());
        }
    }
}