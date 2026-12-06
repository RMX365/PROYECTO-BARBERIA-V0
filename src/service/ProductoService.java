package service;

import dao.ProductoDAO;
import model.Producto;
import util.SessionManager;
import java.sql.SQLException;
import java.util.List;

/**
 * Autoriza y valida operaciones de catálogo, búsqueda y stock.
 */
public class ProductoService {

    private final ProductoDAO dao = new ProductoDAO();

    public List<Producto> listar() throws SQLException {
        SessionManager.exigirAdmin();
        return dao.listar();
    }

    public List<Producto> buscar(String texto, boolean incluirInactivos) throws SQLException {
        SessionManager.exigirAdmin();
        return dao.buscar(texto, incluirInactivos, false);
    }

    public List<Producto> buscarParaVenta(String texto) throws SQLException {
        SessionManager.exigirAdmin();
        return dao.buscar(texto, false, true);
    }

    public void crear(Producto p) throws SQLException {
        SessionManager.exigirAdmin();
        dao.crear(p);
    }

    public void editar(Producto p) throws SQLException {
        SessionManager.exigirAdmin();
        dao.editar(p);
    }

    public void cambiarEstado(String id, boolean activo) throws SQLException {
        SessionManager.exigirAdmin();
        dao.cambiarEstado(id, activo);
    }

    public void ajustar(String id, int cantidad, boolean consumo) throws SQLException {
        SessionManager.exigirAdmin();
        dao.ajustar(id, cantidad, consumo);
    }
}
