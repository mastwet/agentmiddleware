package pro.robomaster.aimiddleware.bootstrap;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Handles startup error diagnosis and prints friendly Chinese messages.
 */
public final class StartupErrorHandler {

    private StartupErrorHandler() {
    }

    /**
     * Analyze the exception and print friendly error messages to stderr.
     */
    public static void handleStartupError(Throwable e) {
        String allMessages = collectAllErrorMessages(e);

        if (isMysqlError(allMessages)) {
            printMysqlError();
        } else if (isRedisError(allMessages)) {
            printRedisError();
        } else if (isPortError(allMessages)) {
            printPortError(allMessages);
        } else {
            printGenericError();
        }
    }

    private static void printMysqlError() {
        System.err.println();
        System.err.println("================================================================================");
        System.err.println("  【错误】无法连接到 MySQL 数据库");
        System.err.println("================================================================================");
        System.err.println();
        System.err.println("  应用依赖 MySQL，但连接失败。请检查：");
        System.err.println();
        System.err.println("  1. MySQL 服务是否已启动？");
        System.err.println("     Windows: 运行  net start mysql");
        System.err.println("     或在 服务管理器 中启动 MySQL");
        System.err.println();
        System.err.println("  2. 数据库配置是否正确？（src/main/resources/application.yml）");
        System.err.println("     - 地址: spring.datasource.dynamic.datasource.mysql.url");
        System.err.println("     - 端口: 默认 3306");
        System.err.println("     - 数据库名: 需提前创建");
        System.err.println("     - 用户名/密码: 需与 MySQL 实际账号一致");
        System.err.println();
        System.err.println("  3. 防火墙是否阻止了连接？");
        System.err.println();
        System.err.println("  快速测试: mysql -h localhost -P 3306 -u root -p");
        System.err.println("================================================================================");
    }

    private static void printRedisError() {
        System.err.println();
        System.err.println("================================================================================");
        System.err.println("  【错误】无法连接到 Redis 服务");
        System.err.println("================================================================================");
        System.err.println();
        System.err.println("  应用依赖 Redis，但连接失败。请检查：");
        System.err.println();
        System.err.println("  1. Redis 服务是否已启动？");
        System.err.println("     直接启动: redis-server");
        System.err.println("     Docker:   docker run -d -p 6379:6379 redis");
        System.err.println();
        System.err.println("  2. Redis 配置是否正确？（application.yml）");
        System.err.println("     - spring.data.redis.host (默认 localhost)");
        System.err.println("     - spring.data.redis.port (默认 6379)");
        System.err.println("     - spring.data.redis.password (无密码则留空)");
        System.err.println();
        System.err.println("  快速测试: redis-cli ping  （应返回 PONG）");
        System.err.println("================================================================================");
    }

    private static void printPortError(String allMessages) {
        String port = extractPort(allMessages);
        System.err.println();
        System.err.println("================================================================================");
        System.err.println("  【错误】端口 " + port + " 已被占用");
        System.err.println("================================================================================");
        System.err.println();
        System.err.println("  解决方法：");
        System.err.println();
        System.err.println("  1. 查看占用端口的进程:");
        System.err.println("     netstat -ano | findstr " + port);
        System.err.println("     然后 taskkill /F /PID <进程ID>");
        System.err.println();
        System.err.println("  2. 或修改 application.yml 中的 server.port 为其他端口");
        System.err.println("================================================================================");
    }

    private static void printGenericError() {
        System.err.println();
        System.err.println("================================================================================");
        System.err.println("  【错误】应用启动失败，详见上方堆栈信息");
        System.err.println("================================================================================");
    }

    private static String collectAllErrorMessages(Throwable e) {
        StringBuilder sb = new StringBuilder();
        Throwable current = e;
        while (current != null) {
            String msg = current.getMessage();
            if (msg != null) {
                sb.append(msg).append("\n");
            }
            String typeName = current.getClass().getName();
            sb.append(typeName).append("\n");
            current = current.getCause();
        }
        return sb.toString();
    }

    private static boolean isMysqlError(String allMessages) {
        String lower = allMessages.toLowerCase();
        return lower.contains("communications link failure")
            || lower.contains("connection refused") && lower.contains("mysql")
            || lower.contains("dynamic-datasource create datasource named [mysql] error")
            || lower.contains("com.mysql")
            || lower.contains("mysqlnonregisteringdriver");
    }

    private static boolean isRedisError(String allMessages) {
        String lower = allMessages.toLowerCase();
        return lower.contains("redisconnectionexception")
            || lower.contains("unable to connect to redis")
            || lower.contains("lettuce") && lower.contains("unable to connect")
            || lower.contains("connection refused") && lower.contains("6379");
    }

    private static boolean isPortError(String allMessages) {
        String lower = allMessages.toLowerCase();
        return lower.contains("port") && lower.contains("already in use")
            || lower.contains("bind") && lower.contains("failed")
            || lower.contains("address already in use");
    }

    private static String extractPort(String allMessages) {
        Matcher m = Pattern.compile("port\\s+(\\d+)").matcher(allMessages);
        if (m.find()) return m.group(1);
        m = Pattern.compile(":(\\d{4,5})").matcher(allMessages);
        if (m.find()) return m.group(1);
        return "????";
    }
}
