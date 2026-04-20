package com.example.keti.service;

import com.example.keti.entity.SysUser;

import java.util.List;

public interface UserService {
    SysUser validateAndGet(String username, String password);

    SysUser getById(Long id);

    List<String> getMenusByUserId(Long userId);

    void verifyPassword(Long userId, String rawPassword);
}
