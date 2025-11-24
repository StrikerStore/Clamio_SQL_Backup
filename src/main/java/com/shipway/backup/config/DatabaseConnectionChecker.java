package com.shipway.backup.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;

@Component
public class DatabaseConnectionChecker implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConnectionChecker.class);
    
    @Autowired(required = false)
    private DataSource dataSource;
    
    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) throws Exception {
        log.info("=== Checking Database Connection ===");
        
        if (dataSource == null) {
            log.warn("⚠️  DataSource is not configured. Database connection check skipped.");
            log.warn("   Note: This won't affect backup functionality (uses mysqldump directly)");
            return;
        }
        
        try (Connection connection = dataSource.getConnection()) {
            if (connection != null && !connection.isClosed()) {
                DatabaseMetaData metaData = connection.getMetaData();
                String databaseName = metaData.getDatabaseProductName();
                String databaseVersion = metaData.getDatabaseProductVersion();
                String url = metaData.getURL();
                String username = metaData.getUserName();
                
                log.info("✅ Database connection successful!");
                log.info("   Database: {}", databaseName);
                log.info("   Version: {}", databaseVersion);
                log.info("   URL: {}", url);
                log.info("   Username: {}", username);
                
                // Test a simple query
                if (jdbcTemplate != null) {
                    try {
                        String result = jdbcTemplate.queryForObject("SELECT 1", String.class);
                        log.info("   Query test: ✅ Success (result: {})", result);
                    } catch (Exception e) {
                        log.warn("   Query test: ⚠️  Failed - {}", e.getMessage());
                    }
                }
                
                log.info("=== Database Connection Check Complete ===");
            } else {
                log.warn("⚠️  Database connection failed: Connection is null or closed");
                log.warn("   Note: Backup will still work if mysqldump credentials are correct");
            }
        } catch (Exception e) {
            log.warn("⚠️  Database connection check failed!");
            log.warn("   Error: {}", e.getMessage());
            log.warn("   This is expected if:");
            log.warn("   - Database credentials in spring.datasource.* are incorrect");
            log.warn("   - Database is not accessible from this network");
            log.warn("   Note: This won't prevent backups from working!");
            log.warn("   Backups use mysqldump with backup.mysql.* configuration");
            log.warn("   Please ensure backup.mysql.* credentials in application.properties are correct");
        }
    }
}

