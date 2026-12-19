package com.gemini.marketplace.service;

import com.gemini.marketplace.domain.OliveOil;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OliveOilResourceTest {

    private OliveOilResource resource;
    private AppState appState;

    @BeforeEach
    void setUp() throws Exception {
        resource = new OliveOilResource();
        appState = new AppState();
        appState.init();

        Field appStateField = OliveOilResource.class.getDeclaredField("appState");
        appStateField.setAccessible(true);
        appStateField.set(resource, appState);
    }

    private OliveOil createSampleOil(String id, String name, String origin) {
        OliveOil oil = new OliveOil();
        oil.setId(id);
        oil.setName(name);
        oil.setType("Extra virgin");
        oil.setOliveVariety("Arbequina");
        oil.setOrigin(origin);
        oil.setPricePerLiter(25.0);
        oil.setAvailableLiters(100.0);
        return oil;
    }

    @Test
    void getAllOliveOils_shouldReturnAllSeededItems() {
        int expectedCount = appState.getAllOliveOils().size();

        Response response = resource.getAllOliveOils();

        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        @SuppressWarnings("unchecked")
        List<OliveOil> body = (List<OliveOil>) response.getEntity();
        assertEquals(expectedCount, body.size());
    }

    @Test
    void createOliveOil_whenValidWithoutId_shouldGenerateIdAndReturnCreated() {
        int initialCount = appState.getAllOliveOils().size();
        OliveOil newOil = createSampleOil(null, "Bio Extra", "Italy");

        Response response = resource.createOliveOil(newOil);

        assertEquals(Response.Status.CREATED.getStatusCode(), response.getStatus());
        OliveOil created = (OliveOil) response.getEntity();
        assertNotNull(created.getId());
        assertFalse(created.getId().isBlank());
        assertEquals(created, appState.getAllOliveOils().get(created.getId()));
        assertEquals(initialCount + 1, appState.getAllOliveOils().size());
    }

    @Test
    void createOliveOil_whenNull_shouldReturnBadRequest() {
        Response response = resource.createOliveOil(null);

        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), response.getStatus());
        assertEquals("Olive oil payload is required", response.getEntity());
    }

    @Test
    void createMultipleOliveOils_whenValidList_shouldCreateAllAndReturnCreated() {
        int initialCount = appState.getAllOliveOils().size();
        OliveOil oil1 = createSampleOil(null, "Oil 1", "Portugal");
        OliveOil oil2 = createSampleOil("custom-id", "Oil 2", "France");

        Response response = resource.createMultipleOliveOils(List.of(oil1, oil2));

        assertEquals(Response.Status.CREATED.getStatusCode(), response.getStatus());
        @SuppressWarnings("unchecked")
        List<OliveOil> createdList = (List<OliveOil>) response.getEntity();
        assertEquals(2, createdList.size());
        assertNotNull(createdList.get(0).getId());
        assertEquals("custom-id", createdList.get(1).getId());
        assertEquals(initialCount + 2, appState.getAllOliveOils().size());
    }

    @Test
    void createMultipleOliveOils_whenNullOrEmpty_shouldReturnBadRequest() {
        Response nullResponse = resource.createMultipleOliveOils(null);
        Response emptyResponse = resource.createMultipleOliveOils(List.of());

        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), nullResponse.getStatus());
        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), emptyResponse.getStatus());
    }

    @Test
    void getOliveOilsByOrigin_shouldFilterCaseInsensitivelyAndTrim() {
        Response response = resource.getOliveOilsByOrigin("  tunisia  ");

        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        @SuppressWarnings("unchecked")
        List<OliveOil> results = (List<OliveOil>) response.getEntity();
        assertFalse(results.isEmpty());
        assertTrue(results.stream().allMatch(o -> o.getOrigin() != null && o.getOrigin().toLowerCase().contains("tunisia")));
    }

    @Test
    void getOliveOilsByOrigin_whenBlankOrNull_shouldReturnAll() {
        int expectedCount = appState.getAllOliveOils().size();

        Response blankResponse = resource.getOliveOilsByOrigin("   ");
        Response nullResponse = resource.getOliveOilsByOrigin(null);

        assertEquals(Response.Status.OK.getStatusCode(), blankResponse.getStatus());
        @SuppressWarnings("unchecked")
        List<OliveOil> blankResults = (List<OliveOil>) blankResponse.getEntity();
        assertEquals(expectedCount, blankResults.size());

        assertEquals(Response.Status.OK.getStatusCode(), nullResponse.getStatus());
        @SuppressWarnings("unchecked")
        List<OliveOil> nullResults = (List<OliveOil>) nullResponse.getEntity();
        assertEquals(expectedCount, nullResults.size());
    }

    @Test
    void updateOliveOil_whenExisting_shouldOverwriteIdAndReturnOk() {
        OliveOil initial = createSampleOil("id-1", "Old Name", "Italy");
        appState.getAllOliveOils().put("id-1", initial);

        OliveOil updated = createSampleOil("wrong-id", "New Name", "Italy");
        Response response = resource.updateOliveOil("id-1", updated);

        assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
        OliveOil body = (OliveOil) response.getEntity();
        assertEquals("id-1", body.getId());
        assertEquals("New Name", body.getName());
        assertEquals("New Name", appState.getAllOliveOils().get("id-1").getName());
    }

    @Test
    void updateOliveOil_whenNotFound_shouldReturnNotFound() {
        OliveOil updated = createSampleOil("id-99", "New Name", "Italy");

        Response response = resource.updateOliveOil("id-99", updated);

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), response.getStatus());
        assertEquals("Olive oil not found", response.getEntity());
    }

    @Test
    void updateOliveOil_whenPayloadNull_shouldReturnBadRequest() {
        Response response = resource.updateOliveOil("id-1", null);

        assertEquals(Response.Status.BAD_REQUEST.getStatusCode(), response.getStatus());
    }

    @Test
    void deleteOliveOil_whenExisting_shouldRemoveAndReturnNoContent() {
        appState.getAllOliveOils().put("id-1", createSampleOil("id-1", "To Delete", "Spain"));

        Response response = resource.deleteOliveOil("id-1");

        assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
        assertFalse(appState.getAllOliveOils().containsKey("id-1"));
    }

    @Test
    void deleteOliveOil_whenNotFound_shouldReturnNotFound() {
        Response response = resource.deleteOliveOil("missing-id");

        assertEquals(Response.Status.NOT_FOUND.getStatusCode(), response.getStatus());
        assertEquals("Olive oil not found", response.getEntity());
    }
}