package com.foodloop.dao;

import com.foodloop.model.Models.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDao {
    private static final String COLS = "id, full_name, email, role, organization, phone, address, verified";

    private static User map(ResultSet rs) throws SQLException {
        return new User(rs.getInt("id"), rs.getString("full_name"), rs.getString("email"), rs.getString("role"),
                rs.getString("organization"), rs.getString("phone"), rs.getString("address"), rs.getBoolean("verified"));
    }

    public Optional<User> findById(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM users WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Retourne l'utilisateur si email + hash correspondent. */
    public Optional<User> findByCredentials(Connection c, String email, String hash) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT " + COLS + " FROM users WHERE email=? AND password_hash=?")) {
            ps.setString(1, email);
            ps.setString(2, hash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public boolean emailExists(Connection c, String email) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM users WHERE email=?")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int insert(Connection c, String fullName, String email, String hash, String role,
                      String org, String phone, String address, boolean verified) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO users (full_name,email,password_hash,role,organization,phone,address,verified) VALUES (?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3, hash);
            ps.setString(4, role);
            ps.setString(5, org);
            ps.setString(6, phone);
            ps.setString(7, address);
            ps.setBoolean(8, verified);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                k.next();
                return k.getInt(1);
            }
        }
    }

    public List<User> findAll(Connection c) throws SQLException {
        List<User> out = new ArrayList<>();
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT " + COLS + " FROM users ORDER BY id")) {
            while (rs.next()) out.add(map(rs));
        }
        return out;
    }

    public int setVerified(Connection c, int id, boolean verified) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE users SET verified=? WHERE id=? AND role='ASSOCIATION'")) {
            ps.setBoolean(1, verified);
            ps.setInt(2, id);
            return ps.executeUpdate();
        }
    }
}
