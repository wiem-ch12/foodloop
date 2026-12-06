package com.foodloop.api;

import com.foodloop.model.Models.*;
import com.foodloop.service.RequestService;
import jakarta.ws.rs.*;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

@Path("requests")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class RequestResource {
    private final RequestService service = new RequestService();
    @Context ContainerRequestContext ctx;

    @GET
    public List<DonationRequest> mine() {
        return service.mine(Auth.user(ctx));
    }

    @GET @Path("{id}")
    public DonationRequest get(@PathParam("id") int id) {
        return service.get(Auth.user(ctx), id);
    }

    /** Corps : {"status":"ACCEPTED"|"REJECTED"|"CANCELLED"} */
    @PATCH @Path("{id}/status")
    public DonationRequest changeStatus(@PathParam("id") int id, StatusInput in) {
        return service.changeStatus(Auth.user(ctx), id, in == null ? null : in.status());
    }

    @POST @Path("{id}/confirm-pickup")
    public DonationRequest confirm(@PathParam("id") int id) {
        return service.confirmPickup(Auth.user(ctx), id);
    }
}
