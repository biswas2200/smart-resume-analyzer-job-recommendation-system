package com.resumeanalyser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs every migration on an empty PostgreSQL and lets Hibernate check the entities against
 * the result ({@code ddl-auto: validate}), which is what a new install does at start-up.
 * Needs a real, empty database, so it only runs when MIGRATION_TEST_DB_URL names one (CI does).
 */
@DataJpaTest(properties = {
        "spring.datasource.url=${MIGRATION_TEST_DB_URL}",
        "spring.datasource.username=postgres",
        "spring.datasource.password=postgres"})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EnabledIfEnvironmentVariable(named = "MIGRATION_TEST_DB_URL", matches = ".+")
class MigrationsTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void everyMigrationAppliesToAnEmptyDatabaseAndMatchesTheEntities() {
        Integer failed = jdbc.queryForObject(
                "SELECT count(*) FROM flyway_schema_history WHERE NOT success", Integer.class);

        assertThat(failed).isZero();
    }
}
