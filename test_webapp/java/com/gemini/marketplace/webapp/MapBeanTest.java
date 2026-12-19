package com.gemini.marketplace.webapp;

import com.gemini.marketplace.domain.Customer;
import com.gemini.marketplace.domain.Producer;
import com.gemini.marketplace.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

class MapBeanTest {

    private MapBean mapBean;
    private UserSession userSession;

    @BeforeEach
    void setUp() throws Exception {
        mapBean = new MapBean();
        userSession = new UserSession();

        Field sessionField = MapBean.class.getDeclaredField("userSession");
        sessionField.setAccessible(true);
        sessionField.set(mapBean, userSession);
    }

    private void setSessionUser(User user) throws Exception {
        Field userField = UserSession.class.getDeclaredField("user");
        userField.setAccessible(true);
        userField.set(userSession, user);
    }

    @Test
    void init_whenUserIsNull_shouldSetLoginMessageWithoutCallingService() {
        mapBean.init();

        assertEquals("Log in as a buyer to see your CO2 map.", mapBean.getMessage());
        assertNull(mapBean.getCustomer());
        assertTrue(mapBean.getSuppliers().isEmpty());
    }

    @Test
    void init_whenUserIsNotCustomer_shouldSetLoginMessageWithoutCallingService() throws Exception {
        Producer producer = new Producer();
        producer.setId(1);
        setSessionUser(producer);

        mapBean.init();

        assertEquals("Log in as a buyer to see your CO2 map.", mapBean.getMessage());
        assertNull(mapBean.getCustomer());
        assertTrue(mapBean.getSuppliers().isEmpty());
    }

    @Test
    void init_whenCustomerAndServiceUnreachable_shouldSetFallbackErrorMessage() throws Exception {
        Customer customer = new Customer();
        customer.setId(5);
        setSessionUser(customer);

        mapBean.init();

        assertEquals("Could not load the CO2 map.", mapBean.getMessage());
        assertNull(mapBean.getCustomer());
        assertTrue(mapBean.getSuppliers().isEmpty());
    }
}