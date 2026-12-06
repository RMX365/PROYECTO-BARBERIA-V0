package service;

import dao.CierreCajaDAO;
import model.CierreCaja;
import util.SessionManager;
import java.sql.SQLException;
import java.time.LocalDate;

/**
 * Autoriza consultas y cierres de caja.
 */
public class CajaService {

    private final CierreCajaDAO dao = new CierreCajaDAO();

    private void validar(LocalDate f) {
        SessionManager.exigirAdmin();
        if (f == null || f.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Seleccione una fecha válida.");
        }
    }

    public CierreCaja consultar(LocalDate f) throws SQLException {
        validar(f);
        return dao.consultar(f);
    }

    public CierreCaja cerrar(LocalDate f) throws SQLException {
        validar(f);
        return dao.cerrar(f);
    }
}
