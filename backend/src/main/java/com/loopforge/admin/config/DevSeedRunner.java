package com.loopforge.admin.config;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.loopforge.admin.user.SysUser;
import com.loopforge.admin.user.SysUserRepository;

/**
 * 仅 dev/test Profile 幂等创建开发种子账号 admin。
 * 生产 Profile 不启用，不写入默认账号。
 */
@Component
@Profile({"dev", "test"})
public class DevSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevSeedRunner.class);

    private static final String DEV_DEFAULT_PASSWORD = "Admin@123456";

    private final SysUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;
    private final Environment environment;

    public DevSeedRunner(SysUserRepository userRepository,
                         PasswordEncoder passwordEncoder,
                         AppProperties appProperties,
                         Environment environment) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        String username = appProperties.getBootstrapAdminUsername() == null
                ? "admin" : appProperties.getBootstrapAdminUsername().trim().toLowerCase();
        if (username.isBlank()) {
            log.warn("APP_BOOTSTRAP_ADMIN_USERNAME is blank; skipping admin seed.");
            return;
        }
        if (userRepository.findByUsername(username).isPresent()) {
            return;
        }
        String password = appProperties.getBootstrapAdminPassword();
        if (password == null || password.isBlank()) {
            if (environment.acceptsProfiles(Profiles.of("dev"))) {
                password = DEV_DEFAULT_PASSWORD;
                log.warn("APP_BOOTSTRAP_ADMIN_PASSWORD not set; using dev-only default password for user '{}'. "
                        + "Never use this default outside local development.", username);
            } else {
                log.warn("APP_BOOTSTRAP_ADMIN_PASSWORD not set; skipping admin seed for user '{}'.", username);
                return;
            }
        }

        SysUser admin = new SysUser();
        admin.setUsername(username);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setDisplayName("管理员");
        admin.setStatus(1);
        admin.setRoles(List.of("ADMIN"));
        userRepository.save(admin);
        log.info("Seeded dev/test admin user '{}'.", username);
    }
}
