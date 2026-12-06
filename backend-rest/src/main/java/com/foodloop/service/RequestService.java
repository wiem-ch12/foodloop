package com.foodloop.service;

import com.foodloop.dao.AuxDao;
import com.foodloop.dao.OfferDao;
import com.foodloop.dao.RequestDao;
import com.foodloop.db.ApiException;
import com.foodloop.db.Database;
import com.foodloop.model.Models.*;
import com.foodloop.soap.RequestInfo;
import com.foodloop.soap.ValidationResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/** Couche MÉTIER : cycle de vie d'une demande (PENDING -> ACCEPTED -> COLLECTED -> COMPLETED ...). */
public class RequestService {
    private final OfferDao offers = new OfferDao();
    private final RequestDao requests = new RequestDao();
    private final AuxDao aux = new AuxDao();
    private final AuthService auth = new AuthService();

    /** Soumission : règles locales + validation par le service SOAP, puis persistance. */
    public DonationRequest submit(User user, int offerId, RequestInput in) {
        if (!"ASSOCIATION".equals(user.role())) throw new ApiException(403, "Seule une association peut demander une offre.");
        if (in == null || in.quantityRequested() == null) throw new ApiException(400, "La quantité demandée est obligatoire.");
        User fresh = auth.refresh(user); // statut 'verified' à jour
        Offer offer = Database.read(c -> offers.findById(c, offerId)).orElseThrow(() -> new ApiException(404, "Offre introuvable."));
        if (!offer.status().equals("AVAILABLE")) throw new ApiException(409, "Cette offre n'est plus disponible (" + offer.status() + ").");

        // --- Appel SOAP : validation métier (service distinct, contrat WSDL) ---
        ValidationResult vr = SoapValidationClient.validate(new RequestInfo(
                offer.id(), fresh.id(), in.quantityRequested(), offer.quantityAvailable(),
                offer.pickupDeadline().withNano(0).toString(), LocalDateTime.now().withNano(0).toString(), fresh.verified()));
        if (!vr.valid) {
            throw new ApiException(422, "Demande refusée [" + vr.code + "] : " + vr.message);
        }

        return Database.tx(c -> {
            int id = requests.insert(c, offerId, fresh.id(), in.quantityRequested(), in.message(), vr.code);
            aux.history(c, "REQUEST", id, null, "PENDING", fresh.id());
            aux.notify(c, offer.merchantId(), "Nouvelle demande",
                    (fresh.organization() == null ? fresh.fullName() : fresh.organization()) + " demande "
                            + in.quantityRequested() + " " + offer.unit() + " de « " + offer.title() + " ».");
            return requests.findById(c, id).orElseThrow();
        });
    }

    public List<DonationRequest> mine(User user) {
        return Database.read(c -> switch (user.role()) {
            case "MERCHANT" -> requests.byMerchant(c, user.id());
            case "ASSOCIATION" -> requests.byAssociation(c, user.id());
            default -> requests.all(c);
        });
    }

    public List<DonationRequest> forOffer(User user, int offerId) {
        return Database.read(c -> {
            Offer o = offers.findById(c, offerId).orElseThrow(() -> new ApiException(404, "Offre introuvable."));
            if (!user.role().equals("ADMIN") && o.merchantId() != user.id())
                throw new ApiException(403, "Accès refusé : vous n'êtes pas propriétaire de cette offre.");
            return requests.byOffer(c, offerId);
        });
    }

    public DonationRequest get(User user, int id) {
        DonationRequest r = Database.read(c -> requests.findById(c, id)).orElseThrow(() -> new ApiException(404, "Demande introuvable."));
        int merchantId = Database.read(c -> requests.merchantIdOf(c, id));
        boolean allowed = user.role().equals("ADMIN") || r.associationId() == user.id() || merchantId == user.id();
        if (!allowed) throw new ApiException(403, "Accès refusé.");
        return r;
    }

    /** PATCH /requests/{id}/status : ACCEPTED | REJECTED (commerçant), CANCELLED (association). */
    public DonationRequest changeStatus(User user, int id, String newStatus) {
        if (newStatus == null || !Set.of("ACCEPTED", "REJECTED", "CANCELLED").contains(newStatus))
            throw new ApiException(400, "Statut invalide : ACCEPTED, REJECTED ou CANCELLED.");
        return Database.tx(c -> {
            DonationRequest r = requests.findById(c, id).orElseThrow(() -> new ApiException(404, "Demande introuvable."));
            int merchantId = requests.merchantIdOf(c, id);

            if (newStatus.equals("CANCELLED")) {
                if (r.associationId() != user.id()) throw new ApiException(403, "Seule l'association demandeuse peut annuler.");
            } else if (merchantId != user.id()) {
                throw new ApiException(403, "Seul le commerçant propriétaire de l'offre peut accepter ou refuser.");
            }
            if (!r.status().equals("PENDING"))
                throw new ApiException(409, "Transition impossible : la demande est déjà " + r.status() + ".");

            if (newStatus.equals("ACCEPTED")) {
                // Section critique : verrou sur l'offre pour éviter de sur-réserver la même quantité.
                offers.lock(c, r.offerId());
                Offer o = offers.findById(c, r.offerId()).orElseThrow();
                if (!o.status().equals("AVAILABLE") || !o.pickupDeadline().isAfter(LocalDateTime.now()))
                    throw new ApiException(409, "L'offre est expirée ou clôturée.");
                if (o.quantityAvailable() < r.quantityRequested())
                    throw new ApiException(409, "Stock insuffisant : " + o.quantityAvailable() + " " + o.unit() + " restants.");
                offers.setQuantityAvailable(c, o.id(), o.quantityAvailable() - r.quantityRequested());
            }
            if (!requests.transition(c, id, "PENDING", newStatus))
                throw new ApiException(409, "La demande a été modifiée entre-temps.");
            aux.history(c, "REQUEST", id, "PENDING", newStatus, user.id());

            if (newStatus.equals("CANCELLED")) {
                aux.notify(c, merchantId, "Demande annulée", "La demande #" + id + " pour « " + r.offerTitle() + " » a été annulée.");
            } else {
                aux.notify(c, r.associationId(),
                        newStatus.equals("ACCEPTED") ? "Demande acceptée" : "Demande refusée",
                        "Votre demande #" + id + " pour « " + r.offerTitle() + " » est " + (newStatus.equals("ACCEPTED") ? "acceptée." : "refusée."));
            }
            return requests.findById(c, id).orElseThrow();
        });
    }

    /** Commerçant : ACCEPTED -> COLLECTED (remise confirmée). Association : COLLECTED -> COMPLETED (réception confirmée). */
    public DonationRequest confirmPickup(User user, int id) {
        return Database.tx(c -> {
            DonationRequest r = requests.findById(c, id).orElseThrow(() -> new ApiException(404, "Demande introuvable."));
            int merchantId = requests.merchantIdOf(c, id);
            String from, to;
            int notifyUser;
            if (user.role().equals("MERCHANT") && merchantId == user.id()) {
                from = "ACCEPTED"; to = "COLLECTED"; notifyUser = r.associationId();
            } else if (user.role().equals("ASSOCIATION") && r.associationId() == user.id()) {
                from = "COLLECTED"; to = "COMPLETED"; notifyUser = merchantId;
            } else {
                throw new ApiException(403, "Accès refusé pour cette demande.");
            }
            if (!r.status().equals(from)) {
                throw new ApiException(409, "Confirmation impossible : statut actuel " + r.status() + " (attendu " + from + ").");
            }
            if (!requests.transition(c, id, from, to)) throw new ApiException(409, "La demande a été modifiée entre-temps.");
            aux.history(c, "REQUEST", id, from, to, user.id());
            aux.notify(c, notifyUser, to.equals("COLLECTED") ? "Remise confirmée" : "Réception confirmée",
                    "Demande #" + id + " (« " + r.offerTitle() + " ») : " + to);
            return requests.findById(c, id).orElseThrow();
        });
    }
}
