package com.shadowbase.service;

import com.shadowbase.model.MigrationRecord;
import com.shadowbase.model.QueryResult;
import com.shadowbase.model.ShadowEnvironment;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EnvironmentService {

    private static final Logger log = LoggerFactory.getLogger(EnvironmentService.class);
    private static final String DEFAULT_POSTGRES_IMAGE = "postgres:17-alpine";

    static {
        // Ensure compatibility with modern Docker Desktop 29+ (requires API >= 1.40)
        System.setProperty("api.version", "1.44");
        System.setProperty("docker.api.version", "1.44");
    }

    private final Map<String, RunningInstance> instances = new ConcurrentHashMap<>();

    private static class RunningInstance {
        final PostgreSQLContainer<?> container;
        final ShadowEnvironment metadata;

        RunningInstance(PostgreSQLContainer<?> container, ShadowEnvironment metadata) {
            this.container = container;
            this.metadata = metadata;
        }
    }

    public synchronized ShadowEnvironment createEnvironment(String name) {
        String id = "env-" + UUID.randomUUID().toString().substring(0, 8);
        String envName = (name != null && !name.trim().isEmpty()) ? name.trim() : "Shadow-DB-" + id;

        log.info("Starting new isolated shadow database container for environment {}", id);

        PostgreSQLContainer<?> container = new PostgreSQLContainer<>(DockerImageName.parse(DEFAULT_POSTGRES_IMAGE))
                .withDatabaseName("shadowbase_shadow")
                .withUsername("shadow_user")
                .withPassword("shadow_pass");

        ShadowEnvironment env = new ShadowEnvironment(
                id, envName, null, "INITIALIZING", null, 0,
                "shadowbase_shadow", "shadow_user", "shadow_pass",
                null, Instant.now()
        );

        try {
            container.start();

            String containerId = container.getContainerId();
            String host = container.getHost();
            int port = container.getFirstMappedPort();
            String jdbcUrl = container.getJdbcUrl();

            env.setContainerId(containerId);
            env.setHost(host);
            env.setPort(port);
            env.setJdbcUrl(jdbcUrl);

            instances.put(id, new RunningInstance(container, env));

            // Initialize base schema and table list
            initializeBaseSchema(id);
            refreshTableList(id);

            // Mark READY only after BOTH container startup AND schema initialization succeed
            env.setStatus("READY");
            log.info("Environment {} initialized successfully and marked READY on port {}", id, port);
            return env;

        } catch (Exception e) {
            log.error("Failed to provision environment {}: {}", id, e.getMessage(), e);
            env.setStatus("FAILED");
            env.setInitializationError("Failed to initialize baseline schema: " + e.getMessage());
            try {
                container.stop();
            } catch (Exception stopEx) {
                log.warn("Error stopping failed container {}: {}", id, stopEx.getMessage());
            }
            instances.remove(id);
            throw new IllegalStateException("Environment initialization failed: " + e.getMessage(), e);
        }
    }

    public List<ShadowEnvironment> listEnvironments() {
        List<ShadowEnvironment> result = new ArrayList<>();
        for (RunningInstance inst : instances.values()) {
            refreshTableList(inst.metadata.getId());
            result.add(inst.metadata);
        }
        return result;
    }

    public ShadowEnvironment getEnvironment(String id) {
        RunningInstance inst = instances.get(id);
        if (inst == null) {
            return null;
        }
        refreshTableList(id);
        return inst.metadata;
    }

    public synchronized boolean destroyEnvironment(String id) {
        RunningInstance inst = instances.remove(id);
        if (inst == null) {
            return false;
        }
        try {
            log.info("Stopping and removing container for environment {}", id);
            inst.metadata.setStatus("STOPPED");
            inst.container.stop();
            return true;
        } catch (Exception e) {
            log.error("Error stopping container for environment {}: {}", id, e.getMessage(), e);
            return false;
        }
    }

    public QueryResult executeQuery(String id, String sql) {
        RunningInstance inst = instances.get(id);
        if (inst == null) {
            return QueryResult.error(sql, "Environment not found: " + id, null, null, 0);
        }

        long start = System.currentTimeMillis();
        String cleanSql = (sql != null) ? sql.trim() : "";
        if (cleanSql.isEmpty()) {
            return QueryResult.error(sql, "SQL query cannot be empty", null, null, 0);
        }

        try (Connection conn = DriverManager.getConnection(
                inst.metadata.getJdbcUrl(),
                inst.metadata.getUsername(),
                inst.metadata.getPassword())) {

            try (Statement stmt = conn.createStatement()) {
                boolean hasResultSet = stmt.execute(cleanSql);
                if (hasResultSet) {
                    try (ResultSet rs = stmt.getResultSet()) {
                        ResultSetMetaData md = rs.getMetaData();
                        int colCount = md.getColumnCount();
                        List<String> columns = new ArrayList<>();
                        for (int i = 1; i <= colCount; i++) {
                            columns.add(md.getColumnLabel(i));
                        }

                        List<Map<String, Object>> rows = new ArrayList<>();
                        while (rs.next()) {
                            Map<String, Object> row = new LinkedHashMap<>();
                            for (int i = 1; i <= colCount; i++) {
                                row.put(columns.get(i - 1), rs.getObject(i));
                            }
                            rows.add(row);
                        }
                        long duration = System.currentTimeMillis() - start;
                        return QueryResult.success(cleanSql, rows.size(), columns, rows, duration);
                    }
                } else {
                    int affected = stmt.getUpdateCount();
                    long duration = System.currentTimeMillis() - start;
                    refreshTableList(id);
                    return QueryResult.success(cleanSql, affected, Collections.emptyList(), Collections.emptyList(), duration);
                }
            }

        } catch (SQLException e) {
            long duration = System.currentTimeMillis() - start;
            log.warn("SQL execution error in env {}: {}", id, e.getMessage());
            return QueryResult.error(cleanSql, e.getMessage(), e.getSQLState(), e.getErrorCode(), duration);
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - start;
            log.error("Execution failure in env {}: {}", id, e.getMessage(), e);
            return QueryResult.error(cleanSql, e.getMessage(), null, null, duration);
        }
    }

    public QueryResult applyMigration(String id, String migrationSql) {
        RunningInstance inst = instances.get(id);
        if (inst == null) {
            return QueryResult.error(migrationSql, "Environment not found: " + id, null, null, 0);
        }

        long start = System.currentTimeMillis();
        boolean isNonTransactional = migrationSql.trim().toUpperCase().startsWith("VACUUM")
                || migrationSql.trim().toUpperCase().startsWith("CREATE DATABASE")
                || migrationSql.trim().toUpperCase().startsWith("DROP DATABASE");

        try (Connection conn = DriverManager.getConnection(
                inst.metadata.getJdbcUrl(),
                inst.metadata.getUsername(),
                inst.metadata.getPassword())) {

            conn.setAutoCommit(isNonTransactional);
            try (Statement stmt = conn.createStatement()) {
                stmt.execute(migrationSql);
                if (!isNonTransactional) {
                    conn.commit();
                }
                long duration = System.currentTimeMillis() - start;

                inst.metadata.setMigrationApplied(true);
                inst.metadata.setLastMigrationError(null);
                inst.metadata.getMigrationHistory().add(new MigrationRecord(
                        "mig-" + System.currentTimeMillis(),
                        Instant.now(),
                        migrationSql.trim().substring(0, Math.min(migrationSql.trim().length(), 120)),
                        duration,
                        true,
                        null
                ));
                refreshTableList(id);

                return QueryResult.success(migrationSql, 1, List.of("status"), List.of(Map.of("status", "MIGRATION_SUCCESS")), duration);
            } catch (SQLException e) {
                if (!isNonTransactional) {
                    try {
                        conn.rollback();
                    } catch (SQLException ignored) {
                    }
                }
                long duration = System.currentTimeMillis() - start;
                inst.metadata.setLastMigrationError(e.getMessage());
                inst.metadata.getMigrationHistory().add(new MigrationRecord(
                        "mig-" + System.currentTimeMillis(),
                        Instant.now(),
                        migrationSql.trim().substring(0, Math.min(migrationSql.trim().length(), 120)),
                        duration,
                        false,
                        e.getMessage()
                ));
                return QueryResult.error(migrationSql, e.getMessage(), e.getSQLState(), e.getErrorCode(), duration);
            }

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - start;
            inst.metadata.setLastMigrationError(e.getMessage());
            inst.metadata.getMigrationHistory().add(new MigrationRecord(
                    "mig-" + System.currentTimeMillis(),
                    Instant.now(),
                    migrationSql.trim().substring(0, Math.min(migrationSql.trim().length(), 120)),
                    duration,
                    false,
                    e.getMessage()
            ));
            return QueryResult.error(migrationSql, e.getMessage(), null, null, duration);
        }
    }

    private void initializeBaseSchema(String id) {
        try {
            ClassPathResource resource = new ClassPathResource("db/migration/V1__init_schema.sql");
            try (InputStream is = resource.getInputStream()) {
                String schemaSql = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                RunningInstance inst = instances.get(id);
                if (inst != null) {
                    try (Connection conn = DriverManager.getConnection(
                            inst.metadata.getJdbcUrl(),
                            inst.metadata.getUsername(),
                            inst.metadata.getPassword());
                         Statement stmt = conn.createStatement()) {
                        stmt.execute(schemaSql);
                        log.info("Base schema V1 applied to environment {}", id);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to initialize base schema for {}: {}", id, e.getMessage(), e);
            throw new IllegalStateException("Base schema initialization failed: " + e.getMessage(), e);
        }
    }

    public void refreshTableList(String id) {
        RunningInstance inst = instances.get(id);
        if (inst == null) return;

        List<String> tables = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(
                inst.metadata.getJdbcUrl(),
                inst.metadata.getUsername(),
                inst.metadata.getPassword());
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public' ORDER BY table_name")) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tables.add(rs.getString("table_name"));
                }
            }
            inst.metadata.setTables(tables);
        } catch (Exception e) {
            log.warn("Could not refresh tables for {}: {}", id, e.getMessage());
        }
    }

    @PreDestroy
    public void cleanupAll() {
        log.info("Cleaning up all shadow database containers...");
        for (String id : new ArrayList<>(instances.keySet())) {
            destroyEnvironment(id);
        }
    }
}
