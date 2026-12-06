package service;

import dao.ClienteDAO;
import model.Cliente;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import model.enums.TipoDocumento;

/**
 * Autoriza la gestión y búsqueda por documento de los clientes.
 */
public class ClienteService {

    private final ClienteDAO dao = new ClienteDAO();

    public void guardar(Cliente cliente, boolean nuevo) throws SQLException {
        util.SessionManager.exigirAdmin();
        dao.guardar(cliente, nuevo);
    }

    public List<Cliente> buscar(String texto) throws SQLException {
        util.SessionManager.exigirAdmin();
        return dao.buscar(texto == null ? "" : texto.trim());
    }

    // Valida el formato de DNI/CE antes de consultar la base.
    public Optional<Cliente> buscarPorDocumento(TipoDocumento tipo, String documento) throws SQLException {
        util.SessionManager.exigirAdmin();
        String doc = documento == null ? "" : documento.trim();
        if (tipo == null) {
            throw new IllegalArgumentException("Seleccione el tipo de documento.");
        }
        if (!doc.matches(tipo == TipoDocumento.DNI ? "[0-9]{8}" : "[0-9]{9,12}")) {
            throw new IllegalArgumentException(tipo == TipoDocumento.DNI ? "DNI: ingrese 8 dígitos." : "CE: ingrese de 9 a 12 dígitos.");
        }
        return dao.buscarPorDocumento(tipo, doc);
    }

    public void desactivar(String codigo) throws SQLException {
        util.SessionManager.exigirAdmin();
        dao.desactivar(codigo);
    }

    public void reactivar(String codigo) throws SQLException {
        util.SessionManager.exigirAdmin();
        dao.reactivar(codigo);
    }
}
