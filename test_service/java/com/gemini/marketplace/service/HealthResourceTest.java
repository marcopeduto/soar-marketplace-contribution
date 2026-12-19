package com.gemini.marketplace.service;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HealthResourceTest {

    private HealthResource healthResource;

    @BeforeEach
    void setUp() {
        healthResource = new HealthResource();
    }

    @Test
    void health_shouldReturnOkStatusWithSuccessAndTimestamp() {
        long beforeCall = System.currentTimeMillis();

        Response response = healthResource.health();

        long afterCall = System.currentTimeMillis();

        assertNotNull(response);
        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());

        assertNotNull(response.getEntity());
        assertInstanceOf(Map.class, response.getEntity());

        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) response.getEntity();

        assertEquals(Boolean.TRUE, body.get("success"));
        assertNotNull(body.get("timestamp"));
        assertInstanceOf(Long.class, body.get("timestamp"));

        long timestamp = (Long) body.get("timestamp");
        assertTrue(timestamp >= beforeCall && timestamp <= afterCall,
                "Le timestamp doit être compris entre le début et la fin de l'appel");
    }
}