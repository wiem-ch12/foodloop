package com.foodloop.soap;

import jakarta.xml.bind.annotation.*;

/** Objet métier envoyé au service : converti en XML par JAXB. */
@XmlRootElement(name = "requestInfo", namespace = SoapConstants.NS)
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "RequestInfo", namespace = SoapConstants.NS,
        propOrder = {"offerId", "associationId", "quantityRequested", "quantityAvailable",
                "pickupDeadline", "processingDate", "associationVerified"})
public class RequestInfo {
    public int offerId;
    public int associationId;
    public int quantityRequested;
    public int quantityAvailable;
    /** ISO-8601, ex : 2026-12-10T18:00:00 */
    public String pickupDeadline;
    /** ISO-8601, date de traitement */
    public String processingDate;
    public boolean associationVerified;

    public RequestInfo() {}

    public RequestInfo(int offerId, int associationId, int quantityRequested, int quantityAvailable,
                       String pickupDeadline, String processingDate, boolean associationVerified) {
        this.offerId = offerId;
        this.associationId = associationId;
        this.quantityRequested = quantityRequested;
        this.quantityAvailable = quantityAvailable;
        this.pickupDeadline = pickupDeadline;
        this.processingDate = processingDate;
        this.associationVerified = associationVerified;
    }
}
