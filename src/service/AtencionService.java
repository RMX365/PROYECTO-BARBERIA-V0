package service;

import dao.AtencionDAO;
import model.*;
import model.enums.MetodoPago;
import java.time.LocalDate;
import java.util.*;
import java.sql.SQLException;

/**
 * Autoriza operaciones de atención, cobro, historial y tickets.
 */
public class AtencionService {

    private final AtencionDAO dao = new AtencionDAO();

    public List<AtencionDAO.Fila> listar(String cliente) throws SQLException {
        util.SessionManager.exigirAdmin();
        return dao.listar(cliente);
    }

    public String ticket(String id) throws SQLException {
        util.SessionManager.exigirAdmin();
        return dao.ticket(id);
    }

    public void atenderCita(String cita) throws SQLException {
        util.SessionManager.exigirAdmin();
        dao.desdeCita(cita);
    }

    public void registrar(Cliente c, Barbero b, List<ItemServicio> items) throws SQLException {
        util.SessionManager.exigirAdmin();
        dao.guardar(new Atencion(UUID.randomUUID().toString(), c.getCodigo(), b.getCodigo(), null, LocalDate.now(), items.stream().map(DetalleAtencion::new).toList()));
    }

    public void pagar(String id, MetodoPago metodo) throws SQLException {
        pagar(id, metodo, false);
    }

    public void pagar(String id, MetodoPago metodo, boolean aplicar) throws SQLException {
        util.SessionManager.exigirAdmin();
        dao.pagar(id, metodo, aplicar);
    }

    public void cambiarBarbero(String id, String barbero) throws SQLException {
        util.SessionManager.exigirAdmin();
        Objects.requireNonNull(barbero, "Seleccione barbero.");
        dao.cambiarBarbero(id, barbero);
    }
}
