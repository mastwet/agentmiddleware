package pro.robomaster.aimiddleware.service;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Read-only agent endpoint data/meta from Redis caches.
 */
@Service
public class AgentQueryService {

    private final RedisTemplate<String, Object> redisTemplate;

    public AgentQueryService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * endpoint:data:{code}
     */
    public Object queryEndpointData(String endpointCode) {
        String key = "endpoint:data:" + endpointCode;
        return redisTemplate.opsForValue().get(key);
    }

    /**
     * endpoint:meta:{code}
     */
    public Object queryEndpointMeta(String endpointCode) {
        String key = "endpoint:meta:" + endpointCode;
        return redisTemplate.opsForValue().get(key);
    }
}
