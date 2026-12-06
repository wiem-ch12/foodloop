package com.foodloop.dao;

import com.foodloop.db.Database;
import com.foodloop.model.Models.Category;
import com.foodloop.model.Models.Notification;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/** Catégories, historique des statuts, notifications, statistiques. */
public class AuxDao {

    public List<Category> categories(Connection c) throws SQLException {
        List<Category> out = new ArrayList<>();
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT id,name,description FROM categories ORDER BY name")) {
            while (rs.next()) out.add(new Category(rs.getInt(1), rs.getString(2), rs.getString(3)));
        }
        return out;
    }

    public boolean categoryExists(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM categories WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void history(Connection c, String type, int entityId, String oldStatus, String newStatus, int by) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO status_history (entity_type, entity_id, old_status, new_status, changed_by, changed_at) VALUES (?,?,?,?,?,?)")) {
            ps.setString(1, type);
            ps.setInt(2, entityId);
            ps.setString(3, oldStatus);
            ps.setString(4, newStatus);
            ps.setInt(5, by);
            ps.setTimestamp(6, Database.ts(LocalDateTime.now()));
            ps.executeUpdate();
        }
    }

    public void notify(Connection c, int userId, String title, String message) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO notifications (user_id, title, message, created_at) VALUES (?,?,?,?)")) {
            ps.setInt(1, userId);
            ps.setString(2, title);
            ps.setString(3, message);
            ps.setTimestamp(4, Database.ts(LocalDateTime.now()));
            ps.executeUpdate();
        }
    }

    public List<Notification> notifications(Connection c, int userId) throws SQLException {
        List<Notification> out = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id,title,message,is_read,created_at FROM notifications WHERE user_id=? ORDER BY created_at DESC, id DESC")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new Notification(rs.getInt(1), rs.getString(2), rs.getString(3),
                        rs.getBoolean(4), Database.ldt(rs.getTimestamp(5))));
            }
        }
        return out;
    }

    public int markRead(Connection c, int id, int userId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE notifications SET is_read=TRUE WHERE id=? AND user_id=?")) {
            ps.setInt(1, id);
            ps.setInt(2, userId);
            return ps.executeUpdate();
        }
    }

    /** Comptage des demandes par statut + quantités, selon le périmètre du rôle. */
    public Map<String, long[]> requestStats(Connection c, String role, int userId) throws SQLException {
        String where = switch (role) {
            case "MERCHANT" -> "WHERE o.merchant_id=?";
            case "ASSOCIATION" -> "WHERE r.association_id=?";
            default -> "WHERE 1=1";
        };
        String sql = "SELECT r.status, COUNT(*), COALESCE(SUM(r.quantity_requested),0) FROM donation_requests r " +
                "JOIN food_offers o ON o.id=r.offer_id " + where + " GROUP BY r.status";
        Map<String, long[]> out = new LinkedHashMap<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (!role.equals("ADMIN")) ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.put(rs.getString(1), new long[]{rs.getLong(2), rs.getLong(3)});
            }
        }
        return out;
    }

    public long[] offerStats(Connection c, String role, int userId) throws SQLException {
        boolean scoped = role.equals("MERCHANT");
        String where = scoped ? "WHERE merchant_id=?" : "";
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*), COALESCE(SUM(CASE WHEN status='AVAILABLE' THEN 1 ELSE 0 END),0) FROM food_offers " + where)) {
            if (scoped) ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new long[]{rs.getLong(1), rs.getLong(2)};
            }
        }
    }
}
