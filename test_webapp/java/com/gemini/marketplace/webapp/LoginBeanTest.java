package com.gemini.marketplace.webapp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

class LoginBeanTest {

    private LoginBean loginBean;
    private UserSession userSession;

    @BeforeEach
    void setUp() throws Exception {
        loginBean = new LoginBean();
        userSession = new UserSession();

        Field sessionField = LoginBean.class.getDeclaredField("userSession");
        sessionField.setAccessible(true);
        sessionField.set(loginBean, userSession);
    }

    @Test
    void gettersAndSetters_shouldStoreEmailAndPassword() {
        loginBean.setEmail("emma.schmid@gmail.com");
        loginBean.setPassword("1234");

        assertEquals("emma.schmid@gmail.com", loginBean.getEmail());
        assertEquals("1234", loginBean.getPassword());
    }

    @Test
    void login_whenServiceUnreachableOrWithoutFacesContext_shouldThrow() {
        loginBean.setEmail("emma.schmid@gmail.com");
        loginBean.setPassword("1234");

        // Sans le service REST démarré sur localhost:8080 ou sans FacesContext actif, login() lève une exception
        assertThrows(Throwable.class, () -> loginBean.login());
    }
}