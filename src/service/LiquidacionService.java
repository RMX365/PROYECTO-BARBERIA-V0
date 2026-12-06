package service;

import dao.LiquidacionDAO;
import model.Liquidacion;
import util.SessionManager;
import java.sql.SQLException;
import java.util.List;
import java.time.LocalDate;
import java.math.BigDecimal;

/**
 * Valida permisos para consultar y cerrar liquidaciones.
 */
public class LiquidacionService {

    private final LiquidacionDAO dao = new LiquidacionDAO();

    public List<Liquidacion> listar() throws SQLException {
        SessionManager.exigirAdmin();
        return dao.listar();
    }

    public Liquidacion cerrar(String b, LocalDate f, BigDecimal p) throws SQLException {
        SessionManager.exigirAdmin();
        if (f == null || f.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Fecha inválida.");
        }
        return dao.cerrar(b, f, p.setScale(2, java.math.RoundingMode.HALF_UP));
    }
}
