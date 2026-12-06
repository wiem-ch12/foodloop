package com.foodloop.soap;

import jakarta.xml.ws.Endpoint;

/** Publie le service SOAP. WSDL : http://localhost:8081/foodloop/validation?wsdl */
public class SoapServer {
    public static void main(String[] args) {
        String port = System.getenv().getOrDefault("SOAP_PORT", "8081");
        String url = "http://0.0.0.0:" + port + "/foodloop/validation";
        Endpoint.publish(url, new FoodRequestValidationImpl());
        System.out.println("Service SOAP publié.");
        System.out.println("  WSDL : http://localhost:" + port + "/foodloop/validation?wsdl");
        System.out.println("  XSD  : http://localhost:" + port + "/foodloop/validation?xsd=1");
        System.out.println("Ctrl+C pour arrêter.");
    }
}
