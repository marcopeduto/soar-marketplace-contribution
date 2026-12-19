package com.gemini.marketplace.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SupplierTest {

    private Supplier supplier;

    @BeforeEach
    void setUp() {
        supplier = new Supplier(
                "Fournisseur Helvetia",
                "info@helvetia-oil.ch",
                "secret123",
                "Route de Berne 8",
                "1010",
                "Lausanne",
                "Vaud",
                "Switzerland"
        );
    }

    @Test
    void newSupplier_shouldInitializeEmptyInventoryAndUserFields() {
        assertTrue(supplier.getInventory().isEmpty());
        assertEquals("Fournisseur Helvetia", supplier.getName());
        assertEquals("info@helvetia-oil.ch", supplier.getEmail());
    }

    @Test
    void addOliveOil_shouldAddItemToInventory() {
        OliveOil oil = new OliveOil();
        supplier.addOliveOil(oil);

        assertEquals(1, supplier.getInventory().size());
        assertTrue(supplier.getInventory().contains(oil));
    }

    @Test
    void removeOliveOil_shouldRemoveExistingItemAndIgnoreAbsentOne() {
        OliveOil oil1 = new OliveOil();
        OliveOil oil2 = new OliveOil();
        OliveOil missingOil = new OliveOil();

        supplier.addOliveOil(oil1);
        supplier.addOliveOil(oil2);

        supplier.removeOliveOil(oil1);

        assertEquals(1, supplier.getInventory().size());
        assertFalse(supplier.getInventory().contains(oil1));
        assertTrue(supplier.getInventory().contains(oil2));

        assertDoesNotThrow(() -> supplier.removeOliveOil(missingOil));
        assertEquals(1, supplier.getInventory().size());
    }
}