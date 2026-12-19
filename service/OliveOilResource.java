package com.gemini.marketplace.service;

import com.gemini.marketplace.domain.OliveOil;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Path("/olive-oils")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class OliveOilResource {

    @Inject
    private AppState appState;

    @GET
    public Response getAllOliveOils() {
        List<OliveOil> list = new ArrayList<>(appState.getAllOliveOils().values());
        return Response.ok(list).build();
    }

    @POST
    public Response createOliveOil(OliveOil newOil) {
        if (newOil == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Olive oil payload is required")
                    .build();
        }
        if (newOil.getId() == null || newOil.getId().isBlank()) {
            newOil.setId(UUID.randomUUID().toString());
        }
        appState.addOliveOil(newOil);
        return Response.status(Response.Status.CREATED).entity(newOil).build();
    }

    @POST
    @Path("/bulk")
    public Response createMultipleOliveOils(List<OliveOil> newOils) {
        if (newOils == null || newOils.isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Olive oil list payload is required")
                    .build();
        }
        List<OliveOil> created = new ArrayList<>();
        for (OliveOil oil : newOils) {
            if (oil != null) {
                if (oil.getId() == null || oil.getId().isBlank()) {
                    oil.setId(UUID.randomUUID().toString());
                }
                appState.addOliveOil(oil);
                created.add(oil);
            }
        }
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @GET
    @Path("/search")
    public Response getOliveOilsByOrigin(@QueryParam("origin") String origin) {
        if (origin == null || origin.isBlank()) {
            return Response.ok(new ArrayList<>(appState.getAllOliveOils().values())).build();
        }
        String query = origin.trim().toLowerCase();
        List<OliveOil> filteredList = new ArrayList<>();
        for (OliveOil oil : appState.getAllOliveOils().values()) {
            if (oil.getOrigin() != null && oil.getOrigin().toLowerCase().contains(query)) {
                filteredList.add(oil);
            }
        }
        return Response.ok(filteredList).build();
    }

    @PUT
    @Path("/{id}")
    public Response updateOliveOil(@PathParam("id") String id, OliveOil updatedOil) {
        if (updatedOil == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("Olive oil payload is required")
                    .build();
        }
        if (!appState.getAllOliveOils().containsKey(id)) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("Olive oil not found")
                    .build();
        }
        updatedOil.setId(id);
        appState.updateOliveOil(updatedOil);
        return Response.ok(updatedOil).build();
    }

    @DELETE
    @Path("/{id}")
    public Response deleteOliveOil(@PathParam("id") String id) {
        OliveOil removed = appState.removeOliveOil(id);
        if (removed != null) {
            return Response.noContent().build();
        }
        return Response.status(Response.Status.NOT_FOUND)
                .entity("Olive oil not found")
                .build();
    }
}