package botica;

import botica.controller.CajaController;
import botica.controller.CatalogoController;
import botica.controller.ClienteController;
import botica.controller.ComprobanteController;
import botica.controller.LibroControlController;
import botica.controller.ProveedorController;
import botica.controller.DerivacionController;
import botica.controller.RecepcionController;
import botica.controller.ReporteEnviosController;
import botica.controller.ReposicionController;
import botica.controller.SesionController;
import botica.controller.SustitutoController;
import botica.controller.VentaController;
import botica.repository.CajaRepository;
import botica.repository.ClienteRepository;
import botica.repository.ComprobanteRepository;
import botica.repository.EmpleadoRepository;
import botica.repository.LoteRepository;
import botica.repository.MedicamentoRepository;
import botica.repository.MetodoPagoRepository;
import botica.repository.MotivoAnulacionRepository;
import botica.repository.RecetaConsultaRepository;
import botica.repository.ReporteRepository;
import botica.repository.SustitutoRepository;
import botica.repository.TipoDocumentoRepository;
import botica.repository.VentaRepository;
import botica.service.LibroControlService;
import botica.service.ProveedorService;
import botica.service.RecepcionService;
import botica.service.ReposicionService;
import botica.service.CajaService;
import botica.service.CatalogoService;
import botica.service.ClienteService;
import botica.service.ComprobanteService;
import botica.service.EmpleadoService;
import botica.service.SustitutoService;
import botica.service.VentaService;

/** Arma una sola vez los repositorios, services y controllers que usan las pantallas. */
public final class Contexto {
    // Repositorios
    private static final EmpleadoRepository EMPLEADO_REPOSITORY = new EmpleadoRepository();
    private static final LoteRepository LOTE_REPOSITORY = new LoteRepository();

    // Services
    private static final EmpleadoService EMPLEADO_SERVICE = new EmpleadoService(EMPLEADO_REPOSITORY);
    private static final CajaService CAJA_SERVICE =
            new CajaService(new CajaRepository(EMPLEADO_REPOSITORY), new ReporteRepository());

    // Controllers
    private static final SesionController SESION = new SesionController(EMPLEADO_SERVICE);

    private static final CatalogoController CATALOGO = new CatalogoController(
            new CatalogoService(new MedicamentoRepository(), LOTE_REPOSITORY,
                    new MetodoPagoRepository(), new MotivoAnulacionRepository()));

    private static final VentaController VENTA = new VentaController(
            new VentaService(new VentaRepository(), LOTE_REPOSITORY, EMPLEADO_SERVICE,
                    CAJA_SERVICE, new RecetaConsultaRepository()),
            SESION);

    private static final CajaController CAJA = new CajaController(CAJA_SERVICE);

    private static final ClienteController CLIENTE = new ClienteController(
            new ClienteService(new ClienteRepository(), new TipoDocumentoRepository()));

    private static final ComprobanteController COMPROBANTE = new ComprobanteController(
            new ComprobanteService(new ComprobanteRepository()));

    private static final SustitutoController SUSTITUTO = new SustitutoController(
            new SustitutoService(new SustitutoRepository()));

    private static final ReposicionController REPOSICION =
            new ReposicionController(new ReposicionService(new ReporteRepository(),
                    new botica.repository.SolicitudReposicionRepository(),
                    new botica.repository.ReporteDiarioRepository()));

    private static final RecepcionController RECEPCION = new RecepcionController(
            new RecepcionService(new botica.repository.RecepcionRepository()), SESION);

    private static final ReporteEnviosController REPORTES =
            new ReporteEnviosController(new botica.repository.ReporteEnviosRepository());

    private static final LibroControlController LIBRO_CONTROL = new LibroControlController(
            new LibroControlService(new botica.repository.LibroControlRepository()), SESION);

    private static final ProveedorController PROVEEDORES = new ProveedorController(
            new ProveedorService(new botica.repository.ProveedorRepository()), SESION);

    private static final DerivacionController DERIVACION = new DerivacionController(
            new botica.service.DerivacionService(new botica.repository.DerivacionRepository(), LOTE_REPOSITORY,
                    new MedicamentoRepository(), new ClienteRepository(),
                    new botica.service.RecetaService(new botica.repository.RecetaRepository())),
            SESION);

    private static final botica.controller.InventarioController INVENTARIO = new botica.controller.InventarioController(
            new botica.service.InventarioService(new botica.repository.InventarioRepository()), SESION);

    private static final botica.controller.RecetaConsultaController RECETAS = new botica.controller.RecetaConsultaController(
            new botica.service.RecetaConsultaService(new RecetaConsultaRepository()), SESION);

    private static final botica.controller.RecetaController RECETA = new botica.controller.RecetaController(
            new botica.service.RecetaService(new botica.repository.RecetaRepository()));

    private Contexto() {
    }

    public static SesionController sesion() { return SESION; }

    public static CatalogoController catalogo() { return CATALOGO; }

    public static VentaController venta() { return VENTA; }

    public static CajaController caja() { return CAJA; }

    public static ClienteController cliente() { return CLIENTE; }

    public static ComprobanteController comprobante() { return COMPROBANTE; }

    public static SustitutoController sustituto() { return SUSTITUTO; }

    public static ReposicionController reposicion() { return REPOSICION; }

    public static RecepcionController recepcion() { return RECEPCION; }

    public static ProveedorController proveedores() { return PROVEEDORES; }

    public static ReporteEnviosController reportes() { return REPORTES; }

    public static LibroControlController libroControl() { return LIBRO_CONTROL; }

    public static DerivacionController derivacion() { return DERIVACION; }

    public static botica.controller.InventarioController inventario() { return INVENTARIO; }

    public static botica.controller.RecetaConsultaController recetas() { return RECETAS; }

    public static botica.controller.RecetaController receta() { return RECETA; }
}
