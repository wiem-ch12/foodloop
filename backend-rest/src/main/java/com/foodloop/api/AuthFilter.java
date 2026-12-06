package com.foodloop.api;

import com.foodloop.model.Models.User;
import com.foodloop.service.AuthService;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

import java.util.Map;

/** Exige "Authorization: Bearer <jeton>" sauf pour /auth/* et /categories. */
@Provider
@Priority(Priorities.AUTHENTICATION)
public class AuthFilter implements ContainerRequestFilter {
    @Override
    public void filter(ContainerRequestContext ctx) {
        String path = ctx.getUriInfo().getPath();
        if (path.startsWith("auth/") || path.equals("categories") || ctx.getMethod().equals("OPTIONS")) return;
        String h = ctx.getHeaderString("Authorization");
        String token = h != null && h.startsWith("Bearer ") ? h.substring(7).trim() : null;
        User u = AuthService.userForToken(token);
        if (u == null) {
            ctx.abortWith(Response.status(401).type(MediaType.APPLICATION_JSON)
                    .entity(Map.of("error", "Unauthorized", "message", "Authentification requise (jeton absent ou invalide).")).build());
            return;
        }
        ctx.setProperty("user", u);
    }
}
