package pro.robomaster.aimiddleware.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Sync execution log entity
 */
@Data
@TableName("sync_log")
public class SyncLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long endpointId;

    private String syncStatus;

    private Integer rowCount;

    private String errorMessage;

    private Long syncDurationMs;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}