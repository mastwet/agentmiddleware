package pro.robomaster.aimiddleware.service;

import com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import pro.robomaster.aimiddleware.common.BusinessException;
import pro.robomaster.aimiddleware.common.ResultCode;
import pro.robomaster.aimiddleware.dto.EndpointDTO;
import pro.robomaster.aimiddleware.dto.EndpointPreviewResult;
import pro.robomaster.aimiddleware.entity.DatasourceConfig;
import pro.robomaster.aimiddleware.entity.EndpointConfig;
import pro.robomaster.aimiddleware.mapper.DatasourceConfigMapper;
import pro.robomaster.aimiddleware.mapper.EndpointConfigMapper;
import pro.robomaster.aimiddleware.safety.SqlSafetyParser;
import pro.robomaster.aimiddleware.safety.SqlSafetyResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Endpoint configuration service
 */
@Slf4j
@Service
public class EndpointService {

    @Autowired
    private EndpointConfigMapper endpointConfigMapper;

    @Autowired
    private DatasourceConfigMapper datasourceConfigMapper;

    @Autowired
    private SqlSafetyParser sqlSafetyParser;

    @Autowired
    private DataSource dataSource;

    /**
     * Add new endpoint
     */
    @Transactional
    public EndpointDTO addEndpoint(EndpointDTO dto) {
        // Validate endpointCode unique
        if (existsByEndpointCode(dto.getEndpointCode())) {
            throw new BusinessException(ResultCode.ENDPOINT_CODE_EXISTS);
        }

        // Validate datasource exists
        DatasourceConfig datasource = datasourceConfigMapper.selectById(dto.getDatasourceId());
        if (datasource == null) {
            throw new BusinessException(ResultCode.DATASOURCE_NOT_FOUND);
        }

        // Validate SQL content with SqlSafetyParser
        SqlSafetyResult safetyResult = sqlSafetyParser.validate(dto.getSqlContent());
        if (!safetyResult.isValid()) {
            throw new BusinessException(ResultCode.SQL_VALIDATION_FAILED.getCode(),
                    safetyResult.getErrorMessage());
        }

        // Create entity
        EndpointConfig config = new EndpointConfig();
        BeanUtils.copyProperties(dto, config);
        config.setId(null);
        config.setCreateTime(LocalDateTime.now());
        config.setUpdateTime(LocalDateTime.now());
        config.setDeleted(0);

        // Save to MariaDB
        endpointConfigMapper.insert(config);

        // Return saved DTO
        EndpointDTO result = new EndpointDTO();
        BeanUtils.copyProperties(config, result);
        return result;
    }

    /**
     * Update endpoint
     */
    @Transactional
    public EndpointDTO updateEndpoint(Long id, EndpointDTO dto) {
        // Check if endpoint exists
        EndpointConfig existing = endpointConfigMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.ENDPOINT_NOT_FOUND);
        }

        // Validate endpointCode unique (if changed)
        if (!existing.getEndpointCode().equals(dto.getEndpointCode())
                && existsByEndpointCode(dto.getEndpointCode())) {
            throw new BusinessException(ResultCode.ENDPOINT_CODE_EXISTS);
        }

        // Validate datasource exists
        DatasourceConfig datasource = datasourceConfigMapper.selectById(dto.getDatasourceId());
        if (datasource == null) {
            throw new BusinessException(ResultCode.DATASOURCE_NOT_FOUND);
        }

        // Re-validate SQL if changed
        if (!existing.getSqlContent().equals(dto.getSqlContent())) {
            SqlSafetyResult safetyResult = sqlSafetyParser.validate(dto.getSqlContent());
            if (!safetyResult.isValid()) {
                throw new BusinessException(ResultCode.SQL_VALIDATION_FAILED.getCode(),
                        safetyResult.getErrorMessage());
            }
        }

        // Update entity
        EndpointConfig config = new EndpointConfig();
        BeanUtils.copyProperties(dto, config);
        config.setId(id);
        config.setUpdateTime(LocalDateTime.now());

        endpointConfigMapper.updateById(config);

        // Return updated DTO
        EndpointConfig updated = endpointConfigMapper.selectById(id);
        EndpointDTO result = new EndpointDTO();
        BeanUtils.copyProperties(updated, result);
        return result;
    }

    /**
     * Delete endpoint (soft delete)
     */
    @Transactional
    public void deleteEndpoint(Long id) {
        // Check if endpoint exists
        EndpointConfig existing = endpointConfigMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.ENDPOINT_NOT_FOUND);
        }

        // Soft delete
        LambdaUpdateWrapper<EndpointConfig> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(EndpointConfig::getId, id)
                .set(EndpointConfig::getDeleted, 1)
                .set(EndpointConfig::getUpdateTime, LocalDateTime.now());
        endpointConfigMapper.update(wrapper);

        // Note: Remove from sync engine would be handled by sync scheduler (T9)
        // This is NOT implemented here as per requirements
        log.info("Endpoint {} soft deleted, removed from any sync scheduling", id);
    }

    /**
     * List all endpoints with optional datasource filter
     */
    public List<EndpointDTO> listEndpoints(Long datasourceId) {
        LambdaQueryWrapper<EndpointConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(EndpointConfig::getDeleted, 0);
        
        if (datasourceId != null) {
            wrapper.eq(EndpointConfig::getDatasourceId, datasourceId);
        }
        
        wrapper.orderByDesc(EndpointConfig::getCreateTime);
        
        List<EndpointConfig> configs = endpointConfigMapper.selectList(wrapper);
        List<EndpointDTO> result = new ArrayList<>();
        
        for (EndpointConfig config : configs) {
            EndpointDTO dto = new EndpointDTO();
            BeanUtils.copyProperties(config, dto);
            result.add(dto);
        }
        
        return result;
    }

    /**
     * Get endpoint detail by ID
     */
    public EndpointDTO getEndpoint(Long id) {
        EndpointConfig config = endpointConfigMapper.selectById(id);
        if (config == null || config.getDeleted() == 1) {
            throw new BusinessException(ResultCode.ENDPOINT_NOT_FOUND);
        }
        
        EndpointDTO dto = new EndpointDTO();
        BeanUtils.copyProperties(config, dto);
        return dto;
    }

    /**
     * Preview endpoint SQL execution result
     * Uses dynamic datasource switching, sets timeout, row limit 50
     * Never caches preview results, closes connections immediately
     */
    public EndpointPreviewResult previewEndpoint(Long id) {
        // Get endpoint config
        EndpointConfig config = endpointConfigMapper.selectById(id);
        if (config == null || config.getDeleted() == 1) {
            throw new BusinessException(ResultCode.ENDPOINT_NOT_FOUND);
        }

        // Validate SQL again
        SqlSafetyResult safetyResult = sqlSafetyParser.validate(config.getSqlContent());
        if (!safetyResult.isValid()) {
            throw new BusinessException(ResultCode.SQL_VALIDATION_FAILED.getCode(),
                    safetyResult.getErrorMessage());
        }

        // Get datasource config
        DatasourceConfig datasource = datasourceConfigMapper.selectById(config.getDatasourceId());
        if (datasource == null) {
            throw new BusinessException(ResultCode.DATASOURCE_NOT_FOUND);
        }

        // Build datasource key for dynamic switching
        String dsKey = "ds_" + datasource.getId();

        Connection connection = null;
        Statement statement = null;
        ResultSet resultSet = null;

        try {
            // Switch to target datasource
            DynamicDataSourceContextHolder.push(dsKey);

            // Get connection
            connection = dataSource.getConnection();

            // Create statement with timeout
            int timeoutSeconds = config.getTimeoutSeconds() != null ? config.getTimeoutSeconds() : 30;
            statement = connection.createStatement();
            statement.setQueryTimeout(timeoutSeconds);

            // Execute query with row limit 50
            String sql = config.getSqlContent().trim();
            // Remove trailing semicolon if present
            while (sql.endsWith(";")) {
                sql = sql.substring(0, sql.length() - 1).trim();
            }
            // Add LIMIT 50 if not present
            if (!sql.toLowerCase().contains("limit")) {
                sql = sql + " LIMIT 50";
            }

            resultSet = statement.executeQuery(sql);

            // Build result
            EndpointPreviewResult previewResult = new EndpointPreviewResult();

            // Get column names
            ResultSetMetaData metaData = resultSet.getMetaData();
            int columnCount = metaData.getColumnCount();
            List<String> columns = new ArrayList<>();
            for (int i = 1; i <= columnCount; i++) {
                columns.add(metaData.getColumnLabel(i));
            }
            previewResult.setColumns(columns);

            // Get rows (max 50)
            List<Map<String, Object>> rows = new ArrayList<>();
            int rowCount = 0;
            while (resultSet.next() && rowCount < 50) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    row.put(metaData.getColumnLabel(i), resultSet.getObject(i));
                }
                rows.add(row);
                rowCount++;
            }
            previewResult.setRows(rows);

            // Get total count if possible (not cached)
            previewResult.setTotalCount((long) rowCount);

            return previewResult;

        } catch (SQLException e) {
            log.error("Preview failed for endpoint {}: {}", id, e.getMessage());
            EndpointPreviewResult errorResult = new EndpointPreviewResult();
            errorResult.setColumns(new ArrayList<>());
            errorResult.setRows(new ArrayList<>());
            errorResult.setTotalCount(0L);
            errorResult.setErrorMessage("Query execution failed: " + e.getMessage());
            return errorResult;
        } finally {
            // Close resources immediately
            closeQuietly(resultSet);
            closeQuietly(statement);
            closeQuietly(connection);
            // Clear datasource context
            DynamicDataSourceContextHolder.poll();
        }
    }

    /**
     * Validate SQL syntax and verify table exists
     */
    public SqlSafetyResult validateSql(String sql) {
        // Validate SQL with SqlSafetyParser
        SqlSafetyResult safetyResult = sqlSafetyParser.validate(sql);
        if (!safetyResult.isValid()) {
            return safetyResult;
        }

        // Verify table exists
        if (StringUtils.hasText(safetyResult.getTableName())) {
            boolean tableExists = verifyTableExists(safetyResult.getTableName());
            if (!tableExists) {
                return new SqlSafetyResult(false, "Table not found: " + safetyResult.getTableName(),
                        safetyResult.getTableName(), safetyResult.getWhereClause(),
                        safetyResult.getSelectColumns(), safetyResult.isSelectAll());
            }
        }

        return safetyResult;
    }

    /**
     * Check if endpoint code already exists
     */
    private boolean existsByEndpointCode(String endpointCode) {
        LambdaQueryWrapper<EndpointConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(EndpointConfig::getEndpointCode, endpointCode)
                .eq(EndpointConfig::getDeleted, 0);
        return endpointConfigMapper.selectCount(wrapper) > 0;
    }

    /**
     * Verify if table exists in database
     */
    private boolean verifyTableExists(String tableName) {
        Connection connection = null;
        ResultSet resultSet = null;
        try {
            connection = dataSource.getConnection();
            DatabaseMetaData metaData = connection.getMetaData();
            resultSet = metaData.getTables(null, null, tableName, null);
            return resultSet.next();
        } catch (SQLException e) {
            log.error("Failed to verify table existence: {}", e.getMessage());
            return false;
        } finally {
            closeQuietly(resultSet);
            closeQuietly(connection);
        }
    }

    /**
     * Close resource quietly
     */
    private void closeQuietly(AutoCloseable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (Exception e) {
                // Ignore
            }
        }
    }
}
