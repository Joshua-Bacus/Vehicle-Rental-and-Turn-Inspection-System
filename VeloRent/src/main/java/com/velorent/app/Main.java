package com.velorent.app;

import com.velorent.auth.AuthService;
import com.velorent.auth.AuthenticatedUser;
import com.velorent.auth.ForgotView;
import com.velorent.auth.LoginView;
import com.velorent.auth.RegisterView;
import com.velorent.dashboard.DashboardView;
import com.velorent.dashboard.DashboardActivityView;
import com.velorent.rentals.RentalsView;
import com.velorent.rentals.CustomerRentalView;
import com.velorent.rentals.RentalRequestRepository;
import com.velorent.support.VehicleIssueRepository;
import com.velorent.support.VehicleIssueView;
import com.velorent.settings.SettingsView;
import com.velorent.settings.CustomerManagementView;
import com.velorent.vehicles.RentalRepository;
import com.velorent.vehicles.VehicleRepository;
import com.velorent.vehicles.VehicleView;

import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.sql.SQLException;

public class Main extends Application {

    private static Stage stage;

    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;
        try {
            AuthService.initUserProfiles();
            VehicleRepository.init();
            RentalRepository.init();
            RentalRequestRepository.init();
            VehicleIssueRepository.init();
            AuthService.ensureDefaultAdmin();
        } catch (SQLException ex) {
            System.err.println("Database setup failed: " + ex.getMessage());
        }
        stage.setTitle("VeloRent - Vehicle Rental System");
        showLogin();
        stage.show();
    }

    public static void showLogin()    { setRoot(new LoginView().build(), 1100, 640, "VeloRent - Vehicle Rental System"); }
    public static void showRegister() { setRoot(new RegisterView().build(), 620, 700, "VeloRent - Create Account"); }
    public static void showDashboard(AuthenticatedUser user) { if (!user.isPrivileged()) { showVehicles(user); return; } setRoot(new DashboardView(user).build(), 1200, 720, "VeloRent - Dashboard"); }
    public static void showActivity(AuthenticatedUser user) { if (!user.isPrivileged()) { showVehicles(user); return; } setRoot(new DashboardActivityView(user).build(), 1100, 720, "VeloRent - Today's Activity"); }
    public static void showSettings(AuthenticatedUser user) { setRoot(new SettingsView(user).build(), 1000, 680, "VeloRent - Settings"); }
    public static void showCustomers(AuthenticatedUser user) { if (!"admin".equals(user.role())) { showVehicles(user); return; } setRoot(new CustomerManagementView(user).build(), 1100, 720, "VeloRent - Customers"); }
    public static void showVehicles(AuthenticatedUser user) { setRoot(new VehicleView(user).build(), 1100, 720, "VeloRent - Vehicles"); }
    public static void showRentals(AuthenticatedUser user) { setRoot(new RentalsView(user).build(), 1100, 720, "VeloRent - Rentals"); }
    public static void showCustomerRental(AuthenticatedUser user) { setRoot(new CustomerRentalView(user).build(), 1320, 820, "VeloRent - Rent a Vehicle"); }
    public static void showVehicleIssues(AuthenticatedUser user) { setRoot(new VehicleIssueView(user).build(), 1100, 760, "VeloRent - Vehicle Issues"); }
    public static void showForgot()   { setRoot(new ForgotView().build(), 620, 640, "VeloRent - Forgot Password"); }

    private static void setRoot(Parent root, double w, double h, String title) {
        boolean firstScene = stage.getScene() == null;
        double width = firstScene ? w : Math.max(w, stage.getScene().getWidth());
        double height = firstScene ? h : Math.max(h, stage.getScene().getHeight());
        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().add(Main.class.getResource("/style.css").toExternalForm());
        stage.setTitle(title);
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setWidth(width);
        stage.setHeight(height);
        if (firstScene) stage.centerOnScreen();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
