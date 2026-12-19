package com.gemini.marketplace.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProducerTest {

    private Producer producer;

    @BeforeEach
    void setUp() {
        producer = new Producer(
                "Domaine du Soleil",
                "soleil@example.com",
                "pass123",
                "Route des Oliviers 12",
                "1260",
                "Nyon",
                "Vaud",
                "Switzerland",
                15.5
        );
    }

    @Test
    void newProducer_shouldInitializeSurfaceAreaAndUserFields() {
        Producer empty = new Producer();
        assertEquals(0.0, empty.getOliveGroveSurfaceArea());

        assertEquals(15.5, producer.getOliveGroveSurfaceArea());
        assertEquals("Domaine du Soleil", producer.getName());
        assertEquals("soleil@example.com", producer.getEmail());
    }

    @Test
    void replaceWith_anotherProducer_shouldCopySurfaceArea() {
        Producer updated = new Producer(
                "Nouveau Domaine",
                "nouveau@example.com",
                "newpass",
                "Chemin du Parc 5",
                "1000",
                "Lausanne",
                "Vaud",
                "Switzerland",
                42.0
        );

        producer.replaceWith(updated);

        assertEquals(42.0, producer.getOliveGroveSurfaceArea());
        assertEquals("Nouveau Domaine", producer.getName());
        assertEquals("nouveau@example.com", producer.getEmail());
    }

    @Test
    void replaceWith_nonProducerUser_shouldKeepSurfaceAreaUnchanged() {
        Customer customer = new Customer(
                "Client Test",
                "client@example.com",
                "pwd",
                "Rue Centrale 1",
                "1000",
                "Lausanne",
                "Vaud",
                "Switzerland"
        );

        producer.replaceWith(customer);

        assertEquals(15.5, producer.getOliveGroveSurfaceArea());
        assertEquals("Client Test", producer.getName());
    }
}