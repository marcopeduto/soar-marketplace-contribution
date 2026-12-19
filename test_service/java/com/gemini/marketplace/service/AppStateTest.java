package com.gemini.marketplace.service;

import com.gemini.marketplace.domain.Customer;
import com.gemini.marketplace.domain.Importer;
import com.gemini.marketplace.domain.OliveOil;
import com.gemini.marketplace.domain.Order;
import com.gemini.marketplace.domain.Producer;
import com.gemini.marketplace.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.*;

class AppStateTest {

    private AppState appState;

    @BeforeEach
    void setUp() {
        appState = new AppState();
        appState.init();
    }

    @Test
    void init_shouldPopulateUsersWithExpectedRolesAndBcrypPasswords() {
        Map<Integer, User> users = appState.getAllUsers();

        assertNotNull(users);
        assertInstanceOf(TreeMap.class, users);
        assertEquals(5, users.size());
        assertEquals(List.of(1, 2, 3, 4, 5), List.copyOf(users.keySet()));

        User u1 = users.get(1);
        assertInstanceOf(Producer.class, u1);
        assertEquals("Ines Sassi", u1.getName());
        assertEquals("ines.sassi@example.com", u1.getEmail());
        assertTrue(BCrypt.checkpw("1234", u1.getPassword()));
        assertEquals(12.5, ((Producer) u1).getOliveGroveSurfaceArea());

        User u2 = users.get(2);
        assertInstanceOf(Producer.class, u2);
        assertEquals("Pedro Fernandes", u2.getName());
        assertEquals(30.0, ((Producer) u2).getOliveGroveSurfaceArea());

        User u3 = users.get(3);
        assertInstanceOf(Producer.class, u3);
        assertEquals("Alexandros Papadopoulos", u3.getName());
        assertEquals(8.0, ((Producer) u3).getOliveGroveSurfaceArea());

        User u4 = users.get(4);
        assertInstanceOf(Importer.class, u4);
        assertEquals("Pierre Dupont", u4.getName());
        Importer importer = (Importer) u4;
        assertEquals(1, importer.getPartnerProducers().size());
        assertTrue(importer.getPartnerProducers().contains(u3));

        User u5 = users.get(5);
        assertInstanceOf(Customer.class, u5);
        assertEquals("Emma Schmid", u5.getName());
        Customer customer = (Customer) u5;
        assertEquals(0.11, customer.getCo2BySupplierId().get(1));
        assertEquals(0.19, customer.getCo2BySupplierId().get(2));
        assertEquals(0.17, customer.getCo2BySupplierId().get(3));
        assertEquals(0.02, customer.getCo2BySupplierId().get(4));
    }

    @Test
    void init_shouldPopulateTwentyOliveOilsWithNonEmptyIds() {
        Map<String, OliveOil> oliveOils = appState.getAllOliveOils();

        assertNotNull(oliveOils);
        assertInstanceOf(TreeMap.class, oliveOils);
        assertEquals(20, oliveOils.size());

        boolean hasSfaxHarvest = oliveOils.values().stream()
                .anyMatch(oil -> "Sfax Harvest".equals(oil.getName()) && oil.getId() != null && !oil.getId().isBlank());
        boolean hasMeknesOil = oliveOils.values().stream()
                .anyMatch(oil -> "Meknes Heritage Oil".equals(oil.getName()) && oil.getId() != null && !oil.getId().isBlank());

        assertTrue(hasSfaxHarvest);
        assertTrue(hasMeknesOil);
    }

    @Test
    void init_shouldPopulateInitialPlacedOrderLinkedToCustomerAndOliveOil() {
        Map<String, Order> orders = appState.getAllOrders();
        Customer customer = (Customer) appState.getAllUsers().get(5);

        assertNotNull(orders);
        assertInstanceOf(TreeMap.class, orders);
        assertEquals(1, orders.size());

        Order order = orders.values().iterator().next();
        assertNotNull(order.getId());
        assertEquals(customer, order.getCustomer());
        assertEquals("Sfax Harvest", order.getOliveOil().getName());
        assertEquals(5.0, order.getQuantityInLiters());
        assertEquals(24.0, order.getPricePerLiter());
        assertNotNull(order.getOrderDate());
        assertEquals("PLACED", order.getStatus());
        assertEquals(1, customer.getOrders().size());
        assertTrue(customer.getOrders().contains(order));
    }

    @Test
    void nextUserId_shouldStartAtSixAndIncrementSequentially() {
        assertEquals(6, appState.nextUserId());
        assertEquals(7, appState.nextUserId());
        assertEquals(8, appState.nextUserId());
    }
}