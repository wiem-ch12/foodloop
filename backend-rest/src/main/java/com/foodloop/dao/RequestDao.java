package com.foodloop.dao;

import com.foodloop.db.Database;
import com.foodloop.model.Models.DonationRequest;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RequestDao {
    private static final String SELECT =
            "SELECT r.*, o.title AS offer_title, o.unit AS unit, o.merchant_id AS merchant_id, " +
            "COALESCE(a.organization, a.full_name) AS association_name, " +
            "COALESCE(m.organization, m.full_name) AS merchant_name " +
            "FROM donation_requests r JOIN food_offers o ON o.id = r.offer_id " +
            "JOIN users a ON a.id = r.association_id JOIN users m ON m.id = o.merchant_id ";

    private static DonationRequest map(ResultSet rs) throws SQLException {
        return new DonationRequest(rs.getInt("id"), rs.getInt("offer_id"), rs.getString("offer_title"),
                rs.getInt("association_id"), rs.getString("association_name"), rs.getString("merchant_name"),
                rs.getInt("quantity_requested"), rs.getString("unit"), rs.getString("message"),
                rs.getString("status"), rs.getString("soap_code"),
                Database.ldt(rs.getTimestamp("requested_at")), Database.ldt(rs.getTimestamp("processed_at")));
    }

    public Optional<DonationRequest> findById(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE r.id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** id du commerçant propriétaire de l'offre liée à la demande. */
    public int merchantIdOf(Connection c, int requestId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT o.merchant_id FROM donation_requests r JOIN food_offers o ON o.id=r.offer_id WHERE r.id=?")) {
            ps.setInt(1, requestId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    private List<DonationRequest> list(Connection c, String where, int param) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + where + " ORDER BY r.requested_at DESC")) {
            ps.setInt(1, param);
            List<DonationRequest> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(map(rs));
            }
            return out;
        }
    }

    public List<DonationRequest> byAssociation(Connection c, int id) throws SQLException { return list(c, "WHERE r.association_id=?", id); }
    public List<DonationRequest> byMerchant(Connection c, int id) throws SQLException { return list(c, "WHERE o.merchant_id=?", id); }
    public List<DonationRequest> byOffer(Connection c, int id) throws SQLException { return list(c, "WHERE r.offer_id=?", id); }

    public List<DonationRequest> all(Connection c) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(SELECT + " ORDER BY r.requested_at DESC")) {
            List<DonationRequest> out = new ArrayList<>();
            while (rs.next()) out.add(map(rs));
            return out;
        }
    }

    public int insert(Connection c, int offerId, int associationId, int qty, String message, String soapCode) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO donation_requests (offer_id, association_id, quantity_requested, message, status, soap_code, requested_at) " +
                "VALUES (?,?,?,?,'PENDING',?,?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, offerId);
            ps.setInt(2, associationId);
            ps.setInt(3, qty);
            ps.setString(4, message);
            ps.setString(5, soapCode);
            ps.setTimestamp(6, Database.ts(LocalDateTime.now()));
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                k.next();
                return k.getInt(1);
            }
        }
    }

    /** Transition atomique : ne réussit que si le statut courant est celui attendu (protège des courses). */
    public boolean transition(Connection c, int id, String from, String to) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE donation_requests SET status=?, processed_at=? WHERE id=? AND status=?")) {
            ps.setString(1, to);
            ps.setTimestamp(2, Database.ts(LocalDateTime.now()));
            ps.setInt(3, id);
            ps.setString(4, from);
            return ps.executeUpdate() == 1;
        }
    }
}
