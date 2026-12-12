package com.velorent.vehicles;

import com.velorent.auth.AuthService;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class VehicleRepository {
    /** Uploaded images and models are copied here, relative to the app's working folder. */
    private static final Path UPLOAD_DIR = Path.of("uploads");

    private static final String[][] SAMPLE = {
            {"Toyota Vios", "ABC-1234", "Sedan", "Available", "5"},
            {"Honda Civic", "XYZ-5678", "Sedan", "Available", "5"},
            {"Toyota Fortuner", "SUV-9012", "SUV", "Rented", "7"},
            {"Ford Ranger", "RGR-3456", "Pickup", "Rented", "5"},
            {"Mitsubishi L300", "L300-7800", "Van", "Available", "12"},
            {"Isuzu D-Max", "DMAX-1122", "Pickup", "Available", "5"},
            {"Nissan Almera", "ALM-3344", "Sedan", "Available", "5"},
            {"Suzuki Ertiga", "ERT-5566", "MPV", "Rented", "7"},
            {"Hyundai Tucson", "TUC-7788", "SUV", "Available", "5"},
            {"Toyota HiAce", "HAC-9900", "Van", "Available", "12"}
    };

    private VehicleRepository() {}

    public static void init() throws SQLException {
        try (Connection c = AuthService.connect(); Statement st = c.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS vehicles (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "name VARCHAR(100) NOT NULL, " +
                    "plate VARCHAR(20) NOT NULL UNIQUE, " +
                    "type VARCHAR(20) NOT NULL, " +
                    "status VARCHAR(20) NOT NULL DEFAULT 'Available', " +
                    "seat_capacity INT NOT NULL DEFAULT 5, " +
                    "image_path VARCHAR(255), " +
                    "model_path VARCHAR(255), " +
                    "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP)");

            boolean addSeatCapacity;
            try (ResultSet rs = st.executeQuery("SHOW COLUMNS FROM vehicles LIKE 'seat_capacity'")) {
                addSeatCapacity = !rs.next();
            }
            if (addSeatCapacity) {
                st.executeUpdate("ALTER TABLE vehicles ADD COLUMN seat_capacity INT NOT NULL DEFAULT 5");
                String[][] existingSampleSeats = {{"Toyota Fortuner","7"},{"Mitsubishi L300","12"},{"Suzuki Ertiga","7"},{"Toyota HiAce","12"}};
                try (PreparedStatement update = c.prepareStatement("UPDATE vehicles SET seat_capacity=? WHERE name=?")) {
                    for (String[] row : existingSampleSeats) {
                        update.setInt(1, Integer.parseInt(row[1]));
                        update.setString(2, row[0]);
                        update.executeUpdate();
                    }
                }
            }

            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM vehicles")) {
                rs.next();
                if (rs.getInt(1) > 0) return;
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO vehicles (name, plate, type, status, seat_capacity) VALUES (?, ?, ?, ?, ?)")) {
                for (String[] s : SAMPLE) {
                    ps.setString(1, s[0]);
                    ps.setString(2, s[1]);
                    ps.setString(3, s[2]);
                    ps.setString(4, s[3]);
                    ps.setInt(5, Integer.parseInt(s[4]));
                    ps.executeUpdate();
                }
            }
        }
    }

    public static List<Vehicle> findAll() throws SQLException {
        List<Vehicle> out = new ArrayList<>();
        try (Connection c = AuthService.connect();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT id, name, plate, type, status, image_path, model_path, seat_capacity FROM vehicles ORDER BY id")) {
            while (rs.next()) {
                out.add(new Vehicle(rs.getInt("id"), rs.getString("name"), rs.getString("plate"),
                        rs.getString("type"), rs.getString("status"),
                        rs.getString("image_path"), rs.getString("model_path"), rs.getInt("seat_capacity")));
            }
        }
        return out;
    }

    /** Changes when a vehicle is added, edited or deleted. The view polls this to stay live. */
    public static String signature() throws SQLException {
        try (Connection c = AuthService.connect();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*), COALESCE(MAX(updated_at), ''), " +
                     "COALESCE(SUM(CRC32(CONCAT_WS('|', id, name, plate, type, status, seat_capacity))), 0) FROM vehicles")) {
            rs.next();
            return rs.getInt(1) + "|" + rs.getString(2) + "|" + rs.getLong(3);
        }
    }

    public static void insert(Vehicle v) throws SQLException {
        String sql = "INSERT INTO vehicles (name, plate, type, status, image_path, model_path, seat_capacity) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = AuthService.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            bindFields(ps, v);
            ps.executeUpdate();
        }
    }

    public static void update(Vehicle v) throws SQLException {
        String sql = "UPDATE vehicles SET name = ?, plate = ?, type = ?, status = ?, image_path = ?, model_path = ?, seat_capacity = ? WHERE id = ?";
        try (Connection c = AuthService.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            bindFields(ps, v);
            ps.setInt(8, v.id());
            ps.executeUpdate();
        }
    }

    public static void delete(int id) throws SQLException {
        try (Connection c = AuthService.connect();
             PreparedStatement ps = c.prepareStatement("DELETE FROM vehicles WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /** Copies an uploaded file into the uploads folder and returns its stored path. */
    public static String storeFile(File src, String folder) throws IOException {
        String name = src.getName();
        int dot = name.lastIndexOf('.');
        String ext = dot >= 0 ? name.substring(dot).toLowerCase() : "";
        Path dir = UPLOAD_DIR.resolve(folder);
        Files.createDirectories(dir);
        Path target = dir.resolve(UUID.randomUUID() + ext);
        Files.copy(src.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
        return target.toString().replace('\\', '/');
    }

    private static void bindFields(PreparedStatement ps, Vehicle v) throws SQLException {
        ps.setString(1, v.name());
        ps.setString(2, v.plate());
        ps.setString(3, v.type());
        ps.setString(4, v.status());
        ps.setString(5, v.imagePath());
        ps.setString(6, v.modelPath());
        ps.setInt(7, v.seatCapacity());
    }
}
