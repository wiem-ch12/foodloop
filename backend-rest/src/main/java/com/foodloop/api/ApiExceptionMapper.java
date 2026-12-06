package com.foodloop.api;

import com.foodloop.db.ApiException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.util.Map;

/** Convertit toute erreur en JSON {status, error, message}. */
@Provider
public class ApiExceptionMapper implements ExceptionMapper<Throwable> {
    @Override
    public Response toResponse(Throwable t) {
        int status;
        String msg;
        if (t instanceof ApiException a) {
            status = a.getStatus();
            msg = a.getMessage();
        } else if (t instanceof WebApplicationException w) {
            status = w.getResponse().getStatus();
            msg = status == 404 ? "Ressource introuvable." : status == 405 ? "Méthode HTTP non autorisée." : String.valueOf(w.getMessage());
        } else {
            t.printStackTrace();
            status = 500;
            msg = "Erreur interne du serveur.";
        }
        return Response.status(status).type(MediaType.APPLICATION_JSON)
                .entity(Map.of("status", status, "error", Response.Status.fromStatusCode(status) != null
                        ? Response.Status.fromStatusCode(status).getReasonPhrase() : "Error", "message", msg)).build();
    }
}
