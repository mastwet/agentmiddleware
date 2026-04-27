package pro.robomaster.aimiddleware.sync;

import org.springframework.stereotype.Component;

/** Lightweight DS router placeholder to satisfy compile-time wiring. */
@Component
public class DataSourceRouter {
    public void switchTo(String dataSourceName) {
        // In a real app, this would interact with a routing context/aspect.
    }
}
