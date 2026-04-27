package pro.robomaster.aimiddleware;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import pro.robomaster.aimiddleware.bootstrap.StartupErrorHandler;

/**
 * @author mastwet@undifine foundation
 */
@SpringBootApplication
@MapperScan("pro.robomaster.aimiddleware.mapper")
public class AgentmiddlewareApplication {

    public static void main(String[] args) {
        try {
            SpringApplication.run(AgentmiddlewareApplication.class, args);
        } catch (Exception e) {
            System.err.println();
            e.printStackTrace();
            StartupErrorHandler.handleStartupError(e);
            System.exit(1);
        }
    }
}
