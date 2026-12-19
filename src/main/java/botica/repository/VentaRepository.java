package botica.repository;

import botica.util.Dinero;
import botica.exception.AccesoDatosException;
import botica.mapper.BoletaMapper;
import botica.mapper.DetalleBoletaMapper;
import botica.mapper.DetalleFacturaMapper;
import botica.mapper.DetalleVentaMapper;
import botica.mapper.FacturaMapper;
import botica.mapper.PagoMapper;
import botica.mapper.VentaMapper;
import botica.model.catalogo.DetalleMedicamento;
import botica.model.contrato.IVendedor;
import botica.model.persona.Cliente;
import botica.model.persona.Quimico;
import botica.model.receta.Receta;
import botica.model.venta.Boleta;
import botica.model.venta.Comprobante;
import botica.model.venta.DetalleBoleta;
import botica.model.venta.DetalleFactura;
import botica.model.venta.DetalleVenta;
import botica.model.venta.Factura;
import botica.model.venta.MetodoPago;
import botica.model.venta.MotivoAnulacion;
import botica.model.venta.Pago;
import botica.model.venta.Venta;
import botica.tipo.EstadoVenta;
import botica.tipo.TipoMovimiento;
import botica.model.reporte.VentaResumen;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.ArrayList;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;

public class VentaRepository {
    private EmpleadoRepository empleadoRepository = new EmpleadoRepository();
    private ClienteRepository clienteRepository = new ClienteRepository();
    private RecetaRepository recetaRepository = new RecetaRepository();
    private MotivoAnulacionRepository motivoRepository = new MotivoAnulacionRepository();
    private KardexRepository kardexRepository = new KardexRepository();
    private LoteRepository loteRepository = new LoteRepository();
    private MetodoPagoRepository metodoPagoRepository = new MetodoPagoRepository();

    // GUARDAR: venta, detalles, stock, pagos y comprobante, todo junto
    public void guardar(Venta venta) {
        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try {
                insertarVenta(con, venta);
                insertarDetalles(con, venta);
                registrarSalidasKardex(con, venta);
                insertarPagos(con, venta);
                insertarComprobante(con, venta);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al guardar la venta", e);
        }
    }

    private void insertarVenta(Connection con, Venta venta) throws SQLException {
        String sql = "INSERT INTO venta (fecha, total, estado, id_empleado, id_cliente, id_receta, "
                + "id_motivo, id_solicitante, id_autorizador, fecha_anulacion) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, Timestamp.valueOf(venta.getFecha()));
            ps.setBigDecimal(2, Dinero.de(venta.getTotal()).aBigDecimal());
            ps.setString(3, venta.getEstado().getEtiqueta());
            ps.setInt(4, venta.getVendedor().getId());
            ponerEntero(ps, 5, venta.getCliente() == null ? null : venta.getCliente().getId());
            ponerEntero(ps, 6, venta.getReceta() == null ? null : venta.getReceta().getIdReceta());
            ponerEntero(ps, 7, venta.getMotivo() == null ? null : venta.getMotivo().getIdMotivo());
            ponerEntero(ps, 8, venta.getSolicitante() == null ? null : venta.getSolicitante().getId());
            ponerEntero(ps, 9, venta.getAutorizador() == null ? null : venta.getAutorizador().getId());
            if (venta.getFechaAnulacion() == null) {
                ps.setNull(10, Types.TIMESTAMP);
            } else {
                ps.setTimestamp(10, Timestamp.valueOf(venta.getFechaAnulacion()));
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    venta.setIdVenta(keys.getInt(1));
                }
            }
        }
    }

    // El stock del lote ya se descontó en memoria; aquí se guarda ese nuevo valor
    private void insertarDetalles(Connection con, Venta venta) throws SQLException {
        String sql = "INSERT INTO detalle_venta (cantidad, precio_unitario, subtotal, id_venta, "
                + "id_detalle_medicamento) VALUES (?, ?, ?, ?, ?)";
        for (DetalleVenta d : venta.getDetalles()) {
            try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, d.getCantidad());
                ps.setBigDecimal(2, Dinero.de(d.getPrecioUnitario()).aBigDecimal());
                ps.setBigDecimal(3, Dinero.de(d.getSubtotal()).aBigDecimal());
                ps.setInt(4, venta.getIdVenta());
                ps.setInt(5, d.getLote().getIdDetalleMedicamento());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        d.setIdDetalleVenta(keys.getInt(1));
                    }
                }
            }
            loteRepository.actualizarStock(con, d.getLote());
        }
    }

    // Solo las ventas validadas sacan mercadería: una por cada lote vendido
    private void registrarSalidasKardex(Connection con, Venta venta) throws SQLException {
        if (venta.getEstado() != EstadoVenta.VALIDADA) {
            return;
        }
        for (DetalleVenta d : venta.getDetalles()) {
            kardexRepository.registrar(con, TipoMovimiento.SALIDA, d.getCantidad(),
                    d.getLote().getIdDetalleMedicamento(), venta.getIdVenta(),
                    venta.getVendedor().getId());
        }
    }

    private void insertarPagos(Connection con, Venta venta) throws SQLException {
        String sql = "INSERT INTO pago (monto, estado, referencia_pos, fecha, id_venta, id_metodo_pago) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        for (Pago p : venta.getPagos()) {
            try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setBigDecimal(1, Dinero.de(p.getMonto()).aBigDecimal());
                ps.setString(2, p.getEstado().getEtiqueta());
                ps.setString(3, p.getReferenciaPos());
                ps.setTimestamp(4, Timestamp.valueOf(p.getFecha()));
                ps.setInt(5, venta.getIdVenta());
                ps.setInt(6, p.getMetodoPago().getIdMetodoPago());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        p.setIdPago(keys.getInt(1));
                    }
                }
            }
        }
    }

    private void insertarComprobante(Connection con, Venta venta) throws SQLException {
        Comprobante c = venta.getComprobante();
        if (c instanceof Boleta) {
            insertarBoleta(con, venta, (Boleta) c);
        } else if (c instanceof Factura) {
            insertarFactura(con, venta, (Factura) c);
        }
    }

    private void insertarBoleta(Connection con, Venta venta, Boleta boleta) throws SQLException {
        String sql = "INSERT INTO boleta (serie, numero, fecha_emision, total, id_venta, anulada) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, boleta.getSerie());
            ps.setInt(2, boleta.getNumero());
            ps.setTimestamp(3, Timestamp.valueOf(boleta.getFechaEmision()));
            ps.setBigDecimal(4, Dinero.de(boleta.getTotal()).aBigDecimal());
            ps.setInt(5, venta.getIdVenta());
            ps.setBoolean(6, boleta.isAnulada());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    boleta.setId(keys.getInt(1));
                }
            }
        }
        String sqlDetalle = "INSERT INTO detalle_boleta (descripcion, cantidad, precio_unitario, subtotal, id_boleta) "
                + "VALUES (?, ?, ?, ?, ?)";
        for (DetalleBoleta d : boleta.getDetalles()) {
            try (PreparedStatement ps = con.prepareStatement(sqlDetalle, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, d.getDescripcion());
                ps.setInt(2, d.getCantidad());
                ps.setBigDecimal(3, Dinero.de(d.getPrecioUnitario()).aBigDecimal());
                ps.setBigDecimal(4, Dinero.de(d.getSubtotal()).aBigDecimal());
                ps.setInt(5, boleta.getId());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        d.setIdDetalleBoleta(keys.getInt(1));
                    }
                }
            }
        }
    }

    private void insertarFactura(Connection con, Venta venta, Factura factura) throws SQLException {
        String sql = "INSERT INTO factura (serie, numero, fecha_emision, total, anulada, id_venta) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, factura.getSerie());
            ps.setInt(2, factura.getNumero());
            ps.setTimestamp(3, Timestamp.valueOf(factura.getFechaEmision()));
            ps.setBigDecimal(4, Dinero.de(factura.getTotal()).aBigDecimal());
            ps.setBoolean(5, factura.isAnulada());
            ps.setInt(6, venta.getIdVenta());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    factura.setId(keys.getInt(1));
                }
            }
        }
        String sqlDetalle = "INSERT INTO detalle_factura (descripcion, cantidad, precio_unitario, subtotal, id_factura) "
                + "VALUES (?, ?, ?, ?, ?)";
        for (DetalleFactura d : factura.getDetalles()) {
            try (PreparedStatement ps = con.prepareStatement(sqlDetalle, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, d.getDescripcion());
                ps.setInt(2, d.getCantidad());
                ps.setBigDecimal(3, Dinero.de(d.getPrecioUnitario()).aBigDecimal());
                ps.setBigDecimal(4, Dinero.de(d.getSubtotal()).aBigDecimal());
                ps.setInt(5, factura.getId());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        d.setIdDetalleFactura(keys.getInt(1));
                    }
                }
            }
        }
    }

    // BUSCAR: arma la venta con todo lo que tiene
    public Venta buscarPorId(int id) {
        String sql = "SELECT * FROM venta WHERE id_venta = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Venta venta = armar(rs);
                cargarDetalles(con, venta);
                cargarPagos(con, venta);
                cargarComprobante(con, venta);
                return venta;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar la venta", e);
        }
    }

    private Venta armar(ResultSet rs) throws SQLException {
        IVendedor vendedor = empleadoRepository.buscarVendedorPorId(rs.getInt("id_empleado"));

        Integer idCliente = enteroONull(rs, "id_cliente");
        Cliente cliente = idCliente == null ? null : clienteRepository.buscarPorId(idCliente);

        Integer idReceta = enteroONull(rs, "id_receta");
        Receta receta = idReceta == null ? null : recetaRepository.buscarPorId(idReceta);

        Integer idMotivo = enteroONull(rs, "id_motivo");
        MotivoAnulacion motivo = idMotivo == null ? null : motivoRepository.buscarPorId(idMotivo);

        Integer idSolicitante = enteroONull(rs, "id_solicitante");
        IVendedor solicitante = idSolicitante == null ? null
                : empleadoRepository.buscarVendedorPorId(idSolicitante);

        Integer idAutorizador = enteroONull(rs, "id_autorizador");
        IVendedor autorizador = idAutorizador == null ? null
                : empleadoRepository.buscarVendedorPorId(idAutorizador);

        return VentaMapper.mapear(rs, vendedor, cliente, receta, motivo, solicitante, autorizador);
    }

    private void cargarDetalles(Connection con, Venta venta) throws SQLException {
        String sql = "SELECT * FROM detalle_venta WHERE id_venta = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, venta.getIdVenta());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetalleMedicamento lote = loteRepository.buscarPorId(rs.getInt("id_detalle_medicamento"));
                    // Se agrega directo a la lista para no recalcular el total guardado
                    venta.getDetalles().add(DetalleVentaMapper.mapear(rs, lote));
                }
            }
        }
    }

    private void cargarPagos(Connection con, Venta venta) throws SQLException {
        String sql = "SELECT * FROM pago WHERE id_venta = ? ORDER BY fecha";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, venta.getIdVenta());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MetodoPago metodo = metodoPagoRepository.buscarPorId(rs.getInt("id_metodo_pago"));
                    venta.agregarPago(PagoMapper.mapear(rs, metodo));
                }
            }
        }
    }

    private void cargarComprobante(Connection con, Venta venta) throws SQLException {
        String sqlBoleta = "SELECT * FROM boleta WHERE id_venta = ?";
        try (PreparedStatement ps = con.prepareStatement(sqlBoleta)) {
            ps.setInt(1, venta.getIdVenta());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Boleta boleta = BoletaMapper.mapear(rs);
                    cargarDetallesBoleta(con, boleta);
                    venta.setComprobante(boleta);
                    return;
                }
            }
        }
        String sqlFactura = "SELECT * FROM factura WHERE id_venta = ?";
        try (PreparedStatement ps = con.prepareStatement(sqlFactura)) {
            ps.setInt(1, venta.getIdVenta());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Factura factura = FacturaMapper.mapear(rs);
                    cargarDetallesFactura(con, factura);
                    venta.setComprobante(factura);
                }
            }
        }
    }

    private void cargarDetallesBoleta(Connection con, Boleta boleta) throws SQLException {
        String sql = "SELECT * FROM detalle_boleta WHERE id_boleta = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, boleta.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    boleta.agregarDetalle(DetalleBoletaMapper.mapear(rs));
                }
            }
        }
    }

    private void cargarDetallesFactura(Connection con, Factura factura) throws SQLException {
        String sql = "SELECT * FROM detalle_factura WHERE id_factura = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, factura.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    factura.agregarDetalle(DetalleFacturaMapper.mapear(rs));
                }
            }
        }
    }

    // ANULAR: guarda el estado, los pagos, el stock y el comprobante
    public void anular(Venta venta) {
        String sqlVenta = "UPDATE venta SET estado = ?, id_motivo = ?, id_solicitante = ?, "
                + "id_autorizador = ?, fecha_anulacion = ? WHERE id_venta = ?";
        String sqlPago = "UPDATE pago SET estado = ? WHERE id_pago = ?";
        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(sqlVenta)) {
                    ps.setString(1, venta.getEstado().getEtiqueta());
                    ponerEntero(ps, 2, venta.getMotivo() == null ? null : venta.getMotivo().getIdMotivo());
                    ponerEntero(ps, 3, venta.getSolicitante() == null ? null : venta.getSolicitante().getId());
                    ponerEntero(ps, 4, venta.getAutorizador() == null ? null : venta.getAutorizador().getId());
                    if (venta.getFechaAnulacion() == null) {
                        ps.setNull(5, Types.TIMESTAMP);
                    } else {
                        ps.setTimestamp(5, Timestamp.valueOf(venta.getFechaAnulacion()));
                    }
                    ps.setInt(6, venta.getIdVenta());
                    ps.executeUpdate();
                }
                for (Pago p : venta.getPagos()) {
                    try (PreparedStatement ps = con.prepareStatement(sqlPago)) {
                        ps.setString(1, p.getEstado().getEtiqueta());
                        ps.setInt(2, p.getIdPago());
                        ps.executeUpdate();
                    }
                }
                for (DetalleVenta d : venta.getDetalles()) {
                    loteRepository.actualizarStock(con, d.getLote());
                    // El stock vuelve al lote: se anota como Entrada de esa venta
                    kardexRepository.registrar(con, TipoMovimiento.ENTRADA, d.getCantidad(),
                            d.getLote().getIdDetalleMedicamento(), venta.getIdVenta(),
                            venta.getSolicitante().getId());
                }
                marcarComprobanteAnulado(con, venta);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al anular la venta", e);
        }
    }

    private void marcarComprobanteAnulado(Connection con, Venta venta) throws SQLException {
        Comprobante c = venta.getComprobante();
        String sql;
        if (c instanceof Boleta) {
            sql = "UPDATE boleta SET anulada = ? WHERE id_venta = ?";
        } else if (c instanceof Factura) {
            sql = "UPDATE factura SET anulada = ? WHERE id_venta = ?";
        } else {
            return;
        }
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBoolean(1, c.isAnulada());
            ps.setInt(2, venta.getIdVenta());
            ps.executeUpdate();
        }
    }

    // NUMERACIÓN: el siguiente número de una serie (B001, F001...)
    // "Anular o Corregir Venta": ventas emitidas y anuladas, la más reciente primero
    public List<VentaResumen> listarResumen() {
        String sql = "SELECT v.id_venta, v.fecha, v.estado, v.total, "
                + "CONCAT(e.nombre, ' ', e.apellido) AS empleado, "
                + "TRIM(CONCAT(c.nombre, ' ', COALESCE(c.apellido, ''))) AS cliente, "
                + "td.nombre AS tipo_doc, c.nro_documento, "
                + "b.serie AS b_serie, b.numero AS b_numero, f.serie AS f_serie, f.numero AS f_numero, "
                + "(SELECT mp.nombre FROM pago p JOIN metodo_pago mp ON mp.id_metodo_pago = p.id_metodo_pago "
                + " WHERE p.id_venta = v.id_venta AND p.estado <> 'Rechazado' ORDER BY p.id_pago LIMIT 1) AS tipo_pago "
                + "FROM venta v "
                + "JOIN empleado e ON e.id_empleado = v.id_empleado "
                + "LEFT JOIN cliente c ON c.id_cliente = v.id_cliente "
                + "LEFT JOIN tipo_documento td ON td.id_tipo_documento = c.id_tipo_documento "
                + "LEFT JOIN boleta b ON b.id_venta = v.id_venta "
                + "LEFT JOIN factura f ON f.id_venta = v.id_venta "
                + "WHERE v.estado IN ('Validada', 'Anulada') "
                + "ORDER BY v.id_venta DESC";
        List<VentaResumen> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String comp = "-";
                if (rs.getString("f_serie") != null) {
                    comp = String.format("%s-%06d", rs.getString("f_serie"), rs.getInt("f_numero"));
                } else if (rs.getString("b_serie") != null) {
                    comp = String.format("%s-%06d", rs.getString("b_serie"), rs.getInt("b_numero"));
                }
                String cliente = rs.getString("cliente");
                String doc = rs.getString("nro_documento") == null ? null
                        : rs.getString("tipo_doc").toUpperCase() + ": " + rs.getString("nro_documento");
                Timestamp ts = rs.getTimestamp("fecha");
                lista.add(new VentaResumen(rs.getInt("id_venta"), ts == null ? null : ts.toLocalDateTime(),
                        rs.getString("estado"), Dinero.de(rs.getBigDecimal("total")).aDouble(), comp,
                        cliente == null || cliente.isBlank() ? null : cliente, doc,
                        rs.getString("empleado"), rs.getString("tipo_pago")));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al listar las ventas", e);
        }
        return lista;
    }

    // Número que tendrá la próxima venta (solo para mostrarlo en la pantalla de Pago)
    public int siguienteIdVenta() {
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement("SELECT COALESCE(MAX(id_venta), 0) + 1 FROM venta");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al leer el número de venta", e);
        }
    }

    public int siguienteNumeroBoleta(String serie) {
        return siguienteNumero("SELECT COALESCE(MAX(numero), 0) + 1 FROM boleta WHERE serie = ?", serie);
    }

    public int siguienteNumeroFactura(String serie) {
        return siguienteNumero("SELECT COALESCE(MAX(numero), 0) + 1 FROM factura WHERE serie = ?", serie);
    }

    private int siguienteNumero(String sql, String serie) {
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, serie);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al calcular el número del comprobante", e);
        }
    }

    // Ayudas para columnas que pueden ser NULL
    private void ponerEntero(PreparedStatement ps, int posicion, Integer valor) throws SQLException {
        if (valor == null) {
            ps.setNull(posicion, Types.INTEGER);
        } else {
            ps.setInt(posicion, valor);
        }
    }

    private Integer enteroONull(ResultSet rs, String columna) throws SQLException {
        int valor = rs.getInt(columna);
        return rs.wasNull() ? null : valor;
    }
}