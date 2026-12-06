package com.foodloop.api;

import com.foodloop.model.Models.*;
import com.foodloop.service.AuthService;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("auth")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {
    private final AuthService service = new AuthService();

    @POST @Path("register")
    public Response register(RegisterInput in) {
        return Response.status(Response.Status.CREATED).entity(service.register(in)).build();
    }

    @POST @Path("login")
    public AuthResponse login(LoginInput in) {
        return service.login(in);
    }
}
