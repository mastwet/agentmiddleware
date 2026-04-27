package pro.robomaster.aimiddleware.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * Endpoint preview result DTO
 */
@Data
public class EndpointPreviewResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<String> columns;

    private List<Map<String, Object>> rows;

    private Long totalCount;

    private String errorMessage;
}