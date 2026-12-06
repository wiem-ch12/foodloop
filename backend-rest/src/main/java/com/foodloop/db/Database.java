package com.foodloop.db;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.sql.Timestamp;

/**
 * Accès JDBC. Configuration par variables d'environnement :
 *   DB_URL (défaut MySQL local), DB_USER, DB_PASS, DB_INIT=true (rejoue schema.sql + seed.sql au démarrage).

 */
public final class Database {
    private Database() {}

    @FunctionalInterface
    public interface SqlFunction<T> {
        T apply(Connection c) throws SQLException;
    }

    private static final String URL = env("DB_URL",
            "jdbc:mysql://localhost:3306/foodloop?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8");
    private static final String USER = env("DB_USER", "root");
    private static final String PASS = env("DB_PASS", "");

    private static String env(String k, String d) {
        String v = System.getenv(k);
        return v == null || v.isEmpty() ? d : v;
    }

    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    /** Lecture / opération simple (auto-commit). */
    public static <T> T read(SqlFunction<T> f) {
        try (Connection c = connect()) {
            return f.apply(c);
        } catch (SQLException e) {
            throw new ApiException(500, "Erreur base de données : " + e.getMessage());
        }
    }

    /** Transaction : commit si tout va bien, rollback sinon. */
    public static <T> T tx(SqlFunction<T> f) {
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            try {
                T r = f.apply(c);
                c.commit();
                return r;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                if (e instanceof RuntimeException re) throw re;
                throw new ApiException(500, "Erreur base de données : " + e.getMessage());
            }
        } catch (SQLException e) {
            throw new ApiException(500, "Erreur base de données : " + e.getMessage());
        }
    }

    public static Timestamp ts(LocalDateTime t) {
        return t == null ? null : Timestamp.valueOf(t);
    }

    public static LocalDateTime ldt(Timestamp t) {
        return t == null ? null : t.toLocalDateTime();
    }

    /** Rejoue schema.sql puis seed.sql (ignore CREATE DATABASE / USE pour H2). */
    public static void initIfRequested() throws Exception {
        if (!"true".equalsIgnoreCase(System.getenv("DB_INIT"))) return;
        try (Connection c = connect()) {
            for (String script : new String[]{"db/schema.sql", "db/seed.sql"}) {
                runScript(c, script);
            }
        }
        System.out.println("Base initialisée (schema.sql + seed.sql).");
    }

    private static void runScript(Connection c, String resource) throws Exception {
        try (InputStream in = Database.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("Ressource introuvable : " + resource);
            BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("--")) continue;
                sb.append(line).append('\n');
                if (t.endsWith(";")) {
                    String sql = sb.toString().trim();
                    sb.setLength(0);
                    String up = sql.toUpperCase();
                    if (up.startsWith("CREATE DATABASE") || up.startsWith("USE ")) continue;
                    try (Statement st = c.createStatement()) {
                        st.execute(sql.substring(0, sql.length() - 1));
                    }
                }
            }
        }
    }
}
