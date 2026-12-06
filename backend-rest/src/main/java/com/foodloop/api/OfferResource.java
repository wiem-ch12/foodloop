package com.foodloop.api;

import com.foodloop.model.Models.*;
import com.foodloop.service.OfferService;
import com.foodloop.service.RequestService;
import com.foodloop.soap.UrgencyResult;
import jakarta.ws.rs.*;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.*;

import java.net.URI;
import java.util.List;

@Path("offers")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class OfferResource {
    private final OfferService offers = new OfferService();
    private final RequestService requests = new RequestService();
    @Context ContainerRequestContext ctx;
    @Context UriInfo uri;

    /** GET /api/offers?category=Fruits&q=pain&mine=true&status=CLOSED */
    @GET
    public List<Offer> list(@QueryParam("category") String category, @QueryParam("status") String status,
                            @QueryParam("q") String q, @QueryParam("mine") @DefaultValue("false") boolean mine) {
        return offers.list(Auth.user(ctx), category, status, q, mine);
    }

    @GET @Path("{id}")
    public Offer get(@PathParam("id") int id) {
        return offers.get(id);
    }

    @POST
    public Response create(OfferInput in) {
        Offer o = offers.create(Auth.user(ctx), in);
        URI location = uri.getAbsolutePathBuilder().path(String.valueOf(o.id())).build();
        return Response.created(location).entity(o).build();
    }

    @PUT @Path("{id}")
    public Offer update(@PathParam("id") int id, OfferInput in) {
        return offers.update(Auth.user(ctx), id, in);
    }

    @DELETE @Path("{id}")
    public Response delete(@PathParam("id") int id) {
        offers.delete(Auth.user(ctx), id);
        return Response.noContent().build();
    }

    /** Appelle le service SOAP evaluateUrgency. */
    @GET @Path("{id}/urgency")
    public UrgencyResult urgency(@PathParam("id") int id) {
        return offers.urgency(id);
    }

    /** Soumission d'une demande : déclenche la validation SOAP. */
    @POST @Path("{id}/requests")
    public Response submit(@PathParam("id") int id, RequestInput in) {
        DonationRequest r = requests.submit(Auth.user(ctx), id, in);
        URI location = uri.getBaseUriBuilder().path("requests").path(String.valueOf(r.id())).build();
        return Response.created(location).entity(r).build();
    }

    @GET @Path("{id}/requests")
    public List<DonationRequest> requestsOf(@PathParam("id") int id) {
        return requests.forOffer(Auth.user(ctx), id);
    }
}
