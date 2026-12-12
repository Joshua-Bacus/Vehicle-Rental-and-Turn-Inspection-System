package com.velorent.rentals;

import com.velorent.auth.AuthService;
import com.velorent.vehicles.RentalRepository;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Persistence for customer requests awaiting an administrator's price and decision. */
public final class RentalRequestRepository {
    private RentalRequestRepository() {}

    public record Request(int id, int userId, String customer, int vehicleId, String vehicle,
                          String plate, String imagePath, LocalDate start, LocalDate end,
                          String status, BigDecimal dailyRate, BigDecimal total) {}

    public static void init() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS rental_requests (" +
                "id INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY," +
                "user_id INT UNSIGNED NOT NULL," +
                "customer_name VARCHAR(120) NOT NULL," +
                "vehicle_id INT NOT NULL," +
                "rental_date DATE NOT NULL," +
                "return_date DATE NOT NULL," +
                "status ENUM('Pending','Approved','Declined') NOT NULL DEFAULT 'Pending'," +
                "daily_rate DECIMAL(10,2) NULL," +
                "total_amount DECIMAL(10,2) NULL," +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                "reviewed_at TIMESTAMP NULL DEFAULT NULL," +
                "INDEX idx_rental_request_status (status, created_at)," +
                "CONSTRAINT fk_request_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                "CONSTRAINT fk_request_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE RESTRICT)";
        try (Connection c = AuthService.connect(); Statement st = c.createStatement()) { st.executeUpdate(sql); }
    }

    public static void create(int userId, String customer, int vehicleId, LocalDate start, LocalDate end) throws SQLException {
        if (customer == null || customer.isBlank() || start == null || end == null || !end.isAfter(start))
            throw new SQLException("Choose a vehicle and a return date after the pickup date.");
        try (Connection c = AuthService.connect()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement check = c.prepareStatement("SELECT status FROM vehicles WHERE id=? FOR UPDATE")) {
                    check.setInt(1, vehicleId);
                    try (ResultSet rs = check.executeQuery()) {
                        if (!rs.next() || !"Available".equalsIgnoreCase(rs.getString(1)))
                            throw new SQLException("That vehicle is no longer available. Refresh and choose another vehicle.");
                    }
                }
                try (PreparedStatement check = c.prepareStatement("SELECT COUNT(*) FROM rental_requests WHERE vehicle_id=? AND status IN ('Pending','Approved') AND rental_date < ? AND return_date > ?")) {
                    check.setInt(1, vehicleId); check.setDate(2, Date.valueOf(end)); check.setDate(3, Date.valueOf(start));
                    try (ResultSet rs = check.executeQuery()) { rs.next(); if (rs.getInt(1) > 0) throw new SQLException("That vehicle has a pending or approved request for those dates."); }
                }
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO rental_requests (user_id,customer_name,vehicle_id,rental_date,return_date) VALUES (?,?,?,?,?)")) {
                    ps.setInt(1, userId); ps.setString(2, customer.trim()); ps.setInt(3, vehicleId);
                    ps.setDate(4, Date.valueOf(start)); ps.setDate(5, Date.valueOf(end)); ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException ex) { c.rollback(); throw ex; }
            finally { c.setAutoCommit(true); }
        }
    }

    public static List<Request> mine(int userId) throws SQLException { return list("WHERE q.user_id=?", userId); }
    public static List<Request> pending() throws SQLException { return list("WHERE q.status='Pending'", null); }

    private static List<Request> list(String where, Integer userId) throws SQLException {
        List<Request> rows = new ArrayList<>();
        String sql = "SELECT q.id,q.user_id,q.customer_name,q.vehicle_id,v.name,v.plate,v.image_path," +
                "q.rental_date,q.return_date,q.status,q.daily_rate,q.total_amount " +
                "FROM rental_requests q JOIN vehicles v ON v.id=q.vehicle_id " + where + " ORDER BY q.created_at DESC LIMIT 200";
        try (Connection c = AuthService.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (userId != null) ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) rows.add(new Request(rs.getInt(1),rs.getInt(2),rs.getString(3),rs.getInt(4),rs.getString(5),rs.getString(6),rs.getString(7),
                        rs.getDate(8).toLocalDate(),rs.getDate(9).toLocalDate(),rs.getString(10),rs.getBigDecimal(11),rs.getBigDecimal(12)));
            }
        }
        return rows;
    }

    public static void approve(int requestId, BigDecimal dailyRate) throws SQLException {
        if (dailyRate == null || dailyRate.signum() <= 0) throw new SQLException("Enter a daily price greater than zero.");
        try (Connection c = AuthService.connect()) {
            c.setAutoCommit(false);
            try {
                Request r;
                try (PreparedStatement ps = c.prepareStatement("SELECT q.id,q.user_id,q.customer_name,q.vehicle_id,v.name,v.plate,v.image_path,q.rental_date,q.return_date,q.status,q.daily_rate,q.total_amount FROM rental_requests q JOIN vehicles v ON v.id=q.vehicle_id WHERE q.id=? FOR UPDATE")) {
                    ps.setInt(1, requestId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next() || !"Pending".equals(rs.getString(10))) throw new SQLException("This request has already been reviewed.");
                        r = new Request(rs.getInt(1),rs.getInt(2),rs.getString(3),rs.getInt(4),rs.getString(5),rs.getString(6),rs.getString(7),rs.getDate(8).toLocalDate(),rs.getDate(9).toLocalDate(),rs.getString(10),rs.getBigDecimal(11),rs.getBigDecimal(12));
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("SELECT status FROM vehicles WHERE id=? FOR UPDATE")) {
                    ps.setInt(1, r.vehicleId());
                    try (ResultSet rs = ps.executeQuery()) { if (!rs.next() || !"Available".equalsIgnoreCase(rs.getString(1))) throw new SQLException("This vehicle is no longer available."); }
                }
                long days = Math.max(1, java.time.temporal.ChronoUnit.DAYS.between(r.start(), r.end()));
                BigDecimal total = dailyRate.multiply(BigDecimal.valueOf(days));
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO rentals (customer_name,vehicle_id,rental_date,return_date,status) VALUES (?,?,?,?,'Ongoing')")) {
                    ps.setString(1,r.customer()); ps.setInt(2,r.vehicleId()); ps.setDate(3,Date.valueOf(r.start())); ps.setDate(4,Date.valueOf(r.end())); ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE vehicles SET status='Rented' WHERE id=?")) { ps.setInt(1,r.vehicleId()); ps.executeUpdate(); }
                try (PreparedStatement ps = c.prepareStatement("UPDATE rental_requests SET status='Approved',daily_rate=?,total_amount=?,reviewed_at=CURRENT_TIMESTAMP WHERE id=?")) {
                    ps.setBigDecimal(1,dailyRate); ps.setBigDecimal(2,total); ps.setInt(3,requestId); ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException ex) { c.rollback(); throw ex; }
            finally { c.setAutoCommit(true); }
        }
    }

    public static void decline(int requestId) throws SQLException {
        try (Connection c = AuthService.connect(); PreparedStatement ps = c.prepareStatement("UPDATE rental_requests SET status='Declined',reviewed_at=CURRENT_TIMESTAMP WHERE id=? AND status='Pending'")) {
            ps.setInt(1, requestId);
            if (ps.executeUpdate() == 0) throw new SQLException("This request has already been reviewed.");
        }
    }

    public static String signature() throws SQLException {
        try (Connection c = AuthService.connect(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*),COALESCE(MAX(created_at),''),COALESCE(SUM(CRC32(CONCAT_WS('|',id,user_id,vehicle_id,rental_date,return_date,status,daily_rate,total_amount))),0) FROM rental_requests")) {
            rs.next(); return rs.getInt(1)+"|"+rs.getString(2)+"|"+rs.getLong(3);
        }
    }
}
