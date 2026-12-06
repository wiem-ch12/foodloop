package com.foodloop.soap;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Marshaller;

import java.io.StringReader;
import java.io.StringWriter;

/** Démonstration JAXB : objet Java -> XML (marshalling) et XML -> objet Java (unmarshalling). */
public class JaxbDemo {
    public static void main(String[] args) throws Exception {
        JAXBContext ctx = JAXBContext.newInstance(RequestInfo.class, ValidationResult.class);

        RequestInfo info = new RequestInfo(1, 4, 10, 20, "2026-12-10T18:00:00", "2026-12-10T10:00:00", true);
        Marshaller m = ctx.createMarshaller();
        m.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
        StringWriter sw = new StringWriter();
        m.marshal(info, sw);
        System.out.println("--- Marshalling (Java -> XML) ---\n" + sw);

        RequestInfo back = (RequestInfo) ctx.createUnmarshaller().unmarshal(new StringReader(sw.toString()));
        System.out.println("--- Unmarshalling (XML -> Java) ---");
        System.out.println("quantityRequested=" + back.quantityRequested + ", deadline=" + back.pickupDeadline);
        System.out.println("Résultat métier : " + new FoodRequestValidationImpl().validateRequest(back));
    }
}
