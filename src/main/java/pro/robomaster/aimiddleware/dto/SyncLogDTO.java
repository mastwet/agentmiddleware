package pro.robomaster.aimiddleware.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Sync log DTO
 */
@Data
public class SyncLogDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long endpointId;

    private Integer syncStatus;

    private Long rowCount;

    private String errorMessage;

    private Long syncDurationMs;

    private LocalDateTime syncTime;
}