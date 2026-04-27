package pro.robomaster.aimiddleware.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import pro.robomaster.aimiddleware.entity.SyncLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * Sync execution log mapper
 */
@Mapper
public interface SyncLogMapper extends BaseMapper<SyncLog> {
}