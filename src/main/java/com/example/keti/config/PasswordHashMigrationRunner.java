package com.example.keti.config;

import com.example.keti.entity.SysUser;
import com.example.keti.repository.SysUserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PasswordHashMigrationRunner implements ApplicationRunner {

    private final SysUserRepository sysUserRepository;
    private final PasswordEncoder passwordEncoder;

    public PasswordHashMigrationRunner(SysUserRepository sysUserRepository, PasswordEncoder passwordEncoder) {
        this.sysUserRepository = sysUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<SysUser> users = sysUserRepository.findAll();
        boolean changed = false;
        for (SysUser user : users) {
            String stored = user.getPassword();
            if (stored == null || stored.isBlank()) {
                continue;
            }
            if (stored.startsWith("$2a$") || stored.startsWith("$2b$") || stored.startsWith("$2y$")) {
                continue;
            }
            user.setPassword(passwordEncoder.encode(stored));
            changed = true;
        }
        if (changed) {
            sysUserRepository.saveAll(users);
        }
    }
}
