package pro.robomaster.aimiddleware.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Dashboard overview DTO
 */
@Data
public class DashboardOverview implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long datasourceCount;

    private Long enabledDatasourceCount;

    private Long endpointCount;

    private Long enabledEndpointCount;

    private LocalDateTime lastSyncTime;

    private Long failedSyncCount;

    private List<DatasourceStatusInfo> datasources;

    private List<SyncLogDTO> recentSyncLogs;

    /**
     * Datasource status info for dashboard display
     */
    @Data
    public static class DatasourceStatusInfo implements Serializable {

        private static final long serialVersionUID = 1L;

        private Long id;

        private String name;

        private String type;

        private Integer status;

        private Integer endpointCount;

        private LocalDateTime lastSyncTime;
    }
}