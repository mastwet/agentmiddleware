package pro.robomaster.aimiddleware.config;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import redis.embedded.RedisServer;

/**
 * Embedded Redis configuration for development.
 * Starts an in-memory Redis server on application startup.
 * 
 * Control via application.yml:
 *   redis:
 *     embedded:
 *       enabled: true   # set false to use external Redis
 */
@Configuration
@ConditionalOnProperty(name = "redis.embedded.enabled", havingValue = "true", matchIfMissing = true)
public class EmbeddedRedisConfig {

    @Value("${spring.data.redis.port:6379}")
    private int redisPort;

    private RedisServer redisServer;

    @PostConstruct
    public void startEmbeddedRedis() {
        try {
            redisServer = new RedisServer(redisPort);
            redisServer.start();
            System.out.println("[Embedded Redis] Started on port " + redisPort);
        } catch (Exception e) {
            System.err.println("[Embedded Redis] Failed to start on port " + redisPort + ": " + e.getMessage());
            throw new RuntimeException("Failed to start embedded Redis", e);
        }
    }

    @PreDestroy
    public void stopEmbeddedRedis() {
        if (redisServer != null && redisServer.isActive()) {
            redisServer.stop();
            System.out.println("[Embedded Redis] Stopped");
        }
    }
}
