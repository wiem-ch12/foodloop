package com.foodloop.xml;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;
import java.io.File;

/**
 * A1 - Technologies XML avec JAXP : parsing (bien formé), validation XSD, requêtes XPath.
 * Usage : mvn exec:java   (depuis le dossier xml/)   ou   java XmlDemo [dossierXml]
 */
public class XmlDemo {

    public static void main(String[] args) throws Exception {
        File base = new File(args.length > 0 ? args[0] : ".");
        File xsd = new File(base, "xsd/foodloop.xsd");
        Schema schema = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI).newSchema(xsd);

        System.out.println("=== 1. Validation XSD ===");
        validate(schema, new File(base, "samples/offre.xml"));
        validate(schema, new File(base, "samples/offres.xml"));
        validate(schema, new File(base, "samples/resume-redistribution.xml"));
        validate(schema, new File(base, "samples/offre-invalide.xml")); // doit échouer

        System.out.println("\n=== 2. Requêtes XPath sur offres.xml ===");
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        DocumentBuilder db = dbf.newDocumentBuilder();
        Document doc = db.parse(new File(base, "samples/offres.xml"));
        XPath xp = XPathFactory.newInstance().newXPath();

        nodes(xp, doc, "Titres de toutes les offres", "/foodOffers/foodOffer/title");
        nodes(xp, doc, "Offres de catégorie Fruits", "/foodOffers/foodOffer[category='Fruits']/title");
        nodes(xp, doc, "Offres avec quantité > 10", "/foodOffers/foodOffer[quantity > 10]/title");
        nodes(xp, doc, "Identifiants des offres AVAILABLE", "//foodOffer[@status='AVAILABLE']/@id");
        nodes(xp, doc, "Offre OF-1004", "//foodOffer[@id='OF-1004']/title");
        // XPath 1.0 n'a pas de type date : on retire - T : pour comparer numériquement
        nodes(xp, doc, "Offres dont la deadline est avant le 2026-12-06 00:00 (urgentes)",
                "//foodOffer[translate(pickupDeadline,'-T:','') < '20261206000000']/title");
        System.out.println("Quantité totale (sum)        : " + xp.evaluate("sum(//quantity)", doc));
        System.out.println("Nombre d'offres (count)      : " + xp.evaluate("count(//foodOffer)", doc));
        System.out.println("Unité de la 1re offre (@unit): " + xp.evaluate("/foodOffers/foodOffer[1]/quantity/@unit", doc));
    }

    static void validate(Schema schema, File f) throws Exception {
        Validator v = schema.newValidator();
        try {
            v.validate(new StreamSource(f));
            System.out.println("[VALIDE]   " + f.getName());
        } catch (SAXParseException e) {
            System.out.println("[INVALIDE] " + f.getName() + " -> ligne " + e.getLineNumber() + " : " + e.getMessage());
        } catch (SAXException e) {
            System.out.println("[INVALIDE] " + f.getName() + " -> " + e.getMessage());
        }
    }

    static void nodes(XPath xp, Document doc, String label, String expr) throws Exception {
        NodeList nl = (NodeList) xp.evaluate(expr, doc, XPathConstants.NODESET);
        System.out.println("- " + label + "\n    XPath: " + expr);
        for (int i = 0; i < nl.getLength(); i++) {
            Node n = nl.item(i);
            System.out.println("    => " + n.getTextContent().trim());
        }
        if (nl.getLength() == 0) System.out.println("    => (aucun résultat)");
    }
}
