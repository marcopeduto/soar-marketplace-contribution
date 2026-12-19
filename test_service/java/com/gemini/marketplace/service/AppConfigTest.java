package com.gemini.marketplace.service;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AppConfigTest {

    @Test
    void newAppConfig_shouldExtendApplication() {
        AppConfig appConfig = new AppConfig();

        assertNotNull(appConfig);
        assertInstanceOf(Application.class, appConfig);
    }

    @Test
    void appConfig_shouldHaveRootApplicationPathAnnotation() {
        ApplicationPath annotation = AppConfig.class.getAnnotation(ApplicationPath.class);

        assertNotNull(annotation);
        assertEquals("/", annotation.value());
    }
}