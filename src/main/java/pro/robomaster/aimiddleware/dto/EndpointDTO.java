package pro.robomaster.aimiddleware.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * Endpoint DTO
 */
@Data
public class EndpointDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long datasourceId;

    private String endpointCode;

    private String endpointName;

    private String sqlContent;

    private Integer syncIntervalMinutes;

    private Integer rowLimit;

    private Integer timeoutSeconds;

    private Integer status;
}