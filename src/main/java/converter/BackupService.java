package converter;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BackupService {
    private static final String BACKUP_DIR = "C:" + File.separator + "proyectos" + File.separator + "backup" + File.separator;

    public ResponseEntity<?> uploadBackup(MultipartFile file) {
        String filename = file.getOriginalFilename();
        if (filename == null || filename.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "Nombre de archivo inválido o vacío"));
        }
        filename = StringUtils.cleanPath(filename);
        if (!filename.toLowerCase().endsWith(".bak")) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "Solo se permiten archivos .bak"));
        }
        try {
            File dir = new File(BACKUP_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File dest = new File(BACKUP_DIR + filename);
            file.transferTo(dest);
            return ResponseEntity.ok(Map.of("message", "Archivo subido correctamente: " + filename + " en " + BACKUP_DIR));
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", "Error al guardar el archivo: " + e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", "Error inesperado: " + e.getMessage()));
        }
    }

    public ResponseEntity<?> restoreBackup(String bakFile, String dbName) {
        String sqlServerHost = System.getenv("SQLSERVER_HOST");
        if (sqlServerHost == null || sqlServerHost.isBlank()) {
            sqlServerHost = "localhost";
        }
        String scriptPath;
        String bakPath;
        if (sqlServerHost.equals("localhost") || sqlServerHost.equals("127.0.0.1")) {
            // Docker: pasar solo el nombre del archivo al script
            scriptPath = "restore_sqlserver_docker.bat";
            bakPath = new File(bakFile).getName();
        } else {
            // Servidor remoto: usar ruta local
            scriptPath = "restore_sqlserver_local.bat";
            bakPath = bakFile;
        }
        ProcessBuilder pb = new ProcessBuilder("cmd.exe", "/c", scriptPath, bakPath, dbName);
        pb.directory(new File("."));
        pb.redirectErrorStream(true);
        try {
            Process process = pb.start();
            StringBuilder output = new StringBuilder();
            try (java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append(System.lineSeparator());
                }
            }
            int exitCode = process.waitFor();
            if (exitCode == 0) {
                actualizarApplicationYml(dbName);
                return ResponseEntity.ok(Map.of("message", "Restauración completada.", "output", output.toString()));
            } else {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(Map.of("error", "Error al restaurar la base de datos.", "output", output.toString()));
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error ejecutando el script: " + e.getMessage()));
        }
    }

    private void actualizarApplicationYml(String dbName) {
        String ymlPath = "src/main/resources/application.yml";
        try {
            List<String> lines = Files.readAllLines(Paths.get(ymlPath));
            List<String> newLines = lines.stream().map(line -> {
                if (line.trim().startsWith("url:")) {
                    return line.replaceAll("databaseName=([^\s]+)", "databaseName=" + dbName);
                }
                return line;
            }).collect(Collectors.toList());
            Files.write(Paths.get(ymlPath), newLines);
        } catch (IOException e) {
            // Manejo simple: imprimir error
            System.err.println("No se pudo actualizar application.yml: " + e.getMessage());
        }
    }
}
