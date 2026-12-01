package com.loopforge.admin.auth;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "login_lock")
public class LoginLock {

    @Id
    @Column(name = "username", length = 64)
    private String username;

    @Column(name = "fail_count", nullable = false)
    private Integer failCount;

    @Column(name = "window_start", nullable = false)
    private LocalDateTime windowStart;

    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public LoginLock() {
    }

    public LoginLock(String username, Integer failCount, LocalDateTime windowStart,
                     LocalDateTime lockedUntil, LocalDateTime updatedAt) {
        this.username = username;
        this.failCount = failCount;
        this.windowStart = windowStart;
        this.lockedUntil = lockedUntil;
        this.updatedAt = updatedAt;
    }

    public String getUsername() {
        return username;
    }

    public Integer getFailCount() {
        return failCount;
    }

    public void setFailCount(Integer failCount) {
        this.failCount = failCount;
    }

    public LocalDateTime getWindowStart() {
        return windowStart;
    }

    public void setWindowStart(LocalDateTime windowStart) {
        this.windowStart = windowStart;
    }

    public LocalDateTime getLockedUntil() {
        return lockedUntil;
    }

    public void setLockedUntil(LocalDateTime lockedUntil) {
        this.lockedUntil = lockedUntil;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
