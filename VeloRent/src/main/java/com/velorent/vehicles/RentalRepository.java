package com.velorent.vehicles;

import com.velorent.auth.AuthService;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** MySQL persistence for rentals and the dashboard's live rental summaries. */
public final class RentalRepository {
    private RentalRepository() {}

    public record Rental(int id, String customer, String vehicle, LocalDate rentalDate,
                         LocalDate returnDate, String status) {}
    public record Activity(String title, String detail, LocalDateTime at) {}
    public record Summary(int total, int ongoing, int overdue) {}

    public static void init() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS rentals (" +
                "id INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY," +
                "customer_name VARCHAR(120) NOT NULL," +
                "vehicle_id INT NOT NULL," +
                "rental_date DATE NOT NULL," +
                "return_date DATE NOT NULL," +
                "status ENUM('Ongoing','Returned','Overdue') NOT NULL DEFAULT 'Ongoing'," +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                "returned_at TIMESTAMP NULL DEFAULT NULL," +
                "INDEX idx_rentals_status_date (status, return_date)," +
                "CONSTRAINT fk_rentals_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE RESTRICT)";
        try (Connection c = AuthService.connect(); Statement st = c.createStatement()) {
            st.executeUpdate(sql);
            // older databases only knew Ongoing/Returned/Overdue
            st.executeUpdate("ALTER TABLE rentals MODIFY status ENUM('Ongoing','Returned','Overdue','Cancelled') NOT NULL DEFAULT 'Ongoing'");
        }
    }

    public static Summary summary() throws SQLException {
        try (Connection c = AuthService.connect()) {
            updateOverdue(c);
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(
                    "SELECT COALESCE(SUM(status<>'Cancelled'),0), SUM(status='Ongoing'), SUM(status='Overdue') FROM rentals")) {
                rs.next();
                return new Summary(rs.getInt(1), rs.getInt(2), rs.getInt(3));
            }
        }
    }

    public static List<Rental> recent() throws SQLException {
        List<Rental> rows = new ArrayList<>();
        try (Connection c = AuthService.connect()) {
            updateOverdue(c);
            String sql = "SELECT r.id, r.customer_name, v.name, r.rental_date, r.return_date, r.status " +
                    "FROM rentals r JOIN vehicles v ON v.id=r.vehicle_id ORDER BY r.created_at DESC LIMIT 100";
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) rows.add(readRental(rs));
            }
        }
        return rows;
    }

    /** Every rental, newest first (used by the Rentals screen). */
    public static List<Rental> all() throws SQLException {
        List<Rental> rows = new ArrayList<>();
        try (Connection c = AuthService.connect()) {
            updateOverdue(c);
            String sql = "SELECT r.id, r.customer_name, v.name, r.rental_date, r.return_date, r.status " +
                    "FROM rentals r JOIN vehicles v ON v.id=r.vehicle_id ORDER BY r.id DESC LIMIT 500";
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) rows.add(readRental(rs));
            }
        }
        return rows;
    }

    public static List<Rental> upcoming() throws SQLException {
        List<Rental> rows = new ArrayList<>();
        try (Connection c = AuthService.connect()) {
            updateOverdue(c);
            String sql = "SELECT r.id, r.customer_name, v.name, r.rental_date, r.return_date, r.status " +
                    "FROM rentals r JOIN vehicles v ON v.id=r.vehicle_id " +
                    "WHERE r.status='Ongoing' ORDER BY r.return_date ASC LIMIT 3";
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) rows.add(readRental(rs));
            }
        }
        return rows;
    }

    public static List<Activity> todayActivity() throws SQLException {
        List<Activity> rows = new ArrayList<>();
        try (Connection c = AuthService.connect()) {
            String sql = "SELECT r.customer_name, v.name, r.status, r.created_at, r.returned_at " +
                    "FROM rentals r JOIN vehicles v ON v.id=r.vehicle_id " +
                    "WHERE DATE(r.created_at)=CURRENT_DATE OR DATE(r.returned_at)=CURRENT_DATE " +
                    "ORDER BY GREATEST(r.created_at, COALESCE(r.returned_at, r.created_at)) DESC LIMIT 4";
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                    boolean returnedToday = rs.getTimestamp("returned_at") != null &&
                            rs.getTimestamp("returned_at").toLocalDateTime().toLocalDate().equals(LocalDate.now());
                    Timestamp at = returnedToday ? rs.getTimestamp("returned_at") : rs.getTimestamp("created_at");
                    rows.add(new Activity(returnedToday ? "Vehicle Returned" : "New Rental",
                            rs.getString("vehicle") + " · " + rs.getString("customer_name"), at.toLocalDateTime()));
                }
            }
        }
        return rows;
    }

    public static String signature() throws SQLException {
        try (Connection c = AuthService.connect()) {
            updateOverdue(c);
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(
                    "SELECT COUNT(*), COALESCE(MAX(created_at), ''), " +
                            "COALESCE(SUM(CRC32(CONCAT_WS('|',id,customer_name,vehicle_id,rental_date,return_date,status,returned_at))),0) FROM rentals")) {
                rs.next();
                return rs.getInt(1) + "|" + rs.getString(2) + "|" + rs.getLong(3);
            }
        }
    }

    public static void create(String customer, int vehicleId, LocalDate rentalDate, LocalDate returnDate) throws SQLException {
        if (customer == null || customer.isBlank() || !returnDate.isAfter(rentalDate))
            throw new SQLException("Enter a customer and a return date after the rental date.");
        try (Connection c = AuthService.connect()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement check = c.prepareStatement("SELECT status FROM vehicles WHERE id=? FOR UPDATE")) {
                    check.setInt(1, vehicleId);
                    try (ResultSet rs = check.executeQuery()) {
                        if (!rs.next() || !"Available".equals(rs.getString(1)))
                            throw new SQLException("That vehicle is no longer available.");
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO rentals (customer_name, vehicle_id, rental_date, return_date) VALUES (?,?,?,?)")) {
                    ps.setString(1, customer.trim()); ps.setInt(2, vehicleId);
                    ps.setDate(3, Date.valueOf(rentalDate)); ps.setDate(4, Date.valueOf(returnDate)); ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE vehicles SET status='Rented' WHERE id=?")) {
                    ps.setInt(1, vehicleId); ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException ex) { c.rollback(); throw ex; }
            finally { c.setAutoCommit(true); }
        }
    }

    public static void markReturned(int rentalId) throws SQLException {
        closeRental(rentalId, "status='Returned', returned_at=CURRENT_TIMESTAMP");
    }

    /** Cancels an active rental and frees its vehicle. */
    public static void cancel(int rentalId) throws SQLException {
        closeRental(rentalId, "status='Cancelled'");
    }

    private static void closeRental(int rentalId, String setClause) throws SQLException {
        try (Connection c = AuthService.connect()) {
            c.setAutoCommit(false);
            try {
                int vehicleId;
                try (PreparedStatement ps = c.prepareStatement("SELECT vehicle_id FROM rentals WHERE id=? AND status IN ('Ongoing','Overdue') FOR UPDATE")) {
                    ps.setInt(1, rentalId);
                    try (ResultSet rs = ps.executeQuery()) { if (!rs.next()) { c.rollback(); return; } vehicleId = rs.getInt(1); }
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE rentals SET " + setClause + " WHERE id=?")) {
                    ps.setInt(1, rentalId); ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE vehicles SET status='Available' WHERE id=?")) {
                    ps.setInt(1, vehicleId); ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException ex) { c.rollback(); throw ex; }
            finally { c.setAutoCommit(true); }
        }
    }

    private static void updateOverdue(Connection c) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.executeUpdate("UPDATE rentals SET status='Overdue' WHERE status='Ongoing' AND return_date<CURRENT_DATE");
        }
    }

    private static Rental readRental(ResultSet rs) throws SQLException {
        return new Rental(rs.getInt(1), rs.getString(2), rs.getString(3),
                rs.getDate(4).toLocalDate(), rs.getDate(5).toLocalDate(), rs.getString(6));
    }
}