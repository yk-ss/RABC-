package com.example.keti.service.impl;

import com.example.keti.common.BizException;
import com.example.keti.entity.SysUser;
import com.example.keti.repository.RbacQueryRepository;
import com.example.keti.repository.SysUserRepository;
import com.example.keti.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DbUserService implements UserService {

    private final SysUserRepository sysUserRepository;
    private final RbacQueryRepository rbacQueryRepository;
    private final PasswordEncoder passwordEncoder;

    public DbUserService(SysUserRepository sysUserRepository,
                         RbacQueryRepository rbacQueryRepository,
                         PasswordEncoder passwordEncoder) {
        this.sysUserRepository = sysUserRepository;
        this.rbacQueryRepository = rbacQueryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public SysUser validateAndGet(String username, String password) {
        SysUser user = sysUserRepository.findByUsername(username)
                .orElseThrow(() -> new BizException(4002, "用户名或密码错误"));
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(4003, "用户已禁用");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BizException(4002, "用户名或密码错误");
        }
        fillRolesAndPermissions(user);
        return user;
    }

    @Override
    public SysUser getById(Long id) {
        if (id == null) {
            return null;
        }
        SysUser user = sysUserRepository.findById(id).orElse(null);
        if (user == null) {
            return null;
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            return null;
        }
        fillRolesAndPermissions(user);
        return user;
    }

    @Override
    public List<String> getMenusByUserId(Long userId) {
        return rbacQueryRepository.findMenuPathsByUserId(userId);
    }

    @Override
    public void verifyPassword(Long userId, String rawPassword) {
        if (userId == null) {
            throw new BizException(4010, "未登录");
        }
        SysUser user = sysUserRepository.findById(userId)
                .orElseThrow(() -> new BizException(4007, "用户不存在或已禁用"));
        if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw new BizException(4002, "用户名或密码错误");
        }
    }

    private void fillRolesAndPermissions(SysUser user) {
        Long userId = user.getId();
        if (userId == null) {
            throw new BizException(5001, "用户ID不能为空");
        }
        List<String> roles = rbacQueryRepository.findRoleCodesByUserId(userId);
        List<String> permissions = rbacQueryRepository.findPermissionCodesByUserId(userId);
        user.setRoles(roles);
        user.setPermissions(permissions);
    }
}
