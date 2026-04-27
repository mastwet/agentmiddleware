package pro.robomaster.aimiddleware.config;

import com.baomidou.dynamic.datasource.DynamicRoutingDataSource;
import com.baomidou.dynamic.datasource.creator.DataSourceProperty;
import com.baomidou.dynamic.datasource.creator.DefaultDataSourceCreator;
import pro.robomaster.aimiddleware.entity.DatasourceConfig;
import pro.robomaster.aimiddleware.mapper.DatasourceConfigMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.List;

/**
 * Initialize datasources on application startup
 * Loads all saved datasource configurations from MariaDB and registers them with DynamicRoutingDataSource
 */
@Slf4j
@Component
public class DataSourceInitRunner implements CommandLineRunner {

    @Autowired
    private DatasourceConfigMapper datasourceConfigMapper;

    @Autowired(required = false)
    private DynamicRoutingDataSource dynamicRoutingDataSource;

    @Autowired(required = false)
    private DefaultDataSourceCreator dataSourceCreator;

    @Override
    public void run(String... args) {
        log.info("Starting datasource initialization...");

        if (dynamicRoutingDataSource == null || dataSourceCreator == null) {
            log.warn("Dynamic datasource not configured, skipping datasource initialization");
            return;
        }

        try {
            // Load all active datasources from database
            List<DatasourceConfig> configs = datasourceConfigMapper.selectList(null);
            
            if (configs == null || configs.isEmpty()) {
                log.info("No datasources found in database");
                return;
            }

            log.info("Found {} datasources to initialize", configs.size());

            int successCount = 0;
            int failCount = 0;

            for (DatasourceConfig config : configs) {
                if (config.getDeleted() != null && config.getDeleted() == 1) {
                    log.debug("Skipping deleted datasource: {}", config.getName());
                    continue;
                }

                try {
                    // Create datasource property object
                    DataSourceProperty property = new DataSourceProperty();
                    property.setUrl(config.getUrl());
                    property.setUsername(config.getUsername());
                    property.setPassword(config.getPassword());
                    property.setDriverClassName(getDriverClassName(config.getType()));
                    property.setPoolName(config.getName());

                    // Create datasource using DefaultDataSourceCreator
                    DataSource dataSource = dataSourceCreator.createDataSource(property);
                    
                    // Add to dynamic routing datasource
                    dynamicRoutingDataSource.addDataSource(config.getName(), dataSource);
                    
                    log.info("Datasource '{}' initialized successfully", config.getName());
                    successCount++;
                    
                } catch (Exception e) {
                    log.error("Failed to initialize datasource '{}': {}", config.getName(), e.getMessage());
                    failCount++;
                }
            }

            log.info("Datasource initialization completed. Success: {}, Failed: {}", successCount, failCount);
            
        } catch (Exception e) {
            log.error("Error during datasource initialization: {}", e.getMessage(), e);
        }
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
