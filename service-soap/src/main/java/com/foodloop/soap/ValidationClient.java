package com.foodloop.soap;

import jakarta.xml.ws.Service;

import javax.xml.namespace.QName;
import java.net.URL;
import java.time.LocalDateTime;

/**
 * Client SOAP : le proxy (stub) est construit dynamiquement à partir du WSDL.
 * (Alternative : wsimport -s src/main/java -p client http://localhost:8081/foodloop/validation?wsdl)
 */
public class ValidationClient {
    public static void main(String[] args) throws Exception {
        String wsdl = args.length > 0 ? args[0] : "http://localhost:8081/foodloop/validation?wsdl";
        Service service = Service.create(new URL(wsdl), new QName(SoapConstants.NS, SoapConstants.SERVICE_NAME));
        FoodRequestValidation proxy = service.getPort(FoodRequestValidation.class);

        String now = LocalDateTime.now().withNano(0).toString();
        String in3h = LocalDateTime.now().plusHours(3).withNano(0).toString();

        System.out.println("1) Demande valide      : " + proxy.validateRequest(new RequestInfo(1, 4, 10, 20, in3h, now, true)));
        System.out.println("2) Quantité excessive  : " + proxy.validateRequest(new RequestInfo(1, 4, 50, 20, in3h, now, true)));
        System.out.println("3) Offre expirée       : " + proxy.validateRequest(new RequestInfo(1, 4, 5, 20, now, in3h, true)));
        System.out.println("4) Association non vér.: " + proxy.validateRequest(new RequestInfo(1, 5, 5, 20, in3h, now, false)));
        System.out.println("5) Urgence             : " + proxy.evaluateUrgency(in3h, now));
        try {
            proxy.validateRequest(new RequestInfo(1, 4, 5, 20, "pas-une-date", now, true));
        } catch (InvalidRequestException e) {
            System.out.println("6) SOAP Fault reçu     : " + e.getMessage() + " [code=" + e.getFaultInfo().code + "]");
        }
    }
}
