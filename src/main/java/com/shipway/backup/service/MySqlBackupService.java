package com.shipway.backup.service;

import com.shipway.backup.config.BackupProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class MySqlBackupService {

    private static final Logger log = LoggerFactory.getLogger(MySqlBackupService.class);
    
    @Autowired
    private BackupProperties backupProperties;

    public File createBackup() throws IOException, InterruptedException {
        log.info("🚀 Starting MySQL backup process...");

        String tempDir = (backupProperties.getLocal() != null && backupProperties.getLocal().getTempDirectory() != null)
                ? backupProperties.getLocal().getTempDirectory()
                : "backups";

        Path backupDir = Paths.get(tempDir);
        if (!Files.exists(backupDir)) {
            Files.createDirectories(backupDir);
        }

        String database = backupProperties.getMysql().getDatabase();
        String host = backupProperties.getMysql().getHost();
        int port = backupProperties.getMysql().getPort();
        String username = backupProperties.getMysql().getUsername();
        String password = backupProperties.getMysql().getPassword();
        String dumpPath = backupProperties.getMysql().getDumpPath(); // full path to mysqldump.exe

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        File backupFile = backupDir.resolve("backup_" + database + "_" + timestamp + ".sql").toFile();

        log.info("📦 Output file: {}", backupFile.getAbsolutePath());

        // Use ProcessBuilder WITHOUT shell or redirection
        List<String> command = new ArrayList<>();
        command.add(dumpPath);       // works even if path has spaces!
        command.add("-h");
        command.add(host);
        command.add("-P");
        command.add(String.valueOf(port));
        command.add("-u");
        command.add(username);
        command.add("-p" + password); // avoid prompt
        command.add(database);

        ProcessBuilder pb = new ProcessBuilder(command);

        // Capture mysqldump stdout directly into the .sql file
        Process process = pb.start();

        // Read stderr in background to prevent blocking
        StringBuilder errorOutput = new StringBuilder();
        Thread stderrReader = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getErrorStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    errorOutput.append(line).append("\n");
                    log.debug("mysqldump stderr: {}", line);
                }
            } catch (IOException e) {
                log.error("Error reading stderr", e);
            }
        });
        stderrReader.start();

        // Write stdout to file
        try (InputStream in = process.getInputStream();
             OutputStream out = new FileOutputStream(backupFile)) {

            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
        }

        // Wait for process and stderr reader
        int exitCode = process.waitFor();
        stderrReader.join(5000); // Wait max 5 seconds for stderr to finish

        if (exitCode != 0) {
            String errorMsg = errorOutput.toString().trim();
            log.error("❌ mysqldump failed. Exit code: {}", exitCode);
            if (!errorMsg.isEmpty()) {
                log.error("stderr: {}", errorMsg);
            }
            throw new IOException("mysqldump failed with exit code " + exitCode + 
                    (errorMsg.isEmpty() ? "" : ": " + errorMsg));
        }

        if (!backupFile.exists() || backupFile.length() == 0) {
            log.error("❌ Backup file was not created or is empty");
            throw new IOException("Backup file was not created or is empty");
        }

        log.info("✅ Backup created successfully!");
        log.info("   File: {}", backupFile.getName());
        log.info("   Size: {} bytes ({} MB)", backupFile.length(), 
                String.format("%.2f", backupFile.length() / (1024.0 * 1024.0)));
        log.info("   Path: {}", backupFile.getAbsolutePath());
        
        // Clean up old backups to maintain limit
        cleanupOldBackups();
        
        return backupFile;
    }
    
    /**
     * Clean up old backup files, keeping only the most recent ones
     */
    private void cleanupOldBackups() {
        try {
            int maxBackups = (backupProperties.getLocal() != null && backupProperties.getLocal().getMaxBackups() > 0)
                    ? backupProperties.getLocal().getMaxBackups()
                    : 10;
            
            List<File> allBackups = getAllBackupFiles();
            
            if (allBackups.size() <= maxBackups) {
                log.debug("Backup count ({}) is within limit ({}). No cleanup needed.", allBackups.size(), maxBackups);
                return;
            }
            
            // Keep only the most recent backups
            List<File> backupsToDelete = allBackups.subList(maxBackups, allBackups.size());
            
            log.info("🧹 Cleaning up old backups. Keeping {} most recent, deleting {} old files.", 
                    maxBackups, backupsToDelete.size());
            
            int deletedCount = 0;
            for (File backupToDelete : backupsToDelete) {
                try {
                    Files.delete(backupToDelete.toPath());
                    log.info("   Deleted old backup: {}", backupToDelete.getName());
                    deletedCount++;
                } catch (IOException e) {
                    log.warn("   Failed to delete old backup: {}", backupToDelete.getName(), e);
                }
            }
            
            log.info("✅ Cleanup complete. Deleted {} old backup(s).", deletedCount);
            
        } catch (Exception e) {
            log.error("Error during backup cleanup", e);
            // Don't throw - cleanup failure shouldn't fail the backup
        }
    }

    public void deleteBackupFile(File backupFile) {
        if (backupFile != null && backupFile.exists()) {
            try {
                Files.delete(backupFile.toPath());
                log.info("Deleted local backup file: {}", backupFile.getName());
            } catch (IOException e) {
                log.warn("Failed to delete local backup file: {}", backupFile.getName(), e);
            }
        }
    }
    
    /**
     * Get all backup files from the backup directory
     * @return List of backup files sorted by modification date (newest first)
     */
    public List<File> getAllBackupFiles() {
        String tempDir = (backupProperties.getLocal() != null && backupProperties.getLocal().getTempDirectory() != null)
                ? backupProperties.getLocal().getTempDirectory()
                : "backups";
        Path backupDir = Paths.get(tempDir);
        
        if (!Files.exists(backupDir)) {
            log.warn("Backup directory does not exist: {}", backupDir);
            return new ArrayList<>();
        }
        
        File dir = backupDir.toFile();
        File[] files = dir.listFiles((d, name) -> name.endsWith(".sql"));
        
        if (files == null) {
            return new ArrayList<>();
        }
        
        // Sort by modification date (newest first)
        return Arrays.stream(files)
                .sorted((f1, f2) -> Long.compare(f2.lastModified(), f1.lastModified()))
                .collect(Collectors.toList());
    }
    
    /**
     * Get backup file by filename
     * @param filename The name of the backup file
     * @return The backup file, or null if not found
     */
    public File getBackupFile(String filename) {
        String tempDir = (backupProperties.getLocal() != null && backupProperties.getLocal().getTempDirectory() != null)
                ? backupProperties.getLocal().getTempDirectory()
                : "backups";
        Path backupDir = Paths.get(tempDir);
        File file = backupDir.resolve(filename).toFile();
        
        // Security check: ensure the file is within the backup directory
        try {
            if (file.getCanonicalPath().startsWith(backupDir.toFile().getCanonicalPath()) && file.exists()) {
                return file;
            }
        } catch (IOException e) {
            log.error("Error resolving backup file path", e);
        }
        
        return null;
    }
}
