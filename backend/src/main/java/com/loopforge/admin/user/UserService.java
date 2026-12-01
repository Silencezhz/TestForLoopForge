package com.loopforge.admin.user;

import java.util.Optional;

import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final SysUserRepository repository;

    public UserService(SysUserRepository repository) {
        this.repository = repository;
    }

    public Optional<SysUser> findByUsername(String username) {
        return repository.findByUsername(username);
    }

    /**
     * 按 id 加载启用状态的用户；不存在或禁用返回 empty（供鉴权过滤器即时失效）。
     */
    public Optional<SysUser> findActiveById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return repository.findById(id).filter(u -> u.getStatus() != null && u.getStatus() == 1);
    }
}
