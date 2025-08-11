package converter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Service
public class SqlServerService {
    @Value("${spring.datasource.url}")
    private String dbUrl;
    @Value("${spring.datasource.username}")
    private String dbUser;
    @Value("${spring.datasource.password}")
    private String dbPass;

    public List<String> listarTablas() throws SQLException {
        List<String> tablas = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPass);
             ResultSet rs = conn.getMetaData().getTables(null, null, "%", new String[]{"TABLE"})) {
            while (rs.next()) {
                String schema = rs.getString("TABLE_SCHEM");
                String table = rs.getString("TABLE_NAME");
                tablas.add(schema + "." + table);
            }
        }
        return tablas;
    }

    public boolean existeTabla(String nombreTabla) throws SQLException {
        String schema = null;
        String table = nombreTabla;
        if (nombreTabla.contains(".")) {
            String[] parts = nombreTabla.split("\\.", 2);
            schema = parts[0];
            table = parts[1];
        }
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPass);
             ResultSet rs = conn.getMetaData().getTables(null, schema, table, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    public File exportarTablaACsv(String nombreTabla) throws Exception {
        File csvFile = File.createTempFile(nombreTabla + "_", ".csv");
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPass);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM [" + nombreTabla.replace(".", "].[") + "]");
             PrintWriter writer = new PrintWriter(new FileWriter(csvFile))) {
            ResultSetMetaData meta = rs.getMetaData();
            int columnCount = meta.getColumnCount();
            // Escribir cabecera
            for (int i = 1; i <= columnCount; i++) {
                writer.print(meta.getColumnName(i));
                if (i < columnCount) writer.print(",");
            }
            writer.println();
            // Escribir filas
            while (rs.next()) {
                for (int i = 1; i <= columnCount; i++) {
                    writer.print(rs.getString(i));
                    if (i < columnCount) writer.print(",");
                }
                writer.println();
            }
        } catch (SQLException e) {
            if (e.getMessage().contains("Invalid object name") || e.getMessage().contains("no existe")) {
                throw new Exception("La tabla '" + nombreTabla + "' no existe en la base de datos actual.");
            } else {
                throw new Exception("Error SQL al exportar la tabla: " + e.getMessage());
            }
        } catch (Exception e) {
            throw new Exception("Error al exportar la tabla: " + e.getMessage());
        }
        return csvFile;
    }

    public List<String> listarBasesDeDatos() throws SQLException {
        List<String> bases = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPass);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT name FROM sys.databases WHERE database_id > 4 ORDER BY name")) {
            while (rs.next()) {
                bases.add(rs.getString("name"));
            }
        }
        return bases;
    }
}
