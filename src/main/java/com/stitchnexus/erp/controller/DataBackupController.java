package com.stitchnexus.erp.controller;

import com.stitchnexus.erp.service.AuditLogService;
import com.stitchnexus.erp.service.AuthService;
import com.stitchnexus.erp.storage.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api")
public class DataBackupController {

    private final DataRepository repo;
    private final ExcelDataRepository excelRepo;
    private final ExportService exportService;
    private final BackupService backupService;
    private final AuthService authService;
    private final AuditLogService audit;

    public DataBackupController(DataRepository repo, ExcelDataRepository excelRepo,
                                ExportService exportService, BackupService backupService,
                                AuthService authService, AuditLogService audit) {
        this.repo = repo;
        this.excelRepo = excelRepo;
        this.exportService = exportService;
        this.backupService = backupService;
        this.authService = authService;
        this.audit = audit;
    }

    @GetMapping("/excel/workbooks")
    public List<Map<String, Object>> listWorkbooks() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (WorkbookRegistry.WorkbookSpec spec : WorkbookRegistry.all().values()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("key", spec.key());
            m.put("fileName", spec.fileName());
            m.put("subDir", spec.subDir());
            m.put("idColumn", spec.idColumn());
            m.put("columns", spec.columns());
            m.put("rowCount", repo.findAll(spec.key()).size());
            list.add(m);
        }
        return list;
    }

    @GetMapping("/data/{workbookKey}")
    public List<Map<String, String>> getAll(@PathVariable String workbookKey,
                                            @RequestParam(required = false) String q) {
        List<Map<String, String>> rows = repo.findAll(workbookKey);
        if (q == null || q.isBlank()) return rows;
        String needle = q.trim().toLowerCase();
        return rows.stream()
                .filter(r -> r.values().stream().anyMatch(v -> v != null && v.toLowerCase().contains(needle)))
                .toList();
    }

    @PostMapping("/data/{workbookKey}")
    public Map<String, String> saveRecord(@PathVariable String workbookKey,
                                          @RequestBody Map<String, String> body,
                                          @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        Map<String, String> saved = repo.upsert(workbookKey, body);
        var user = authService.resolveToken(token).orElse(null);
        WorkbookRegistry.WorkbookSpec spec = WorkbookRegistry.get(workbookKey);
        audit.log(user != null ? user.role() : "SYSTEM", user != null ? user.username() : "local",
                workbookKey, "UPSERT", saved.get(spec.idColumn()), "Saved record in " + spec.fileName());
        return saved;
    }

    @DeleteMapping("/data/{workbookKey}/{id}")
    public Map<String, Object> deleteRecord(@PathVariable String workbookKey, @PathVariable String id,
                                            @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        boolean deleted = repo.deleteById(workbookKey, id);
        var user = authService.resolveToken(token).orElse(null);
        audit.log(user != null ? user.role() : "SYSTEM", user != null ? user.username() : "local",
                workbookKey, "DELETE", id, "Deleted=" + deleted);
        return Map.of("deleted", deleted, "id", id);
    }

    @GetMapping("/excel/download/{workbookKey}")
    public ResponseEntity<byte[]> downloadXlsx(@PathVariable String workbookKey) {
        WorkbookRegistry.WorkbookSpec spec = WorkbookRegistry.get(workbookKey);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + spec.fileName() + "\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(exportService.readWorkbookBytes(workbookKey));
    }

    @GetMapping("/excel/export/csv/{workbookKey}")
    public ResponseEntity<byte[]> exportCsv(@PathVariable String workbookKey) {
        WorkbookRegistry.WorkbookSpec spec = WorkbookRegistry.get(workbookKey);
        String csv = exportService.exportAsCsv(workbookKey);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + spec.key() + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/excel/export/json/{workbookKey}")
    public ResponseEntity<byte[]> exportJson(@PathVariable String workbookKey) {
        WorkbookRegistry.WorkbookSpec spec = WorkbookRegistry.get(workbookKey);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + spec.key() + ".json\"")
                .contentType(MediaType.APPLICATION_JSON)
                .body(exportService.exportAsJson(workbookKey));
    }

    @GetMapping("/excel/export/zip")
    public ResponseEntity<byte[]> exportAllZip() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"STITCH_NEXUS_DATA_EXPORT.zip\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(backupService.exportCompleteDataZip());
    }

    @GetMapping("/backups")
    public List<Map<String, Object>> listBackups() {
        return backupService.listBackups();
    }

    @PostMapping("/backups/create")
    public Map<String, Object> createBackup(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        var user = authService.resolveToken(token).orElse(null);
        Map<String, Object> res = backupService.createBackup("MANUAL");
        audit.log(user != null ? user.role() : "Super Administrator", user != null ? user.username() : "local",
                "BACKUP", "CREATE", String.valueOf(res.get("fileName")), "Manual backup created");
        return res;
    }

    @PostMapping("/backups/restore")
    public Map<String, Object> restoreBackup(@RequestBody Map<String, String> body,
                                             @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        var user = authService.resolveToken(token).orElse(null);
        Map<String, Object> res = backupService.restoreBackup(body.get("fileName"));
        audit.log(user != null ? user.role() : "Super Administrator", user != null ? user.username() : "local",
                "BACKUP", "RESTORE", body.get("fileName"), "Restored backup");
        return res;
    }

    @PostMapping("/uploads/{category}")
    public Map<String, String> uploadFile(@PathVariable String category, @RequestParam("file") MultipartFile file) throws IOException {
        String targetFolder = switch (category.toLowerCase()) {
            case "defect", "defects" -> "Defect_Images";
            case "export" -> "Export";
            default -> "Uploads";
        };
        String safeName = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + "_"
                + Objects.requireNonNullElse(file.getOriginalFilename(), "file.bin").replaceAll("[^a-zA-Z0-9._-]", "_");
        Path dest = excelRepo.getRootPath().resolve(targetFolder).resolve(safeName);
        Files.createDirectories(dest.getParent());
        file.transferTo(dest);
        return Map.of("fileName", safeName, "relativePath", targetFolder + "/" + safeName);
    }
}
