package com.foodloop.api;

import com.foodloop.db.ApiException;
import com.foodloop.model.Models.User;
import jakarta.ws.rs.container.ContainerRequestContext;

final class Auth {
    private Auth() {}

    static User user(ContainerRequestContext ctx) {
        return (User) ctx.getProperty("user");
    }

    static User require(ContainerRequestContext ctx, String role) {
        User u = user(ctx);
        if (!role.equals(u.role())) throw new ApiException(403, "Accès réservé au rôle " + role + ".");
        return u;
    }
}
