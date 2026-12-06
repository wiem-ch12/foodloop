package com.foodloop.api;

import com.foodloop.model.Models.*;
import com.foodloop.service.AuthService;
import com.foodloop.service.DashboardService;
import jakarta.ws.rs.*;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Map;

/** Catégories, tableau de bord, notifications, administration. */
@Path("/")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MiscResource {
    private final DashboardService dashboard = new DashboardService();
    private final AuthService auth = new AuthService();
    @Context ContainerRequestContext ctx;

    @GET @Path("categories")
    public List<Category> categories() { return dashboard.categories(); }

    @GET @Path("dashboard/summary")
    public Map<String, Object> summary() { return dashboard.summary(Auth.user(ctx)); }

    @GET @Path("notifications")
    public List<Notification> notifications() { return dashboard.notifications(Auth.user(ctx)); }

    @POST @Path("notifications/{id}/read")
    public Response markRead(@PathParam("id") int id) {
        dashboard.markRead(Auth.user(ctx), id);
        return Response.noContent().build();
    }

    @GET @Path("admin/users")
    public List<User> users() {
        Auth.require(ctx, "ADMIN");
        return auth.listUsers();
    }

    /** Corps : {"verified": true|false} */
    @PATCH @Path("admin/associations/{id}/verification")
    public User verify(@PathParam("id") int id, Map<String, Boolean> body) {
        Auth.require(ctx, "ADMIN");
        boolean v = body == null || body.getOrDefault("verified", Boolean.TRUE);
        return auth.verifyAssociation(id, v);
    }
}
