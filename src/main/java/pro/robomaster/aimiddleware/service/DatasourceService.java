package pro.robomaster.aimiddleware.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.dynamic.datasource.DynamicRoutingDataSource;
import com.baomidou.dynamic.datasource.creator.DataSourceProperty;
import com.baomidou.dynamic.datasource.creator.DefaultDataSourceCreator;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import pro.robomaster.aimiddleware.common.Result;
import pro.robomaster.aimiddleware.common.ResultCode;
import pro.robomaster.aimiddleware.dto.DatasourceDTO;
import pro.robomaster.aimiddleware.dto.DatasourceTestResult;
import pro.robomaster.aimiddleware.entity.DatasourceConfig;
import pro.robomaster.aimiddleware.entity.EndpointConfig;
import pro.robomaster.aimiddleware.mapper.DatasourceConfigMapper;
import pro.robomaster.aimiddleware.mapper.EndpointConfigMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Datasource management service
 */
@Slf4j
@Service
public class DatasourceService {

    private static final Pattern DATASOURCE_NAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]+$");
    private static final String PASSWORD_MASK = "********";

    @Autowired
    private DatasourceConfigMapper datasourceConfigMapper;

    @Autowired
    private EndpointConfigMapper endpointConfigMapper;

    @Autowired(required = false)
    private DynamicRoutingDataSource dynamicRoutingDataSource;

    @Autowired(required = false)
    private DefaultDataSourceCreator dataSourceCreator;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    /**
     * Add a new datasource
     */
    @Transactional(rollbackFor = Exception.class)
    public Result<DatasourceDTO> addDatasource(DatasourceDTO dto) {
        // Validate datasource name
        if (!StringUtils.hasText(dto.getName())) {
            return Result.fail(ResultCode.BAD_REQUEST.getCode(), "Datasource name is required");
        }

        if (!DATASOURCE_NAME_PATTERN.matcher(dto.getName()).matches()) {
            return Result.fail(ResultCode.BAD_REQUEST.getCode(), 
                "Datasource name must match pattern: ^[a-zA-Z0-9_]+$");
        }

        // Check if name already exists
        LambdaQueryWrapper<DatasourceConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DatasourceConfig::getName, dto.getName())
               .eq(DatasourceConfig::getDeleted, 0);
        if (datasourceConfigMapper.selectCount(wrapper) > 0) {
            return Result.fail(ResultCode.DATASOURCE_NAME_EXISTS);
        }

        // Create entity
        DatasourceConfig config = new DatasourceConfig();
        BeanUtils.copyProperties(dto, config);
        // Encrypt password (allow empty password for datasources that don't require authentication)
        if (StringUtils.hasText(dto.getPassword())) {
            config.setPassword(passwordEncoder.encode(dto.getPassword()));
        } else {
            config.setPassword("");
        }
        config.setStatus(1);
        
        // Convert pool config to JSON string
        if (dto.getPoolConfig() != null) {
            config.setPoolConfig(JSON.toJSONString(dto.getPoolConfig()));
        }

        // Save to database
        datasourceConfigMapper.insert(config);

        // Register with dynamic datasource
        if (dynamicRoutingDataSource != null && dataSourceCreator != null) {
            try {
                DataSource newDataSource = createDataSource(config);
                dynamicRoutingDataSource.addDataSource(config.getName(), newDataSource);
                log.info("Datasource '{}' registered successfully", config.getName());
            } catch (Exception e) {
                log.error("Failed to register datasource '{}': {}", config.getName(), e.getMessage());
                // Don't fail the operation, but log the error
            }
        }

        // Return DTO with masked password
        DatasourceDTO result = convertToDTO(config);
        return Result.success(result);
    }

    /**
     * Update an existing datasource
     */
    @Transactional(rollbackFor = Exception.class)
    public Result<DatasourceDTO> updateDatasource(Long id, DatasourceDTO dto) {
        // Check if datasource exists
        DatasourceConfig existing = datasourceConfigMapper.selectById(id);
        if (existing == null || existing.getDeleted() == 1) {
            return Result.fail(ResultCode.DATASOURCE_NOT_FOUND);
        }

        // Validate name if changed
        if (StringUtils.hasText(dto.getName()) && !dto.getName().equals(existing.getName())) {
            if (!DATASOURCE_NAME_PATTERN.matcher(dto.getName()).matches()) {
                return Result.fail(ResultCode.BAD_REQUEST.getCode(), 
                    "Datasource name must match pattern: ^[a-zA-Z0-9_]+$");
            }
            
            LambdaQueryWrapper<DatasourceConfig> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(DatasourceConfig::getName, dto.getName())
                   .eq(DatasourceConfig::getDeleted, 0)
                   .ne(DatasourceConfig::getId, id);
            if (datasourceConfigMapper.selectCount(wrapper) > 0) {
                return Result.fail(ResultCode.DATASOURCE_NAME_EXISTS);
            }
        }

        // Update fields
        if (StringUtils.hasText(dto.getName())) {
            existing.setName(dto.getName());
        }
        if (StringUtils.hasText(dto.getType())) {
            existing.setType(dto.getType());
        }
        if (StringUtils.hasText(dto.getUrl())) {
            existing.setUrl(dto.getUrl());
        }
        if (StringUtils.hasText(dto.getUsername())) {
            existing.setUsername(dto.getUsername());
        }
        if (dto.getPassword() != null && !PASSWORD_MASK.equals(dto.getPassword())) {
            if (StringUtils.hasText(dto.getPassword())) {
                existing.setPassword(passwordEncoder.encode(dto.getPassword()));
            } else {
                existing.setPassword("");
            }
        }
        if (dto.getStatus() != null) {
            existing.setStatus(dto.getStatus());
        }
        if (dto.getPoolConfig() != null) {
            existing.setPoolConfig(JSON.toJSONString(dto.getPoolConfig()));
        }

        // Save to database
        datasourceConfigMapper.updateById(existing);

        // Refresh dynamic datasource
        if (dynamicRoutingDataSource != null && dataSourceCreator != null) {
            String oldName = existing.getName();
            synchronized (dynamicRoutingDataSource) {
                try {
                    // Remove old datasource
                    dynamicRoutingDataSource.removeDataSource(oldName);
                    
                    // Create and add new datasource
                    DataSource newDataSource = createDataSource(existing);
                    dynamicRoutingDataSource.addDataSource(existing.getName(), newDataSource);
                    log.info("Datasource '{}' refreshed successfully", existing.getName());
                } catch (Exception e) {
                    log.error("Failed to refresh datasource '{}': {}", existing.getName(), e.getMessage());
                }
            }
        }

        // Return updated DTO with masked password
        DatasourceDTO result = convertToDTO(existing);
        return Result.success(result);
    }

    /**
     * Delete a datasource (soft delete)
     */
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> deleteDatasource(Long id) {
        // Check if datasource exists
        DatasourceConfig existing = datasourceConfigMapper.selectById(id);
        if (existing == null || existing.getDeleted() == 1) {
            return Result.fail(ResultCode.DATASOURCE_NOT_FOUND);
        }

        // Check if datasource is in use by any endpoint
        LambdaQueryWrapper<EndpointConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(EndpointConfig::getDatasourceId, id)
               .eq(EndpointConfig::getDeleted, 0);
        if (endpointConfigMapper.selectCount(wrapper) > 0) {
            return Result.fail(ResultCode.DATASOURCE_IN_USE);
        }

        // Remove from dynamic datasource first
        if (dynamicRoutingDataSource != null) {
            synchronized (dynamicRoutingDataSource) {
                try {
                    dynamicRoutingDataSource.removeDataSource(existing.getName());
                    log.info("Datasource '{}' removed from dynamic routing", existing.getName());
                } catch (Exception e) {
                    log.error("Failed to remove datasource '{}': {}", existing.getName(), e.getMessage());
                }
            }
        }

        // Soft delete
        existing.setStatus(0);
        datasourceConfigMapper.updateById(existing);
        datasourceConfigMapper.deleteById(id);

        return Result.success();
    }

    /**
     * List all datasources with status
     */
    public Result<List<DatasourceDTO>> listDatasources() {
        LambdaQueryWrapper<DatasourceConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DatasourceConfig::getDeleted, 0)
               .orderByDesc(DatasourceConfig::getCreateTime);
        
        List<DatasourceConfig> configs = datasourceConfigMapper.selectList(wrapper);
        List<DatasourceDTO> dtos = new ArrayList<>();

        for (DatasourceConfig config : configs) {
            DatasourceDTO dto = convertToDTO(config);
            
            // Check if registered in dynamic datasource
            if (dynamicRoutingDataSource != null) {
                DataSource ds = dynamicRoutingDataSource.getDataSource(config.getName());
                dto.setStatus(ds != null ? 1 : 0);
            }
            
            dtos.add(dto);
        }

        return Result.success(dtos);
    }

    /**
     * Get datasource detail by ID
     */
    public Result<DatasourceDTO> getDatasource(Long id) {
        DatasourceConfig config = datasourceConfigMapper.selectById(id);
        if (config == null || config.getDeleted() == 1) {
            return Result.fail(ResultCode.DATASOURCE_NOT_FOUND);
        }

        DatasourceDTO dto = convertToDTO(config);
        return Result.success(dto);
    }

    /**
     * Test datasource connection
     */
    public Result<DatasourceTestResult> testConnection(Long id) {
        DatasourceConfig config = datasourceConfigMapper.selectById(id);
        if (config == null || config.getDeleted() == 1) {
            return Result.fail(ResultCode.DATASOURCE_NOT_FOUND);
        }

        DatasourceTestResult result = new DatasourceTestResult();

        // Get the datasource from dynamic routing or create temporary one
        DataSource dataSource = null;
        boolean isTemporary = false;
        
        if (dynamicRoutingDataSource != null) {
            dataSource = dynamicRoutingDataSource.getDataSource(config.getName());
        }
        
        if (dataSource == null) {
            // Create temporary datasource for testing
            try {
                dataSource = createDataSource(config);
                isTemporary = true;
            } catch (Exception e) {
                log.error("Failed to create test datasource: {}", e.getMessage());
                result.setConnected(false);
                result.setErrorMessage("Failed to create datasource: " + e.getMessage());
                return Result.fail(ResultCode.DATASOURCE_CONNECTION_FAILED.getCode(), 
                    result.getErrorMessage());
            }
        }

        // Test connection
        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData metaData = conn.getMetaData();
            result.setConnected(true);
            result.setDatabaseProductName(metaData.getDatabaseProductName());
            result.setDatabaseProductVersion(metaData.getDatabaseProductVersion());
            result.setDriverName(metaData.getDriverName());
        } catch (Exception e) {
            log.error("Connection test failed for datasource '{}': {}", config.getName(), e.getMessage());
            result.setConnected(false);
            result.setErrorMessage(e.getMessage());
            return Result.fail(ResultCode.DATASOURCE_CONNECTION_FAILED.getCode(), 
                result.getErrorMessage());
        } finally {
            // Clean up temporary datasource
            if (isTemporary && dataSource != null) {
                try {
                    // Close the datasource if it has a close method
                    if (dataSource instanceof AutoCloseable) {
                        ((AutoCloseable) dataSource).close();
                    }
                } catch (Exception e) {
                    log.warn("Failed to close temporary datasource: {}", e.getMessage());
                }
            }
        }

        return Result.success(result);
    }

    /**
     * Get all tables from a datasource
     */
    public Result<List<String>> getTables(Long id) {
        DatasourceConfig config = datasourceConfigMapper.selectById(id);
        if (config == null || config.getDeleted() == 1) {
            return Result.fail(ResultCode.DATASOURCE_NOT_FOUND);
        }

        List<String> tables = new ArrayList<>();
        DataSource dataSource = null;
        
        if (dynamicRoutingDataSource != null) {
            dataSource = dynamicRoutingDataSource.getDataSource(config.getName());
        }

        if (dataSource == null) {
            return Result.fail(ResultCode.DATASOURCE_CONNECTION_FAILED.getCode(), 
                "Datasource not registered or available");
        }

        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData metaData = conn.getMetaData();
            String[] types = {"TABLE"};
            try (ResultSet rs = metaData.getTables(null, null, "%", types)) {
                while (rs.next()) {
                    String tableName = rs.getString("TABLE_NAME");
                    tables.add(tableName);
                }
            }
        } catch (Exception e) {
            log.error("Failed to get tables from datasource '{}': {}", config.getName(), e.getMessage());
            return Result.fail(ResultCode.DATASOURCE_CONNECTION_FAILED.getCode(), 
                "Failed to get tables: " + e.getMessage());
        }

        return Result.success(tables);
    }

    /**
     * Get all columns for a specific table
     */
    public Result<List<Map<String, Object>>> getColumns(Long id, String tableName) {
        DatasourceConfig config = datasourceConfigMapper.selectById(id);
        if (config == null || config.getDeleted() == 1) {
            return Result.fail(ResultCode.DATASOURCE_NOT_FOUND);
        }

        if (!StringUtils.hasText(tableName)) {
            return Result.fail(ResultCode.BAD_REQUEST.getCode(), "Table name is required");
        }

        List<Map<String, Object>> columns = new ArrayList<>();
        DataSource dataSource = null;
        
        if (dynamicRoutingDataSource != null) {
            dataSource = dynamicRoutingDataSource.getDataSource(config.getName());
        }

        if (dataSource == null) {
            return Result.fail(ResultCode.DATASOURCE_CONNECTION_FAILED.getCode(), 
                "Datasource not registered or available");
        }

        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData metaData = conn.getMetaData();
            try (ResultSet rs = metaData.getColumns(null, null, tableName, "%")) {
                while (rs.next()) {
                    Map<String, Object> column = new HashMap<>();
                    column.put("name", rs.getString("COLUMN_NAME"));
                    column.put("type", rs.getString("TYPE_NAME"));
                    column.put("size", rs.getInt("COLUMN_SIZE"));
                    column.put("nullable", rs.getBoolean("NULLABLE"));
                    column.put("defaultValue", rs.getString("COLUMN_DEF"));
                    column.put("ordinal", rs.getInt("ORDINAL_POSITION"));
                    columns.add(column);
                }
            }
        } catch (Exception e) {
            log.error("Failed to get columns for table '{}' from datasource '{}': {}", 
                tableName, config.getName(), e.getMessage());
            return Result.fail(ResultCode.DATASOURCE_CONNECTION_FAILED.getCode(), 
                "Failed to get columns: " + e.getMessage());
        }

        return Result.success(columns);
    }

    /**
     * Convert DatasourceConfig to DatasourceDTO with password masked
     */
    private DatasourceDTO convertToDTO(DatasourceConfig config) {
        DatasourceDTO dto = new DatasourceDTO();
        BeanUtils.copyProperties(config, dto);
        dto.setPassword(StringUtils.hasText(config.getPassword()) ? PASSWORD_MASK : "");
        
        if (StringUtils.hasText(config.getPoolConfig())) {
            dto.setPoolConfig(JSON.parseObject(config.getPoolConfig(), Map.class));
        }
        
        return dto;
    }

    /**
     * Create a DataSource from DatasourceConfig using DefaultDataSourceCreator
     */
    private DataSource createDataSource(DatasourceConfig config) {
        DataSourceProperty property = new DataSourceProperty();
        property.setUrl(config.getUrl());
        property.setUsername(config.getUsername());
        property.setPassword(config.getPassword());
        property.setDriverClassName(getDriverClassName(config.getType()));
        property.setPoolName(config.getName());
        
        // Pool config is handled by the underlying connection pool with sensible defaults
        // The DataSourceCreator will use the appropriate creator based on available libraries

        return dataSourceCreator.createDataSource(property);
    }

    /**
     * Get driver class name by database type
     */
    private String getDriverClassName(String type) {
        if (type == null) {
            return "com.mysql.cj.jdbc.Driver";
        }
        
        switch (type.toLowerCase()) {
            case "oracle":
                return "oracle.jdbc.OracleDriver";
            case "mssql":
            case "sqlserver":
                return "com.microsoft.sqlserver.jdbc.SQLServerDriver";
            case "mysql":
            default:
                return "com.mysql.cj.jdbc.Driver";
        }
    }
}
