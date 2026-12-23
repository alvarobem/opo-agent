package io.github.alvarobem.opoagent;

import io.github.alvarobem.opoagent.support.PostgresTestConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
class OpoAgentApplicationTests {

    @Test
    void contextLoadsWithoutApiKey() {
    }
}
