package com.shadowbase.service;

import com.shadowbase.model.QueryResult;
import com.shadowbase.model.ReplayEvent;
import com.shadowbase.model.ShadowEnvironment;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class EnvironmentServiceTest {

    private EnvironmentService environmentService;
    private ReplayerService replayerService;
    private String environmentId;

    @BeforeEach
    void setUp() {
        environmentService = new EnvironmentService();
        replayerService = new ReplayerService(environmentService);
    }

    @AfterEach
    void tearDown() {
        if (environmentId != null) {
            environmentService.destroyEnvironment(environmentId);
        }
    }

    @Test
    void testEnvironmentLifecycleAndReplayBreakingChange() {
        // 1. Create isolated shadow container
        ShadowEnvironment env = environmentService.createEnvironment("Test-Review-Slice");
        assertNotNull(env);
        assertNotNull(env.getId());
        environmentId = env.getId();
        assertEquals("READY", env.getStatus());
        assertTrue(env.getPort() > 0);

        // 2. Verify base schema was initialized
        List<String> tables = env.getTables();
        assertNotNull(tables);
        assertTrue(tables.contains("users"), "users table should be present");
        assertTrue(tables.contains("user_profiles"), "user_profiles table should be present");

        // 3. Verify seed query execution
        QueryResult selectResult = environmentService.executeQuery(
                environmentId,
                "SELECT count(*) as total FROM users"
        );
        assertTrue(selectResult.isSuccess());
        assertFalse(selectResult.getRows().isEmpty());

        // 4. Test pre-migration replay query on user_profiles (should succeed)
        ReplayEvent preEvent = replayerService.replayQuery(
                environmentId,
                "SELECT * FROM user_profiles WHERE user_id = 1",
                "user_profiles",
                "SELECT"
        );
        assertEquals("SUCCESS", preEvent.getStatus());

        // 5. Apply table merge migration (drops user_profiles table)
        String migrationSql = """
            ALTER TABLE users ADD COLUMN IF NOT EXISTS first_name VARCHAR(100);
            ALTER TABLE users ADD COLUMN IF NOT EXISTS last_name VARCHAR(100);
            ALTER TABLE users ADD COLUMN IF NOT EXISTS phone VARCHAR(50);
            ALTER TABLE users ADD COLUMN IF NOT EXISTS address TEXT;
            ALTER TABLE users ADD COLUMN IF NOT EXISTS bio TEXT;

            UPDATE users u
            SET first_name = p.first_name,
                last_name = p.last_name,
                phone = p.phone,
                address = p.address,
                bio = p.bio
            FROM user_profiles p
            WHERE u.id = p.user_id;

            DROP TABLE user_profiles;
        """;

        QueryResult migrationResult = environmentService.applyMigration(environmentId, migrationSql);
        assertTrue(migrationResult.isSuccess(), "Migration should apply successfully: " + migrationResult.getErrorMessage());

        // 6. Test post-migration query on dropped table (should fail and catch breaking error)
        ReplayEvent breakingEvent = replayerService.replayQuery(
                environmentId,
                "SELECT * FROM user_profiles WHERE user_id = 1",
                "user_profiles",
                "SELECT"
        );
        assertEquals("ERROR", breakingEvent.getStatus());
        assertNotNull(breakingEvent.getErrorMessage());
        assertTrue(breakingEvent.getErrorMessage().contains("does not exist"),
                "Error should report missing table: " + breakingEvent.getErrorMessage());

        // 7. Verify updated tables list
        ShadowEnvironment updatedEnv = environmentService.getEnvironment(environmentId);
        assertTrue(updatedEnv.getTables().contains("users"));
        assertFalse(updatedEnv.getTables().contains("user_profiles"));

        // 8. Destroy container
        boolean destroyed = environmentService.destroyEnvironment(environmentId);
        assertTrue(destroyed);
        assertNull(environmentService.getEnvironment(environmentId));
        environmentId = null;
    }
}
