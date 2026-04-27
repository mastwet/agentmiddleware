-- SQL初始化代码，在项目启动之前，
-- 需要先执行一遍这个。可以用phpadmin或者是datagrip或者dbeaver或者其他是什么数据库工具来执行

-- Create database
CREATE DATABASE IF NOT EXISTS `agent_middleware` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE `agent_middleware`;

-- Create sys_user table
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `username`    VARCHAR(50)  NOT NULL COMMENT 'Username',
    `password`    VARCHAR(100) NOT NULL COMMENT 'Password (BCrypt encrypted)',
    `nickname`    VARCHAR(50)  DEFAULT NULL COMMENT 'Nickname',
    `email`       VARCHAR(100) DEFAULT NULL COMMENT 'Email',
    `phone`       VARCHAR(20)  DEFAULT NULL COMMENT 'Phone',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT 'Status: 0=disabled, 1=enabled',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Create time',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    `deleted`     TINYINT      NOT NULL DEFAULT 0 COMMENT 'Logical delete: 0=active, 1=deleted',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='System user table';

-- Insert default admin user (password: admin, BCrypt encrypted)
INSERT INTO `sys_user` (`username`, `password`, `nickname`, `status`) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'Administrator', 1);

-- Create datasource_config table
DROP TABLE IF EXISTS `datasource_config`;
CREATE TABLE `datasource_config` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `name`         VARCHAR(100) NOT NULL COMMENT 'Datasource name',
    `type`         VARCHAR(20)  NOT NULL COMMENT 'Database type: MYSQL/ORACLE/MSSQL',
    `url`          VARCHAR(500) NOT NULL COMMENT 'JDBC connection URL',
    `username`     VARCHAR(100) NOT NULL COMMENT 'Database username',
    `password`     VARCHAR(255) NOT NULL COMMENT 'Password (encrypted)',
    `pool_config`  JSON         DEFAULT NULL COMMENT 'Connection pool configuration',
    `status`       TINYINT      NOT NULL DEFAULT 1 COMMENT 'Status: 0=disabled, 1=enabled',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Create time',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    `deleted`      TINYINT      NOT NULL DEFAULT 0 COMMENT 'Logical delete: 0=active, 1=deleted',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Datasource configuration table';

-- Create endpoint_config table
DROP TABLE IF EXISTS `endpoint_config`;
CREATE TABLE `endpoint_config` (
    `id`                    BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `datasource_id`        BIGINT       NOT NULL COMMENT 'Reference to datasource_config.id',
    `endpoint_code`         VARCHAR(100) NOT NULL COMMENT 'Unique endpoint code',
    `endpoint_name`        VARCHAR(200) NOT NULL COMMENT 'Endpoint name',
    `sql_content`          TEXT         NOT NULL COMMENT 'SQL query content',
    `sync_interval_minutes` INT          NOT NULL DEFAULT 60 COMMENT 'Sync interval in minutes',
    `row_limit`             INT          NOT NULL DEFAULT 1000 COMMENT 'Maximum rows per sync',
    `timeout_seconds`       INT          NOT NULL DEFAULT 30 COMMENT 'Query timeout in seconds',
    `status`                TINYINT      NOT NULL DEFAULT 1 COMMENT 'Status: 0=disabled, 1=enabled',
    `create_time`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Create time',
    `update_time`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
    `deleted`               TINYINT      NOT NULL DEFAULT 0 COMMENT 'Logical delete: 0=active, 1=deleted',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_endpoint_code` (`endpoint_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Endpoint configuration table';

-- Create sync_log table
DROP TABLE IF EXISTS `sync_log`;
CREATE TABLE `sync_log` (
    `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `endpoint_id`      BIGINT       NOT NULL COMMENT 'Reference to endpoint_config.id',
    `sync_status`      VARCHAR(20)  NOT NULL COMMENT 'Sync status: RUNNING/SUCCESS/FAILED',
    `row_count`        INT          NOT NULL DEFAULT 0 COMMENT 'Number of rows synced',
    `error_message`    TEXT         DEFAULT NULL COMMENT 'Error message if failed',
    `sync_duration_ms` BIGINT       NOT NULL DEFAULT 0 COMMENT 'Sync duration in milliseconds',
    `create_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Create time',
    PRIMARY KEY (`id`),
    KEY `idx_endpoint_id` (`endpoint_id`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Sync execution log table';
