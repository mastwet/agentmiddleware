package pro.robomaster.aimiddleware.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import pro.robomaster.aimiddleware.dto.DashboardOverview;
import pro.robomaster.aimiddleware.dto.SyncLogDTO;
import pro.robomaster.aimiddleware.entity.DatasourceConfig;
import pro.robomaster.aimiddleware.entity.EndpointConfig;
import pro.robomaster.aimiddleware.entity.SyncLog;
import pro.robomaster.aimiddleware.mapper.DatasourceConfigMapper;
import pro.robomaster.aimiddleware.mapper.EndpointConfigMapper;
import pro.robomaster.aimiddleware.mapper.SyncLogMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Dashboard service - aggregates data from datasource and endpoint services
 */
@Slf4j
@Service
public class DashboardService {

    @Autowired
    private DatasourceConfigMapper datasourceConfigMapper;

    @Autowired
    private EndpointConfigMapper endpointConfigMapper;

    @Autowired
    private SyncLogMapper syncLogMapper;

    /**
     * Get dashboard overview data
     */
    public DashboardOverview getOverview() {
        DashboardOverview overview = new DashboardOverview();

        // Count datasources
        LambdaQueryWrapper<DatasourceConfig> dsWrapper = new LambdaQueryWrapper<>();
        dsWrapper.eq(DatasourceConfig::getDeleted, 0);
        long datasourceCount = datasourceConfigMapper.selectCount(dsWrapper);
        overview.setDatasourceCount(datasourceCount);

        // Count enabled datasources
        LambdaQueryWrapper<DatasourceConfig> enabledDsWrapper = new LambdaQueryWrapper<>();
        enabledDsWrapper.eq(DatasourceConfig::getDeleted, 0)
                .eq(DatasourceConfig::getStatus, 1);
        long enabledDatasourceCount = datasourceConfigMapper.selectCount(enabledDsWrapper);
        overview.setEnabledDatasourceCount(enabledDatasourceCount);

        // Count endpoints
        LambdaQueryWrapper<EndpointConfig> epWrapper = new LambdaQueryWrapper<>();
        epWrapper.eq(EndpointConfig::getDeleted, 0);
        long endpointCount = endpointConfigMapper.selectCount(epWrapper);
        overview.setEndpointCount(endpointCount);

        // Count enabled endpoints
        LambdaQueryWrapper<EndpointConfig> enabledEpWrapper = new LambdaQueryWrapper<>();
        enabledEpWrapper.eq(EndpointConfig::getDeleted, 0)
                .eq(EndpointConfig::getStatus, 1);
        long enabledEndpointCount = endpointConfigMapper.selectCount(enabledEpWrapper);
        overview.setEnabledEndpointCount(enabledEndpointCount);

        // Get failed sync count
        LambdaQueryWrapper<SyncLog> failedSyncWrapper = new LambdaQueryWrapper<>();
        failedSyncWrapper.eq(SyncLog::getSyncStatus, "failed");
        long failedSyncCount = syncLogMapper.selectCount(failedSyncWrapper);
        overview.setFailedSyncCount(failedSyncCount);

        // Get last sync time
        LambdaQueryWrapper<SyncLog> lastSyncWrapper = new LambdaQueryWrapper<>();
        lastSyncWrapper.orderByDesc(SyncLog::getCreateTime)
                .last("LIMIT 1");
        SyncLog lastSync = syncLogMapper.selectOne(lastSyncWrapper);
        if (lastSync != null) {
            overview.setLastSyncTime(lastSync.getCreateTime());
        }

        // Build datasource list with status
        List<DatasourceConfig> datasources = datasourceConfigMapper.selectList(
                new LambdaQueryWrapper<DatasourceConfig>()
                        .eq(DatasourceConfig::getDeleted, 0)
                        .orderByDesc(DatasourceConfig::getCreateTime)
        );

        List<DashboardOverview.DatasourceStatusInfo> dsStatusList = new ArrayList<>();
        for (DatasourceConfig ds : datasources) {
            DashboardOverview.DatasourceStatusInfo info = new DashboardOverview.DatasourceStatusInfo();
            info.setId(ds.getId());
            info.setName(ds.getName());
            info.setType(ds.getType());
            info.setStatus(ds.getStatus());

            // Count endpoints for this datasource
            LambdaQueryWrapper<EndpointConfig> dsEpWrapper = new LambdaQueryWrapper<>();
            dsEpWrapper.eq(EndpointConfig::getDatasourceId, ds.getId())
                    .eq(EndpointConfig::getDeleted, 0);
            long dsEndpointCount = endpointConfigMapper.selectCount(dsEpWrapper);
            info.setEndpointCount((int) dsEndpointCount);

            // Get last sync time for this datasource's endpoints
            LambdaQueryWrapper<SyncLog> dsLastSyncWrapper = new LambdaQueryWrapper<>();
            dsLastSyncWrapper.inSql(SyncLog::getEndpointId,
                            "SELECT id FROM endpoint_config WHERE datasource_id = " + ds.getId() + " AND deleted = 0")
                    .orderByDesc(SyncLog::getCreateTime)
                    .last("LIMIT 1");
            SyncLog dsLastSync = syncLogMapper.selectOne(dsLastSyncWrapper);
            if (dsLastSync != null) {
                info.setLastSyncTime(dsLastSync.getCreateTime());
            }

            dsStatusList.add(info);
        }
        overview.setDatasources(dsStatusList);

        // Get recent 10 sync logs
        LambdaQueryWrapper<SyncLog> recentLogsWrapper = new LambdaQueryWrapper<>();
        recentLogsWrapper.orderByDesc(SyncLog::getCreateTime)
                .last("LIMIT 10");
        List<SyncLog> recentLogs = syncLogMapper.selectList(recentLogsWrapper);

        List<SyncLogDTO> syncLogDTOs = new ArrayList<>();
        for (SyncLog syncLog : recentLogs) {
            SyncLogDTO dto = new SyncLogDTO();
            dto.setId(syncLog.getId());
            dto.setEndpointId(syncLog.getEndpointId());
            dto.setSyncStatus(syncLog.getSyncStatus() != null ?
                    (syncLog.getSyncStatus().equals("success") ? 1 : syncLog.getSyncStatus().equals("failed") ? 2 : 0) : 0);
            dto.setRowCount(syncLog.getRowCount() != null ? syncLog.getRowCount().longValue() : 0L);
            dto.setErrorMessage(syncLog.getErrorMessage());
            dto.setSyncDurationMs(syncLog.getSyncDurationMs());
            dto.setSyncTime(syncLog.getCreateTime());
            syncLogDTOs.add(dto);
        }
        overview.setRecentSyncLogs(syncLogDTOs);

        return overview;
    }
}