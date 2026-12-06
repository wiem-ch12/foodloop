package com.foodloop.soap;

import jakarta.xml.ws.WebFault;

/** Exception métier -> SOAP Fault (erreurs techniques/entrées malformées, pas les refus métier). */
@WebFault(name = "InvalidRequestFault", targetNamespace = SoapConstants.NS)
public class InvalidRequestException extends Exception {
    private final FaultInfo faultInfo;

    public InvalidRequestException(String message, FaultInfo faultInfo) {
        super(message);
        this.faultInfo = faultInfo;
    }

    public InvalidRequestException(String message, FaultInfo faultInfo, Throwable cause) {
        super(message, cause);
        this.faultInfo = faultInfo;
    }

    public FaultInfo getFaultInfo() {
        return faultInfo;
    }
}
