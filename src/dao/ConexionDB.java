package dao;

import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.Properties;

/**
 * Abre conexiones JDBC usando la configuración local o interna.
 */
public final class ConexionDB {

    private ConexionDB() {
    }

    // Abre una conexión JDBC nueva. Orden: config.properties interno -> config.properties local (lo sobrescribe) -> variable BARBERIA_DB_PASSWORD (clave).
    public static Connection getConnection() throws SQLException {
        Properties p = new Properties();
        try (InputStream in = ConexionDB.class.getResourceAsStream("/resources/config/config.properties")) {
            if (in == null) {
                throw new IOException("Configuración interna no encontrada");
            }
            p.load(in);
            Path local = Path.of(System.getProperty("barberia.config", "config.properties"));
            if (Files.exists(local)) try (InputStream ext = Files.newInputStream(local)) {
                p.load(ext);
            }
        } catch (IOException e) {
            throw new SQLException("No se pudo leer la configuración", e);
        }
        return DriverManager.getConnection(p.getProperty("db.url"), p.getProperty("db.username"),
                System.getenv().getOrDefault("BARBERIA_DB_PASSWORD", p.getProperty("db.password", "")));
    }
}
