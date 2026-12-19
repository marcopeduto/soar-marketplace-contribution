package com.gemini.marketplace.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OliveOilTest {

    @Test
    void newOliveOil_shouldHaveNullAndZeroDefaults() {
        OliveOil oil = new OliveOil();

        assertNull(oil.getId());
        assertNull(oil.getName());
        assertNull(oil.getType());
        assertNull(oil.getOliveVariety());
        assertNull(oil.getOrigin());
        assertEquals(0.0, oil.getPricePerLiter());
        assertEquals(0.0, oil.getAvailableLiters());
        assertNull(oil.getProducer());
        assertNull(oil.getSeller());
    }

    @Test
    void settersAndGetters_shouldStoreAndReturnValues() {
        OliveOil oil = new OliveOil();
        Producer producer = new Producer();
        Supplier seller = new Supplier();

        oil.setId("oil-1");
        oil.setName("Cuvée du Jorat");
        oil.setType("Extra Virgin");
        oil.setOliveVariety("Arbequina");
        oil.setOrigin("Spain");
        oil.setPricePerLiter(18.5);
        oil.setAvailableLiters(120.0);
        oil.setProducer(producer);
        oil.setSeller(seller);

        assertEquals("oil-1", oil.getId());
        assertEquals("Cuvée du Jorat", oil.getName());
        assertEquals("Extra Virgin", oil.getType());
        assertEquals("Arbequina", oil.getOliveVariety());
        assertEquals("Spain", oil.getOrigin());
        assertEquals(18.5, oil.getPricePerLiter());
        assertEquals(120.0, oil.getAvailableLiters());
        assertSame(producer, oil.getProducer());
        assertSame(seller, oil.getSeller());
    }
}