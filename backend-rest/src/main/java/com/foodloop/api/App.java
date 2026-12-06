package com.foodloop.api;

import com.foodloop.db.Database;
import org.glassfish.grizzly.http.server.CLStaticHttpHandler;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;

import java.net.URI;

/**
 * Point d'entrée : API REST sur /api/*, interface web statique sur /.
 * Variables : HTTP_PORT (8080), DB_URL, DB_USER, DB_PASS, DB_INIT, SOAP_WSDL.
 */
public class App {
    public static void main(String[] args) throws Exception {
        Database.initIfRequested();
        String port = System.getenv().getOrDefault("HTTP_PORT", "8080");

        ResourceConfig rc = new ResourceConfig()
                .packages("com.foodloop.api")
                .register(JacksonFeature.class);

        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(
                URI.create("http://0.0.0.0:" + port + "/api/"), rc, false);
        server.getServerConfiguration().addHttpHandler(
                new CLStaticHttpHandler(App.class.getClassLoader(), "web/"), "/");
        server.start();
        System.out.println("FoodLoop démarré : http://localhost:" + port + "/   (API : /api/)");
        Thread.currentThread().join();
    }
}
