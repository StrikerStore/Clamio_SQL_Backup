package com.shipway.backup.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "backup")
public class BackupProperties {
    
    private Mysql mysql = new Mysql();
    private Schedule schedule = new Schedule();
    private Local local = new Local();
    
    public BackupProperties() {
        // Ensure nested objects are initialized
        if (this.local == null) {
            this.local = new Local();
        }
        if (this.mysql == null) {
            this.mysql = new Mysql();
        }
        if (this.schedule == null) {
            this.schedule = new Schedule();
        }
    }
    
    public Mysql getMysql() {
        return mysql;
    }

    public void setMysql(Mysql mysql) {
        this.mysql = mysql;
    }

    public Schedule getSchedule() {
        return schedule;
    }

    public void setSchedule(Schedule schedule) {
        this.schedule = schedule;
    }

    public Local getLocal() {
        return local;
    }

    public void setLocal(Local local) {
        this.local = local;
    }

    public static class Mysql {
        private String host;
        private int port;
        private String database;
        private String username;
        private String password;
        private String dumpPath;

        public String getHost() {
            return host;
        }

        public void setHost(String host) {
            this.host = host;
        }

        public int getPort() {
            return port;
        }

        public void setPort(int port) {
            this.port = port;
        }

        public String getDatabase() {
            return database;
        }

        public void setDatabase(String database) {
            this.database = database;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getDumpPath() {
            return dumpPath;
        }

        public void setDumpPath(String dumpPath) {
            this.dumpPath = dumpPath;
        }
    }
    
    public static class Schedule {
        private String cron;
        private boolean enabled;

        public String getCron() {
            return cron;
        }

        public void setCron(String cron) {
            this.cron = cron;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
    
    public static class Local {
        private String tempDirectory;
        private int maxBackups = 10; // Default: keep 10 most recent backups

        public String getTempDirectory() {
            return tempDirectory;
        }

        public void setTempDirectory(String tempDirectory) {
            this.tempDirectory = tempDirectory;
        }

        public int getMaxBackups() {
            return maxBackups;
        }

        public void setMaxBackups(int maxBackups) {
            this.maxBackups = maxBackups;
        }
    }
}
