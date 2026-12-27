package com.msustudyzone.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Applies idempotent additive column checks on startup.
 * Does NOT reset or seed user accounts or passwords.
 */
@Component
public class DatabaseInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseInitializer.class);

    private final JdbcTemplate jdbcTemplate;

    public DatabaseInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        migrateSchemaIfNecessary();
    }

    private void migrateSchemaIfNecessary() {
        addColumnIfNotExists("users", "google_id", "VARCHAR(100) NULL UNIQUE");
        addColumnIfNotExists("users", "picture_url", "VARCHAR(500) NULL");
        addColumnIfNotExists("users", "auth_provider", "VARCHAR(20) NOT NULL DEFAULT 'LOCAL'");
        addColumnIfNotExists("study_materials", "material_type", "VARCHAR(50) NOT NULL DEFAULT 'FACULTY_MATERIAL'");
    }

    private void addColumnIfNotExists(String tableName, String columnName, String columnDefinition) {
        try {
            String checkSql = """
                SELECT COUNT(1) FROM information_schema.columns
                WHERE table_schema = current_schema()
                  AND table_name = ?
                  AND column_name = ?
            """;
            Integer count = jdbcTemplate.queryForObject(checkSql, Integer.class, tableName, columnName);
            if (count == null || count == 0) {
                log.info("Migrating schema: adding column '{}' to '{}' table", columnName, tableName);
                jdbcTemplate.execute("ALTER TABLE " + tableName + " ADD COLUMN IF NOT EXISTS " + columnName + " " + columnDefinition);
                log.info("Successfully added column '{}' to '{}' table", columnName, tableName);
            }
        } catch (Exception e) {
            log.warn("Could not check or add column '{}' to table '{}': {}", columnName, tableName, e.getMessage());
        }
    }
}
