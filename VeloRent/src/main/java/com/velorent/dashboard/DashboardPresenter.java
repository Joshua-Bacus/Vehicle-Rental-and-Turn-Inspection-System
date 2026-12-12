package com.velorent.dashboard;

import com.velorent.vehicles.RentalRepository;
import com.velorent.vehicles.Vehicle;
import com.velorent.vehicles.VehicleRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Dashboard-facing operations. The view owns presentation; this class coordinates data. */
public final class DashboardPresenter {
    public List<Vehicle> vehicles() throws SQLException { return VehicleRepository.findAll(); }
    public String vehicleSignature() throws SQLException { return VehicleRepository.signature(); }
    public RentalRepository.Summary rentalSummary() throws SQLException { return RentalRepository.summary(); }
    public String rentalSignature() throws SQLException { return RentalRepository.signature(); }
    public List<RentalRepository.Rental> recentRentals() throws SQLException { return RentalRepository.recent(); }
    public List<ActivityRepository.Event> todayActivity(com.velorent.auth.AuthenticatedUser user) throws SQLException { return ActivityRepository.today(user); }
    public List<RentalRepository.Rental> upcomingReturns() throws SQLException { return RentalRepository.upcoming(); }
    public void createRental(String customer, int vehicleId, LocalDate start, LocalDate end) throws SQLException {
        RentalRepository.create(customer, vehicleId, start, end);
    }
    public void markReturned(int rentalId) throws SQLException { RentalRepository.markReturned(rentalId); }
}
