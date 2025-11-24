# MySQL Backup Scheduler

A Spring Batch application that automatically creates daily backups of MySQL databases deployed on Railway.

## Features

- ✅ Scheduled daily backups at 4:00 AM (configurable)
- ✅ MySQL database backup using mysqldump
- ✅ Backup files stored locally with timestamps
- ✅ Web interface to view and download backups
- ✅ REST API for backup management
- ✅ Configurable via environment variables

## Prerequisites

1. **Java 17+**
2. **Maven 3.6+**
3. **MySQL client tools** (mysqldump must be available in PATH)

## Configuration

Configure the application using environment variables or `application.properties`:

### Required Environment Variables:

```bash
# MySQL Configuration (Railway)
MYSQL_HOST=your-railway-mysql-host
MYSQL_PORT=3306
MYSQL_DATABASE=your-database-name
MYSQL_USERNAME=your-username
MYSQL_PASSWORD=your-password

# Backup Schedule (Cron expression)
BACKUP_SCHEDULE_CRON=0 0 4 * * ?  # 4 AM daily
BACKUP_SCHEDULE_ENABLED=true

# Local directory for backups (stored in project directory)
BACKUP_TEMP_DIR=backups  # Default: backups folder in project root
```

### MySQL Dump Path

If `mysqldump` is not in your system PATH, set:
```bash
MYSQL_DUMP_PATH=/path/to/mysqldump
```

## Build and Run

### Local Development

```bash
# Build the project
mvn clean package

# Run the application
java -jar target/mysql-backup-scheduler-1.0.0.jar
```

Or run directly with Maven:
```bash
mvn spring-boot:run
```

### Railway Deployment

1. **Push your code to GitHub**

2. **Create a new Railway project** and connect your GitHub repository

3. **Add MySQL service** in Railway (if not already added)

4. **Set Environment Variables** in Railway:
   - `MYSQL_HOST` - Railway will auto-set this to `mysql.railway.internal` if you link MySQL service
   - `MYSQL_PORT` - Usually `3306` (Railway auto-sets if MySQL service is linked)
   - `MYSQL_DATABASE` - Your database name
   - `MYSQL_USERNAME` - MySQL username (usually `root`)
   - `MYSQL_PASSWORD` - MySQL password (Railway auto-sets if MySQL service is linked)
   - `MYSQL_DUMP_PATH` - Leave empty (defaults to `mysqldump` which is in PATH)
   - `BACKUP_TEMP_DIR` - Leave empty (defaults to `backups`)
   - `BACKUP_SCHEDULE_CRON` - Optional (defaults to `0 0 4 * * ?` for 4 AM daily)
   - `BACKUP_SCHEDULE_ENABLED` - Set to `true`

5. **Railway will automatically:**
   - Detect the Dockerfile
   - Build the application
   - Install MySQL client tools
   - Deploy and run the application

6. **Access your application:**
   - Railway provides a public URL (e.g., `https://your-app.railway.app`)
   - Access the web interface at that URL

**Note:** Backups are stored in the ephemeral filesystem and will be lost on restart/redeploy. Download backups via the web interface to save them permanently.

## Web Interface

After starting the application, access the web interface at:
- **http://localhost:8080** (or your configured port)

The web interface allows you to:
- View all backup files with details (filename, size, creation date)
- Download backup files directly
- Refresh the backup list

### API Endpoints

- `GET /api/backups` - List all backup files
- `GET /api/backups/download/{filename}` - Download a specific backup file

## How It Works

1. **Scheduled Execution**: The job runs daily at 4:00 AM (configurable via cron expression)
2. **MySQL Backup**: Uses `mysqldump` to create a SQL dump file with timestamp
3. **Local Storage**: Backup files are saved to the `backups/` folder in your project directory (configurable via `BACKUP_TEMP_DIR`)

## Cron Expression Format

The default cron expression `0 0 4 * * ?` means:
- Second: 0
- Minute: 0
- Hour: 4 (4 AM)
- Day of month: * (every day)
- Month: * (every month)
- Day of week: ? (any day)

## Backup File Naming

Backup files are named with the following format:
```
backup_{database-name}_{timestamp}.sql
```

Example: `backup_mydb_2024-01-15_04-00-00.sql`

## Troubleshooting

### mysqldump not found
**For Local Development:**
- Install MySQL client tools from https://dev.mysql.com/downloads/installer/
- Select "MySQL Command Line Client" during installation
- Add MySQL bin directory to your system PATH
- Or set `MYSQL_DUMP_PATH` environment variable to full path (e.g., `C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqldump.exe`)

**For Railway Deployment:**
- Deploy this application to Railway
- Railway will handle the MySQL connection automatically
- You may need to install MySQL client tools in your Railway service or use a Dockerfile

### Railway MySQL Connection
- Ensure your Railway MySQL instance is accessible from where the application runs
- Check firewall rules and network settings
- Verify connection credentials

### Backup Directory
- Backups are stored in the `backups/` folder in your project directory by default
- The application will automatically create the backup directory if it doesn't exist
- Ensure the application has write permissions to the backup directory
- Monitor disk space as backups accumulate over time
- The `backups/` folder is already excluded from git (see `.gitignore`)

## License

MIT License
