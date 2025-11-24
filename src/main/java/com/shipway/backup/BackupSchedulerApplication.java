package com.shipway.backup;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;
import com.shipway.backup.config.BackupProperties;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(BackupProperties.class)
public class BackupSchedulerApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackupSchedulerApplication.class, args);
    }
}

