package com.foodloop.model;

import java.time.LocalDateTime;

/** Couche MODÈLE : entités et DTO (records Java). */
public final class Models {
    private Models() {}

    public record User(int id, String fullName, String email, String role, String organization,
                       String phone, String address, boolean verified) {}

    public record Category(int id, String name, String description) {}

    public record Offer(int id, int merchantId, String merchantName, int categoryId, String categoryName,
                        String title, String description, int quantityTotal, int quantityAvailable,
                        String unit, LocalDateTime pickupDeadline, String storageInfo, String status,
                        LocalDateTime createdAt) {}

    public record OfferInput(Integer categoryId, String title, String description, Integer quantityTotal,
                             String unit, LocalDateTime pickupDeadline, String storageInfo, String status) {}

    public record DonationRequest(int id, int offerId, String offerTitle, int associationId,
                                  String associationName, String merchantName, int quantityRequested,
                                  String unit, String message, String status, String soapCode,
                                  LocalDateTime requestedAt, LocalDateTime processedAt) {}

    public record RequestInput(Integer quantityRequested, String message) {}

    public record StatusInput(String status) {}

    public record Notification(int id, String title, String message, boolean read, LocalDateTime createdAt) {}

    public record LoginInput(String email, String password) {}

    public record RegisterInput(String fullName, String email, String password, String role,
                                String organization, String phone, String address) {}

    public record AuthResponse(String token, User user) {}
}
