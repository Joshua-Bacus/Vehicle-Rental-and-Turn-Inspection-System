package com.velorent.support;

import com.velorent.auth.AuthService;
import com.velorent.auth.AuthenticatedUser;
import com.velorent.vehicles.Vehicle;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class VehicleIssueRepository {
    public record Report(int id, String customer, String customerEmail, String customerUsername, String customerAddress,
                         String vehicle, String plate, String description, String status, Timestamp createdAt) {}
    private VehicleIssueRepository() {}

    public static void init() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS vehicle_reports (" +
                "id INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY," +
                "user_id INT UNSIGNED NOT NULL," +
                "vehicle_id INT NOT NULL," +
                "description TEXT NOT NULL," +
                "status ENUM('Open','In Progress','Resolved') NOT NULL DEFAULT 'Open'," +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                "updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "INDEX idx_vehicle_reports_status (status,created_at)," +
                "CONSTRAINT fk_vehicle_report_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                "CONSTRAINT fk_vehicle_report_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE RESTRICT)";
        try(Connection c=AuthService.connect(); Statement st=c.createStatement()){ st.executeUpdate(sql); }
    }

    public static List<Vehicle> myRentedVehicles(AuthenticatedUser actor) throws SQLException {
        AuthService.requireRole(actor.id(), "user");
        List<Vehicle> rows=new ArrayList<>();
        String sql="SELECT DISTINCT v.id,v.name,v.plate,v.type,v.status,v.image_path,v.model_path,v.seat_capacity " +
                "FROM rental_requests q JOIN rentals r ON r.vehicle_id=q.vehicle_id AND r.customer_name=q.customer_name " +
                "AND r.rental_date=q.rental_date AND r.return_date=q.return_date JOIN vehicles v ON v.id=q.vehicle_id " +
                "WHERE q.user_id=? AND q.status='Approved' AND r.status IN ('Ongoing','Overdue') ORDER BY v.name";
        try(Connection c=AuthService.connect(); PreparedStatement ps=c.prepareStatement(sql)){
            ps.setInt(1,actor.id());
            try(ResultSet rs=ps.executeQuery()){ while(rs.next()) rows.add(new Vehicle(rs.getInt(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),rs.getString(6),rs.getString(7),rs.getInt(8))); }
        }
        return rows;
    }

    /** Creates one report ticket and returns the database-generated ticket id. */
    public static int create(AuthenticatedUser actor,int vehicleId,String description) throws SQLException {
        AuthService.requireRole(actor.id(), "user");
        String message=description==null?"":description.trim();
        if(message.length()<8 || message.length()>2000) throw new SQLException("Describe the problem in 8 to 2,000 characters.");
        try(Connection c=AuthService.connect()){
            c.setAutoCommit(false);
            try {
                String active="SELECT r.id FROM rentals r JOIN rental_requests q ON q.vehicle_id=r.vehicle_id " +
                        "AND q.customer_name=r.customer_name AND q.rental_date=r.rental_date AND q.return_date=r.return_date " +
                        "WHERE q.user_id=? AND q.vehicle_id=? AND q.status='Approved' AND r.status IN ('Ongoing','Overdue') FOR UPDATE";
                try(PreparedStatement own=c.prepareStatement(active)){
                    own.setInt(1,actor.id());own.setInt(2,vehicleId);
                    try(ResultSet rs=own.executeQuery()){if(!rs.next())throw new SQLException("Reports are only allowed while the vehicle rental is still active.");}
                }
                try(PreparedStatement ps=c.prepareStatement("INSERT INTO vehicle_reports(user_id,vehicle_id,description) VALUES(?,?,?)",Statement.RETURN_GENERATED_KEYS)){
                    ps.setInt(1,actor.id());ps.setInt(2,vehicleId);ps.setString(3,message);ps.executeUpdate();
                    try(ResultSet key=ps.getGeneratedKeys()){if(key.next()){int id=key.getInt(1);c.commit();return id;}}
                }
                throw new SQLException("The report was saved, but its ticket number could not be read.");
            } catch(SQLException ex){c.rollback();throw ex;}
            finally { c.setAutoCommit(true); }
        }
    }

    public static List<Report> mine(AuthenticatedUser actor) throws SQLException {
        AuthService.requireRole(actor.id(), "user");
        return list("WHERE r.user_id=?",actor.id());
    }
    public static List<Report> all(AuthenticatedUser actor) throws SQLException {
        AuthService.requireRole(actor.id(), "admin");
        return list("",null);
    }

    private static List<Report> list(String where,Integer userId) throws SQLException {
        List<Report> rows=new ArrayList<>();
        String sql="SELECT r.id,u.name,u.email,u.username,u.address,v.name,v.plate,r.description,r.status,r.created_at FROM vehicle_reports r " +
                "JOIN users u ON u.id=r.user_id JOIN vehicles v ON v.id=r.vehicle_id "+where+" ORDER BY r.created_at DESC LIMIT 300";
        try(Connection c=AuthService.connect();PreparedStatement ps=c.prepareStatement(sql)){
            if(userId!=null)ps.setInt(1,userId);
            try(ResultSet rs=ps.executeQuery()){while(rs.next())rows.add(new Report(rs.getInt(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),
                    rs.getString(6),rs.getString(7),rs.getString(8),rs.getString(9),rs.getTimestamp(10)));}
        }
        return rows;
    }

    public static void updateStatus(AuthenticatedUser actor,int id,String status) throws SQLException {
        AuthService.requireRole(actor.id(), "admin");
        if(!"In Progress".equals(status)&&!"Resolved".equals(status))throw new SQLException("Invalid report status.");
        try(Connection c=AuthService.connect();PreparedStatement ps=c.prepareStatement("UPDATE vehicle_reports SET status=? WHERE id=?")){
            ps.setString(1,status);ps.setInt(2,id);if(ps.executeUpdate()==0)throw new SQLException("Report no longer exists.");
        }
    }

    public static String signature(AuthenticatedUser actor) throws SQLException {
        AuthService.requireRole(actor.id(), actor.role());
        if(!"admin".equals(actor.role())&& !"user".equals(actor.role())) throw new SQLException("This account cannot access report updates.");
        String sql="SELECT COUNT(*),COALESCE(MAX(created_at),''),COALESCE(SUM(CRC32(CONCAT_WS('|',id,user_id,vehicle_id,status))),0) FROM vehicle_reports"+
                ("admin".equals(actor.role())?"":" WHERE user_id=?");
        try(Connection c=AuthService.connect();PreparedStatement st=c.prepareStatement(sql)){
            if("user".equals(actor.role()))st.setInt(1,actor.id());
            try(ResultSet rs=st.executeQuery()){
            rs.next();String reportSignature=rs.getInt(1)+"|"+rs.getString(2)+"|"+rs.getLong(3);
            return "user".equals(actor.role())?reportSignature+"|"+activeRentalSignature(actor.id()):reportSignature;
            }
        }
    }

    private static String activeRentalSignature(int userId) throws SQLException {
        String sql="SELECT COUNT(*),COALESCE(SUM(CRC32(CONCAT_WS('|',r.id,r.status))),0) FROM rentals r JOIN rental_requests q " +
                "ON q.vehicle_id=r.vehicle_id AND q.customer_name=r.customer_name AND q.rental_date=r.rental_date AND q.return_date=r.return_date " +
                "WHERE q.user_id=? AND q.status='Approved' AND r.status IN ('Ongoing','Overdue')";
        try(Connection c=AuthService.connect();PreparedStatement ps=c.prepareStatement(sql)){
            ps.setInt(1,userId);try(ResultSet rs=ps.executeQuery()){rs.next();return rs.getInt(1)+"|"+rs.getLong(2);}
        }
    }
}
