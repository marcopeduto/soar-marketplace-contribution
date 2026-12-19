package com.gemini.marketplace.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ImporterTest {

    private Importer importer;

    @BeforeEach
    void setUp() {
        importer = new Importer(
                "Olive Import SA",
                "contact@oliveimport.ch",
                "secret123",
                "Chemin des Vignes 4",
                "1003",
                "Lausanne",
                "Vaud",
                "Switzerland"
        );
    }

    @Test
    void newImporter_shouldInitializeEmptyPartnerProducers() {
        assertTrue(importer.getPartnerProducers().isEmpty());
        assertEquals("Olive Import SA", importer.getName());
        assertEquals("contact@oliveimport.ch", importer.getEmail());
    }

    @Test
    void addPartner_shouldAddProducerToList() {
        Producer producer = new Producer();
        importer.addPartner(producer);

        assertEquals(1, importer.getPartnerProducers().size());
        assertTrue(importer.getPartnerProducers().contains(producer));
    }

    @Test
    void removePartner_shouldRemoveExistingProducerAndIgnoreAbsentOne() {
        Producer producer1 = new Producer();
        Producer producer2 = new Producer();
        Producer unknownProducer = new Producer();

        importer.addPartner(producer1);
        importer.addPartner(producer2);

        importer.removePartner(producer1);

        assertEquals(1, importer.getPartnerProducers().size());
        assertFalse(importer.getPartnerProducers().contains(producer1));
        assertTrue(importer.getPartnerProducers().contains(producer2));

        assertDoesNotThrow(() -> importer.removePartner(unknownProducer));
        assertEquals(1, importer.getPartnerProducers().size());
    }
}