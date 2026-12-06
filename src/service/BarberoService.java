package service;

import dao.BarberoDAO;
import model.Barbero;
import java.sql.SQLException;
import java.util.List;

/**
 * Controla permisos para la gestión de barberos.
 */
public class BarberoService {

    private final BarberoDAO dao = new BarberoDAO();

    public void guardar(Barbero barbero, boolean nuevo) throws SQLException {
        util.SessionManager.exigirAdmin();
        dao.guardar(barbero, nuevo);
    }

    public List<Barbero> listar() throws SQLException {
        util.SessionManager.exigirAdmin();
        return dao.listar();
    }
}
