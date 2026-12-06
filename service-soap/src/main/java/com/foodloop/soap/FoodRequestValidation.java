package com.foodloop.soap;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;

/** Service Endpoint Interface : c'est lui qui définit le contrat WSDL. */
@WebService(name = "FoodRequestValidation", targetNamespace = SoapConstants.NS)
public interface FoodRequestValidation {

    @WebMethod(operationName = "validateRequest")
    @WebResult(name = "validationResult")
    ValidationResult validateRequest(@WebParam(name = "requestInfo") RequestInfo request)
            throws InvalidRequestException;

    @WebMethod(operationName = "evaluateUrgency")
    @WebResult(name = "urgencyResult")
    UrgencyResult evaluateUrgency(@WebParam(name = "pickupDeadline") String pickupDeadline,
                                  @WebParam(name = "currentDate") String currentDate)
            throws InvalidRequestException;
}
