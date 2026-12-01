package com.loopforge.admin.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class AuthPropertiesTest {

    @Test
    void rejectsMissingSecret() {
        AuthProperties props = new AuthProperties();
        props.setJwtSecret("");
        assertThatThrownBy(props::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsShortSecret() {
        AuthProperties props = new AuthProperties();
        props.setJwtSecret("short");
        assertThatThrownBy(props::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsLowBcryptCost() {
        AuthProperties props = new AuthProperties();
        props.setJwtSecret("0123456789abcdef0123456789abcdef"); // 32 bytes
        props.setBcryptCost(4);
        assertThatThrownBy(props::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void acceptsValidConfiguration() {
        AuthProperties props = new AuthProperties();
        props.setJwtSecret("0123456789abcdef0123456789abcdef"); // 32 bytes
        props.setBcryptCost(10);
        props.afterPropertiesSet(); // should not throw
    }
}
