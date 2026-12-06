package com.foodloop.service;

import com.foodloop.db.ApiException;
import com.foodloop.soap.*;
import jakarta.xml.ws.Service;
import jakarta.xml.ws.WebServiceException;

import javax.xml.namespace.QName;
import java.net.URL;

/**
 * Client du service SOAP : le proxy est construit à partir du WSDL (variable SOAP_WSDL).
 * Les appels sont sérialisés (synchronized) car un proxy JAX-WS n'est pas garanti thread-safe.
 */
public final class SoapValidationClient {
    private static final String WSDL = System.getenv().getOrDefault("SOAP_WSDL",
            "http://localhost:8081/foodloop/validation?wsdl");
    private static FoodRequestValidation port;

    private SoapValidationClient() {}

    private static synchronized FoodRequestValidation port() throws Exception {
        if (port == null) {
            Service s = Service.create(new URL(WSDL), new QName(SoapConstants.NS, SoapConstants.SERVICE_NAME));
            port = s.getPort(FoodRequestValidation.class);
        }
        return port;
    }

    public static synchronized ValidationResult validate(RequestInfo info) {
        try {
            return port().validateRequest(info);
        } catch (InvalidRequestException e) {
            // SOAP Fault renvoyé par le service
            throw new ApiException(400, "Rejeté par le service SOAP [" + e.getFaultInfo().code + "] : " + e.getMessage());
        } catch (Exception e) {
            port = null;
            throw new ApiException(503, "Service SOAP de validation indisponible (" + WSDL + ").");
        }
    }

    public static synchronized UrgencyResult urgency(String deadline, String now) {
        try {
            return port().evaluateUrgency(deadline, now);
        } catch (InvalidRequestException e) {
            throw new ApiException(400, "Rejeté par le service SOAP [" + e.getFaultInfo().code + "] : " + e.getMessage());
        } catch (Exception e) {
            port = null;
            throw new ApiException(503, "Service SOAP de validation indisponible (" + WSDL + ").");
        }
    }
}
