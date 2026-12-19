package com.gemini.marketplace.webapp;

import com.gemini.marketplace.domain.Customer;
import com.gemini.marketplace.domain.Producer;
import com.gemini.marketplace.domain.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class UserSessionFilterTest {

    private UserSessionFilter filter;
    private UserSession userSession;

    @BeforeEach
    void setUp() throws Exception {
        filter = new UserSessionFilter();
        userSession = new UserSession();

        Field sessionField = UserSessionFilter.class.getDeclaredField("userSession");
        sessionField.setAccessible(true);
        sessionField.set(filter, userSession);
    }

    private void setSessionUser(User user) throws Exception {
        Field userField = UserSession.class.getDeclaredField("user");
        userField.setAccessible(true);
        userField.set(userSession, user);
    }

    private TestHttpContext createHttpContext(String contextPath, String servletPath) {
        AtomicReference<String> redirectedTo = new AtomicReference<>();
        Map<String, String> headers = new HashMap<>();
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        HttpServletRequest request = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getServletPath" -> servletPath;
                    case "getContextPath" -> contextPath;
                    default -> defaultValue(method.getReturnType());
                }
        );

        HttpServletResponse response = (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "sendRedirect" -> {
                        redirectedTo.set((String) args[0]);
                        yield null;
                    }
                    case "setHeader" -> {
                        headers.put((String) args[0], (String) args[1]);
                        yield null;
                    }
                    default -> defaultValue(method.getReturnType());
                }
        );

        FilterChain chain = (req, res) -> chainCalled.set(true);

        return new TestHttpContext(request, response, chain, redirectedTo, headers, chainCalled);
    }

    private static Object defaultValue(Class<?> returnType) {
        if (!returnType.isPrimitive()) {
            return null;
        }
        if (returnType == boolean.class) {
            return false;
        }
        if (returnType == byte.class || returnType == short.class || returnType == int.class) {
            return 0;
        }
        if (returnType == long.class) {
            return 0L;
        }
        if (returnType == float.class) {
            return 0.0f;
        }
        if (returnType == double.class) {
            return 0.0d;
        }
        return '\0';
    }

    private record TestHttpContext(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain,
            AtomicReference<String> redirectedTo,
            Map<String, String> headers,
            AtomicBoolean chainCalled
    ) {
    }

    @Test
    void doFilter_whenAnonymous_shouldAllowLoginAndRedirectProtectedPages() throws Exception {
        TestHttpContext loginCtx = createHttpContext("/webapp", "/login.xhtml");
        filter.doFilter(loginCtx.request(), loginCtx.response(), loginCtx.chain());
        assertNull(loginCtx.redirectedTo().get());
        assertTrue(loginCtx.chainCalled().get());
        assertFalse(loginCtx.headers().containsKey("Cache-Control"));

        TestHttpContext catalogueCtx = createHttpContext("/webapp", "/catalogue.xhtml");
        filter.doFilter(catalogueCtx.request(), catalogueCtx.response(), catalogueCtx.chain());
        assertEquals("/webapp/login.xhtml", catalogueCtx.redirectedTo().get());
        assertFalse(catalogueCtx.chainCalled().get());
    }

    @Test
    void doFilter_whenCustomerLoggedIn_shouldAllowCustomerPagesAndSetNoStoreHeader() throws Exception {
        Customer customer = new Customer();
        setSessionUser(customer);

        TestHttpContext authRedirectCtx = createHttpContext("/webapp", "/login.xhtml");
        filter.doFilter(authRedirectCtx.request(), authRedirectCtx.response(), authRedirectCtx.chain());
        assertEquals("/webapp/catalogue.xhtml", authRedirectCtx.redirectedTo().get());
        assertFalse(authRedirectCtx.chainCalled().get());

        TestHttpContext catalogueCtx = createHttpContext("/webapp", "/catalogue.xhtml");
        filter.doFilter(catalogueCtx.request(), catalogueCtx.response(), catalogueCtx.chain());
        assertNull(catalogueCtx.redirectedTo().get());
        assertEquals("no-store", catalogueCtx.headers().get("Cache-Control"));
        assertTrue(catalogueCtx.chainCalled().get());

        TestHttpContext inventoryCtx = createHttpContext("/webapp", "/inventory.xhtml");
        filter.doFilter(inventoryCtx.request(), inventoryCtx.response(), inventoryCtx.chain());
        assertEquals("/webapp/catalogue.xhtml", inventoryCtx.redirectedTo().get());
        assertFalse(inventoryCtx.chainCalled().get());
    }

    @Test
    void doFilter_whenProducerLoggedIn_shouldRedirectPartnersToInventoryAndAllowInventory() throws Exception {
        Producer producer = new Producer();
        setSessionUser(producer);

        TestHttpContext partnersCtx = createHttpContext("/webapp", "/partners.xhtml");
        filter.doFilter(partnersCtx.request(), partnersCtx.response(), partnersCtx.chain());
        assertEquals("/webapp/inventory.xhtml", partnersCtx.redirectedTo().get());
        assertFalse(partnersCtx.chainCalled().get());

        TestHttpContext inventoryCtx = createHttpContext("/webapp", "/inventory.xhtml");
        filter.doFilter(inventoryCtx.request(), inventoryCtx.response(), inventoryCtx.chain());
        assertNull(inventoryCtx.redirectedTo().get());
        assertEquals("no-store", inventoryCtx.headers().get("Cache-Control"));
        assertTrue(inventoryCtx.chainCalled().get());
    }
}