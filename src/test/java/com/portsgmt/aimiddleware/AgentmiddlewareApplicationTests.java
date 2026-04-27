package pro.robomaster.aimiddleware;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

/**
 * Application context load test
 * Uses H2 in-memory database for testing without requiring external database
 */
@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.dynamic.enabled=false",
    "spring.datasource.dynamic.strict=false"
})
class AgentmiddlewareApplicationTests {

    @Test
    void contextLoads() {
    }

}
