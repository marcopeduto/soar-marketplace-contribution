package com.gemini.marketplace.service;

import com.gemini.marketplace.domain.Customer;
import com.gemini.marketplace.domain.User;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UserResourceTest {

    private UserResource resource;
    private AppState appState;

    @BeforeEach
    void setUp() throws Exception {
        resource = new UserResource();
        appState = new AppState();
        appState.init();

        Field stateField = UserResource.class.getDeclaredField("state");
        stateField.setAccessible(true);
        stateField.set(resource, appState);
    }

    private JsonObject toJsonObject(String json) {
        try (JsonReader reader = Json.createReader(new StringReader(json))) {
            return reader.readObject();
        }
    }

    @Test
    void getAllUsers_shouldReturnSeededUsers() {
        int expectedCount = appState.getAllUsers().size();

        Response response = resource.getAllUsers();

        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        @SuppressWarnings("unchecked")
        List<User> users = (List<User>) response.getEntity();
        assertEquals(expectedCount, users.size());
    }

    @Test
    void getUser_whenExisting_shouldReturnUser() {
        Response response = resource.getUser(1);

        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        assertInstanceOf(User.class, response.getEntity());
        assertEquals(1, ((User) response.getEntity()).getId());
    }

    @Test
    void getUser_whenMissing_shouldReturnNotFound() {
        Response response = resource.getUser(9999);

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), response.getStatus());
    }

    @Test
    void getMap_whenCustomerExists_shouldReturnOk() {
        // User 5 dans AppState est Emma Schmid (Customer)
        Response response = resource.getMap(5);

        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        assertNotNull(response.getEntity());
    }

    @Test
    void getMap_whenNotCustomer_shouldReturnNotFound() {
        // User 1 est un Producer, pas un Customer
        Response response = resource.getMap(1);

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), response.getStatus());
    }

    @Test
    void addUser_whenValidCustomer_shouldCreateAndHashPassword() {
        JsonObject payload = toJsonObject("""
                {
                  "type": "customer",
                  "name": "Lea Martin",
                  "email": "lea.martin@example.com",
                  "password": "secret",
                  "street": "Rue du Lac 10",
                  "postalCode": "1000",
                  "city": "Lausanne",
                  "region": "Vaud",
                  "country": "CH"
                }
                """);

        Response response = resource.addUser(payload);

        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        assertInstanceOf(Customer.class, response.getEntity());
        Customer created = (Customer) response.getEntity();
        assertEquals("lea.martin@example.com", created.getEmail());
        assertNotEquals("secret", created.getPassword());
        assertTrue(appState.getAllUsers().containsKey(created.getId()));
    }

    @Test
    void addUser_whenDuplicateEmail_shouldReturnConflict() {
        JsonObject payload = toJsonObject("""
                {
                  "type": "customer",
                  "name": "Duplicate",
                  "email": "emma.schmid@gmail.com",
                  "password": "secret",
                  "city": "Lausanne",
                  "country": "CH"
                }
                """);

        Response response = resource.addUser(payload);

        assertEquals(Response.Status.CONFLICT.getStatusCode(), response.getStatus());
    }

    @Test
    void setUser_whenUpdatingWithoutPassword_shouldKeepExistingPassword() {
        User existing = appState.getAllUsers().get(5);
        String oldHash = existing.getPassword();

        JsonObject payload = toJsonObject("""
                {
                  "name": "Emma Schmid Updated",
                  "email": "emma.schmid@gmail.com",
                  "street": "Place de la Gare 11",
                  "postalCode": "1003",
                  "city": "Lausanne",
                  "region": "Vaud",
                  "country": "CH"
                }
                """);

        Response response = resource.setUser(5, payload);

        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        User updated = (User) response.getEntity();
        assertEquals("Emma Schmid Updated", updated.getName());
        assertEquals(oldHash, updated.getPassword());
    }

    @Test
    void removeUser_whenExisting_shouldDeleteAndReturnOk() {
        Response response = resource.removeUser(5);

        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        assertNull(appState.getAllUsers().get(5));
    }

    @Test
    void removeUser_whenMissing_shouldReturnNotFound() {
        Response response = resource.removeUser(9999);

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), response.getStatus());
    }

    @Test
    void login_whenValidAndInvalidCredentials_shouldReturnExpectedStatus() {
        JsonObject valid = toJsonObject("""
                {
                  "email": "emma.schmid@gmail.com",
                  "password": "1234"
                }
                """);
        Response okResponse = resource.login(valid);
        assertEquals(Response.Status.OK.getStatusCode(), okResponse.getStatus());
        assertInstanceOf(Customer.class, okResponse.getEntity());

        JsonObject invalid = toJsonObject("""
                {
                  "email": "emma.schmid@gmail.com",
                  "password": "wrong"
                }
                """);
        Response unauthorizedResponse = resource.login(invalid);
        assertEquals(Response.Status.UNAUTHORIZED.getStatusCode(), unauthorizedResponse.getStatus());
    }
}