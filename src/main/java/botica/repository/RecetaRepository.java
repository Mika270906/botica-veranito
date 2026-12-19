package botica.repository;

import botica.exception.AccesoDatosException;
import botica.mapper.DetalleRecetaMapper;
import botica.mapper.RecetaMapper;
import botica.model.catalogo.Medicamento;
import botica.model.persona.Cliente;
import botica.model.persona.Quimico;
import botica.model.receta.DetalleReceta;
import botica.model.receta.Receta;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class RecetaRepository {
    private ClienteRepository clienteRepository = new ClienteRepository();
    private EmpleadoRepository empleadoRepository = new EmpleadoRepository();
    private MedicamentoRepository medicamentoRepository = new MedicamentoRepository();

    public Receta buscarPorId(int id) {
        String sql = "SELECT * FROM receta WHERE id_receta = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Cliente cliente = clienteRepository.buscarPorId(rs.getInt("id_cliente"));
                Quimico quimico = empleadoRepository.buscarQuimicoPorId(rs.getInt("id_empleado"));
                Receta receta = RecetaMapper.mapear(rs, cliente, quimico);
                cargarDetalles(con, receta);
                return receta;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar la receta", e);
        }
    }

    private void cargarDetalles(Connection con, Receta receta) throws SQLException {
        String sql = "SELECT * FROM detalle_receta WHERE id_receta = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, receta.getIdReceta());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Medicamento m = medicamentoRepository.buscarPorId(rs.getInt("id_medicamento"));
                    receta.agregarDetalle(DetalleRecetaMapper.mapear(rs, m));
                }
            }
        }
    }

    // Guarda la receta y sus detalles juntos: o se guarda todo, o no se guarda nada
    public void guardar(Receta receta) {
        String sqlReceta = "INSERT INTO receta (nombre_medico, nro_colegiatura_medico, fecha_emision, "
                + "firma_sello, id_cliente, id_empleado) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlDetalle = "INSERT INTO detalle_receta (cantidad, indicaciones, id_receta, id_medicamento) "
                + "VALUES (?, ?, ?, ?)";
        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(sqlReceta, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, receta.getNombreMedico());
                    ps.setString(2, receta.getNroColegiaturaMedico());
                    ps.setDate(3, Date.valueOf(receta.getFechaEmision()));
                    ps.setBoolean(4, receta.isFirmaSello());
                    ps.setInt(5, receta.getCliente().getId());
                    ps.setInt(6, receta.getQuimico().getId());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            receta.setIdReceta(keys.getInt(1));
                        }
                    }
                }
                for (DetalleReceta d : receta.getDetalles()) {
                    try (PreparedStatement ps = con.prepareStatement(sqlDetalle, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setInt(1, d.getCantidad());
                        ps.setString(2, d.getIndicaciones());
                        ps.setInt(3, receta.getIdReceta());
                        ps.setInt(4, d.getMedicamento().getIdMedicamento());
                        ps.executeUpdate();
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (keys.next()) {
                                d.setIdDetalleReceta(keys.getInt(1));
                            }
                        }
                    }
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al guardar la receta", e);
        }
    }
}