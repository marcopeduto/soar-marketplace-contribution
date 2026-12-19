package com.gemini.marketplace.webapp;

import com.gemini.marketplace.domain.OliveOil;
import com.gemini.marketplace.domain.Order;
import com.gemini.marketplace.domain.Producer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OrderBeanTest {

    private OrderBean bean;

    @BeforeEach
    void setUp() throws Exception {
        bean = new OrderBean();

        Producer seller1 = new Producer();
        seller1.setId(1);
        seller1.setName("Domaine Sfax");

        Producer seller4 = new Producer();
        seller4.setId(4);
        seller4.setName("Moulin Léman");

        OliveOil oil1 = new OliveOil();
        oil1.setId("oil-1");
        oil1.setName("Sfax Gold");
        oil1.setOrigin("Tunisia");
        oil1.setPricePerLiter(20.0);
        oil1.setSeller(seller1);

        OliveOil oil4 = new OliveOil();
        oil4.setId("oil-4");
        oil4.setName("Léman Bio");
        oil4.setOrigin("Switzerland");
        oil4.setPricePerLiter(30.0);
        oil4.setSeller(seller4);

        Order placedOrder = new Order();
        placedOrder.setId("ORD-1");
        placedOrder.setStatus("PLACED");
        placedOrder.setOliveOil(oil1);
        placedOrder.setQuantityInLiters(10.0);
        placedOrder.setPricePerLiter(20.0); // 200.0 CHF, CO2 = 10 * 0.11 = 1.1 kg

        Order lowCo2Order = new Order();
        lowCo2Order.setId("ORD-2");
        lowCo2Order.setStatus("CONFIRMED");
        lowCo2Order.setOliveOil(oil4);
        lowCo2Order.setQuantityInLiters(5.0);
        lowCo2Order.setPricePerLiter(30.0); // 150.0 CHF, CO2 = 5 * 0.02 = 0.1 kg

        Order cancelledOrder = new Order();
        cancelledOrder.setId("ORD-3");
        cancelledOrder.setStatus("CANCELLED");
        cancelledOrder.setOliveOil(oil1);
        cancelledOrder.setQuantityInLiters(50.0);
        cancelledOrder.setPricePerLiter(20.0); // doit être ignoré dans les totaux

        Field ordersField = OrderBean.class.getDeclaredField("orders");
        ordersField.setAccessible(true);
        ordersField.set(bean, List.of(placedOrder, lowCo2Order, cancelledOrder));
    }

    @Test
    void totals_shouldExcludeCancelledOrders() {
        assertEquals(3, bean.getOrdersCount());
        assertEquals(15.0, bean.getTotalOrderedLiters(), 0.0001);
        assertEquals(350.0, bean.getTotalSpentChf(), 0.0001);
        assertEquals(1.2, bean.getTotalEstimatedCo2Kg(), 0.0001);
    }

    @Test
    void sellerAndCo2Helpers_shouldReturnExpectedValuesOrFallbacks() {
        Order first = bean.getOrders().get(0);
        assertNotNull(bean.getOrderSeller(first));
        assertEquals("Domaine Sfax", bean.getOrderSellerName(first));
        assertEquals(1.1, bean.getOrderCo2Kg(first), 0.0001);

        Order withoutOil = new Order();
        assertNull(bean.getOrderSeller(withoutOil));
        assertEquals("N/A", bean.getOrderSellerName(withoutOil));
        assertEquals(0.0, bean.getOrderCo2Kg(withoutOil), 0.0001);
    }

    @Test
    void downloadOrderPdf_whenNullOrNoFacesContext_shouldHandleNullAndThrowWithoutFacesContext() {
        assertDoesNotThrow(() -> bean.downloadOrderPdf(null));
        assertThrows(Throwable.class, () -> bean.downloadOrderPdf(bean.getOrders().get(0)));
    }
}