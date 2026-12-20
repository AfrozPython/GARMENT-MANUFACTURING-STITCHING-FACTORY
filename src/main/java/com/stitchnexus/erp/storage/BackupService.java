package com.stitchnexus.erp.storage;

import com.stitchnexus.erp.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

@Service
public class BackupService {

    private static final Logger log = LoggerFactory.getLogger(BackupService.class);
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final ExcelDataRepository repo;
    private final AppProperties props;

    public BackupService(ExcelDataRepository repo, AppProperties props) {
        this.repo = repo;
        this.props = props;
    }

    @Scheduled(cron = "0 0 2 * * *")
    public void scheduledDailyBackup() {
        if (props.isAutoBackupEnabled()) {
            createBackup("AUTO_DAILY");
        }
    }

    public Map<String, Object> createBackup(String triggerType) {
        Path root = repo.getRootPath();
        Path backupsDir = root.resolve("Backups");
        String ts = LocalDateTime.now().format(TS_FMT);
        String zipName = "STITCH_NEXUS_BACKUP_" + ts + "_" + triggerType + ".zip";
        Path zipPath = backupsDir.resolve(zipName);

        try {
            Files.createDirectories(backupsDir);
            writeZipOfDataDir(root, zipPath, true);
            log.info("Created {} backup at {}", triggerType, zipPath);
            Map<String, Object> info = new LinkedHashMap<>();
            info.put("fileName", zipName);
            info.put("triggerType", triggerType);
            info.put("timestamp", LocalDateTime.now().toString());
            info.put("sizeBytes", Files.size(zipPath));
            return info;
        } catch (IOException e) {
            throw new UncheckedIOException("Backup failed: " + e.getMessage(), e);
        }
    }

    public byte[] exportCompleteDataZip() {
        Path root = repo.getRootPath();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zipDirectory(root, root, zos, true);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to create ZIP export", e);
        }
        return baos.toByteArray();
    }

    public List<Map<String, Object>> listBackups() {
        Path backupsDir = repo.getRootPath().resolve("Backups");
        if (!Files.exists(backupsDir)) return Collections.emptyList();
        List<Map<String, Object>> list = new ArrayList<>();
        try (Stream<Path> s = Files.list(backupsDir)) {
            s.filter(p -> p.getFileName().toString().endsWith(".zip"))
             .sorted(Comparator.comparing((Path p) -> p.getFileName().toString()).reversed())
             .forEach(p -> {
                 try {
                     Map<String, Object> item = new LinkedHashMap<>();
                     item.put("fileName", p.getFileName().toString());
                     item.put("sizeBytes", Files.size(p));
                     item.put("modifiedAt", Files.getLastModifiedTime(p).toString());
                     list.add(item);
                 } catch (IOException ignored) {}
             });
        } catch (IOException e) {
            log.error("Failed listing backups", e);
        }
        return list;
    }

    public Map<String, Object> restoreBackup(String backupFileName) {
        Path root = repo.getRootPath();
        Path backupZip = root.resolve("Backups").resolve(backupFileName).normalize();
        if (!backupZip.startsWith(root.resolve("Backups")) || !Files.exists(backupZip)) {
            throw new IllegalArgumentException("Backup file not found: " + backupFileName);
        }
        // Safety snapshot before restore
        createBackup("PRE_RESTORE");

        int restoredFiles = 0;
        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(backupZip))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;
                Path target = root.resolve(entry.getName()).normalize();
                if (!target.startsWith(root)) continue; // ZipSlip protection
                Files.createDirectories(target.getParent());
                Files.copy(zis, target, StandardCopyOption.REPLACE_EXISTING);
                restoredFiles++;
                zis.closeEntry();
            }
            repo.reloadAllFromDisk();
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("restoredFrom", backupFileName);
            res.put("restoredFiles", restoredFiles);
            res.put("restoredAt", LocalDateTime.now().toString());
            return res;
        } catch (IOException e) {
            throw new UncheckedIOException("Restore failed: " + e.getMessage(), e);
        }
    }

    private void writeZipOfDataDir(Path root, Path zipPath, boolean excludeBackups) throws IOException {
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath))) {
            zipDirectory(root, root, zos, excludeBackups);
        }
    }

    private void zipDirectory(Path root, Path current, ZipOutputStream zos, boolean excludeBackups) throws IOException {
        try (Stream<Path> stream = Files.walk(current)) {
            for (Path p : stream.toList()) {
                if (Files.isDirectory(p)) continue;
                Path rel = root.relativize(p);
                String relStr = rel.toString().replace("\\", "/");
                if (excludeBackups && relStr.startsWith("Backups/")) continue;
                if (relStr.endsWith(".tmp")) continue;
                zos.putNextEntry(new ZipEntry(relStr));
                Files.copy(p, zos);
                zos.closeEntry();
            }
        }
    }
}
