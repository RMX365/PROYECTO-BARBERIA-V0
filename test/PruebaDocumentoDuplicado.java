import dao.ClienteDAO;
import model.Cliente;
import model.enums.TipoDocumento;
import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.Properties;

/** Prueba aislada de la traducción de duplicados y del rollback, con JDBC simulado. */
public class PruebaDocumentoDuplicado {
    private static final String URL = "jdbc:prueba-duplicado:local";
    private static int codigoError, comprobaciones, pruebas;
    private static boolean existe, revertido, falloConsulta;
    private static SQLException original;

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> tipo, java.lang.reflect.InvocationHandler h) {
        return (T) Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[]{tipo}, h);
    }

    private static Connection conexion() {
        return proxy(Connection.class, (obj, m, args) -> switch (m.getName()) {
            case "setAutoCommit", "close" -> null;
            case "rollback" -> { revertido = true; yield null; }
            case "prepareStatement" -> {
                String sql = (String) args[0];
                if (sql.startsWith("SELECT 1 FROM persona")) {
                    if (!revertido) throw new AssertionError("Consulta antes del rollback");
                    comprobaciones++;
                    if (falloConsulta) throw new SQLException("Fallo simulado de lectura");
                    yield proxy(PreparedStatement.class, (p, metodo, a) -> switch (metodo.getName()) {
                        case "setString" -> {
                            if (a[0].equals(1) && !a[1].equals("00000001") || a[0].equals(2) && !a[1].equals("C1")) throw new AssertionError("Parámetro inesperado");
                            yield null;
                        }
                        case "executeQuery" -> proxy(ResultSet.class, (r, met, v) -> switch (met.getName()) {
                            case "next" -> existe;
                            case "close" -> null;
                            default -> throw new AssertionError(met.getName());
                        });
                        case "close" -> null;
                        default -> throw new AssertionError(metodo.getName());
                    });
                }
                if (!sql.startsWith("INSERT INTO persona")) throw new AssertionError(sql);
                yield proxy(PreparedStatement.class, (p, metodo, a) -> switch (metodo.getName()) {
                    case "setString", "setBoolean", "close" -> null;
                    case "executeUpdate" -> throw original;
                    default -> throw new AssertionError(metodo.getName());
                });
            }
            default -> throw new AssertionError(m.getName());
        });
    }

    private static void probar(int codigo, boolean documentoExiste, boolean falla, boolean traducir) throws Exception {
        codigoError = codigo; existe = documentoExiste; falloConsulta = falla; revertido = false; comprobaciones = 0;
        original = new SQLException("Error simulado", "23000", codigoError);
        Cliente cliente = new Cliente("C1", TipoDocumento.DNI, "00000001", "Ana", "Perez", "Diaz", "999999999", true, 0, LocalDate.now());
        try {
            new ClienteDAO().guardar(cliente, true);
            throw new AssertionError("La escritura debía fallar");
        } catch (IllegalArgumentException e) {
            if (!traducir || e.getCause() != original || !e.getMessage().contains("DNI o CE")) throw new AssertionError(e);
        } catch (SQLException e) {
            if (traducir || e != original || (falla && e.getSuppressed().length != 1)) throw new AssertionError(e);
        }
        if (!revertido || comprobaciones != ((codigo == 2601 || codigo == 2627) ? 1 : 0)) throw new AssertionError("Rollback o consulta incorrecta");
        pruebas++;
    }

    public static void main(String[] args) throws Exception {
        Path cfg = Files.createTempFile("prueba-duplicado", ".properties");
        String previo = System.getProperty("barberia.config");
        Driver driver = new Driver() {
            public boolean acceptsURL(String url) { return URL.equals(url); }
            public Connection connect(String url, Properties info) { return acceptsURL(url) ? conexion() : null; }
            public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) { return new DriverPropertyInfo[0]; }
            public int getMajorVersion() { return 1; }
            public int getMinorVersion() { return 0; }
            public boolean jdbcCompliant() { return false; }
            public java.util.logging.Logger getParentLogger() { return java.util.logging.Logger.getGlobal(); }
        };
        try {
            Files.writeString(cfg, "db.url=" + URL + "\n");
            System.setProperty("barberia.config", cfg.toString());
            DriverManager.registerDriver(driver);
            probar(2601, true, false, true);
            probar(2627, true, false, true);
            probar(2627, false, false, false);
            probar(2627, true, true, false);
            probar(547, false, false, false);
            System.out.println("TOTAL: " + pruebas + " controles de documento duplicado correctos (JDBC simulado)");
        } finally {
            DriverManager.deregisterDriver(driver);
            if (previo == null) System.clearProperty("barberia.config"); else System.setProperty("barberia.config", previo);
            Files.deleteIfExists(cfg);
        }
    }
}
