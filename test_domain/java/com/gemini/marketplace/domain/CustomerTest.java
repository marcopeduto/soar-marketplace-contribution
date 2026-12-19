package com.gemini.marketplace.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CustomerTest {

    private Customer customer;

    @BeforeEach
    void setUp() {
        customer = new Customer(
                "Marco",
                "marco@example.com",
                "secret123",
                "Rue du Lac 10",
                "1000",
                "Lausanne",
                "Vaud",
                "Switzerland"
        );
    }

    @Test
    void newCustomer_shouldInitializeEmptyOrdersAndCo2Map() {
        assertTrue(customer.getOrders().isEmpty());
        assertTrue(customer.getCo2BySupplierId().isEmpty());
        assertEquals("Marco", customer.getName());
        assertEquals("marco@example.com", customer.getEmail());
    }

    @Test
    void addOrder_shouldAddOrderToList() {
        Order order = new Order();
        customer.addOrder(order);

        assertEquals(1, customer.getOrders().size());
        assertTrue(customer.getOrders().contains(order));
    }

    @Test
    void setCo2_shouldInsertAndOverwriteExistingSupplierValue() {
        customer.setCo2(10, 1.5);
        customer.setCo2(10, 2.2); // mise à jour du même fournisseur

        assertEquals(1, customer.getCo2BySupplierId().size());
        assertEquals(2.2, customer.getCo2BySupplierId().get(10));
    }

    @Test
    void removeCo2_shouldRemoveSupplierEntrySafely() {
        customer.setCo2(5, 0.8);
        customer.setCo2(2, 1.1);

        customer.removeCo2(5);

        assertFalse(customer.getCo2BySupplierId().containsKey(5));
        assertEquals(1, customer.getCo2BySupplierId().size());
        // TreeMap garde les clés triées
        assertEquals(List.of(2), List.copyOf(customer.getCo2BySupplierId().keySet()));

        // Suppression d'un ID inexistant : ne doit pas lever d'exception
        assertDoesNotThrow(() -> customer.removeCo2(999));
    }
}