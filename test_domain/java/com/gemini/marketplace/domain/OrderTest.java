package com.gemini.marketplace.domain;

import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class OrderTest {

    @Test
    void newOrder_shouldHaveNullAndZeroDefaults() {
        Order order = new Order();

        assertNull(order.getId());
        assertNull(order.getCustomer());
        assertNull(order.getOliveOil());
        assertEquals(0.0, order.getQuantityInLiters());
        assertEquals(0.0, order.getPricePerLiter());
        assertNull(order.getOrderDate());
        assertNull(order.getStatus());
    }

    @Test
    void settersAndGetters_shouldStoreAndReturnValues() {
        Order order = new Order();
        Customer customer = new Customer();
        OliveOil oliveOil = new OliveOil();
        Date orderDate = new Date();

        order.setId("ord-101");
        order.setCustomer(customer);
        order.setOliveOil(oliveOil);
        order.setQuantityInLiters(25.0);
        order.setPricePerLiter(19.0);
        order.setOrderDate(orderDate);
        order.setStatus("PENDING");

        assertEquals("ord-101", order.getId());
        assertSame(customer, order.getCustomer());
        assertSame(oliveOil, order.getOliveOil());
        assertEquals(25.0, order.getQuantityInLiters());
        assertEquals(19.0, order.getPricePerLiter());
        assertEquals(orderDate, order.getOrderDate());
        assertEquals("PENDING", order.getStatus());
    }
}