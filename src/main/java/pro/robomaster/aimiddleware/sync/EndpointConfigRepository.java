package pro.robomaster.aimiddleware.sync;

import java.util.List;

/**
 * @author mastwet@undifine foundation
 */
public interface EndpointConfigRepository {
    EndpointConfig findById(Long id);
    List<EndpointConfig> findAllEnabled();
}
