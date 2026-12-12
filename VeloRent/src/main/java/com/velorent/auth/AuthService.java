package com.velorent.auth;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class AuthService {
    private static final String URL = System.getProperty("velorent.db.url", "jdbc:mysql://localhost:3306/velorent?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
    private static final String DB_USER = System.getProperty("velorent.db.user", "root");
    private static final String DB_PASSWORD = System.getProperty("velorent.db.password", "");
    private AuthService() {}

    public static Connection connect() throws SQLException { return DriverManager.getConnection(URL, DB_USER, DB_PASSWORD); }

    /** Adds customer profile storage to databases created by earlier versions. */
    public static void initUserProfiles() throws SQLException {
        try (Connection c = connect(); Statement st = c.createStatement()) {
            try (ResultSet rs = c.getMetaData().getColumns(null, null, "users", "address")) {
                if (!rs.next()) st.executeUpdate("ALTER TABLE users ADD COLUMN address VARCHAR(255) NULL AFTER email");
            }
        }
    }

    public record CustomerAccount(int id, String name, String email, String username, String address, String role) {}

    public static List<CustomerAccount> customers(int adminId) throws SQLException {
        requireAdmin(adminId);
        List<CustomerAccount> rows = new ArrayList<>();
        String sql = "SELECT id,name,email,username,address,role FROM users WHERE role='user' ORDER BY name, id";
        try (Connection c = connect(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) rows.add(new CustomerAccount(rs.getInt("id"), rs.getString("name"), rs.getString("email"),
                    rs.getString("username"), rs.getString("address"), rs.getString("role")));
        }
        return rows;
    }

    public static void adminSetCustomerPassword(int adminId, int customerId, String newPassword) throws SQLException {
        requireAdmin(adminId);
        if (newPassword == null || newPassword.length() < 6) throw new SQLException("Password must be at least 6 characters.");
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(
                "UPDATE users SET password=? WHERE id=? AND role='user'")) {
            ps.setString(1, PasswordUtil.hash(newPassword)); ps.setInt(2, customerId);
            if (ps.executeUpdate() != 1) throw new SQLException("Customer account not found.");
        }
    }

    private static void requireAdmin(int adminId) throws SQLException {
        requireRole(adminId, "admin");
    }

    public static void requireRole(int userId, String requiredRole) throws SQLException {
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement("SELECT role FROM users WHERE id=?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !requiredRole.equals(rs.getString(1))) throw new SQLException(requiredRole.equals("admin") ? "Administrator access is required." : "This action is not allowed for this account.");
            }
        }
    }

    /** Creates the default admin account on first run so admin settings can be saved to the database. */
    public static void ensureDefaultAdmin() throws SQLException {
        try (Connection c = connect();
             PreparedStatement q = c.prepareStatement("SELECT COUNT(*) FROM users WHERE role = 'admin'");
             ResultSet rs = q.executeQuery()) {
            rs.next();
            if (rs.getInt(1) > 0) return;
            try (PreparedStatement ins = c.prepareStatement(
                    "INSERT INTO users (name, email, username, password, role) VALUES (?, ?, ?, ?, 'admin')")) {
                ins.setString(1, "Administrator");
                ins.setString(2, "admin@velorent.local");
                ins.setString(3, "admin");
                ins.setString(4, PasswordUtil.hash("admin123"));
                ins.executeUpdate();
            }
        }
    }

    public static AuthenticatedUser login(String login, String password) throws SQLException {
        String sql = "SELECT id, name, username, password, role FROM users WHERE username = ? OR email = ? LIMIT 1";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, login); ps.setString(2, login);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !PasswordUtil.verify(password, rs.getString("password"))) return null;
                return new AuthenticatedUser(rs.getInt("id"), rs.getString("name"), rs.getString("username"), rs.getString("role"));
            }
        }
    }

    public static void register(String name, String email, String username, String address, String password) throws SQLException {
        String sql = "INSERT INTO users (name, email, username, address, password, role) VALUES (?, ?, ?, ?, ?, 'user')";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name); ps.setString(2, email); ps.setString(3, username);
            ps.setString(4, address == null || address.isBlank() ? null : address.trim()); ps.setString(5, PasswordUtil.hash(password));
            ps.executeUpdate();
        }
    }

    public static boolean changePassword(AuthenticatedUser user, String currentPassword, String newPassword) throws SQLException {
        try (Connection c = connect(); PreparedStatement q = c.prepareStatement("SELECT password FROM users WHERE id = ?")) {
            q.setInt(1, user.id());
            try (ResultSet rs = q.executeQuery()) {
                if (!rs.next() || !PasswordUtil.verify(currentPassword, rs.getString(1))) return false;
            }
        }
        try (Connection c = connect(); PreparedStatement u = c.prepareStatement("UPDATE users SET password = ? WHERE id = ?")) {
            u.setString(1, PasswordUtil.hash(newPassword)); u.setInt(2, user.id());
            return u.executeUpdate() == 1;
        }
    }

    public static boolean updateProfile(AuthenticatedUser user, String name, String username) throws SQLException {
        String sql = "UPDATE users SET name = ?, username = ? WHERE id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, username);
            ps.setInt(3, user.id());
            if (ps.executeUpdate() == 1) return true;
            // MySQL may report zero changed rows when the user saves the same values.
            try (PreparedStatement exists = c.prepareStatement(
                    "SELECT 1 FROM users WHERE id = ? AND name = ? AND username = ?")) {
                exists.setInt(1, user.id()); exists.setString(2, name); exists.setString(3, username);
                try (ResultSet rs = exists.executeQuery()) { return rs.next(); }
            }
        }
    }

    // ---------------- support chat (user <-> admin) ----------------
    public record SupportMessage(long id, int userId, String sender, String message, LocalDateTime at) {}
    public record SupportThread(int userId, String name, String username, String lastMessage, LocalDateTime at) {}

    private static boolean supportReady;

    private static synchronized void ensureSupportTable(Connection c) throws SQLException {
        if (supportReady) return;
        try (Statement st = c.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS support_messages (" +
                    "id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id INT NOT NULL, sender VARCHAR(10) NOT NULL, " +
                    "message TEXT NOT NULL, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, INDEX idx_support_user (user_id))");
        }
        supportReady = true;
    }

    /** sender: "user", "admin" or "bot"; userId is the customer whose conversation this belongs to. */
    public static void addSupportMessage(int userId, String sender, String message) throws SQLException {
        try (Connection c = connect()) {
            ensureSupportTable(c);
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO support_messages (user_id, sender, message) VALUES (?, ?, ?)")) {
                ps.setInt(1, userId); ps.setString(2, sender); ps.setString(3, message);
                ps.executeUpdate();
            }
        }
    }

    public static List<SupportMessage> supportMessages(int userId) throws SQLException {
        List<SupportMessage> out = new ArrayList<>();
        try (Connection c = connect()) {
            ensureSupportTable(c);
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT id, user_id, sender, message, created_at FROM support_messages WHERE user_id = ? ORDER BY id")) {
                ps.setInt(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) out.add(new SupportMessage(rs.getLong(1), rs.getInt(2), rs.getString(3),
                            rs.getString(4), rs.getTimestamp(5).toLocalDateTime()));
                }
            }
        }
        return out;
    }

    /** One entry per customer who has written to support, newest conversation first. */
    public static List<SupportThread> supportThreads() throws SQLException {
        List<SupportThread> out = new ArrayList<>();
        try (Connection c = connect()) {
            ensureSupportTable(c);
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT u.id, u.name, u.username, m.message, m.created_at FROM support_messages m " +
                                 "JOIN users u ON u.id = m.user_id " +
                                 "WHERE m.id IN (SELECT MAX(id) FROM support_messages GROUP BY user_id) ORDER BY m.id DESC")) {
                while (rs.next()) out.add(new SupportThread(rs.getInt(1), rs.getString(2), rs.getString(3),
                        rs.getString(4), rs.getTimestamp(5).toLocalDateTime()));
            }
        }
        return out;
    }
}
