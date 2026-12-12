package com.velorent.dashboard;

import com.velorent.auth.AuthService;
import com.velorent.auth.AuthenticatedUser;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Today's real events across rentals, customer requests and vehicle reports. */
public final class ActivityRepository {
    public record Event(String title, String detail, LocalDateTime at) {}
    private ActivityRepository() {}

    public static List<Event> today(AuthenticatedUser actor) throws SQLException {
        if(!"admin".equals(actor.role())&&!"inspector".equals(actor.role())) throw new SQLException("Administrator access is required.");
        AuthService.requireRole(actor.id(),actor.role());
        String reportEvents="";
        if("admin".equals(actor.role())) reportEvents=
                "UNION ALL SELECT 'Vehicle Issue Report',CONCAT(u.name,' · ',v.name,' · ',LEFT(r.description,180)),r.created_at FROM vehicle_reports r JOIN users u ON u.id=r.user_id JOIN vehicles v ON v.id=r.vehicle_id WHERE r.created_at>=CURRENT_DATE AND r.created_at<CURRENT_DATE+INTERVAL 1 DAY "+
                "UNION ALL SELECT CASE r.status WHEN 'Resolved' THEN 'Vehicle Report Resolved' ELSE 'Vehicle Report In Progress' END,CONCAT(u.name,' · ',v.name),r.updated_at FROM vehicle_reports r JOIN users u ON u.id=r.user_id JOIN vehicles v ON v.id=r.vehicle_id WHERE r.status<>'Open' AND r.updated_at<>r.created_at AND r.updated_at>=CURRENT_DATE AND r.updated_at<CURRENT_DATE+INTERVAL 1 DAY ";
        String sql = "SELECT title,detail,occurred_at FROM ("+
                "SELECT 'New Rental' AS title,CONCAT(r.customer_name,' · ',v.name) AS detail,r.created_at AS occurred_at FROM rentals r JOIN vehicles v ON v.id=r.vehicle_id WHERE r.created_at>=CURRENT_DATE AND r.created_at<CURRENT_DATE+INTERVAL 1 DAY "+
                "UNION ALL SELECT 'Vehicle Returned',CONCAT(r.customer_name,' · ',v.name),r.returned_at FROM rentals r JOIN vehicles v ON v.id=r.vehicle_id WHERE r.returned_at>=CURRENT_DATE AND r.returned_at<CURRENT_DATE+INTERVAL 1 DAY "+
                "UNION ALL SELECT 'Rental Requested',CONCAT(q.customer_name,' · ',v.name),q.created_at FROM rental_requests q JOIN vehicles v ON v.id=q.vehicle_id WHERE q.created_at>=CURRENT_DATE AND q.created_at<CURRENT_DATE+INTERVAL 1 DAY "+
                "UNION ALL SELECT CASE q.status WHEN 'Approved' THEN 'Rental Request Approved' ELSE 'Rental Request Declined' END,CONCAT(q.customer_name,' · ',v.name),q.reviewed_at FROM rental_requests q JOIN vehicles v ON v.id=q.vehicle_id WHERE q.reviewed_at>=CURRENT_DATE AND q.reviewed_at<CURRENT_DATE+INTERVAL 1 DAY AND q.status IN ('Approved','Declined') "+reportEvents+
                ") events ORDER BY occurred_at DESC LIMIT 200";
        List<Event> out = new ArrayList<>();
        try (Connection c=AuthService.connect(); Statement st=c.createStatement(); ResultSet rs=st.executeQuery(sql)) {
            while(rs.next()) { Timestamp at=rs.getTimestamp("occurred_at"); if(at!=null) out.add(new Event(rs.getString("title"),rs.getString("detail"),at.toLocalDateTime())); }
        }
        return out;
    }

    public static String signature(AuthenticatedUser actor) throws SQLException { return today(actor).toString(); }
}
