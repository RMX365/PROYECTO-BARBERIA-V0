package service;

import dao.ReporteDAO;
import model.Reporte;
import java.time.LocalDate;
import java.sql.SQLException;
import java.util.List;
import util.SessionManager;

/**
 * Autoriza y delega consultas de reportes.
 */
public class ReporteService {

    private final ReporteDAO dao = new ReporteDAO();

    private void validar(LocalDate i, LocalDate f) {
        SessionManager.exigirAdmin();
        if (i == null || f == null || f.isBefore(i)) {
            throw new IllegalArgumentException("Rango de fechas inválido.");
        }
    }

    public List<Reporte.Ingreso> ingresos(LocalDate i, LocalDate f, boolean mensual) throws SQLException {
        validar(i, f);
        return dao.ingresos(i, f, mensual);
    }

    public List<Reporte.Servicio> servicios(LocalDate i, LocalDate f) throws SQLException {
        validar(i, f);
        return dao.servicios(i, f);
    }
}
