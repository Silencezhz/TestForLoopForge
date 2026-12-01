package com.loopforge.admin.auth;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface LoginLockRepository extends JpaRepository<LoginLock, String> {

    /**
     * 行锁读取，用于失败计数原子更新，防止并发绕过阈值。
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LoginLock l where l.username = :username")
    Optional<LoginLock> findForUpdate(@Param("username") String username);
}
