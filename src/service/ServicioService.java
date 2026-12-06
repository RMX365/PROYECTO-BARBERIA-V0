package service;

import dao.*;
import model.*;
import java.sql.SQLException;
import java.util.List;

/**
 * Coordina la gestión del catálogo y la desactivación de combos afectados.
 */
public class ServicioService {

    private final ItemServicioDAO dao = new ItemServicioDAO();
    private final CategoriaServicioDAO categorias = new CategoriaServicioDAO();

    public void guardar(ItemServicio item, boolean nuevo) throws SQLException {
        util.SessionManager.exigirAdmin();
        dao.guardar(item, nuevo);
    }

    public List<ItemServicio> listar() throws SQLException {
        util.SessionManager.exigirAdmin();
        return dao.listar();
    }

    public List<ItemServicio> catalogo(String categoria) throws SQLException {
        util.SessionManager.exigirAdmin();
        return listar().stream().filter(ItemServicio::isActivo).filter(i -> categoria == null || (i instanceof ServicioIndividual s && s.getCategoria().codigo().equals(categoria))).toList();
    }

    public void desactivar(String codigo) throws SQLException {
        util.SessionManager.exigirAdmin();
        dao.desactivar(codigo);
    }

    public List<CategoriaServicio> categorias() throws SQLException {
        util.SessionManager.exigirAdmin();
        return categorias.listar();
    }

    public void crearCategoria(CategoriaServicio c) throws SQLException {
        util.SessionManager.exigirAdmin();
        categorias.crear(c);
    }

    public List<ItemServicioDAO.ComboAfectado> combosAfectados(String codigo) throws SQLException {
        util.SessionManager.exigirAdmin();
        return dao.combosAfectados(codigo);
    }

    public void desactivarConCombos(String codigo, List<ItemServicioDAO.ComboAfectado> confirmados) throws SQLException {
        util.SessionManager.exigirAdmin();
        dao.desactivarConCombos(codigo, List.copyOf(confirmados));
    }
}
