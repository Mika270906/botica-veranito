package botica.repository;

import botica.util.Dinero;
import botica.exception.AccesoDatosException;
import botica.mapper.CajaMapper;
import botica.model.contrato.IVendedor;
import botica.model.venta.Caja;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;

public class CajaRepository {

    private final EmpleadoRepository empleadoRepository;

    public CajaRepository(EmpleadoRepository empleadoRepository) {
        this.empleadoRepository = empleadoRepository;
    }

    public void guardarApertura(Caja caja) {
        String sql = "INSERT INTO caja (id_empleado, fecha_apertura, efectivo_inicial, estado) "
                   + "VALUES (?, ?, ?, 'Abierta')";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, caja.getVendedor().getId());
            ps.setTimestamp(2, Timestamp.valueOf(caja.getFechaApertura()));
            ps.setBigDecimal(3, Dinero.de(caja.getEfectivoInicial()).aBigDecimal());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    caja.setIdCaja(claves.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo abrir la caja", e);
        }
    }

    // Devuelve la caja abierta del empleado, o null si no tiene
    public Caja buscarAbiertaDe(int idEmpleado) {
        String sql = "SELECT * FROM caja WHERE id_empleado = ? AND estado = 'Abierta'";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idEmpleado);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    IVendedor vendedor = empleadoRepository.buscarVendedorPorId(idEmpleado);
                    return CajaMapper.mapear(rs, vendedor);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo buscar la caja abierta", e);
        }
    }

    public void guardarCierre(Caja caja) {
        String sql = "UPDATE caja SET fecha_cierre = ?, efectivo_declarado = ?, "
                   + "efectivo_esperado = ?, diferencia = ?, observacion = ?, estado = 'Cerrada' "
                   + "WHERE id_caja = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(caja.getFechaCierre()));
            ps.setBigDecimal(2, Dinero.de(caja.getEfectivoDeclarado()).aBigDecimal());
            ps.setBigDecimal(3, Dinero.de(caja.getEfectivoEsperado()).aBigDecimal());
            ps.setBigDecimal(4, Dinero.de(caja.getDiferencia()).aBigDecimal());
            ps.setString(5, caja.getObservacion());
            ps.setInt(6, caja.getIdCaja());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo cerrar la caja", e);
        }
    }

    // Suma de los cobros en efectivo aprobados de ventas validadas de esa caja
    public double efectivoCobrado(int idCaja) {
        String sql = "SELECT COALESCE(SUM(p.monto), 0) "
                   + "FROM pago p "
                   + "JOIN venta v ON v.id_venta = p.id_venta "
                   + "JOIN metodo_pago m ON m.id_metodo_pago = p.id_metodo_pago "
                   + "WHERE v.id_caja = ? AND v.estado = 'Validada' "
                   + "AND p.estado = 'Aprobado' AND m.nombre = 'Efectivo'";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idCaja);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return Dinero.de(rs.getBigDecimal(1)).aDouble();
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo calcular el efectivo cobrado", e);
        }
    }

    public int contarVentasPendientes(int idCaja) {
        String sql = "SELECT COUNT(*) FROM venta WHERE id_caja = ? AND estado = 'Pendiente'";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idCaja);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron contar las ventas pendientes", e);
        }
    }
        // Enlaza con esta caja las ventas del tecnico hechas desde que la abrio
    public void vincularVentasDelTurno(Caja caja) {
        String sql = "UPDATE venta SET id_caja = ? "
                   + "WHERE id_empleado = ? AND id_caja IS NULL AND fecha >= ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, caja.getIdCaja());
            ps.setInt(2, caja.getVendedor().getId());
            ps.setTimestamp(3, Timestamp.valueOf(caja.getFechaApertura()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron enlazar las ventas con la caja", e);
        }
    }
}