package pro.robomaster.aimiddleware.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * Datasource connection test result DTO
 */
@Data
public class DatasourceTestResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private Boolean connected;

    private String databaseProductName;

    private String databaseProductVersion;

    private String driverName;

    private String errorMessage;
}