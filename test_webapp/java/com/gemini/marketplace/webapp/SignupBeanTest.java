package com.gemini.marketplace.webapp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SignupBeanTest {

    private SignupBean signupBean;
    private UserSession userSession;

    @BeforeEach
    void setUp() throws Exception {
        signupBean = new SignupBean();
        userSession = new UserSession();

        Field sessionField = SignupBean.class.getDeclaredField("userSession");
        sessionField.setAccessible(true);
        sessionField.set(signupBean, userSession);
    }

    @Test
    void defaultTypeAndGettersSetters_shouldStoreFormFields() {
        assertEquals("customer", signupBean.getType());

        signupBean.setType("producer");
        signupBean.setName("Marco Peduto");
        signupBean.setEmail("marco@example.com");
        signupBean.setPassword("secret123");
        signupBean.setStreet("Rue du Lac 12");
        signupBean.setPostalCode("1303");
        signupBean.setCity("Penthaz");
        signupBean.setRegion("Vaud");
        signupBean.setCountry("CH");

        assertEquals("producer", signupBean.getType());
        assertEquals("Marco Peduto", signupBean.getName());
        assertEquals("marco@example.com", signupBean.getEmail());
        assertEquals("secret123", signupBean.getPassword());
        assertEquals("Rue du Lac 12", signupBean.getStreet());
        assertEquals("1303", signupBean.getPostalCode());
        assertEquals("Penthaz", signupBean.getCity());
        assertEquals("Vaud", signupBean.getRegion());
        assertEquals("CH", signupBean.getCountry());
    }

    @Test
    void getCountries_shouldContainExpectedCountries() {
        Map<String, String> countries = signupBean.getCountries();

        assertNotNull(countries);
        assertFalse(countries.isEmpty());
        assertEquals("CH", countries.get("Switzerland"));
        assertEquals("TN", countries.get("Tunisia"));
    }

    @Test
    void signup_whenServiceUnreachableOrWithoutFacesContext_shouldThrow() {
        signupBean.setName("Test User");
        signupBean.setEmail("test@example.com");
        signupBean.setPassword("pass1234");
        signupBean.setCountry("CH");

        // Sans le service REST démarré sur localhost:8080 ou sans FacesContext actif, signup() lève une exception
        assertThrows(Throwable.class, () -> signupBean.signup());
    }
}