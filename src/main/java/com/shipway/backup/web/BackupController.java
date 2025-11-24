package com.shipway.backup.web;

import com.shipway.backup.service.MySqlBackupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/backups")
public class BackupController {

    private static final Logger log = LoggerFactory.getLogger(BackupController.class);
    
    @Autowired
    private MySqlBackupService mySqlBackupService;

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> listBackups() {
        try {
            List<File> backupFiles = mySqlBackupService.getAllBackupFiles();
            
            List<Map<String, Object>> backups = backupFiles.stream()
                    .map(file -> {
                        Map<String, Object> backupInfo = new HashMap<>();
                        backupInfo.put("filename", file.getName());
                        backupInfo.put("size", file.length());
                        backupInfo.put("sizeFormatted", formatFileSize(file.length()));
                        backupInfo.put("created", file.lastModified());
                        backupInfo.put("path", file.getName());
                        return backupInfo;
                    })
                    .collect(Collectors.toList());
            
            return ResponseEntity.ok(backups);
        } catch (Exception e) {
            log.error("Error listing backups", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/download/{filename:.+}")
    public ResponseEntity<Resource> downloadBackup(@PathVariable String filename) {
        try {
            File backupFile = mySqlBackupService.getBackupFile(filename);
            
            if (backupFile == null || !backupFile.exists()) {
                return ResponseEntity.notFound().build();
            }
            
            Resource resource = new FileSystemResource(backupFile);
            
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION, 
                            "attachment; filename=\"" + backupFile.getName() + "\"")
                    .body(resource);
        } catch (Exception e) {
            log.error("Error downloading backup: {}", filename, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    private String formatFileSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        } else if (bytes < 1024 * 1024) {
            return String.format("%.2f KB", bytes / 1024.0);
        } else if (bytes < 1024 * 1024 * 1024) {
            return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
        } else {
            return String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
        }
    }
}
