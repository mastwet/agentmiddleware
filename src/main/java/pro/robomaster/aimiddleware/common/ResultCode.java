package pro.robomaster.aimiddleware.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Response status codes
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(200, "Success"),
    FAILURE(500, "Internal Server Error"),
    BAD_REQUEST(400, "Bad Request"),
    UNAUTHORIZED(401, "Unauthorized"),
    FORBIDDEN(403, "Forbidden"),
    NOT_FOUND(404, "Not Found"),
    METHOD_NOT_ALLOWED(405, "Method Not Allowed"),
    CONFLICT(409, "Conflict"),

    // Business error codes (1000+)
    USER_NOT_FOUND(1001, "User not found"),
    USER_ALREADY_EXISTS(1002, "User already exists"),
    PASSWORD_ERROR(1003, "Incorrect password"),
    TOKEN_EXPIRED(1004, "Token expired"),
    TOKEN_INVALID(1005, "Invalid token"),

    // Database error codes (2000+)
    DATABASE_ERROR(2001, "Database error"),

    // Datasource errors (2000+)
    DATASOURCE_NOT_FOUND(2002, "数据源不存在"),
    DATASOURCE_CONNECTION_FAILED(2003, "数据源连接失败"),
    DATASOURCE_NAME_EXISTS(2004, "数据源名称已存在"),
    DATASOURCE_IN_USE(2005, "数据源正在使用中，无法删除"),

    // Endpoint errors (3000+)
    ENDPOINT_NOT_FOUND(3001, "端点不存在"),
    ENDPOINT_CODE_EXISTS(3002, "端点编码已存在"),
    SQL_VALIDATION_FAILED(3003, "SQL验证失败"),
    SQL_NOT_SELECT(3004, "仅允许SELECT查询"),
    SQL_MULTI_TABLE(3005, "仅允许单表查询"),
    SQL_HAS_SUBQUERY(3006, "不允许子查询"),
    SQL_DANGEROUS_FUNCTION(3007, "包含危险函数"),

    // Sync errors (4000+)
    SYNC_IN_PROGRESS(4001, "同步正在进行中"),
    SYNC_FAILED(4002, "同步失败"),
    SYNC_INTERVAL_TOO_SHORT(4003, "同步间隔不能少于1分钟"),

    // Agent API errors (5000+)
    ENDPOINT_DATA_NOT_READY(5001, "端点数据尚未就绪"),
    RATE_LIMIT_EXCEEDED(5002, "请求频率超限");

    private final int code;
    private final String message;
}
