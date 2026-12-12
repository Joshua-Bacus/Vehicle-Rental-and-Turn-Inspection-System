package com.velorent.shared;

import com.velorent.app.Main;
import com.velorent.auth.AuthenticatedUser;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

/** Top navigation bar shared by the screens (same look as the dashboard). */
public final class NavBar {
    private NavBar() {}

    private static final String HOME = "M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z";
    private static final String CAR = "M18.92 6.01C18.72 5.42 18.16 5 17.5 5h-11c-.66 0-1.21.42-1.42 1.01L3 12v8c0 .55.45 1 1 1h1c.55 0 1-.45 1-1v-1h12v1c0 .55.45 1 1 1h1c.55 0 1-.45 1-1v-8l-2.08-5.99zM6.5 16c-.83 0-1.5-.67-1.5-1.5S5.67 13 6.5 13s1.5.67 1.5 1.5S7.33 16 6.5 16zm11 0c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5zM5 11l1.5-4.5h11L19 11H5z";
    private static final String PEOPLE = "M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z";
    private static final String CALENDAR = "M19 3h-1V1h-2v2H8V1H6v2H5c-1.11 0-1.99.9-1.99 2L3 19c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm0 16H5V8h14v11zM7 10h2v2H7zm4 0h2v2h-2zm4 0h2v2h-2z";
    private static final String CHART = "M5 9.2h3V19H5zM10.6 5h2.8v14h-2.8zm5.6 8H19v6h-2.8z";
    private static final String GEAR = "M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58a.49.49 0 0 0 .12-.61l-1.92-3.32a.488.488 0 0 0-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54a.484.484 0 0 0-.48-.41h-3.84c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96c-.22-.08-.47 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58a.49.49 0 0 0-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32c.12-.22.07-.47-.12-.61l-2.01-1.58zM12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6 3.6 1.62 3.6 3.6-1.62 3.6-3.6 3.6z";
    private static final String PERSON = "M12 12a5 5 0 1 0 0-10 5 5 0 0 0 0 10zm0 2c-4 0-8 2-8 5v3h16v-3c0-3-4-5-8-5z";

    private static final String NAVY = "#0a1f4a";
    private static final String BLUE = "#1e7bff";

    /** @param active current highlighted app section */
    public static Node create(AuthenticatedUser account, String active) {
        HBox logoBox = new HBox(8);
        logoBox.setAlignment(Pos.CENTER_LEFT);
        var logoUrl = NavBar.class.getResource("/images/logo_car.png");
        if (logoUrl != null) {
            ImageView car = new ImageView(new Image(logoUrl.toExternalForm()));
            car.setPreserveRatio(true);
            car.setFitWidth(66);
            car.setSmooth(true);
            logoBox.getChildren().add(car);
        }
        logoBox.getChildren().add(new TextFlow(txt("Velo", Color.WHITE), txt("Rent", Color.web("#2d9bff"))));

        HBox nav = new HBox(8);
        nav.setAlignment(Pos.CENTER_LEFT);
        if (account.isPrivileged()) {
            Button dash = btn("Dashboard", HOME, active.equals("Dashboard"));
            dash.setOnAction(e -> Main.showDashboard(account));
            nav.getChildren().add(dash);
        }
        Button vehicles = btn("Vehicles", CAR, active.equals("Vehicles"));
        vehicles.setOnAction(e -> Main.showVehicles(account));
        nav.getChildren().add(vehicles);
        if (account.isPrivileged()) {
            Button rentals = btn("Rentals", CALENDAR, active.equals("Rentals"));
            rentals.setOnAction(e -> Main.showRentals(account));
            Button reports = btn("Reports", CHART, active.equals("Reports"));
            reports.setOnAction(e -> Main.showVehicleIssues(account));
            Button customers = btn("Customers", PEOPLE, active.equals("Customers"));
            customers.setOnAction(e -> Main.showCustomers(account));
            nav.getChildren().addAll(customers, rentals, reports);
        } else {
            Button rental = btn("Rental", CALENDAR, active.equals("Rental"));
            rental.setOnAction(e -> Main.showCustomerRental(account));
            nav.getChildren().add(rental);
            Button report = btn("Report", PEOPLE, active.equals("Report"));
            report.setOnAction(e -> Main.showVehicleIssues(account));
            nav.getChildren().add(report);
        }
        Button settings = btn("Settings", GEAR, active.equals("Settings"));
        settings.setOnAction(e -> Main.showSettings(account));
        nav.getChildren().add(settings);

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        HBox bar = new HBox(22, logoBox, nav, sp, userChip(account));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10, 22, 10, 22));
        bar.setStyle("-fx-background-color:" + NAVY + ";");
        return bar;
    }

    private static Button soon(String label, String icon) {
        Button b = btn(label, icon, false);
        b.setOnAction(e -> Ui.alert(Alert.AlertType.INFORMATION, label, label + " page coming soon."));
        return b;
    }

    private static Button btn(String text, String icon, boolean active) {
        Button b = new Button(text);
        b.setGraphic(svg(icon, "white", 0.85));
        b.setGraphicTextGap(8);
        b.setCursor(Cursor.HAND);
        String on = "-fx-background-color:" + BLUE + ";";
        String off = "-fx-background-color:transparent;";
        String hover = "-fx-background-color:rgba(255,255,255,0.16);";
        String rest = "-fx-background-radius:22; -fx-text-fill:white; -fx-font-size:14px; -fx-padding:9 18 9 18;";
        b.setStyle((active ? on : off) + rest);
        if (!active) {
            b.setOnMouseEntered(e -> b.setStyle(hover + rest));
            b.setOnMouseExited(e -> b.setStyle(off + rest));
        }
        return b;
    }

    private static Text txt(String s, Color c) {
        Text t = new Text(s);
        t.setFill(c);
        t.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, 26));
        return t;
    }

    private static final String MENU_CSS =
            ".context-menu.velo-menu { -fx-background-color: white; -fx-background-radius: 12;" +
                    " -fx-border-color: #d9e4f5; -fx-border-radius: 12; -fx-border-width: 1; -fx-padding: 6;" +
                    " -fx-effect: dropshadow(gaussian, rgba(10,33,73,0.22), 16, 0, 0, 4); }" +
                    ".velo-menu .menu-item { -fx-background-color: transparent; -fx-background-radius: 8; -fx-padding: 9 26 9 14; }" +
                    ".velo-menu .menu-item .label { -fx-font-family: 'Segoe UI'; -fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #365475; }" +
                    ".velo-menu .menu-item:focused { -fx-background-color: #fdecec; }" +
                    ".velo-menu .menu-item:focused .label { -fx-text-fill: #d93025; }" +
                    ".velo-menu .velo-header, .velo-menu .velo-header:focused { -fx-background-color: transparent; -fx-padding: 6 14 8 14; }" +
                    ".velo-menu .separator .line { -fx-border-color: #e6ecf5; -fx-border-width: 1 0 0 0; }";
    private static final String MENU_CSS_URI =
            "data:text/css;base64," + java.util.Base64.getEncoder().encodeToString(MENU_CSS.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    private static final String LOGOUT_ICON = "M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5-5-5zM4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z";

    public static Node userChip(AuthenticatedUser account) {
        StackPane avatar = new StackPane(svg(PERSON, "white", 0.9));
        avatar.setPrefSize(38, 38);
        avatar.setMinSize(38, 38);
        avatar.setMaxSize(38, 38);
        avatar.setStyle("-fx-background-color:" + BLUE + "; -fx-background-radius:19;");
        Label name = new Label(account.name() + " · " + account.role() + " ▾");
        name.setTextFill(Color.WHITE);
        name.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 14));
        HBox user = new HBox(10, avatar, name);
        user.setAlignment(Pos.CENTER);
        user.setCursor(Cursor.HAND);

        MenuItem logout = new MenuItem("Log out");
        logout.setGraphic(svg(LOGOUT_ICON, "#d93025", 0.8));
        logout.setOnAction(e -> Main.showLogin());

        ContextMenu menu = new ContextMenu(logout);
        menu.getStyleClass().add("velo-menu");
        menu.setOnShowing(e -> {
            if (menu.getScene() != null && !menu.getScene().getStylesheets().contains(MENU_CSS_URI))
                menu.getScene().getStylesheets().add(MENU_CSS_URI);
        });
        user.setOnMouseClicked(e -> {
            if (menu.isShowing()) menu.hide(); else menu.show(user, Side.BOTTOM, 0, 8);
        });
        return user;
    }

    public static Group svg(String path, String color, double scale) {
        SVGPath p = new SVGPath();
        p.setContent(path);
        p.setFill(Color.web(color));
        p.setScaleX(scale);
        p.setScaleY(scale);
        return new Group(p);
    }
}
