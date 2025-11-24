package com.shipway.backup.job;

import com.shipway.backup.config.BackupProperties;
import com.shipway.backup.service.MySqlBackupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.File;

@Component
public class BackupScheduledJob {

    private static final Logger log = LoggerFactory.getLogger(BackupScheduledJob.class);
    
    @Autowired
    private MySqlBackupService mySqlBackupService;
    
    @Autowired
    private BackupProperties backupProperties;

    @Scheduled(cron = "${backup.schedule.cron:0 0 4 * * ?}")
    public void executeBackup() {
        if (!backupProperties.getSchedule().isEnabled()) {
            log.info("Backup schedule is disabled. Skipping backup.");
            return;
        }

        log.info("=== Starting scheduled MySQL backup job ===");
        
        try {
            // Create MySQL backup
            File backupFile = mySqlBackupService.createBackup();
            log.info("Backup file created successfully: {}", backupFile.getAbsolutePath());
            
            log.info("=== Backup job completed successfully ===");
            
        } catch (Exception e) {
            log.error("Error during backup job execution", e);
            throw new RuntimeException("Backup job failed", e);
        }
    }
}
