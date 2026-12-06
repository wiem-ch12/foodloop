package com.foodloop.soap;

import jakarta.xml.bind.annotation.*;

/** Détail transporté dans le <detail> du SOAP Fault. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "FaultInfo", namespace = SoapConstants.NS, propOrder = {"code", "detail"})
public class FaultInfo {
    public String code;
    public String detail;

    public FaultInfo() {}

    public FaultInfo(String code, String detail) {
        this.code = code;
        this.detail = detail;
    }
}
