package service;

import dao.InicioDAO;
import model.ResumenInicio;
import java.time.LocalDateTime;
import java.sql.SQLException;
import util.SessionManager;

/**
 * Autoriza el acceso a los indicadores del administrador.
 */
public class InicioService {

    public ResumenInicio consultar(LocalDateTime momento) throws SQLException {
        SessionManager.exigirAdmin();
        return new InicioDAO().consultar(momento);
    }
}
