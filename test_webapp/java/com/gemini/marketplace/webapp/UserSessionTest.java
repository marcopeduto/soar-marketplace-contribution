package com.gemini.marketplace.webapp;

import com.gemini.marketplace.domain.Customer;
import com.gemini.marketplace.domain.Producer;
import com.gemini.marketplace.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

class UserSessionTest {

    private UserSession userSession;

    @BeforeEach
    void setUp() {
        userSession = new UserSession();
    }

    private void setUserField(User user) throws Exception {
        Field userField = UserSession.class.getDeclaredField("user");
        userField.setAccessible(true);
        userField.set(userSession, user);
    }

    @Test
    void initialState_shouldNotBeLoggedInAndUserShouldBeNull() {
        assertNull(userSession.getUser());
        assertFalse(userSession.isLoggedIn());
    }

    @Test
    void whenUserIsPresent_shouldReturnUserAndBeLoggedIn() throws Exception {
        Customer customer = new Customer();
        customer.setId(10);
        customer.setName("Claire Martin");
        setUserField(customer);

        assertEquals(customer, userSession.getUser());
        assertTrue(userSession.isLoggedIn());

        Producer producer = new Producer();
        producer.setId(20);
        producer.setOliveGroveSurfaceArea(45.5);
        setUserField(producer);

        assertInstanceOf(Producer.class, userSession.getUser());
        assertEquals(45.5, ((Producer) userSession.getUser()).getOliveGroveSurfaceArea(), 0.001);
        assertTrue(userSession.isLoggedIn());
    }

    @Test
    void logout_withoutFacesContext_shouldThrow() {
        // Sans FacesContext initialisé hors conteneur JSF, logout() lève une exception
        assertThrows(Throwable.class, () -> userSession.logout());
    }
}