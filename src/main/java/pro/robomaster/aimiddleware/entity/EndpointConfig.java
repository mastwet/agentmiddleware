package pro.robomaster.aimiddleware.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Endpoint configuration entity
 */
@Data
@TableName("endpoint_config")
public class EndpointConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long datasourceId;

    private String endpointCode;

    private String endpointName;

    private String sqlContent;

    private Integer syncIntervalMinutes;

    private Integer rowLimit;

    private Integer timeoutSeconds;

    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}