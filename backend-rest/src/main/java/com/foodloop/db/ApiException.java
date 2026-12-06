package com.foodloop.db;

/** Erreur métier/HTTP : convertie en réponse JSON par ApiExceptionMapper. */
public class ApiException extends RuntimeException {
    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
