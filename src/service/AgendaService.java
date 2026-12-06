package service;

import dao.CitaDAO;
import model.Barbero;
import model.enums.EstadoCita;
import java.time.*;
import java.util.*;
import java.sql.SQLException;

/**
 * Calcula horarios disponibles a partir de la jornada y citas existentes.
 */
public class AgendaService {

    public List<LocalTime> disponibles(Barbero b, LocalDate fecha, int minutos) throws SQLException {
        util.SessionManager.exigirAdmin();
        List<CitaDAO.Fila> citas = new CitaDAO().listar(fecha, b.getCodigo());
        List<LocalTime> horas = new ArrayList<>();
        if (minutos <= 0 || fecha.isBefore(LocalDate.now())) {
            return horas;
        }
        // Genera intervalos de 15 minutos y descarta los que se solapan con citas existentes.
        for (int paso = 0; paso < Duration.between(b.getHoraInicio(), b.getHoraFin()).toMinutes(); paso += 15) {
            LocalTime h = b.getHoraInicio().plusMinutes(paso);
            if (!b.admiteHorario(h, minutos) || LocalDateTime.of(fecha, h).isBefore(LocalDateTime.now())) {
                continue;
            }
            LocalTime fin = h.plusMinutes(minutos);
            if (citas.stream().noneMatch(c -> (c.estado() == EstadoCita.PENDIENTE || c.estado() == EstadoCita.ATENDIDA) && h.isBefore(c.fin()) && c.inicio().isBefore(fin))) {
                horas.add(h);
            }
        }
        return horas;
    }
}
