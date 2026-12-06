package com.foodloop.service;

import com.foodloop.dao.AuxDao;
import com.foodloop.dao.OfferDao;
import com.foodloop.db.ApiException;
import com.foodloop.db.Database;
import com.foodloop.model.Models.*;
import com.foodloop.soap.UrgencyResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/** Couche MÉTIER : règles sur les offres. */
public class OfferService {
    private static final Set<String> EDITABLE_STATUS = Set.of("AVAILABLE", "CLOSED");
    private final OfferDao offers = new OfferDao();
    private final AuxDao aux = new AuxDao();

    public List<Offer> list(User user, String category, String status, String q, boolean mine) {
        LocalDateTime now = LocalDateTime.now();
        return Database.read(c -> {
            offers.expireOverdue(c, now);
            if (mine) {
                if (!user.role().equals("MERCHANT")) throw new ApiException(403, "Réservé aux commerçants.");
                return offers.search(c, category, status, q, user.id(), false, now);
            }
            // Catalogue public : uniquement les offres disponibles et non expirées (sauf admin avec filtre status)
            boolean adminAll = user.role().equals("ADMIN");
            return offers.search(c, category, adminAll ? status : null, q, null, !adminAll, now);
        });
    }

    public Offer get(int id) {
        return Database.read(c -> offers.findById(c, id)).orElseThrow(() -> new ApiException(404, "Offre introuvable."));
    }

    public Offer create(User user, OfferInput in) {
        requireMerchant(user);
        validate(in, true);
        return Database.tx(c -> {
            if (!aux.categoryExists(c, in.categoryId())) throw new ApiException(400, "Catégorie inconnue.");
            int id = offers.insert(c, user.id(), in.categoryId(), in.title().trim(), in.description(),
                    in.quantityTotal(), in.unit().trim(), in.pickupDeadline(), in.storageInfo());
            aux.history(c, "OFFER", id, null, "AVAILABLE", user.id());
            return offers.findById(c, id).orElseThrow();
        });
    }

    public Offer update(User user, int id, OfferInput in) {
        requireMerchant(user);
        return Database.tx(c -> {
            offers.lock(c, id);
            Offer o = offers.findById(c, id).orElseThrow(() -> new ApiException(404, "Offre introuvable."));
            if (o.merchantId() != user.id()) throw new ApiException(403, "Vous n'êtes pas propriétaire de cette offre.");
            validate(in, false);
            if (!in.pickupDeadline().equals(o.pickupDeadline()) && !in.pickupDeadline().isAfter(LocalDateTime.now()))
                throw new ApiException(400, "La date limite de récupération doit être dans le futur.");
            String status = in.status() == null ? o.status() : in.status();
            if (!EDITABLE_STATUS.contains(status)) throw new ApiException(400, "Statut modifiable : AVAILABLE ou CLOSED.");
            int reserved = o.quantityTotal() - o.quantityAvailable();
            if (in.quantityTotal() < reserved)
                throw new ApiException(409, "La quantité totale ne peut pas être inférieure à la quantité déjà réservée (" + reserved + ").");
            if (!aux.categoryExists(c, in.categoryId())) throw new ApiException(400, "Catégorie inconnue.");
            offers.update(c, id, in.categoryId(), in.title().trim(), in.description(), in.quantityTotal(),
                    in.quantityTotal() - reserved, in.unit().trim(), in.pickupDeadline(), in.storageInfo(), status);
            if (!status.equals(o.status())) aux.history(c, "OFFER", id, o.status(), status, user.id());
            return offers.findById(c, id).orElseThrow();
        });
    }

    /** Supprime l'offre si elle n'a jamais reçu de demande, sinon l'archive (statut CLOSED). */
    public void delete(User user, int id) {
        requireMerchant(user);
        Database.tx(c -> {
            offers.lock(c, id);
            Offer o = offers.findById(c, id).orElseThrow(() -> new ApiException(404, "Offre introuvable."));
            if (o.merchantId() != user.id()) throw new ApiException(403, "Vous n'êtes pas propriétaire de cette offre.");
            if (offers.hasRequests(c, id)) {
                if (!o.status().equals("CLOSED")) {
                    offers.setStatus(c, id, "CLOSED");
                    aux.history(c, "OFFER", id, o.status(), "CLOSED", user.id());
                }
            } else {
                offers.delete(c, id);
            }
            return null;
        });
    }

    /** Appelle le service SOAP evaluateUrgency. */
    public UrgencyResult urgency(int id) {
        Offer o = get(id);
        return com.foodloop.service.SoapValidationClient.urgency(
                o.pickupDeadline().withNano(0).toString(), LocalDateTime.now().withNano(0).toString());
    }

    private static void requireMerchant(User u) {
        if (!"MERCHANT".equals(u.role())) throw new ApiException(403, "Action réservée aux commerçants.");
    }

    private static void validate(OfferInput in, boolean deadlineMustBeFuture) {
        if (in == null) throw new ApiException(400, "Corps de requête manquant.");
        if (in.title() == null || in.title().trim().length() < 3) throw new ApiException(400, "Titre : 3 caractères minimum.");
        if (in.categoryId() == null) throw new ApiException(400, "La catégorie est obligatoire.");
        if (in.quantityTotal() == null || in.quantityTotal() <= 0) throw new ApiException(400, "La quantité doit être strictement positive.");
        if (in.unit() == null || in.unit().isBlank()) throw new ApiException(400, "L'unité est obligatoire.");
        if (in.pickupDeadline() == null) throw new ApiException(400, "La date limite de récupération est obligatoire.");
        if (deadlineMustBeFuture && !in.pickupDeadline().isAfter(LocalDateTime.now()))
            throw new ApiException(400, "La date limite de récupération doit être dans le futur.");
    }
}
