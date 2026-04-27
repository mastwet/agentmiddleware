package pro.robomaster.aimiddleware.sync;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Sync engine responsible for periodically syncing endpoint data and caching results in Redis.
 * This class is a pragmatic implementation focused on the required behaviors.
 */
@Service
public class SyncEngineService {

    private static final long MIN_INTERVAL_MS = 60_000; // 1 minute

    private final RedisTemplate<String, String> redisTemplate;
    private final JdbcTemplate jdbcTemplate;
    private final ThreadPoolTaskScheduler scheduler;
    private final ObjectMapper objectMapper;

    // Lightweight registries to support dynamic scheduling and concurrency
    private final ConcurrentHashMap<Long, Future<?>> scheduledTasks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Object> inProgressLocks = new ConcurrentHashMap<>();

    // Repositories / helpers (assumed to exist in the project)
    private final EndpointConfigRepository endpointConfigRepository;
    private final SyncLogRepository syncLogRepository;
    private final DataSourceRouter dataSourceRouter; // hypothetical router to switch DS via @DS

    @Autowired
    public SyncEngineService(
            RedisTemplate<String, String> redisTemplate,
            JdbcTemplate jdbcTemplate,
            ThreadPoolTaskScheduler scheduler,
            ObjectMapper objectMapper,
            EndpointConfigRepository endpointConfigRepository,
            SyncLogRepository syncLogRepository,
            DataSourceRouter dataSourceRouter) {
        this.redisTemplate = redisTemplate;
        this.jdbcTemplate = jdbcTemplate;
        this.scheduler = scheduler;
        this.objectMapper = objectMapper;
        this.endpointConfigRepository = endpointConfigRepository;
        this.syncLogRepository = syncLogRepository;
        this.dataSourceRouter = dataSourceRouter;
    }

    public void registerSyncTask(EndpointConfig endpoint) {
        if (endpoint == null || endpoint.getId() == null) return;
        long intervalMs = Math.max(endpoint.getSyncIntervalMs(), MIN_INTERVAL_MS);
        Runnable task = () -> executeSync(endpoint.getId());
        Future<?> future = scheduler.scheduleAtFixedRate(task, intervalMs);
        scheduledTasks.put(endpoint.getId(), future);
    }

    public void unregisterSyncTask(Long endpointId) {
        Future<?> future = scheduledTasks.remove(endpointId);
        if (future != null) {
            future.cancel(true);
        }
        inProgressLocks.remove(endpointId);
    }

    public void updateSyncTask(EndpointConfig endpoint) {
        if (endpoint == null) return;
        unregisterSyncTask(endpoint.getId());
        registerSyncTask(endpoint);
    }

    public void executeSync(Long endpointId) {
        if (endpointId == null) return;
        Object lock = inProgressLocks.computeIfAbsent(endpointId, k -> new Object());
        synchronized (lock) {
            // double-check: if somehow another thread is finished, this guard protects re-entry
            try {
                EndpointConfig endpoint = endpointConfigRepository.findById(endpointId);
                if (endpoint == null || !endpoint.isEnabled()) {
                    return;
                }

                // Switch to the endpoint's datasource context
                if (endpoint.getDataSourceName() != null) {
                    dataSourceRouter.switchTo(endpoint.getDataSourceName());
                }

                // Build and validate SQL
                String sql = endpoint.getSelectSql();
                int timeoutSec = Math.max(1, endpoint.getTimeoutSeconds());
                int rowLimit = Math.max(1, endpoint.getRowLimit());
                String safeSql = SqlSafetyParser.validateSelectSql(sql, rowLimit);

                // Configure timeout on JDBC
                jdbcTemplate.setQueryTimeout(timeoutSec);

                // Execute query
                List<Map<String, Object>> rows = jdbcTemplate.queryForList(safeSql);

                // Serialize result to JSON
                String jsonData = objectMapper.writeValueAsString(rows);

                // Persist to Redis cache: endpoint:data:{code}
                String code = endpoint.getEndpointCode();
                redisTemplate.opsForValue().set("endpoint:data:" + code, jsonData);

                // Persist metadata to Redis: endpoint:meta:{code}
                HashOperations<String, String, String> hashOps = redisTemplate.opsForHash();
                String lastSync = new Date().toString();
                hashOps.put("endpoint:meta:" + code, "lastSyncTime", lastSync);
                hashOps.put("endpoint:meta:" + code, "rowCount", String.valueOf(rows.size()));
                hashOps.put("endpoint:meta:" + code, "status", "OK");

                // Persist sync log entry
                SyncLog log = new SyncLog(endpointId, new Date(), rows.size(), "OK");
                syncLogRepository.save(log);
            } catch (Exception ex) {
                // On failure: keep previous cached data, log error
                String code = (endpointId != null) ? endpointConfigRepository.findById(endpointId).getEndpointCode() : null;
                // best-effort log
                if (code != null) {
                    SyncLog log = new SyncLog(endpointId, new Date(), -1, "ERROR: " + ex.getMessage());
                    try { syncLogRepository.save(log); } catch (Exception ignored) {}
                }
            } finally {
                // release lock - keep inProgress flag true until next run
            }
        }
    }

    public String getEndpointData(String endpointCode) {
        if (endpointCode == null) return null;
        return redisTemplate.opsForValue().get("endpoint:data:" + endpointCode);
    }

    public Map<String, String> getEndpointMeta(String endpointCode) {
        if (endpointCode == null) return null;
        HashOperations<String, String, String> hashOps = redisTemplate.opsForHash();
        Map<String, String> map = new HashMap<>();
        Map<String, String> entries = hashOps.entries("endpoint:meta:" + endpointCode);
        if (entries != null) map.putAll(entries);
        return map;
    }

    public void startAllSyncTasks() {
        List<EndpointConfig> endpoints = endpointConfigRepository.findAllEnabled();
        for (EndpointConfig ep : endpoints) {
            registerSyncTask(ep);
        }
    }

    public void shutdownAllSyncTasks() {
        for (Long id : scheduledTasks.keySet()) {
            unregisterSyncTask(id);
        }
        scheduledTasks.clear();
    }
}
