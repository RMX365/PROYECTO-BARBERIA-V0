package service;

import dao.VentaDAO;
import model.Venta;
import util.SessionManager;
import java.sql.SQLException;
import java.util.List;

/**
 * Autoriza y coordina el registro y listado de ventas.
 */
public class VentaService {

    private final VentaDAO dao = new VentaDAO();

    public List<VentaDAO.Fila> listar() throws SQLException {
        SessionManager.exigirAdmin();
        return dao.listar();
    }

    public void guardar(Venta v) throws SQLException {
        SessionManager.exigirAdmin();
        dao.guardar(v);
    }
}
