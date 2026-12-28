package io.github.alvarobem.opoagent.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.alvarobem.opoagent.support.PostgresTestConfiguration;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
class FlywayMigrationTests {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    Flyway flyway;

    @Test
    void firstMigrationEnablesPgvector() {
        var extensions = jdbc.queryForList("select extname from pg_extension", String.class);

        assertThat(extensions).contains("vector");
    }

    @Test
    void migrationsAreAppliedOnceAndRerunningIsANoOp() {
        var before = jdbc.queryForObject("select count(*) from flyway_schema_history where success", Integer.class);

        var result = flyway.migrate();

        var after = jdbc.queryForObject("select count(*) from flyway_schema_history where success", Integer.class);
        assertThat(result.migrationsExecuted).isZero();
        assertThat(after).isEqualTo(before).isGreaterThanOrEqualTo(1);
    }

    @Test
    void vectorColumnsWith384DimensionsWork() {
        jdbc.execute("create temporary table probe (embedding vector(384))");

        var dims = jdbc.queryForObject("select vector_dims('[1,2,3]'::vector)", Integer.class);

        assertThat(dims).isEqualTo(3);
    }
}
