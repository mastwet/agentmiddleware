package pro.robomaster.aimiddleware.sync;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @author mastwet@undifine foundation
 */
@Repository
public class EndpointConfigRepositoryImpl implements EndpointConfigRepository {

    private final JdbcTemplate jdbcTemplate;

    public EndpointConfigRepositoryImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public EndpointConfig findById(Long id) {
        // TODO: implement actual DB query
        return null;
    }

    @Override
    public List<EndpointConfig> findAllEnabled() {
        // TODO: implement actual DB query
        return List.of();
    }
}
