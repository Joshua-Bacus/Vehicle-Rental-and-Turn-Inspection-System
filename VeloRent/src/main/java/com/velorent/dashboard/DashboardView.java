package com.velorent.dashboard;

import com.velorent.app.Main;
import com.velorent.auth.AuthenticatedUser;
import com.velorent.shared.NavBar;
import com.velorent.shared.NotificationPreferences;
import com.velorent.shared.ThemeManager;
import com.velorent.shared.Ui;
import com.velorent.rentals.RentalRequestRepository;
import com.velorent.support.VehicleIssueRepository;
import com.velorent.vehicles.RentalRepository;
import com.velorent.vehicles.Vehicle;
import com.velorent.vehicles.VehicleRepository;
import com.velorent.vehicles.VehicleView;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ButtonType;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.util.Duration;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardView {
    private final DashboardPresenter presenter = new DashboardPresenter();

    // ---- icons (Material paths) ----
    private static final String HOME = "M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z";
    private static final String CAR = "M18.92 6.01C18.72 5.42 18.16 5 17.5 5h-11c-.66 0-1.21.42-1.42 1.01L3 12v8c0 .55.45 1 1 1h1c.55 0 1-.45 1-1v-1h12v1c0 .55.45 1 1 1h1c.55 0 1-.45 1-1v-8l-2.08-5.99zM6.5 16c-.83 0-1.5-.67-1.5-1.5S5.67 13 6.5 13s1.5.67 1.5 1.5S7.33 16 6.5 16zm11 0c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5zM5 11l1.5-4.5h11L19 11H5z";
    private static final String PEOPLE = "M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z";
    private static final String CALENDAR = "M19 3h-1V1h-2v2H8V1H6v2H5c-1.11 0-1.99.9-1.99 2L3 19c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm0 16H5V8h14v11zM7 10h2v2H7zm4 0h2v2h-2zm4 0h2v2h-2z";
    private static final String CHART = "M5 9.2h3V19H5zM10.6 5h2.8v14h-2.8zm5.6 8H19v6h-2.8z";
    private static final String GEAR = "M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58a.49.49 0 0 0 .12-.61l-1.92-3.32a.488.488 0 0 0-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54a.484.484 0 0 0-.48-.41h-3.84c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96c-.22-.08-.47 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58a.49.49 0 0 0-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32c.12-.22.07-.47-.12-.61l-2.01-1.58zM12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6 3.6 1.62 3.6 3.6-1.62 3.6-3.6 3.6z";
    private static final String CHECK = "M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z";
    private static final String PERSON = "M12 12a5 5 0 1 0 0-10 5 5 0 0 0 0 10zm0 2c-4 0-8 2-8 5v3h16v-3c0-3-4-5-8-5z";
    private static final String SUN = "M12 7a5 5 0 1 0 0 10 5 5 0 0 0 0-10zM11 1h2v3h-2zM11 20h2v3h-2zM1 11h3v2H1zM20 11h3v2h-3zM4.2 5.6l1.4-1.4 2.1 2.1-1.4 1.4zM16.3 17.7l1.4-1.4 2.1 2.1-1.4 1.4zM4.2 18.4l2.1-2.1 1.4 1.4-2.1 2.1zM16.3 6.3l2.1-2.1 1.4 1.4-2.1 2.1z";
    private static final String SEARCH = "M15.5 14h-.79l-.28-.27A6.471 6.471 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z";
    private static final String PLUS = "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z";
    private static final String ARROW_UP = "M4 12l1.41 1.41L11 7.83V20h2V7.83l5.58 5.59L20 12l-8-8-8 8z";
    private static final String ARROW_RIGHT = "M12 4l-1.41 1.41L16.17 11H4v2h12.17l-5.58 5.59L12 20l8-8z";
    private static final String BOLT = "M7 2v11h3v9l7-12h-4l4-8z";
    private static final String CLOCK = "M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8zm.5-13H11v6l5.25 3.15.75-1.23-4.5-2.67z";
    private static final String PLUS_CIRCLE = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm5 11h-4v4h-2v-4H7v-2h4V7h2v4h4v2z";
    private static final String WRENCH = "M22.7 19l-9.1-9.1c.9-2.3.4-5-1.5-6.9-2-2-5-2.4-7.4-1.3L9 6 6 9 1.6 4.7C.4 7.1.9 10.1 2.9 12.1c1.9 1.9 4.6 2.4 6.9 1.5l9.1 9.1c.4.4 1 .4 1.4 0l2.3-2.3c.5-.4.5-1.1.1-1.4z";

    private static final String NAVY = "#0a1f4a";
    private static final String BLUE = "#1e7bff";

    private final AuthenticatedUser account;
    private boolean dark = false;
    private Parent root;
    private final StackPane fleetHolder = new StackPane();
    private final StackPane rentalsHolder = new StackPane();
    private final StackPane activityHolder = new StackPane();
    private final StackPane upcomingHolder = new StackPane();
    private final HBox statsHolder = new HBox(20);
    private final Label databaseStatus = new Label("● Connecting to MySQL…");
    private String lastSignature = "";
    private String lastRentalSignature = "";
    private String lastRentalAlertSignature = "";
    private String lastActivitySignature = "";
    private String lastIssueAlertSignature = "";

    public DashboardView(AuthenticatedUser account) { this.account = account; this.dark = ThemeManager.isDark(account); }

    public Parent build() {
        if (!account.isPrivileged()) return new VehicleView(account).build();
        BorderPane page = new BorderPane();
        page.setTop(navbar());

        VBox content = account.isPrivileged() ? new VBox(20, header(), statsRow(), mainGrid()) : new VBox(20, allowedHome());
        content.setPadding(new Insets(0, 0, 28, 0));
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        page.setCenter(scroll);

        root = page;
        applyTheme();
        refreshLive();
        if (account.isPrivileged()) {
            try {
                lastRentalAlertSignature = RentalRequestRepository.signature();
                lastIssueAlertSignature = "admin".equals(account.role()) ? VehicleIssueRepository.signature(account) : "";
            } catch (SQLException ignored) { lastRentalAlertSignature = ""; lastIssueAlertSignature = ""; }
        }
        startLivePolling();
        return page;
    }

    private Node allowedHome() {
        Label hello = new Label("Welcome, " + account.name());
        hello.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, 28));
        hello.setStyle("-fx-text-fill: -text;");
        Label hint = new Label("Choose Vehicles, Rental, or Settings from the menu.");
        hint.setFont(Font.font("Segoe UI", 16));
        hint.setStyle("-fx-text-fill: -muted;");
        VBox box = new VBox(8, hello, hint);
        box.setPadding(new Insets(32));
        box.setStyle(CARD_STYLE);
        VBox.setMargin(box, new Insets(24, 28, 0, 28));
        return box;
    }

    // ================= THEME =================
    private void applyTheme() {
        if (dark) {
            root.setStyle("-bg:#0e1626; -card:#17233a; -text:#e8eefb; -muted:#9db0cf; -alt:#1d2c48; -line:#2a3b5c;" +
                    "-hero-a:#0d3a78; -hero-b:#0e1f40; -fx-background-color:-bg;");
        } else {
            root.setStyle("-bg:#eaf2fd; -card:#ffffff; -text:#0a1a33; -muted:#5a6f8f; -alt:#eef3fa; -line:#e6ecf5;" +
                    "-hero-a:#dbe9fd; -hero-b:#eaf2fd; -fx-background-color:-bg;");
        }
    }

    // ================= NAVBAR =================
    private Node navbar() {
        HBox logoBox = new HBox(8);
        logoBox.setAlignment(Pos.CENTER_LEFT);
        var logoUrl = getClass().getResource("/images/logo_car.png");
        if (logoUrl != null) {
            ImageView car = new ImageView(new Image(logoUrl.toExternalForm()));
            car.setPreserveRatio(true);
            car.setFitWidth(66);
            car.setSmooth(true);
            logoBox.getChildren().add(car);
        }
        logoBox.getChildren().add(new TextFlow(txt("Velo", Color.WHITE), txt("Rent", Color.web("#2d9bff"))));

        HBox nav = new HBox(8);
        nav.getChildren().add(navBtn("Dashboard", HOME, true, null));
        Button vehicles = navBtn("Vehicles", CAR, false, null);
        vehicles.setOnAction(e -> Main.showVehicles(account));
        nav.getChildren().add(vehicles);
        if (account.isPrivileged()) {
            Button customers = navBtn("Customers", PEOPLE, false, null);
            customers.setOnAction(e -> Main.showCustomers(account));
            nav.getChildren().add(customers);
            Button rentals = navBtn("Rentals", CALENDAR, false, null);
            rentals.setOnAction(e -> Main.showRentals(account));
            nav.getChildren().add(rentals);
            Button reports = navBtn("Reports", CHART, false, null);
            reports.setOnAction(e -> Main.showVehicleIssues(account));
            nav.getChildren().add(reports);
        } else {
            Button rental = navBtn("Rental", CALENDAR, false, null);
            rental.setOnAction(e -> Main.showCustomerRental(account));
            nav.getChildren().add(rental);
            Button report = navBtn("Report", PEOPLE, false, null);
            report.setOnAction(e -> Main.showVehicleIssues(account));
            nav.getChildren().add(report);
        }
        Button settings = navBtn("Settings", GEAR, false, null);
        settings.setOnAction(e -> Main.showSettings(account));
        nav.getChildren().add(settings);
        nav.setAlignment(Pos.CENTER_LEFT);

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Region sep = new Region();
        sep.setPrefSize(1, 30);
        sep.setMinSize(1, 30);
        sep.setMaxSize(1, 30);
        sep.setStyle("-fx-background-color: rgba(255,255,255,0.25);");

        HBox bar = new HBox(22, logoBox, nav, sp, sep, themeSwitch(), userChip());
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10, 22, 10, 22));
        bar.setStyle("-fx-background-color:" + NAVY + ";");
        return bar;
    }

    private Text txt(String s, Color c) {
        Text t = new Text(s);
        t.setFill(c);
        t.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, 26));
        return t;
    }

    private Button navBtn(String text, String icon, boolean active, String comingSoon) {
        Button b = new Button(text);
        b.setGraphic(svg(icon, "white", 0.85));
        b.setGraphicTextGap(8);
        b.setCursor(Cursor.HAND);
        b.setStyle("-fx-background-color:" + (active ? BLUE : "transparent") + ";" +
                "-fx-background-radius:22; -fx-text-fill:white; -fx-font-size:14px; -fx-padding:9 18 9 18;");
        if (comingSoon != null) {
            b.setOnAction(e -> Ui.alert(Alert.AlertType.INFORMATION, comingSoon, comingSoon + " page coming soon."));
        }
        return b;
    }

    private Node userChip() {
        return NavBar.userChip(account);
    }

    /** Sun / switch (dark mode). */
    private Node themeSwitch() {
        Rectangle track = new Rectangle(50, 28);
        track.setArcWidth(28);
        track.setArcHeight(28);
        Circle knob = new Circle(10.5, Color.WHITE);
        StackPane sw = new StackPane(track, knob);
        sw.setPrefSize(50, 28);
        sw.setMaxSize(50, 28);
        sw.setCursor(Cursor.HAND);

        Group sun = svg(SUN, "#ffd54a", 0.85);

        Runnable refresh = () -> {
            track.setFill(Color.web(dark ? "#3b5a8c" : "#2f7dff"));
            StackPane.setAlignment(knob, dark ? Pos.CENTER_LEFT : Pos.CENTER_RIGHT);
            StackPane.setMargin(knob, new Insets(0, 4, 0, 4));
            ((SVGPath) sun.getChildren().get(0)).setFill(Color.web(dark ? "#9db0cf" : "#ffd54a"));
        };
        refresh.run();
        sw.setOnMouseClicked(e -> {
            dark = !dark;
            ThemeManager.setMode(account, dark ? "Dark" : "Light");
            refresh.run();
            applyTheme();
        });

        HBox box = new HBox(10, sun, sw);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    // ================= HEADER =================
    private Node header() {
        Region bar = new Region();
        bar.setPrefSize(6, 62);
        bar.setMinSize(6, 62);
        bar.setMaxSize(6, 62);
        bar.setStyle("-fx-background-color:" + BLUE + "; -fx-background-radius:3;");

        Label title = new Label("Dashboard");
        title.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, 34));
        title.setStyle("-fx-text-fill: -text;");
        Label sub = new Label("Welcome back! Here's what's happening today.");
        sub.setFont(Font.font("Segoe UI", 16));
        sub.setStyle("-fx-text-fill: -muted;");
        VBox texts = new VBox(0, title, sub);
        texts.setAlignment(Pos.CENTER_LEFT);
        HBox left = new HBox(14, bar, texts);
        left.setAlignment(Pos.CENTER_LEFT);
        left.setFillHeight(false);
        left.setMaxHeight(Region.USE_PREF_SIZE);

        Button newRental = new Button("New Rental");
        newRental.setGraphic(svg(CAR, "white", 1.0));
        newRental.setGraphicTextGap(10);
        newRental.setCursor(Cursor.HAND);
        newRental.setStyle("-fx-background-color:#0b6bff; -fx-background-radius:10; -fx-text-fill:white;" +
                "-fx-font-size:15px; -fx-font-weight:bold; -fx-padding:12 22 12 22;");
        newRental.setOnAction(e -> openNewRental());

        Button addVehicle = new Button("Add Vehicle");
        addVehicle.setGraphic(svg(PLUS, "#0b6bff", 1.0));
        addVehicle.setGraphicTextGap(10);
        addVehicle.setCursor(Cursor.HAND);
        addVehicle.setStyle("-fx-background-color:-card; -fx-background-radius:10; -fx-border-color:#0b6bff;" +
                "-fx-border-radius:10; -fx-border-width:1.5; -fx-text-fill:#0b6bff;" +
                "-fx-font-size:15px; -fx-font-weight:bold; -fx-padding:11 22 11 22;");
        addVehicle.setOnAction(e -> Main.showVehicles(account));

        HBox buttons = account.isPrivileged() ? new HBox(14, newRental, addVehicle) : new HBox();
        if (account.isPrivileged()) {
            databaseStatus.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
            buttons.getChildren().add(0, databaseStatus);
        }
        buttons.setAlignment(Pos.CENTER_RIGHT);

        BorderPane row = new BorderPane();
        row.setLeft(left);
        row.setRight(buttons);
        BorderPane.setAlignment(left, Pos.CENTER_LEFT);
        BorderPane.setAlignment(buttons, Pos.CENTER_RIGHT);
        row.setPadding(new Insets(24, 28, 22, 28));

        // faint decorative car + diagonal stripes on the right
        Pane deco = new Pane();
        deco.setMouseTransparent(true);
        // the decoration must NOT influence the header's height
        deco.setMinSize(0, 0);
        deco.setPrefSize(10, 10);
        Rectangle s1 = new Rectangle(46, 400);
        Rectangle s2 = new Rectangle(46, 400);
        for (Rectangle s : new Rectangle[]{s1, s2}) {
            s.setFill(Color.web("#1e7bff", 0.10));
            s.setRotate(35);
            s.layoutYProperty().bind(deco.heightProperty().divide(2).subtract(200));
        }
        s1.layoutXProperty().bind(deco.widthProperty().subtract(520));
        s2.layoutXProperty().bind(deco.widthProperty().subtract(440));
        Group silhouette = svg(CAR, "#1e7bff", 9);
        silhouette.setOpacity(0.14);
        silhouette.layoutXProperty().bind(deco.widthProperty().subtract(430));
        silhouette.layoutYProperty().bind(deco.heightProperty().divide(2).subtract(12));
        deco.getChildren().addAll(s1, s2, silhouette);
        Ui.clipToBounds(deco);

        StackPane hero = new StackPane(deco, row);
        hero.setMinHeight(110);
        hero.setStyle("-fx-background-color: linear-gradient(to right, -hero-a, -hero-b);");
        Ui.clipToBounds(hero);
        return hero;
    }

    // ================= STAT CARDS =================
    private Node statsRow() {
        statsHolder.setPadding(new Insets(0, 28, 0, 28));
        return statsHolder;
    }

    private Node statCard(String label, String num, String delta, String sub, String icon, String color, boolean alert) {
        StackPane circle;
        if (alert) {
            Label ex = new Label("!");
            ex.setTextFill(Color.WHITE);
            ex.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, 38));
            circle = new StackPane(new Circle(40, Color.web(color)), ex);
        } else {
            circle = new StackPane(new Circle(40, Color.web(color)), svg(icon, "white", 2.0));
        }
        circle.setMinSize(80, 80);
        circle.setMaxSize(80, 80);

        Label l = new Label(label);
        l.setFont(Font.font("Segoe UI", 16));
        l.setStyle("-fx-text-fill: -text;");
        Label n = new Label(num);
        n.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, 34));
        n.setStyle("-fx-text-fill: -text;");
        Label d = new Label(delta);
        d.setGraphic(svg(ARROW_UP, color, 0.6));
        d.setGraphicTextGap(2);
        d.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        d.setStyle("-fx-text-fill: -text;");
        HBox numRow = new HBox(12, n);
        if (!delta.isEmpty()) numRow.getChildren().add(d);
        numRow.setAlignment(Pos.BOTTOM_LEFT);
        Label s = new Label(sub);
        s.setFont(Font.font("Segoe UI", 14));
        s.setStyle("-fx-text-fill: -muted;");
        VBox texts = new VBox(0, l, numRow, s);
        texts.setAlignment(Pos.CENTER_LEFT);

        HBox content = new HBox(20, circle, texts);
        content.setAlignment(Pos.CENTER_LEFT);
        content.setPadding(new Insets(20, 22, 20, 24));

        // soft wave bottom-right
        SVGPath wave = new SVGPath();
        wave.setContent("M0 90 C60 90 90 30 150 20 C200 12 230 0 260 0 L260 90 Z");
        wave.setFill(Color.web(color, 0.14));
        wave.setMouseTransparent(true);
        StackPane.setAlignment(wave, Pos.BOTTOM_RIGHT);

        StackPane card = new StackPane(wave, content);
        card.setMinWidth(0);
        card.setPrefWidth(10);
        card.setStyle("-fx-background-color:-card; -fx-background-radius:16;" +
                "-fx-effect: dropshadow(gaussian, rgba(10,33,73,0.10), 14, 0, 0, 3);");
        Rectangle clip = new Rectangle();
        clip.setArcWidth(32);
        clip.setArcHeight(32);
        clip.widthProperty().bind(card.widthProperty());
        clip.heightProperty().bind(card.heightProperty());
        card.setClip(clip);
        return card;
    }

    // ================= MAIN GRID =================
    private Node mainGrid() {
        GridPane g = new GridPane();
        g.setHgap(24);
        g.setVgap(22);
        g.setPadding(new Insets(0, 28, 0, 28));

        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(70);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(30);
        g.getColumnConstraints().addAll(c1, c2);

        rentalsHolder.getChildren().setAll(recentRentals());
        activityHolder.getChildren().setAll(todaysActivity());
        upcomingHolder.getChildren().setAll(upcomingReturns());
        Node rentalsCard = rentalsHolder;
        Node fleet = fleetHolder;
        Node activity = activityHolder;
        Node upcoming = upcomingHolder;
        for (Node n : new Node[]{rentalsCard, fleet, activity, upcoming}) {
            GridPane.setFillWidth(n, true);
            GridPane.setFillHeight(n, true);
            GridPane.setHgrow(n, Priority.ALWAYS);
        }
        g.add(rentalsCard, 0, 0);
        g.add(fleet, 1, 0);
        g.add(activity, 0, 1);
        g.add(upcoming, 1, 1);
        return g;
    }

    /** Navy card header with white title + icon (+ optional trailing node). */
    private HBox darkHeader(String title, String icon, Node trailing) {
        Label t = new Label(title);
        t.setGraphic(svg(icon, "white", 1.1));
        t.setGraphicTextGap(14);
        t.setTextFill(Color.WHITE);
        t.setFont(Font.font("Segoe UI", FontWeight.BOLD, 19));
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox h = new HBox(12, t, sp);
        if (trailing != null) h.getChildren().add(trailing);
        h.setAlignment(Pos.CENTER_LEFT);
        h.setPadding(new Insets(0, 22, 0, 22));
        h.setPrefHeight(58);
        h.setMinHeight(58);
        h.setStyle("-fx-background-color:" + NAVY + "; -fx-background-radius:16 16 0 0;");
        return h;
    }

    private static final String CARD_STYLE = "-fx-background-color:-card; -fx-background-radius:16;" +
            "-fx-effect: dropshadow(gaussian, rgba(10,33,73,0.10), 14, 0, 0, 3);";

    // ---------- Recent Rentals ----------
    private Node recentRentals() {
        TextField search = new TextField();
        search.setPromptText("Search customer...");
        search.setPrefWidth(235);
        search.setStyle("-fx-background-color: rgba(255,255,255,0.10); -fx-background-radius:20;" +
                "-fx-border-color: rgba(255,255,255,0.28); -fx-border-radius:20;" +
                "-fx-text-fill:white; -fx-prompt-text-fill: rgba(255,255,255,0.7);" +
                "-fx-padding: 7 14 7 38; -fx-font-size:14px;");
        StackPane searchBox = new StackPane(search, svg(SEARCH, "white", 0.85));
        StackPane.setAlignment(searchBox.getChildren().get(1), Pos.CENTER_LEFT);
        StackPane.setMargin(searchBox.getChildren().get(1), new Insets(0, 0, 0, 14));
        searchBox.getChildren().get(1).setMouseTransparent(true);

        ComboBox<String> status = new ComboBox<>();
        status.getItems().addAll("All Status", "Ongoing", "Returned", "Overdue");
        status.setValue("All Status");
        status.setCursor(Cursor.HAND);
        status.setStyle("-fx-background-color: rgba(255,255,255,0.10); -fx-background-radius:20;" +
                "-fx-border-color: rgba(255,255,255,0.28); -fx-border-radius:20; -fx-padding: 2 6 2 6;");
        status.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setTextFill(Color.WHITE);
                setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            }
        });

        HBox tools = new HBox(10, searchBox, status);
        tools.setAlignment(Pos.CENTER_RIGHT);
        HBox head = darkHeader("Recent Rentals", CALENDAR, tools);

        VBox rows = new VBox();
        Runnable refresh = () -> {
            rows.getChildren().clear();
            rows.getChildren().add(row(new String[]{"Customer", "Vehicle", "Rental Date", "Return Date", "Status", "Actions"},
                    true, null));
            String q = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            String st = status.getValue();
            try {
                List<RentalRepository.Rental> records = presenter.recentRentals();
                int shown = 0;
                for (RentalRepository.Rental rental : records) {
                    boolean okName = q.isEmpty() || rental.customer().toLowerCase().contains(q);
                    boolean okStatus = st == null || st.equals("All Status") || st.equals(rental.status());
                    if (!okName || !okStatus) continue;
                    String[] values = {rental.customer(), rental.vehicle(), rental.rentalDate().format(DateTimeFormatter.ofPattern("MMM d, yyyy")),
                            rental.returnDate().format(DateTimeFormatter.ofPattern("MMM d, yyyy")), rental.status(), ""};
                    rows.getChildren().add(row(values, false, rental));
                    shown++;
                }
                if (shown == 0) {
                    Label empty = new Label(records.isEmpty() ? "No rental records yet. Create a rental to see live activity here." : "No rentals match your filters.");
                    empty.setStyle("-fx-text-fill:-muted;-fx-padding:18 22;");
                    rows.getChildren().add(empty);
                }
            } catch (SQLException ex) {
                Label unavailable = new Label("Rental data unavailable. Check the MySQL connection.");
                unavailable.setStyle("-fx-text-fill:#c0392b;-fx-padding:18 22;");
                rows.getChildren().add(unavailable);
            }
        };
        refreshHook = refresh;
        search.textProperty().addListener((o, a, b) -> refresh.run());
        status.valueProperty().addListener((o, a, b) -> refresh.run());
        refresh.run();

        VBox card = new VBox(head, rows);
        card.setStyle(CARD_STYLE);
        card.setMaxHeight(Double.MAX_VALUE);
        return card;
    }

    private Runnable refreshHook = () -> {};

    private Node row(String[] cells, boolean header, RentalRepository.Rental rental) {
        GridPane g = new GridPane();
        double[] w = {24, 21, 18, 18, 12, 7};
        for (double p : w) {
            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(p);
            g.getColumnConstraints().add(c);
        }
        g.setAlignment(Pos.CENTER_LEFT);
        g.setPadding(new Insets(header ? 13 : 9, 22, header ? 13 : 9, 22));
        g.setMinHeight(header ? 46 : 41);
        g.setStyle(header ? "-fx-background-color:-alt;"
                : "-fx-border-color: transparent transparent -line transparent; -fx-border-width:0 0 1 0;");
        for (int i = 0; i < cells.length; i++) {
            Node n;
            if (!header && i == 4) {
                n = pill(cells[i]);
            } else if (!header && i == 5) {
                n = actionsButton(rental);
            } else {
                Label l = new Label(cells[i]);
                l.setFont(Font.font("Segoe UI", header ? FontWeight.BOLD : FontWeight.NORMAL, 14));
                l.setStyle("-fx-text-fill: -text;");
                n = l;
            }
            GridPane.setValignment(n, javafx.geometry.VPos.CENTER);
            g.add(n, i, 0);
        }
        return g;
    }

    private Node actionsButton(RentalRepository.Rental rental) {
        Button b = new Button("•••");
        b.setCursor(Cursor.HAND);
        b.setStyle("-fx-background-color:transparent; -fx-text-fill:-text; -fx-font-weight:bold; -fx-padding:2 6 2 6;");
        MenuItem view = new MenuItem("View details");
        view.setOnAction(e -> Ui.alert(Alert.AlertType.INFORMATION, "Rental",
                rental.customer() + " — " + rental.vehicle() + "\n" + rental.rentalDate() + " → " + rental.returnDate() + "\nStatus: " + rental.status()));
        MenuItem returned = new MenuItem("Mark as Returned");
        returned.setDisable("Returned".equals(rental.status()));
        returned.setOnAction(e -> {
            try {
                presenter.markReturned(rental.id());
                Main.showDashboard(account);
            } catch (SQLException ex) {
                Ui.alert(Alert.AlertType.ERROR, "Could not return vehicle", "The rental could not be updated in MySQL: " + ex.getMessage());
            }
        });
        ContextMenu menu = new ContextMenu(view, returned);
        b.setOnAction(e -> menu.show(b, Side.BOTTOM, 0, 0));
        return b;
    }

    private Node pill(String status) {
        String bg, fg;
        switch (status) {
            case "Ongoing" -> { bg = "#d6f5e3"; fg = "#118a3e"; }
            case "Overdue" -> { bg = "#fde1e0"; fg = "#d93025"; }
            default -> { bg = "#d9e8fb"; fg = "#1457c9"; }
        }
        Circle dot = new Circle(4, Color.web(fg));
        Label t = new Label(status);
        t.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        t.setTextFill(Color.web(fg));
        HBox p = new HBox(7, dot, t);
        p.setAlignment(Pos.CENTER_LEFT);
        p.setPadding(new Insets(4, 14, 4, 12));
        p.setMaxWidth(Region.USE_PREF_SIZE);
        p.setStyle("-fx-background-color:" + bg + "; -fx-background-radius:20;");
        return p;
    }

    private void openNewRental() {
        if (!account.isPrivileged()) return;
        List<Vehicle> available;
        try {
            available = presenter.vehicles().stream().filter(v -> "Available".equals(v.status())).toList();
        } catch (SQLException ex) {
            Ui.alert(Alert.AlertType.ERROR, "Database unavailable", "Could not load available vehicles from MySQL.");
            return;
        }
        if (available.isEmpty()) {
            Ui.alert(Alert.AlertType.INFORMATION, "No vehicles available", "Add or return a vehicle before creating a rental.");
            return;
        }

        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("New Rental");
        dialog.setHeaderText("Create a rental record");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        TextField customer = new TextField(); customer.setPromptText("Customer name");
        ComboBox<String> vehicleChoice = new ComboBox<>();
        Map<String, Integer> vehicleIds = new LinkedHashMap<>();
        for (Vehicle vehicle : available) {
            String label = vehicle.name() + " · " + vehicle.plate();
            vehicleChoice.getItems().add(label); vehicleIds.put(label, vehicle.id());
        }
        vehicleChoice.setValue(vehicleChoice.getItems().get(0));
        DatePicker rentalDate = new DatePicker(LocalDate.now());
        DatePicker returnDate = new DatePicker(LocalDate.now().plusDays(1));
        VBox form = new VBox(10, new Label("Customer"), customer, new Label("Vehicle"), vehicleChoice,
                new Label("Rental date"), rentalDate, new Label("Return date"), returnDate);
        form.setPadding(new Insets(12));
        dialog.getDialogPane().setContent(form);
        dialog.setResultConverter(button -> button == ButtonType.OK);
        if (!dialog.showAndWait().orElse(false)) return;
        if (customer.getText().isBlank() || vehicleChoice.getValue() == null || rentalDate.getValue() == null
                || returnDate.getValue() == null || !returnDate.getValue().isAfter(rentalDate.getValue())) {
            Ui.alert(Alert.AlertType.WARNING, "Check rental details", "Enter a customer, select a vehicle, and choose a return date after the rental date.");
            return;
        }
        try {
            presenter.createRental(customer.getText(), vehicleIds.get(vehicleChoice.getValue()), rentalDate.getValue(), returnDate.getValue());
            Main.showDashboard(account);
        } catch (SQLException ex) {
            Ui.alert(Alert.AlertType.ERROR, "Rental not saved", "Could not save the rental to MySQL: " + ex.getMessage());
        }
    }

    // ---------- Fleet Overview ----------
    private Node fleetOverview(int available, int rented) {
        HBox head = darkHeader("Fleet Overview", CHART, null);

        int[] vals = {available, rented, 0, 0};
        String[] names = {"Available", "Rented", "Maintenance", "Unavailable"};
        String[] cols = {"#0b6bff", "#10b981", "#f5a524", "#ef4444"};
        int total = 0;
        for (int v : vals) total += v;

        Pane ring = new Pane();
        ring.setPrefSize(190, 190);
        ring.setMinSize(190, 190);
        ring.setMaxSize(190, 190);
        double start = 90;
        for (int i = 0; i < vals.length; i++) {
            if (vals[i] == 0) continue;
            double len = -360.0 * vals[i] / total;
            Arc a = new Arc(95, 95, 78, 78, start, len);
            a.setType(ArcType.OPEN);
            a.setFill(null);
            a.setStroke(Color.web(cols[i]));
            a.setStrokeWidth(32);
            a.setStrokeLineCap(StrokeLineCap.BUTT);
            ring.getChildren().add(a);
            start += len;
        }
        Label big = new Label(String.valueOf(total));
        big.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, 32));
        big.setStyle("-fx-text-fill: -text;");
        Label tot = new Label("Total");
        tot.setFont(Font.font("Segoe UI", 17));
        tot.setStyle("-fx-text-fill: -text;");
        VBox centerTxt = new VBox(-4, big, tot);
        centerTxt.setAlignment(Pos.CENTER);
        centerTxt.setMouseTransparent(true);
        StackPane donut = new StackPane(ring, centerTxt);
        donut.setMinSize(190, 190);

        VBox legend = new VBox(16);
        legend.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < vals.length; i++) legend.getChildren().add(legendRow(names[i], vals[i], cols[i]));

        HBox chart = new HBox(24, donut, legend);
        chart.setAlignment(Pos.CENTER);
        chart.setPadding(new Insets(18, 22, 18, 22));
        VBox.setVgrow(chart, Priority.ALWAYS);

        VBox card = new VBox(head, chart);
        card.setStyle(CARD_STYLE);
        card.setMaxHeight(Double.MAX_VALUE);
        return card;
    }

    private Node legendRow(String name, int count, String color) {
        Circle dot = new Circle(7, Color.web(color));
        Label n = new Label(name);
        n.setFont(Font.font("Segoe UI", 15));
        n.setStyle("-fx-text-fill: -text;");
        n.setMinWidth(100);
        Label c = new Label(String.valueOf(count));
        c.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        c.setStyle("-fx-text-fill: -text;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox h = new HBox(12, dot, n, sp, c);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    // ---------- Today's Activity ----------
    private Node todaysActivity() {
        HBox head = lightHeader("Today's Activity", BOLT, "#0a1a33", () -> Main.showActivity(account));
        HBox items = new HBox(6);
        items.setAlignment(Pos.CENTER_LEFT);
        items.setPadding(new Insets(14, 12, 16, 12));
        try {
            List<ActivityRepository.Event> events = presenter.todayActivity(account);
            if (events.isEmpty()) {
                Label empty = new Label("No rental activity recorded today.");
                empty.setStyle("-fx-text-fill:-muted;-fx-padding:12;");
                items.getChildren().add(empty);
            } else {
                int shown = Math.min(4, events.size());
                for (int i = 0; i < shown; i++) {
                    ActivityRepository.Event event = events.get(i);
                    String icon = event.title().contains("Returned") || event.title().contains("Resolved") ? CHECK : PLUS_CIRCLE;
                    String color = event.title().contains("Declined") ? "#d93025" : event.title().contains("Returned") || event.title().contains("Resolved") ? "#1e7bff" : "#10b981";
                    String time = event.at().format(DateTimeFormatter.ofPattern("h:mm a"));
                    items.getChildren().add(activity(icon, color, event.title(), event.detail(), time));
                    if (i < shown - 1) items.getChildren().add(vLine());
                }
                for (Node n : items.getChildren()) if (n instanceof VBox || n instanceof HBox) HBox.setHgrow(n, Priority.ALWAYS);
            }
        } catch (SQLException ex) {
            Label unavailable = new Label("Rental activity unavailable.");
            unavailable.setStyle("-fx-text-fill:#c0392b;-fx-padding:12;");
            items.getChildren().add(unavailable);
        }

        Region line = new Region();
        line.setPrefHeight(1);
        line.setMinHeight(1);
        line.setMaxHeight(1);
        line.setStyle("-fx-background-color:-line;");

        VBox card = new VBox(head, line, items);
        card.setStyle(CARD_STYLE);
        card.setMaxHeight(Double.MAX_VALUE);
        return card;
    }

    private HBox lightHeader(String title, String icon, String iconColor) {
        return lightHeader(title, icon, iconColor, () -> Ui.alert(Alert.AlertType.INFORMATION, title, "Full list coming soon."));
    }

    private HBox lightHeader(String title, String icon, String iconColor, Runnable onViewAll) {
        Label t = new Label(title);
        t.setGraphic(svg(icon, iconColor, 1.0));
        t.setGraphicTextGap(14);
        t.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        t.setStyle("-fx-text-fill: -text;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Button all = new Button("View All");
        all.setGraphic(svg(ARROW_RIGHT, "#0a7cf0", 0.65));
        all.setContentDisplay(javafx.scene.control.ContentDisplay.RIGHT);
        all.setGraphicTextGap(6);
        all.setCursor(Cursor.HAND);
        all.setStyle("-fx-background-color:transparent; -fx-text-fill:#0a7cf0; -fx-font-size:13px; -fx-font-weight:bold;");
        all.setOnAction(e -> onViewAll.run());
        HBox h = new HBox(12, t, sp, all);
        h.setAlignment(Pos.CENTER_LEFT);
        h.setPadding(new Insets(0, 22, 0, 22));
        h.setPrefHeight(52);
        h.setMinHeight(52);
        return h;
    }

    private Node activity(String icon, String color, String title, String sub, String time) {
        Group ic = svg(icon, color, 1.7);
        StackPane icBox = new StackPane(ic);
        icBox.setMinWidth(54);
        Label t = new Label(title);
        t.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        t.setStyle("-fx-text-fill: -text;");
        Label s = new Label(sub);
        s.setFont(Font.font("Segoe UI", 13));
        s.setStyle("-fx-text-fill: -muted;");
        Label tm = new Label(time);
        tm.setFont(Font.font("Segoe UI", 13));
        tm.setStyle("-fx-text-fill: -muted;");
        VBox texts = new VBox(3, t, s, tm);
        texts.setAlignment(Pos.CENTER_LEFT);
        HBox h = new HBox(8, icBox, texts);
        h.setAlignment(Pos.CENTER_LEFT);
        h.setPadding(new Insets(0, 10, 0, 10));
        h.setPrefWidth(10);
        return h;
    }

    private Node vLine() {
        Region r = new Region();
        r.setPrefSize(1, 64);
        r.setMinSize(1, 64);
        r.setMaxSize(1, 64);
        r.setStyle("-fx-background-color:-line;");
        return r;
    }

    // ---------- Upcoming Returns ----------
    private Node upcomingReturns() {
        HBox head = lightHeader("Upcoming Returns", CLOCK, "#0a1a33");
        VBox items = new VBox(10);
        items.setPadding(new Insets(12, 18, 16, 18));
        try {
            List<RentalRepository.Rental> upcoming = presenter.upcomingReturns();
            if (upcoming.isEmpty()) {
                Label empty = new Label("No upcoming returns.");
                empty.setStyle("-fx-text-fill:-muted;-fx-padding:12;");
                items.getChildren().add(empty);
            } else {
                for (RentalRepository.Rental rental : upcoming) {
                    StackPane thumb = new StackPane(svg(CAR, "#9fb4d4", 2.6));
                    thumb.setMinSize(78, 54); thumb.setPrefSize(78, 54); thumb.setMaxSize(78, 54);
                    thumb.setStyle("-fx-background-color:-alt;-fx-background-radius:10;");
                    Label name = new Label(rental.vehicle());
                    name.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14)); name.setStyle("-fx-text-fill:-text;");
                    Label customer = new Label(rental.customer()); customer.setFont(Font.font("Segoe UI", 12)); customer.setStyle("-fx-text-fill:-muted;");
                    Label date = new Label("Return " + rental.returnDate().format(DateTimeFormatter.ofPattern("MMM d, yyyy")));
                    date.setFont(Font.font("Segoe UI", 12)); date.setStyle("-fx-text-fill:-muted;");
                    VBox details = new VBox(2, name, customer, date);
                    Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);
                    long days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), rental.returnDate());
                    Label due = new Label(days == 0 ? "Due today" : days + (days == 1 ? " day left" : " days left"));
                    due.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12)); due.setStyle("-fx-text-fill:#1457c9;-fx-background-color:#d9e8fb;-fx-background-radius:20;-fx-padding:5 10;");
                    HBox item = new HBox(12, thumb, details, spacer, due); item.setAlignment(Pos.CENTER_LEFT);
                    items.getChildren().add(item);
                }
            }
        } catch (SQLException ex) {
            Label unavailable = new Label("Upcoming returns unavailable.");
            unavailable.setStyle("-fx-text-fill:#c0392b;-fx-padding:12;");
            items.getChildren().add(unavailable);
        }
        Region line = new Region();
        line.setPrefHeight(1);
        line.setMinHeight(1);
        line.setMaxHeight(1);
        line.setStyle("-fx-background-color:-line;");

        VBox card = new VBox(head, line, items);
        card.setStyle(CARD_STYLE);
        card.setMaxHeight(Double.MAX_VALUE);
        return card;
    }

    // ================= LIVE DATA (from MySQL) =================
    private void refreshLive() {
        if (!account.isPrivileged()) return;
        try {
            List<Vehicle> fleet = presenter.vehicles();
            RentalRepository.Summary rentalSummary = presenter.rentalSummary();
            int total = fleet.size();
            int available = (int) fleet.stream().filter(v -> "Available".equals(v.status())).count();
            int rented = (int) fleet.stream().filter(v -> "Rented".equals(v.status())).count();

            statsHolder.getChildren().setAll(
                    statCard("Total Vehicles", String.valueOf(total), "", "Fleet inventory", CAR, "#0b6bff", false),
                    statCard("Available", String.valueOf(available), "", "Ready for rental", CHECK, "#10b981", false),
                    statCard("Currently Rented", String.valueOf(rented), "", "Vehicles on the road", CALENDAR, "#f5a524", false),
                    statCard("Overdue Returns", String.valueOf(rentalSummary.overdue()),
                            "", rentalSummary.overdue() == 0 ? "No overdue returns" : "Needs attention", null, "#ef4444", true));
            statsHolder.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));

            fleetHolder.getChildren().setAll(fleetOverview(available, rented));
            rentalsHolder.getChildren().setAll(recentRentals());
            activityHolder.getChildren().setAll(todaysActivity());
            upcomingHolder.getChildren().setAll(upcomingReturns());
            lastSignature = presenter.vehicleSignature();
            lastRentalSignature = presenter.rentalSignature();
            lastActivitySignature = ActivityRepository.signature(account);
            databaseStatus.setText("● MySQL connected · live data");
            databaseStatus.setStyle("-fx-text-fill:#16834c;");
        } catch (SQLException ex) {
            databaseStatus.setText("● MySQL unavailable");
            databaseStatus.setStyle("-fx-text-fill:#c0392b;");
            System.err.println("Dashboard data unavailable: " + ex.getMessage());
        }
    }

    /** Checks the database every 5 seconds and redraws only when a vehicle changed. */
    private void startLivePolling() {
        if (!account.isPrivileged()) return;
        Timeline poll = new Timeline();
        poll.getKeyFrames().add(new KeyFrame(Duration.seconds(5), e -> {
            if (root.getScene() == null || root.getScene().getRoot() != root) { poll.stop(); return; }
            try {
                String rentalAlert = RentalRequestRepository.signature();
                String issueAlert = "admin".equals(account.role()) ? VehicleIssueRepository.signature(account) : "";
                boolean newRentalAlert = !lastRentalAlertSignature.isEmpty() && !lastRentalAlertSignature.equals(rentalAlert);
                boolean newIssueAlert = !lastIssueAlertSignature.isEmpty() && !lastIssueAlertSignature.equals(issueAlert);
                lastRentalAlertSignature = rentalAlert; lastIssueAlertSignature = issueAlert;
                if (!presenter.vehicleSignature().equals(lastSignature)
                        || !presenter.rentalSignature().equals(lastRentalSignature)
                        || !ActivityRepository.signature(account).equals(lastActivitySignature)) refreshLive();
                if (NotificationPreferences.enabled(account)
                        && ((newRentalAlert && NotificationPreferences.rentalUpdates(account))
                            || (newIssueAlert && NotificationPreferences.vehicleIssues(account))))
                    showAdminNotification();
            } catch (SQLException ex) {
                databaseStatus.setText("● MySQL unavailable");
                databaseStatus.setStyle("-fx-text-fill:#c0392b;");
            }
        }));
        poll.setCycleCount(Animation.INDEFINITE);
        poll.play();
    }

    private void showAdminNotification() {
        databaseStatus.setText("● New rental request or vehicle issue report");
        databaseStatus.setStyle("-fx-text-fill:#1769e0;-fx-font-weight:bold;");
        if (NotificationPreferences.sound(account)) { try { java.awt.Toolkit.getDefaultToolkit().beep(); } catch (RuntimeException ignored) { } }
        PauseTransition reset = new PauseTransition(Duration.seconds(7));
        reset.setOnFinished(e -> { if (root.getScene() != null && root.getScene().getRoot() == root) { databaseStatus.setText("● MySQL connected · live data"); databaseStatus.setStyle("-fx-text-fill:#16834c;"); } });
        reset.play();
    }

    // ================= helpers =================
    /** SVG icon wrapped in a Group so the scale is included in layout bounds. */
    private Group svg(String path, String color, double scale) {
        SVGPath p = new SVGPath();
        p.setContent(path);
        p.setFill(Color.web(color));
        p.setScaleX(scale);
        p.setScaleY(scale);
        return new Group(p);
    }
}
