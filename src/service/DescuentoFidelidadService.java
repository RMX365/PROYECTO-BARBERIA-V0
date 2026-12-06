package service;

import dao.DescuentoFidelidadDAO;
import model.DescuentoFidelidad;
import util.SessionManager;
import java.sql.SQLException;

/**
 * Autoriza la consulta y actualización de la regla de fidelización.
 */
public class DescuentoFidelidadService {

    private final DescuentoFidelidadDAO dao = new DescuentoFidelidadDAO();

    public DescuentoFidelidad obtener() throws SQLException {
        SessionManager.exigirAdmin();
        return dao.obtener();
    }

    public void guardar(DescuentoFidelidad d) throws SQLException {
        SessionManager.exigirAdmin();
        dao.guardar(d);
    }

    public DescuentoFidelidadDAO.Estado estado(String id) throws SQLException {
        SessionManager.exigirAdmin();
        return dao.estado(id);
    }
}
