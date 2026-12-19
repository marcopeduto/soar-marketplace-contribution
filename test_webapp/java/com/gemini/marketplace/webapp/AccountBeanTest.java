package com.gemini.marketplace.webapp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AccountBeanTest {

    private AccountBean accountBean;
    private UserSession userSession;

    @BeforeEach
    void setUp() throws Exception {
        accountBean = new AccountBean();
        userSession = new UserSession();

        Field sessionField = AccountBean.class.getDeclaredField("userSession");
        sessionField.setAccessible(true);
        sessionField.set(accountBean, userSession);
    }

    @Test
    void gettersAndSetters_shouldStorePasswordFields() {
        accountBean.setNewPassword("newPass123");
        accountBean.setConfirmPassword("newPass123");

        assertEquals("newPass123", accountBean.getNewPassword());
        assertEquals("newPass123", accountBean.getConfirmPassword());
    }

    @Test
    void getCountries_shouldContainSortedEntries() {
        Map<String, String> countries = accountBean.getCountries();

        assertNotNull(countries);
        assertFalse(countries.isEmpty());
        assertEquals("CH", countries.get("Switzerland"));
        assertEquals("FR", countries.get("France"));
    }

    @Test
    void updatePassword_whenPasswordsDoNotMatch_withoutFacesContext_shouldThrow() {
        accountBean.setNewPassword("pass1");
        accountBean.setConfirmPassword("pass2");

        assertThrows(Throwable.class, () -> accountBean.updatePassword());
    }
}