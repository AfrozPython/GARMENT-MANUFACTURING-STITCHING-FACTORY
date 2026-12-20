package com.stitchnexus.erp.storage;

import com.stitchnexus.erp.config.AppProperties;
import jakarta.annotation.PostConstruct;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Permanent local Excel (.xlsx) storage engine powered by Apache POI.
 * Uses per-workbook ReadWriteLocks, atomic temporary-file replacement,
 * automatic timestamping, and duplicate-ID protection.
 */
@Service
public class ExcelDataRepository implements DataRepository {

    private static final Logger log = LoggerFactory.getLogger(ExcelDataRepository.class);
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AppProperties props;
    private final Map<String, ReentrantReadWriteLock> locks = new ConcurrentHashMap<>();
    private final Map<String, List<Map<String, String>>> cache = new ConcurrentHashMap<>();
    private Path rootPath;

    public ExcelDataRepository(AppProperties props) {
        this.props = props;
    }

    @PostConstruct
    public void init() {
        this.rootPath = Paths.get(props.getDataDir()).toAbsolutePath();
        try {
            Files.createDirectories(rootPath);
            for (String sub : WorkbookRegistry.DATA_SUBDIRECTORIES) {
                Files.createDirectories(rootPath.resolve(sub));
            }
            for (WorkbookRegistry.WorkbookSpec spec : WorkbookRegistry.all().values()) {
                locks.putIfAbsent(spec.key(), new ReentrantReadWriteLock());
                Path file = resolveWorkbookPath(spec);
                if (!Files.exists(file)) {
                    writeWorkbookToDisk(spec, new ArrayList<>());
                }
                cache.put(spec.key(), loadWorkbookFromDisk(spec));
            }
            log.info("STITCH NEXUS Excel storage initialized at {} ({} workbooks)",
                    rootPath, WorkbookRegistry.all().size());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to initialize STITCH_NEXUS_DATA directory", e);
        }
    }

    public Path getRootPath() {
        return rootPath;
    }

    public Path resolveWorkbookPath(WorkbookRegistry.WorkbookSpec spec) {
        return rootPath.resolve(spec.subDir()).resolve(spec.fileName());
    }

    public void reloadAllFromDisk() {
        for (WorkbookRegistry.WorkbookSpec spec : WorkbookRegistry.all().values()) {
            ReentrantReadWriteLock lock = locks.computeIfAbsent(spec.key(), k -> new ReentrantReadWriteLock());
            lock.writeLock().lock();
            try {
                if (Files.exists(resolveWorkbookPath(spec))) {
                    cache.put(spec.key(), loadWorkbookFromDisk(spec));
                }
            } finally {
                lock.writeLock().unlock();
            }
        }
    }

    @Override
    public List<Map<String, String>> findAll(String workbookKey) {
        WorkbookRegistry.WorkbookSpec spec = WorkbookRegistry.get(workbookKey);
        ReentrantReadWriteLock lock = locks.get(spec.key());
        lock.readLock().lock();
        try {
            List<Map<String, String>> rows = cache.getOrDefault(spec.key(), Collections.emptyList());
            List<Map<String, String>> copy = new ArrayList<>(rows.size());
            for (Map<String, String> r : rows) {
                copy.add(new LinkedHashMap<>(r));
            }
            return copy;
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public Optional<Map<String, String>> findById(String workbookKey, String idValue) {
        if (idValue == null || idValue.isBlank()) return Optional.empty();
        WorkbookRegistry.WorkbookSpec spec = WorkbookRegistry.get(workbookKey);
        ReentrantReadWriteLock lock = locks.get(spec.key());
        lock.readLock().lock();
        try {
            return cache.getOrDefault(spec.key(), Collections.emptyList()).stream()
                    .filter(r -> idValue.equalsIgnoreCase(r.getOrDefault(spec.idColumn(), "")))
                    .findFirst()
                    .map(LinkedHashMap::new);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public Map<String, String> append(String workbookKey, Map<String, String> record) {
        WorkbookRegistry.WorkbookSpec spec = WorkbookRegistry.get(workbookKey);
        ReentrantReadWriteLock lock = locks.get(spec.key());
        lock.writeLock().lock();
        try {
            List<Map<String, String>> rows = cache.computeIfAbsent(spec.key(), k -> new ArrayList<>());
            Map<String, String> normalized = normalizeRecord(spec, record, rows, false);
            String idVal = normalized.get(spec.idColumn());
            boolean duplicate = rows.stream()
                    .anyMatch(r -> idVal.equalsIgnoreCase(r.getOrDefault(spec.idColumn(), "")));
            if (duplicate) {
                throw new IllegalArgumentException("Duplicate ID '" + idVal + "' in " + spec.fileName());
            }
            rows.add(normalized);
            writeWorkbookToDisk(spec, rows);
            return new LinkedHashMap<>(normalized);
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public Map<String, String> upsert(String workbookKey, Map<String, String> record) {
        WorkbookRegistry.WorkbookSpec spec = WorkbookRegistry.get(workbookKey);
        ReentrantReadWriteLock lock = locks.get(spec.key());
        lock.writeLock().lock();
        try {
            List<Map<String, String>> rows = cache.computeIfAbsent(spec.key(), k -> new ArrayList<>());
            String incomingId = record.get(spec.idColumn());
            int existingIdx = -1;
            if (incomingId != null && !incomingId.isBlank()) {
                for (int i = 0; i < rows.size(); i++) {
                    if (incomingId.equalsIgnoreCase(rows.get(i).getOrDefault(spec.idColumn(), ""))) {
                        existingIdx = i;
                        break;
                    }
                }
            }
            Map<String, String> normalized = normalizeRecord(spec, record, rows, existingIdx >= 0);
            if (existingIdx >= 0) {
                Map<String, String> merged = new LinkedHashMap<>(rows.get(existingIdx));
                for (String col : spec.columns()) {
                    if (normalized.containsKey(col) && normalized.get(col) != null) {
                        merged.put(col, normalized.get(col));
                    }
                }
                if (spec.columns().contains("Updated_At")) {
                    merged.put("Updated_At", LocalDateTime.now().format(TS_FMT));
                }
                rows.set(existingIdx, merged);
                writeWorkbookToDisk(spec, rows);
                return new LinkedHashMap<>(merged);
            } else {
                rows.add(normalized);
                writeWorkbookToDisk(spec, rows);
                return new LinkedHashMap<>(normalized);
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public boolean deleteById(String workbookKey, String idValue) {
        WorkbookRegistry.WorkbookSpec spec = WorkbookRegistry.get(workbookKey);
        ReentrantReadWriteLock lock = locks.get(spec.key());
        lock.writeLock().lock();
        try {
            List<Map<String, String>> rows = cache.getOrDefault(spec.key(), new ArrayList<>());
            boolean removed = rows.removeIf(r -> idValue.equalsIgnoreCase(r.getOrDefault(spec.idColumn(), "")));
            if (removed) {
                writeWorkbookToDisk(spec, rows);
            }
            return removed;
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public void replaceAll(String workbookKey, List<Map<String, String>> records) {
        WorkbookRegistry.WorkbookSpec spec = WorkbookRegistry.get(workbookKey);
        ReentrantReadWriteLock lock = locks.get(spec.key());
        lock.writeLock().lock();
        try {
            List<Map<String, String>> fresh = new ArrayList<>();
            for (Map<String, String> rec : records) {
                fresh.add(normalizeRecord(spec, rec, fresh, false));
            }
            cache.put(spec.key(), fresh);
            writeWorkbookToDisk(spec, fresh);
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public String nextId(String workbookKey, String prefix) {
        WorkbookRegistry.WorkbookSpec spec = WorkbookRegistry.get(workbookKey);
        List<Map<String, String>> rows = findAll(workbookKey);
        int max = 0;
        for (Map<String, String> row : rows) {
            String val = row.getOrDefault(spec.idColumn(), "");
            if (val.startsWith(prefix + "-")) {
                try {
                    int n = Integer.parseInt(val.substring(prefix.length() + 1).replaceAll("[^0-9]", ""));
                    if (n > max) max = n;
                } catch (NumberFormatException ignored) {}
            }
        }
        return String.format("%s-%03d", prefix, max + 1);
    }

    private Map<String, String> normalizeRecord(WorkbookRegistry.WorkbookSpec spec,
                                                Map<String, String> input,
                                                List<Map<String, String>> existing,
                                                boolean isUpdate) {
        Map<String, String> out = new LinkedHashMap<>();
        String now = LocalDateTime.now().format(TS_FMT);
        for (String col : spec.columns()) {
            String val = input.getOrDefault(col, "");
            out.put(col, val == null ? "" : val);
        }
        String idVal = out.getOrDefault(spec.idColumn(), "").trim();
        if (idVal.isEmpty()) {
            String prefix = spec.key().length() >= 3 ? spec.key().substring(0, 3).toUpperCase() : "REC";
            int next = existing.size() + 1;
            idVal = String.format("%s-%04d", prefix, next);
            while (containsId(existing, spec.idColumn(), idVal)) {
                next++;
                idVal = String.format("%s-%04d", prefix, next);
            }
            out.put(spec.idColumn(), idVal);
        }
        if (spec.columns().contains("Created_At") && !isUpdate && out.get("Created_At").isBlank()) {
            out.put("Created_At", now);
        }
        if (spec.columns().contains("Updated_At")) {
            out.put("Updated_At", now);
        }
        if (spec.columns().contains("Timestamp") && out.get("Timestamp").isBlank()) {
            out.put("Timestamp", now);
        }
        if (spec.columns().contains("Record_Source") && out.get("Record_Source").isBlank()) {
            out.put("Record_Source", "PRODUCTION");
        }
        return out;
    }

    private boolean containsId(List<Map<String, String>> rows, String idCol, String idVal) {
        for (Map<String, String> r : rows) {
            if (idVal.equalsIgnoreCase(r.getOrDefault(idCol, ""))) return true;
        }
        return false;
    }

    private List<Map<String, String>> loadWorkbookFromDisk(WorkbookRegistry.WorkbookSpec spec) {
        Path file = resolveWorkbookPath(spec);
        List<Map<String, String>> list = new ArrayList<>();
        if (!Files.exists(file)) return list;
        try (InputStream is = Files.newInputStream(file); Workbook wb = new XSSFWorkbook(is)) {
            Sheet sheet = wb.getSheetAt(0);
            if (sheet == null || sheet.getPhysicalNumberOfRows() <= 1) return list;
            Row headerRow = sheet.getRow(0);
            List<String> headers = new ArrayList<>();
            for (int c = 0; c < headerRow.getLastCellNum(); c++) {
                Cell cell = headerRow.getCell(c);
                headers.add(cell != null ? cell.getStringCellValue().trim() : "Col_" + c);
            }
            DataFormatter fmt = new DataFormatter();
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                Map<String, String> map = new LinkedHashMap<>();
                boolean hasData = false;
                for (int c = 0; c < headers.size(); c++) {
                    Cell cell = row.getCell(c);
                    String val = cell == null ? "" : fmt.formatCellValue(cell).trim();
                    if (!val.isEmpty()) hasData = true;
                    map.put(headers.get(c), val);
                }
                if (hasData) {
                    list.add(map);
                }
            }
        } catch (Exception e) {
            log.error("Error reading workbook {}: {}", file, e.getMessage());
        }
        return list;
    }

    private void writeWorkbookToDisk(WorkbookRegistry.WorkbookSpec spec, List<Map<String, String>> rows) {
        Path target = resolveWorkbookPath(spec);
        Path tmp = target.resolveSibling(spec.fileName() + ".tmp");
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet(spec.key().length() > 31 ? spec.key().substring(0, 31) : spec.key());
            CellStyle headerStyle = wb.createCellStyle();
            Font headerFont = wb.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            Row header = sheet.createRow(0);
            List<String> cols = spec.columns();
            for (int c = 0; c < cols.size(); c++) {
                Cell cell = header.createCell(c);
                cell.setCellValue(cols.get(c));
                cell.setCellStyle(headerStyle);
            }

            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r + 1);
                Map<String, String> map = rows.get(r);
                for (int c = 0; c < cols.size(); c++) {
                    String val = map.getOrDefault(cols.get(c), "");
                    row.createCell(c).setCellValue(val);
                }
            }
            for (int c = 0; c < cols.size(); c++) {
                sheet.setColumnWidth(c, Math.min(28 * 256, Math.max(14 * 256, cols.get(c).length() * 256 + 600)));
            }

            try (OutputStream os = Files.newOutputStream(tmp)) {
                wb.write(os);
            }
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException amnse) {
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ex) {
                throw new UncheckedIOException("Failed moving temp workbook " + target, ex);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed writing workbook " + target, e);
        }
    }
}
