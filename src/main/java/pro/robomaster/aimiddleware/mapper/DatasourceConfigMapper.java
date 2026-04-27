package pro.robomaster.aimiddleware.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import pro.robomaster.aimiddleware.entity.DatasourceConfig;
import org.apache.ibatis.annotations.Mapper;

/**
 * Datasource configuration mapper
 */
@Mapper
public interface DatasourceConfigMapper extends BaseMapper<DatasourceConfig> {
}