package com.gemini.marketplace.service;
 
import com.gemini.marketplace.domain.OliveOil;
import com.gemini.marketplace.domain.Order;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
 
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
 
@Path("/orders")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class OrderResource {
 
    @Inject
    private AppState appState;
 
    @GET
    public Response getAllOrders() {
        List<Order> list = new ArrayList<>(appState.getAllOrders().values());
        return Response.ok(list).build();
    }
 
    @POST
    public Response createOrder(Order newOrder) {
        if (newOrder == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity("Order payload is required").build();
        }
        if (newOrder.getId() == null || newOrder.getId().isBlank()) {
            newOrder.setId(UUID.randomUUID().toString());
        }
        if (newOrder.getOrderDate() == null) {
            newOrder.setOrderDate(new Date());
        }
        if (newOrder.getStatus() == null || newOrder.getStatus().isBlank()) {
            newOrder.setStatus("PLACED");
        }
 
        OliveOil managedOil = null;
        if (newOrder.getOliveOil() != null && newOrder.getOliveOil().getId() != null) {
            managedOil = appState.getAllOliveOils().get(newOrder.getOliveOil().getId());
            if (managedOil != null) {
                if (newOrder.getQuantityInLiters() > managedOil.getAvailableLiters()) {
                    return Response.status(Response.Status.BAD_REQUEST)
                            .entity("Insufficient stock")
                            .build();
                }
                newOrder.setOliveOil(managedOil);
                if (newOrder.getPricePerLiter() <= 0) {
                    newOrder.setPricePerLiter(managedOil.getPricePerLiter());
                }
            }
        }
 
        appState.addOrder(newOrder);
 
        // The stock is lowered only once the order is saved: if MySQL refuses the order, the stock doesn't change
        if (managedOil != null) {
            managedOil.setAvailableLiters(managedOil.getAvailableLiters() - newOrder.getQuantityInLiters());
            appState.updateOliveOil(managedOil);
        }
 
        return Response.status(Response.Status.CREATED).entity(newOrder).build();
    }
 
    @PUT
    @Path("/{id}")
    public Response updateOrder(@PathParam("id") String id, Order updatedOrder) {
        if (updatedOrder == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity("Order payload is required").build();
        }
        if (!appState.getAllOrders().containsKey(id)) {
            return Response.status(Response.Status.NOT_FOUND).entity("Order not found").build();
        }
        updatedOrder.setId(id);
        appState.updateOrder(updatedOrder);
        return Response.ok(updatedOrder).build();
    }
 
    @DELETE
    @Path("/{id}")
    public Response deleteOrder(@PathParam("id") String id) {
        Order removed = appState.removeOrder(id);
        if (removed != null) {
            return Response.noContent().build();
        }
        return Response.status(Response.Status.NOT_FOUND).entity("Order not found").build();
    }
}
