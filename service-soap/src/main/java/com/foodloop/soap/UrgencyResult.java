package com.foodloop.soap;

import jakarta.xml.bind.annotation.*;

@XmlRootElement(name = "urgencyResult", namespace = SoapConstants.NS)
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "UrgencyResult", namespace = SoapConstants.NS,
        propOrder = {"level", "minutesRemaining", "message"})
public class UrgencyResult {
    /** EXPIRED, CRITICAL (&lt; 2 h), HIGH (&lt; 6 h), NORMAL */
    public String level;
    public long minutesRemaining;
    public String message;

    public UrgencyResult() {}

    public UrgencyResult(String level, long minutesRemaining, String message) {
        this.level = level;
        this.minutesRemaining = minutesRemaining;
        this.message = message;
    }

    @Override
    public String toString() {
        return "UrgencyResult{level=" + level + ", minutesRemaining=" + minutesRemaining + ", message=" + message + "}";
    }
}
