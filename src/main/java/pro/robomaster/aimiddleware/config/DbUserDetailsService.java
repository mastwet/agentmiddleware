package pro.robomaster.aimiddleware.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import pro.robomaster.aimiddleware.entity.SysUser;
import pro.robomaster.aimiddleware.mapper.SysUserMapper;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * Database-backed UserDetailsService implementation.
 * Loads user details from sys_user table.
 */
@Service
public class DbUserDetailsService implements UserDetailsService {

    private final SysUserMapper sysUserMapper;

    public DbUserDetailsService(SysUserMapper sysUserMapper) {
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // Query user by username, ensuring not logically deleted
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUser::getUsername, username)
                   .eq(SysUser::getDeleted, 0);

        SysUser sysUser = sysUserMapper.selectOne(queryWrapper);

        if (sysUser == null) {
            throw new UsernameNotFoundException("User not found: " + username);
        }

        // Check if user is enabled (status=1 means enabled)
        if (sysUser.getStatus() != 1) {
            throw new DisabledException("User account is disabled: " + username);
        }

        // Convert SysUser to Spring Security UserDetails with ADMIN authority
        return User.builder()
                .username(sysUser.getUsername())
                .password(sysUser.getPassword())
                .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .accountExpired(false)
                .accountLocked(false)
                .credentialsExpired(false)
                .disabled(false)
                .build();
    }
}