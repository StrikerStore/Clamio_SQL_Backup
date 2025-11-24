# Use OpenJDK 17 with MySQL client tools
FROM eclipse-temurin:17-jre

# Install MySQL client tools (includes mysqldump)
RUN apt-get update && \
    apt-get install -y mysql-client && \
    apt-get clean && \
    rm -rf /var/lib/apt/lists/*

# Verify mysqldump is available
RUN which mysqldump && mysqldump --version

# Create app directory
WORKDIR /app

# Copy the JAR file (built by Railway or locally)
COPY target/mysql-backup-scheduler-*.jar app.jar

# Create backups directory
RUN mkdir -p /app/backups

# Expose port (Railway will set PORT env var)
EXPOSE 8080

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]

