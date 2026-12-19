package com.gemini.marketplace.webapp;

import com.gemini.marketplace.domain.Customer;
import com.gemini.marketplace.domain.OliveOil;
import com.gemini.marketplace.domain.Producer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OliveOilBeanTest {

    private OliveOilBean bean;
    private UserSession userSession;

    @BeforeEach
    void setUp() throws Exception {
        bean = new OliveOilBean();
        userSession = new UserSession();

        Field sessionField = OliveOilBean.class.getDeclaredField("userSession");
        sessionField.setAccessible(true);
        sessionField.set(bean, userSession);

        OliveOil oil1 = createOil("1", "Sfax Harvest", "Extra virgin", "Tunisia", 24.0, 100.0, 1);
        OliveOil oil2 = createOil("2", "Alentejo Harvest", "Regular", "Portugal", 20.0, 15.0, 2);
        OliveOil oil3 = createOil("3", "Lyon Select", "Extra virgin", "France", 32.0, 0.0, 4);

        Field allOilsField = OliveOilBean.class.getDeclaredField("allOliveOils");
        allOilsField.setAccessible(true);
        allOilsField.set(bean, new ArrayList<>(List.of(oil1, oil2, oil3)));

        bean.resetFilter();
    }

    private OliveOil createOil(String id, String name, String type, String origin,
                               double price, double liters, int sellerId) {
        OliveOil oil = new OliveOil();
        oil.setId(id);
        oil.setName(name);
        oil.setType(type);
        oil.setOliveVariety("Koroneiki");
        oil.setOrigin(origin);
        oil.setPricePerLiter(price);
        oil.setAvailableLiters(liters);

        Producer seller = new Producer();
        seller.setId(sellerId);
        oil.setSeller(seller);
        return oil;
    }

    private void setSessionUser(Object user) throws Exception {
        Field userField = UserSession.class.getDeclaredField("user");
        userField.setAccessible(true);
        userField.set(userSession, user);
    }

    @Test
    void filtersAndSorting_shouldFilterByOriginTypeLowStockAndSortPrice() {
        bean.setSearchOrigin("tunisia");
        bean.filterByOrigin();
        assertEquals(1, bean.getOliveOilCount());
        assertEquals("1", bean.getOliveOils().get(0).getId());

        bean.resetFilter();
        bean.filterByType("Extra virgin");
        bean.setSortOrder("DESC");
        bean.sortByPrice();
        assertEquals(2, bean.getOliveOilCount());
        assertEquals("3", bean.getOliveOils().get(0).getId());
        assertEquals("1", bean.getOliveOils().get(1).getId());

        bean.resetFilter();
        bean.toggleLowStockOnly();
        assertEquals(2, bean.getOliveOilCount());
        assertEquals(15.0, bean.getTotalAvailableLiters(), 0.001);
    }

    @Test
    void selectAndRestockOil_shouldCopySelectionAndAdd50Liters() {
        OliveOil source = bean.getOliveOils().get(1); // 15.0 L
        bean.selectOilForManage(source);

        assertNotNull(bean.getSelectedOil());
        assertEquals("2", bean.getSelectedOil().getId());
        assertEquals(1.0, bean.getOrderQuantityLiters(), 0.001);

        bean.restockSelectedOil50L();
        assertEquals(65.0, bean.getSelectedOil().getAvailableLiters(), 0.001);
        assertEquals(15.0, source.getAvailableLiters(), 0.001);
    }

    @Test
    void co2CalculationsAndStockCheck_shouldComputeExpectedValues() {
        OliveOil lowCarbonOil = bean.getOliveOils().get(2); // sellerId 4 -> 0.02, stock 0.0
        assertFalse(bean.isInStock(lowCarbonOil));
        assertTrue(bean.isLowCarbonOrigin(lowCarbonOil));
        assertEquals(0.02, bean.getCo2FactorPerLiter(lowCarbonOil), 0.0001);
        assertEquals("0.02 kg CO2 / kg (delivery)", bean.getCo2Info(lowCarbonOil));

        bean.selectOilForManage(lowCarbonOil);
        bean.setOrderQuantityLiters(5.0);
        assertEquals(0.10, bean.getEstimatedCo2Kg(), 0.0001);
        assertEquals(0.10 / 0.12, bean.getEquivalentCarKm(), 0.0001);
    }

    @Test
    void getCurrentCustomerName_shouldReturnGuestOrLoggedCustomerName() throws Exception {
        assertEquals("Guest", bean.getCurrentCustomerName());

        Customer customer = new Customer();
        customer.setName("Emma Schmid");
        setSessionUser(customer);

        assertEquals("Emma Schmid", bean.getCurrentCustomerName());
    }
}