package service;

import dao.CitaDAO;
import model.*;
import model.enums.EstadoCita;
import java.time.*;
import java.sql.SQLException;
import java.util.*;

/**
 * Coordina reservas, cambios de estado y acceso a la agenda según el rol.
 */
public class CitaService {

    private final CitaDAO dao = new CitaDAO();

    public List<CitaDAO.Fila> listar(LocalDate fecha, String barbero) throws SQLException {
        var usuario = util.SessionManager.actual();
        if (usuario == null || !usuario.activo()) {
            throw new SecurityException("Inicie sesión.");
        }
        if (usuario.rol() != model.enums.RolUsuario.ADMINISTRADOR) {
            if (usuario.barbero() == null) {
                throw new SecurityException("Barbero no asociado.");
            }
            barbero = usuario.barbero();
        }
        return dao.listar(fecha, barbero);
    }

    public void agendar(Cliente cliente, Barbero barbero, LocalDate fecha, LocalTime hora, List<ItemServicio> items) throws SQLException {
        util.SessionManager.exigirAdmin();
        if (LocalDateTime.of(fecha, hora).isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Fecha u hora pasada.");
        }
        dao.guardar(new Cita(UUID.randomUUID().toString(), cliente, barbero, fecha, hora, items.stream().map(DetalleCita::new).toList()));
    }

    public void cancelar(String id, String motivo) throws SQLException {
        util.SessionManager.exigirAdmin();
        dao.cambiarEstado(id, EstadoCita.CANCELADA, motivo);
    }

    public void inasistencia(String id) throws SQLException {
        util.SessionManager.exigirAdmin();
        dao.cambiarEstado(id, EstadoCita.INASISTENCIA, null);
    }

    public void reprogramar(CitaDAO.Fila fila, LocalDate fecha, LocalTime hora) throws SQLException {
        util.SessionManager.exigirAdmin();
        dao.reprogramar(fila, fecha, hora);
    }
}
