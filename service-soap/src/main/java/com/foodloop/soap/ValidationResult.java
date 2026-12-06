package com.foodloop.soap;

import jakarta.xml.bind.annotation.*;

@XmlRootElement(name = "validationResult", namespace = SoapConstants.NS)
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "ValidationResult", namespace = SoapConstants.NS,
        propOrder = {"valid", "code", "message", "authorizedQuantity"})
public class ValidationResult {
    public boolean valid;
    /** OK, INVALID_QUANTITY, QUANTITY_EXCEEDS_STOCK, OFFER_EXPIRED, ASSOCIATION_NOT_VERIFIED */
    public String code;
    public String message;
    public int authorizedQuantity;

    public ValidationResult() {}

    public ValidationResult(boolean valid, String code, String message, int authorizedQuantity) {
        this.valid = valid;
        this.code = code;
        this.message = message;
        this.authorizedQuantity = authorizedQuantity;
    }

    @Override
    public String toString() {
        return "ValidationResult{valid=" + valid + ", code=" + code + ", message=" + message
                + ", authorizedQuantity=" + authorizedQuantity + "}";
    }
}
