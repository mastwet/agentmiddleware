package pro.robomaster.aimiddleware.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import pro.robomaster.aimiddleware.entity.EndpointConfig;
import org.apache.ibatis.annotations.Mapper;

/**
 * Endpoint configuration mapper
 */
@Mapper
public interface EndpointConfigMapper extends BaseMapper<EndpointConfig> {
}