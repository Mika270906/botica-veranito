package botica.repository;

import botica.exception.AccesoDatosException;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class AsistenciaRepository {

    public static class RegistroAsistencia {
        public final int idAsistencia;
        public final int idEmpleado;
        public final String empleado;
        public final String cargo;
        public final LocalDate fecha;
        public final LocalTime horaEntrada;
        public final LocalTime horaSalida;
        public final String estado;

        public RegistroAsistencia(int idAsistencia, int idEmpleado, String empleado, String cargo,
                                  LocalDate fecha, LocalTime horaEntrada, LocalTime horaSalida, String estado) {
            this.idAsistencia = idAsistencia;
            this.idEmpleado = idEmpleado;
            this.empleado = empleado;
            this.cargo = cargo;
            this.fecha = fecha;
            this.horaEntrada = horaEntrada;
            this.horaSalida = horaSalida;
            this.estado = estado;
        }
    }

    public RegistroAsistencia buscarHoy(int idEmpleado) {
        String sql = "SELECT a.*, CONCAT(e.nombre, ' ', e.apellido) AS empleado, e.cargo "
                + "FROM asistencia a "
                + "JOIN empleado e ON e.id_empleado = a.id_empleado "
                + "WHERE a.id_empleado = ? AND a.fecha = CURDATE()";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idEmpleado);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al consultar la asistencia de hoy", e);
        }
    }

    public void marcarEntrada(int idEmpleado) {
        LocalTime ahora = LocalTime.now();
        boolean tardanza = (ahora.isAfter(LocalTime.of(8, 15)) && ahora.isBefore(LocalTime.of(13, 0)))
                || ahora.isAfter(LocalTime.of(14, 15));
        String estado = tardanza ? "Tardanza" : "Puntual";

        String sql = "INSERT INTO asistencia (id_empleado, fecha, hora_entrada, estado) VALUES (?, CURDATE(), CURTIME(), ?)";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idEmpleado);
            ps.setString(2, estado);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo registrar la entrada", e);
        }
    }

    public void marcarSalida(int idEmpleado) {
        String sql = "UPDATE asistencia SET hora_salida = CURTIME() WHERE id_empleado = ? AND fecha = CURDATE() AND hora_salida IS NULL";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idEmpleado);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo registrar la salida", e);
        }
    }

    public List<RegistroAsistencia> listarPorEmpleado(int idEmpleado) {
        String sql = "SELECT a.*, CONCAT(e.nombre, ' ', e.apellido) AS empleado, e.cargo "
                + "FROM asistencia a "
                + "JOIN empleado e ON e.id_empleado = a.id_empleado "
                + "WHERE a.id_empleado = ? "
                + "ORDER BY a.fecha DESC LIMIT 15";
        List<RegistroAsistencia> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idEmpleado);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al listar el historial de asistencia", e);
        }
        return lista;
    }

    public List<RegistroAsistencia> listarPorFecha(LocalDate fecha) {
        String sql = "SELECT a.*, CONCAT(e.nombre, ' ', e.apellido) AS empleado, e.cargo "
                + "FROM asistencia a "
                + "JOIN empleado e ON e.id_empleado = a.id_empleado "
                + "WHERE a.fecha = ? "
                + "ORDER BY a.hora_entrada ASC";
        List<RegistroAsistencia> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al listar la asistencia del personal", e);
        }
        return lista;
    }

    private RegistroAsistencia mapear(ResultSet rs) throws SQLException {
        Date f = rs.getDate("fecha");
        Time ent = rs.getTime("hora_entrada");
        Time sal = rs.getTime("hora_salida");
        return new RegistroAsistencia(
                rs.getInt("id_asistencia"),
                rs.getInt("id_empleado"),
                rs.getString("empleado"),
                rs.getString("cargo"),
                f != null ? f.toLocalDate() : LocalDate.now(),
                ent != null ? ent.toLocalTime() : null,
                sal != null ? sal.toLocalTime() : null,
                rs.getString("estado")
        );
    }
}