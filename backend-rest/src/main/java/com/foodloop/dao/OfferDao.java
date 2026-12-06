package com.foodloop.dao;

import com.foodloop.db.Database;
import com.foodloop.model.Models.Offer;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class OfferDao {
    private static final String SELECT =
            "SELECT o.*, COALESCE(u.organization, u.full_name) AS merchant_name, c.name AS category_name " +
            "FROM food_offers o JOIN users u ON u.id = o.merchant_id JOIN categories c ON c.id = o.category_id ";

    private static Offer map(ResultSet rs) throws SQLException {
        return new Offer(rs.getInt("id"), rs.getInt("merchant_id"), rs.getString("merchant_name"),
                rs.getInt("category_id"), rs.getString("category_name"), rs.getString("title"),
                rs.getString("description"), rs.getInt("quantity_total"), rs.getInt("quantity_available"),
                rs.getString("unit"), Database.ldt(rs.getTimestamp("pickup_deadline")),
                rs.getString("storage_info"), rs.getString("status"), Database.ldt(rs.getTimestamp("created_at")));
    }

    public Optional<Offer> findById(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + "WHERE o.id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Verrou pessimiste sur la ligne de l'offre (SELECT ... FOR UPDATE), à appeler dans une transaction. */
    public void lock(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM food_offers WHERE id=? FOR UPDATE")) {
            ps.setInt(1, id);
            ps.executeQuery().close();
        }
    }

    public List<Offer> search(Connection c, String category, String status, String q, Integer merchantId,
                              boolean availableOnly, LocalDateTime now) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (availableOnly) {
            sql.append("AND o.status='AVAILABLE' AND o.quantity_available > 0 AND o.pickup_deadline > ? ");
            params.add(Database.ts(now));
        }
        if (status != null && !status.isBlank()) { sql.append("AND o.status=? "); params.add(status); }
        if (category != null && !category.isBlank()) { sql.append("AND c.name=? "); params.add(category); }
        if (q != null && !q.isBlank()) {
            sql.append("AND (LOWER(o.title) LIKE ? OR LOWER(o.description) LIKE ?) ");
            String like = "%" + q.toLowerCase() + "%";
            params.add(like);
            params.add(like);
        }
        if (merchantId != null) { sql.append("AND o.merchant_id=? "); params.add(merchantId); }
        sql.append("ORDER BY o.pickup_deadline ASC");
        try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            List<Offer> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(map(rs));
            }
            return out;
        }
    }

    public int insert(Connection c, int merchantId, int categoryId, String title, String description, int qty,
                      String unit, LocalDateTime deadline, String storage) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO food_offers (merchant_id,category_id,title,description,quantity_total,quantity_available," +
                "unit,pickup_deadline,storage_info,status) VALUES (?,?,?,?,?,?,?,?,?,'AVAILABLE')",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, merchantId);
            ps.setInt(2, categoryId);
            ps.setString(3, title);
            ps.setString(4, description);
            ps.setInt(5, qty);
            ps.setInt(6, qty);
            ps.setString(7, unit);
            ps.setTimestamp(8, Database.ts(deadline));
            ps.setString(9, storage);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                k.next();
                return k.getInt(1);
            }
        }
    }

    public void update(Connection c, int id, int categoryId, String title, String description, int qtyTotal,
                       int qtyAvailable, String unit, LocalDateTime deadline, String storage, String status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE food_offers SET category_id=?, title=?, description=?, quantity_total=?, quantity_available=?, " +
                "unit=?, pickup_deadline=?, storage_info=?, status=? WHERE id=?")) {
            ps.setInt(1, categoryId);
            ps.setString(2, title);
            ps.setString(3, description);
            ps.setInt(4, qtyTotal);
            ps.setInt(5, qtyAvailable);
            ps.setString(6, unit);
            ps.setTimestamp(7, Database.ts(deadline));
            ps.setString(8, storage);
            ps.setString(9, status);
            ps.setInt(10, id);
            ps.executeUpdate();
        }
    }

    public void setQuantityAvailable(Connection c, int id, int qty) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE food_offers SET quantity_available=? WHERE id=?")) {
            ps.setInt(1, qty);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public void setStatus(Connection c, int id, String status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE food_offers SET status=? WHERE id=?")) {
            ps.setString(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public int delete(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM food_offers WHERE id=?")) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }

    public boolean hasRequests(Connection c, int offerId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM donation_requests WHERE offer_id=?")) {
            ps.setInt(1, offerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Passe en EXPIRED les offres AVAILABLE dont la date limite est dépassée. */
    public int expireOverdue(Connection c, LocalDateTime now) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE food_offers SET status='EXPIRED' WHERE status='AVAILABLE' AND pickup_deadline < ?")) {
            ps.setTimestamp(1, Database.ts(now));
            return ps.executeUpdate();
        }
    }
}
