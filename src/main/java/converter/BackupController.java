package converter;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/backup")
@CrossOrigin(origins = "http://localhost:4200")
public class BackupController {
    @Autowired
    private BackupService backupService;
    @Autowired
    private SqlServerService sqlServerService;

    @PostMapping("/upload")
    public ResponseEntity<?> uploadBackup(@RequestParam("file") MultipartFile file) {
        return backupService.uploadBackup(file);
    }

    @PostMapping("/restore")
    public ResponseEntity<?> restoreBackup(@RequestParam("bakFile") String bakFile,
                                           @RequestParam("dbName") String dbName) {
        return backupService.restoreBackup(bakFile, dbName);
    }

    @GetMapping("/tables")
    public ResponseEntity<?> listarTablas() {
        try {
            List<String> tablas = sqlServerService.listarTablas();
            return ResponseEntity.ok(tablas);
        } catch (Exception e) {
            e.printStackTrace();
            // Mensaje de error específico para problemas de SSL/certificado
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(java.util.Map.of(
                    "error", "Error al listar tablas: " + e.getMessage() + ". Verifica que tu application.yml tenga encrypt=true;trustServerCertificate=true en la URL de conexión a SQL Server."
                ));
        }
    }

    @GetMapping("/tables/{nombre}")
    public ResponseEntity<String> buscarTabla(@PathVariable String nombre) {
        try {
            boolean existe = sqlServerService.existeTabla(nombre);
            if (existe) {
                return ResponseEntity.ok("La tabla '" + nombre + "' existe.");
            } else {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("La tabla no existe.");
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error al buscar la tabla.");
        }
    }

    @GetMapping("/tables/{nombre}/csv")
    public ResponseEntity<FileSystemResource> exportarTablaCsv(@PathVariable String nombre) {
        try {
            File csv = sqlServerService.exportarTablaACsv(nombre);
            FileSystemResource resource = new FileSystemResource(csv);
            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + csv.getName());
            headers.add(HttpHeaders.CONTENT_TYPE, MediaType.TEXT_PLAIN_VALUE);
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(resource);
        } catch (Exception e) {
            e.printStackTrace(); // Log del error en consola
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/databases")
    public ResponseEntity<?> listarBasesDeDatos() {
        try {
            List<String> bases = sqlServerService.listarBasesDeDatos();
            return ResponseEntity.ok(bases);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(java.util.Map.of("error", "Error al listar bases de datos: " + e.getMessage()));
        }
    }
}
