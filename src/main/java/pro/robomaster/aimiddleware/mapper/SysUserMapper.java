package pro.robomaster.aimiddleware.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import pro.robomaster.aimiddleware.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/**
 * User mapper - use @DS to switch datasources
 * @DS("mysql") - use MySQL datasource
 * @DS("oracle") - use Oracle datasource
 * @DS("mssql") - use MSSQL datasource
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    // Example: Use MySQL datasource
    @DS("mysql")
    default Long countByMysql() {
        return selectCount(null);
    }

    // Example: Use Oracle datasource
    @DS("oracle")
    default Long countByOracle() {
        return selectCount(null);
    }

    // Example: Use MSSQL datasource
    @DS("mssql")
    default Long countByMssql() {
        return selectCount(null);
    }
}
