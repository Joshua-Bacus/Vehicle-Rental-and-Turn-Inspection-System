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
            {"Toyota Vios", "ABC-1234", "Sedan", "Available"},
            {"Honda Civic", "XYZ-5678", "Sedan", "Available"},
            {"Toyota Fortuner", "SUV-9012", "SUV", "Rented"},
            {"Ford Ranger", "RGR-3456", "Pickup", "Rented"},
            {"Mitsubishi L300", "L300-7800", "Van", "Available"},
            {"Isuzu D-Max", "DMAX-1122", "Pickup", "Available"},
            {"Nissan Almera", "ALM-3344", "Sedan", "Available"},
            {"Suzuki Ertiga", "ERT-5566", "MPV", "Rented"},
            {"Hyundai Tucson", "TUC-7788", "SUV", "Available"},
            {"Toyota HiAce", "HAC-9900", "Van", "Available"}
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
                    "image_path VARCHAR(255), " +
                    "model_path VARCHAR(255), " +
                    "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP)");

            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM vehicles")) {
                rs.next();
                if (rs.getInt(1) > 0) return;
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO vehicles (name, plate, type, status) VALUES (?, ?, ?, ?)")) {
                for (String[] s : SAMPLE) {
                    ps.setString(1, s[0]);
                    ps.setString(2, s[1]);
                    ps.setString(3, s[2]);
                    ps.setString(4, s[3]);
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
                     "SELECT id, name, plate, type, status, image_path, model_path FROM vehicles ORDER BY id")) {
            while (rs.next()) {
                out.add(new Vehicle(rs.getInt("id"), rs.getString("name"), rs.getString("plate"),
                        rs.getString("type"), rs.getString("status"),
                        rs.getString("image_path"), rs.getString("model_path")));
            }
        }
        return out;
    }

    /** Changes when a vehicle is added, edited or deleted. The view polls this to stay live. */
    public static String signature() throws SQLException {
        try (Connection c = AuthService.connect();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*), COALESCE(MAX(updated_at), ''), " +
                     "COALESCE(SUM(CRC32(CONCAT_WS('|', id, name, plate, type, status))), 0) FROM vehicles")) {
            rs.next();
            return rs.getInt(1) + "|" + rs.getString(2) + "|" + rs.getLong(3);
        }
    }

    public static void insert(Vehicle v) throws SQLException {
        String sql = "INSERT INTO vehicles (name, plate, type, status, image_path, model_path) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = AuthService.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            bindFields(ps, v);
            ps.executeUpdate();
        }
    }

    public static void update(Vehicle v) throws SQLException {
        String sql = "UPDATE vehicles SET name = ?, plate = ?, type = ?, status = ?, image_path = ?, model_path = ? WHERE id = ?";
        try (Connection c = AuthService.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            bindFields(ps, v);
            ps.setInt(7, v.id());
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
    }
}
