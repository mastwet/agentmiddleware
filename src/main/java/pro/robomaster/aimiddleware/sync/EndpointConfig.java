package pro.robomaster.aimiddleware.sync;

import java.util.Objects;

/**
 * @author mastwet@undifine foundation
 */
public class EndpointConfig {
    private Long id;
    private String endpointCode;
    private String dataSourceName;
    private String selectSql;
    private int timeoutSeconds;
    private int rowLimit;
    private long syncIntervalMs;
    private boolean enabled;

    public EndpointConfig(Long id, String endpointCode, String dataSourceName, String selectSql,
                          int timeoutSeconds, int rowLimit, long syncIntervalMs, boolean enabled) {
        this.id = id;
        this.endpointCode = endpointCode;
        this.dataSourceName = dataSourceName;
        this.selectSql = selectSql;
        this.timeoutSeconds = timeoutSeconds;
        this.rowLimit = rowLimit;
        this.syncIntervalMs = syncIntervalMs;
        this.enabled = enabled;
    }

    public Long getId() { return id; }
    public String getEndpointCode() { return endpointCode; }
    public String getDataSourceName() { return dataSourceName; }
    public String getSelectSql() { return selectSql; }
    public int getTimeoutSeconds() { return timeoutSeconds; }
    public int getRowLimit() { return rowLimit; }
    public long getSyncIntervalMs() { return syncIntervalMs; }
    public boolean isEnabled() { return enabled; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EndpointConfig that = (EndpointConfig) o;
        return timeoutSeconds == that.timeoutSeconds && rowLimit == that.rowLimit && syncIntervalMs == that.syncIntervalMs && enabled == that.enabled && Objects.equals(id, that.id) && Objects.equals(endpointCode, that.endpointCode) && Objects.equals(dataSourceName, that.dataSourceName) && Objects.equals(selectSql, that.selectSql);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, endpointCode, dataSourceName, selectSql, timeoutSeconds, rowLimit, syncIntervalMs, enabled);
    }
}
