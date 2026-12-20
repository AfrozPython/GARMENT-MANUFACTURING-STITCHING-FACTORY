package com.stitchnexus.erp.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Service
public class ExportService {

    private final ExcelDataRepository repo;
    private final ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    public ExportService(ExcelDataRepository repo) {
        this.repo = repo;
    }

    public byte[] readWorkbookBytes(String workbookKey) {
        WorkbookRegistry.WorkbookSpec spec = WorkbookRegistry.get(workbookKey);
        Path file = repo.resolveWorkbookPath(spec);
        try {
            return Files.readAllBytes(file);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read workbook " + spec.fileName(), e);
        }
    }

    public String exportAsCsv(String workbookKey) {
        WorkbookRegistry.WorkbookSpec spec = WorkbookRegistry.get(workbookKey);
        List<Map<String, String>> rows = repo.findAll(workbookKey);
        return rowsToCsv(spec.columns(), rows);
    }

    public String rowsToCsv(List<String> columns, List<Map<String, String>> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.join(",", columns.stream().map(this::csvEscape).toList())).append("\n");
        for (Map<String, String> row : rows) {
            List<String> vals = new ArrayList<>(columns.size());
            for (String col : columns) {
                vals.add(csvEscape(row.getOrDefault(col, "")));
            }
            sb.append(String.join(",", vals)).append("\n");
        }
        return sb.toString();
    }

    public byte[] exportAsJson(String workbookKey) {
        List<Map<String, String>> rows = repo.findAll(workbookKey);
        try {
            return mapper.writeValueAsString(rows).getBytes(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("JSON export failed", e);
        }
    }

    private String csvEscape(String v) {
        if (v == null) return "";
        if (v.contains(",") || v.contains("\"") || v.contains("\n")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
