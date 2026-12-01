-- 用户登录系统 · 初始化迁移（MySQL 8 / H2 2.x MODE=MySQL 双库兼容）
-- 仅使用 CREATE TABLE + 独立 CREATE INDEX，不写 ENGINE/CHARSET/ON UPDATE。

CREATE TABLE sys_user (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  username      VARCHAR(64)  NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  display_name  VARCHAR(64)  NULL,
  status        TINYINT      NOT NULL DEFAULT 1,
  roles         VARCHAR(255) NOT NULL DEFAULT '',
  created_at    DATETIME     NOT NULL,
  updated_at    DATETIME     NOT NULL,
  PRIMARY KEY (id)
);
CREATE UNIQUE INDEX uk_sys_user_username ON sys_user (username);

CREATE TABLE login_log (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  username    VARCHAR(64)  NOT NULL,
  ip          VARCHAR(64)  NULL,
  user_agent  VARCHAR(255) NULL,
  success     TINYINT      NOT NULL,
  fail_reason VARCHAR(128) NULL,
  created_at  DATETIME     NOT NULL,
  PRIMARY KEY (id)
);
CREATE INDEX idx_login_log_username_created ON login_log (username, created_at);
CREATE INDEX idx_login_log_created ON login_log (created_at);

CREATE TABLE auth_token_blacklist (
  jti        VARCHAR(36) NOT NULL,
  user_id    BIGINT      NOT NULL,
  expires_at DATETIME    NOT NULL,
  revoked_at DATETIME    NOT NULL,
  PRIMARY KEY (jti)
);
CREATE INDEX idx_blacklist_expires ON auth_token_blacklist (expires_at);

CREATE TABLE login_lock (
  username     VARCHAR(64) NOT NULL,
  fail_count   INT         NOT NULL DEFAULT 0,
  window_start DATETIME    NOT NULL,
  locked_until DATETIME    NULL,
  updated_at   DATETIME    NOT NULL,
  PRIMARY KEY (username)
);
