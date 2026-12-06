package com.foodloop.service;

import com.foodloop.dao.UserDao;
import com.foodloop.db.ApiException;
import com.foodloop.db.Database;
import com.foodloop.model.Models.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/** Authentification simple : jeton opaque en mémoire (suffisant pour un mini-projet). */
public class AuthService {
    private static final Map<String, User> TOKENS = new ConcurrentHashMap<>();
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private final UserDao users = new UserDao();

    public static String hash(String password) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(("foodloop:" + password).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public AuthResponse register(RegisterInput in) {
        if (in == null) throw new ApiException(400, "Corps de requête manquant.");
        if (blank(in.fullName())) throw new ApiException(400, "Le nom complet est obligatoire.");
        if (in.email() == null || !EMAIL.matcher(in.email()).matches()) throw new ApiException(400, "Adresse e-mail invalide.");
        if (in.password() == null || in.password().length() < 6) throw new ApiException(400, "Mot de passe : 6 caractères minimum.");
        if (in.role() == null || !Set.of("MERCHANT", "ASSOCIATION").contains(in.role()))
            throw new ApiException(400, "Rôle invalide : MERCHANT ou ASSOCIATION.");
        if (blank(in.organization())) throw new ApiException(400, "Le nom de l'organisation est obligatoire.");

        User u = Database.tx(c -> {
            if (users.emailExists(c, in.email())) throw new ApiException(409, "Cette adresse e-mail est déjà utilisée.");
            // Un commerçant est actif immédiatement ; une association doit être validée par l'admin.
            boolean verified = in.role().equals("MERCHANT");
            int id = users.insert(c, in.fullName().trim(), in.email().trim().toLowerCase(), hash(in.password()),
                    in.role(), in.organization().trim(), in.phone(), in.address(), verified);
            return users.findById(c, id).orElseThrow();
        });
        return new AuthResponse(issue(u), u);
    }

    public AuthResponse login(LoginInput in) {
        if (in == null || blank(in.email()) || blank(in.password())) throw new ApiException(400, "E-mail et mot de passe obligatoires.");
        User u = Database.read(c -> users.findByCredentials(c, in.email().trim().toLowerCase(), hash(in.password())))
                .orElseThrow(() -> new ApiException(401, "Identifiants incorrects."));
        return new AuthResponse(issue(u), u);
    }

    private String issue(User u) {
        String t = UUID.randomUUID().toString();
        TOKENS.put(t, u);
        return t;
    }

    public static User userForToken(String token) {
        return token == null ? null : TOKENS.get(token);
    }

    /** Recharge l'utilisateur en base (ex : statut 'verified' modifié par l'admin depuis le login). */
    public User refresh(User u) {
        return Database.read(c -> users.findById(c, u.id())).orElse(u);
    }

    public java.util.List<User> listUsers() {
        return Database.read(users::findAll);
    }

    public User verifyAssociation(int id, boolean verified) {
        return Database.tx(c -> {
            if (users.setVerified(c, id, verified) == 0) throw new ApiException(404, "Association introuvable.");
            TOKENS.replaceAll((t, u) -> u.id() == id ? safeFind(c, id, u) : u);
            return users.findById(c, id).orElseThrow();
        });
    }

    private User safeFind(java.sql.Connection c, int id, User fallback) {
        try {
            return users.findById(c, id).orElse(fallback);
        } catch (java.sql.SQLException e) {
            return fallback;
        }
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
