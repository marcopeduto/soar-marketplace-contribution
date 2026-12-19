package com.gemini.marketplace.service;

import com.gemini.marketplace.domain.OliveOil;
import com.gemini.marketplace.domain.Order;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OrderResourceTest {

    private AppState appState;
    private OrderResource resource;

    @BeforeEach
    void setUp() throws Exception {
        appState = new AppState();
        appState.init();

        resource = new OrderResource();
        Field appStateField = OrderResource.class.getDeclaredField("appState");
        appStateField.setAccessible(true);
        appStateField.set(resource, appState);
    }

    @Test
    void getAllOrders_shouldReturnOkWithInitialOrder() {
        Response response = resource.getAllOrders();

        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        assertInstanceOf(List.class, response.getEntity());
        @SuppressWarnings("unchecked")
        List<Order> orders = (List<Order>) response.getEntity();
        assertEquals(1, orders.size());
    }

    @Test
    void createOrder_shouldPopulateDefaultsDecrementStockAndSetPriceWhenNonPositive() {
        OliveOil managedOil = appState.getAllOliveOils().values().iterator().next();
        double initialStock = managedOil.getAvailableLiters();
        double expectedPrice = managedOil.getPricePerLiter();

        OliveOil oilRef = new OliveOil();
        oilRef.setId(managedOil.getId());

        Order order = new Order();
        order.setOliveOil(oilRef);
        order.setQuantityInLiters(10);
        order.setPricePerLiter(0);

        Response response = resource.createOrder(order);

        assertEquals(Response.Status.CREATED.getStatusCode(), response.getStatus());
        assertInstanceOf(Order.class, response.getEntity());
        Order created = (Order) response.getEntity();

        assertNotNull(created.getId());
        assertFalse(created.getId().isBlank());
        assertNotNull(created.getOrderDate());
        assertEquals("PLACED", created.getStatus());
        assertSame(managedOil, created.getOliveOil());
        assertEquals(expectedPrice, created.getPricePerLiter());
        assertEquals(initialStock - 10, managedOil.getAvailableLiters());
        assertTrue(appState.getAllOrders().containsKey(created.getId()));
    }

    @Test
    void createOrder_shouldPreserveProvidedIdDateAndStatus() {
        Date customDate = new Date(1700000000000L);
        Order order = new Order();
        order.setId("custom-order-1");
        order.setOrderDate(customDate);
        order.setStatus("CONFIRMED");
        order.setQuantityInLiters(2);
        order.setPricePerLiter(18.5);

        Response response = resource.createOrder(order);

        assertEquals(Response.Status.CREATED.getStatusCode(), response.getStatus());
        Order created = (Order) response.getEntity();
        assertEquals("custom-order-1", created.getId());
        assertEquals(customDate, created.getOrderDate());
        assertEquals("CONFIRMED", created.getStatus());
        assertEquals(18.5, created.getPricePerLiter());
    }

    @Test
    void createOrder_shouldReturnBadRequestWhenNullOrInsufficientStock() {
        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), resource.createOrder(null).getStatus());

        OliveOil managedOil = appState.getAllOliveOils().values().iterator().next();
        double initialStock = managedOil.getAvailableLiters();

        OliveOil oilRef = new OliveOil();
        oilRef.setId(managedOil.getId());

        Order tooLargeOrder = new Order();
        tooLargeOrder.setOliveOil(oilRef);
        tooLargeOrder.setQuantityInLiters(initialStock + 999);

        Response response = resource.createOrder(tooLargeOrder);
        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), response.getStatus());
        assertEquals("Insufficient stock", response.getEntity());
        assertEquals(initialStock, managedOil.getAvailableLiters());
    }

    @Test
    void updateOrder_shouldUpdateExistingOrderAndHandleMissingOrNullPayload() {
        String existingId = appState.getAllOrders().keySet().iterator().next();
        Order updated = new Order();
        updated.setId("ignored-id");
        updated.setStatus("SHIPPED");
        updated.setQuantityInLiters(12);

        Response okResponse = resource.updateOrder(existingId, updated);
        assertEquals(Response.Status.OK.getStatusCode(), okResponse.getStatus());
        Order saved = appState.getAllOrders().get(existingId);
        assertEquals(existingId, saved.getId());
        assertEquals("SHIPPED", saved.getStatus());
        assertEquals(12, saved.getQuantityInLiters());

        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), resource.updateOrder(existingId, null).getStatus());
        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), resource.updateOrder("missing-order-id", updated).getStatus());
    }

    @Test
    void deleteOrder_shouldReturnNoContentWhenRemovedAndNotFoundWhenMissing() {
        String existingId = appState.getAllOrders().keySet().iterator().next();

        Response deletedResponse = resource.deleteOrder(existingId);
        assertEquals(Response.Status.NO_CONTENT.getStatusCode(), deletedResponse.getStatus());
        assertFalse(appState.getAllOrders().containsKey(existingId));

        Response missingResponse = resource.deleteOrder("unknown-order-id");
        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), missingResponse.getStatus());
    }
}