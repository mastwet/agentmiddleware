package pro.robomaster.aimiddleware.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.Map;

/**
 * Datasource DTO
 */
@Data
public class DatasourceDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String name;

    private String type;

    private String url;

    private String username;

    private String password;

    private Map<String, Object> poolConfig;

    private Integer status;
}