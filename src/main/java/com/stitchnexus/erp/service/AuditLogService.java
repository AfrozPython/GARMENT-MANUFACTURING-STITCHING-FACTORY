package com.stitchnexus.erp.service;

import com.stitchnexus.erp.storage.DataRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AuditLogService {

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final DataRepository repo;

    public AuditLogService(DataRepository repo) {
        this.repo = repo;
    }

    public void log(String role, String username, String module, String action, String targetId, String summary) {
        Map<String, String> row = new LinkedHashMap<>();
        row.put("Audit_ID", repo.nextId("Audit_Logs", "AUD"));
        row.put("Timestamp", LocalDateTime.now().format(TS_FMT));
        row.put("User_Role", role == null ? "SYSTEM" : role);
        row.put("Username", username == null ? "system" : username);
        row.put("Module", module);
        row.put("Action", action);
        row.put("Target_ID", targetId == null ? "" : targetId);
        row.put("Summary", summary == null ? "" : summary);
        row.put("IP_Address", "127.0.0.1");
        repo.append("Audit_Logs", row);
    }

    public List<Map<String, String>> listLogs() {
        return repo.findAll("Audit_Logs");
    }
}
