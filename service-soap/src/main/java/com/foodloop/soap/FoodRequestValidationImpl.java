package com.foodloop.soap;

import jakarta.jws.WebService;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/** Skeleton côté serveur : implémentation des règles métier de validation d'une demande. */
@WebService(endpointInterface = "com.foodloop.soap.FoodRequestValidation",
        serviceName = SoapConstants.SERVICE_NAME,
        portName = SoapConstants.PORT_NAME,
        targetNamespace = SoapConstants.NS)
public class FoodRequestValidationImpl implements FoodRequestValidation {

    @Override
    public ValidationResult validateRequest(RequestInfo r) throws InvalidRequestException {
        if (r == null) {
            throw fault("NULL_REQUEST", "La requête est vide.");
        }
        LocalDateTime deadline = parse(r.pickupDeadline, "pickupDeadline");
        LocalDateTime now = parse(r.processingDate, "processingDate");

        if (r.quantityRequested <= 0) {
            return new ValidationResult(false, "INVALID_QUANTITY",
                    "La quantité demandée doit être strictement positive.", 0);
        }
        if (!r.associationVerified) {
            return new ValidationResult(false, "ASSOCIATION_NOT_VERIFIED",
                    "L'association n'a pas encore été validée par un administrateur.", 0);
        }
        if (!deadline.isAfter(now)) {
            return new ValidationResult(false, "OFFER_EXPIRED",
                    "La date limite de récupération est dépassée.", 0);
        }
        if (r.quantityRequested > r.quantityAvailable) {
            return new ValidationResult(false, "QUANTITY_EXCEEDS_STOCK",
                    "Quantité demandée (" + r.quantityRequested + ") supérieure au stock disponible ("
                            + r.quantityAvailable + ").", Math.max(r.quantityAvailable, 0));
        }
        return new ValidationResult(true, "OK", "Demande valide.", r.quantityRequested);
    }

    @Override
    public UrgencyResult evaluateUrgency(String pickupDeadline, String currentDate) throws InvalidRequestException {
        LocalDateTime deadline = parse(pickupDeadline, "pickupDeadline");
        LocalDateTime now = parse(currentDate, "currentDate");
        long minutes = Duration.between(now, deadline).toMinutes();
        if (minutes <= 0) return new UrgencyResult("EXPIRED", 0, "Offre expirée.");
        if (minutes < 120) return new UrgencyResult("CRITICAL", minutes, "Moins de 2 h restantes : à récupérer d'urgence.");
        if (minutes < 360) return new UrgencyResult("HIGH", minutes, "Moins de 6 h restantes.");
        return new UrgencyResult("NORMAL", minutes, "Pas d'urgence particulière.");
    }

    private static LocalDateTime parse(String value, String field) throws InvalidRequestException {
        if (value == null || value.isBlank()) {
            throw fault("MISSING_FIELD", "Le champ '" + field + "' est obligatoire.");
        }
        try {
            return LocalDateTime.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new InvalidRequestException("Date invalide pour '" + field + "' : " + value,
                    new FaultInfo("INVALID_DATE", "Format attendu : yyyy-MM-ddTHH:mm:ss"), e);
        }
    }

    private static InvalidRequestException fault(String code, String message) {
        return new InvalidRequestException(message, new FaultInfo(code, message));
    }
}
