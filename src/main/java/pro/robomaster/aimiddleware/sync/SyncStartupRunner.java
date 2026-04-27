package pro.robomaster.aimiddleware.sync;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * @author mastwet@undifine foundation
 */
@Component
public class SyncStartupRunner implements CommandLineRunner {

    private final SyncEngineService syncEngineService;

    @Autowired
    public SyncStartupRunner(SyncEngineService syncEngineService) {
        this.syncEngineService = syncEngineService;
    }

    @Override
    public void run(String... args) {
        // Start all sync tasks on boot
        syncEngineService.startAllSyncTasks();
    }
}
