package com.velorent.rentals;

import com.velorent.app.Main;
import com.velorent.auth.AuthenticatedUser;
import com.velorent.shared.NavBar;
import com.velorent.shared.ThemeManager;
import com.velorent.shared.Ui;
import com.velorent.vehicles.RentalRepository;
import com.velorent.vehicles.Vehicle;
import com.velorent.vehicles.VehicleRepository;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.StringConverter;
import javafx.util.Duration;

import java.sql.SQLException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Admin screen: list, filter, create, return and cancel rentals. */
public class RentalsView {
    private static final int PAGE_SIZE = 6;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);
    private static final String BLUE = "#1e7bff";
    private static final String EYE = "M12 4.5C7 4.5 2.7 7.6 1 12c1.7 4.4 6 7.5 11 7.5s9.3-3.1 11-7.5c-1.7-4.4-6-7.5-11-7.5zM12 17a5 5 0 1 1 0-10 5 5 0 0 1 0 10zm0-8a3 3 0 1 0 0 6 3 3 0 0 0 0-6z";
    private static final String PLUS = "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z";

    private final AuthenticatedUser user;
    private final VBox rowsBox = new VBox(8);
    private final VBox requestsBox = new VBox(8);
    private final HBox pager = new HBox(8);
    private final Label showing = new Label();
    private final Label error = new Label();

    private List<RentalRepository.Rental> all = List.of();
    private String filter = "All";
    private int page = 0;
    private String requestSignature = "";

    public RentalsView(AuthenticatedUser user) { this.user = user; }

    public Parent build() {
        BorderPane root = new BorderPane();
        root.setStyle(ThemeManager.palette(ThemeManager.isDark(user)));
        root.setTop(NavBar.create(user, "Rentals"));

        if (!user.isPrivileged()) {
            Label denied = new Label("Only administrators can view rentals.");
            denied.setStyle("-fx-font-size:18px; -fx-text-fill:-muted;");
            root.setCenter(new StackPane(denied));
            return root;
        }

        // ---------- header ----------
        Label title = new Label("Rentals");
        title.setStyle("-fx-font-size:32px; -fx-font-weight:bold; -fx-text-fill:-text;");
        Label sub = new Label("View and manage rental transactions.");
        sub.setStyle("-fx-font-size:15px; -fx-text-fill:-muted;");
        VBox titles = new VBox(2, title, sub);

        Button newRental = new Button("New Rental");
        newRental.setGraphic(NavBar.svg(PLUS, "white", 1.0));
        newRental.setGraphicTextGap(10);
        newRental.setCursor(javafx.scene.Cursor.HAND);
        newRental.setStyle("-fx-background-color:linear-gradient(to right,#0b5ed7,#1b86f0); -fx-background-radius:12;" +
                "-fx-text-fill:white; -fx-font-size:15px; -fx-font-weight:bold; -fx-padding:12 28 12 24;");
        newRental.setEffect(new DropShadow(14, 0, 4, Color.rgb(11, 94, 215, 0.30)));
        newRental.setOnAction(e -> newRental());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(titles, spacer, newRental);
        header.setAlignment(Pos.CENTER_LEFT);

        // ---------- filter tabs ----------
        ToggleGroup group = new ToggleGroup();
        HBox tabs = new HBox(10);
        for (String t : new String[]{"All", "Ongoing", "Completed", "Cancelled"}) {
            ToggleButton b = new ToggleButton(t);
            b.setToggleGroup(group);
            b.setUserData(t);
            b.setCursor(javafx.scene.Cursor.HAND);
            b.setFocusTraversable(false);
            b.setSelected(t.equals("All"));
            styleTab(b);
            b.selectedProperty().addListener((o, was, is) -> styleTab(b));
            tabs.getChildren().add(b);
        }
        group.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null) { if (old != null) old.setSelected(true); return; }
            filter = (String) now.getUserData();
            page = 0;
            render();
        });

        // ---------- table card ----------
        ScrollPane scroll = new ScrollPane(rowsBox);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background:transparent; -fx-background-color:transparent;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        VBox card = new VBox(8, headerRow(), scroll);
        card.setStyle("-fx-background-color:-card; -fx-background-radius:18; -fx-padding:14;");
        card.setEffect(new DropShadow(18, 0, 4, Color.rgb(10, 33, 73, 0.08)));
        VBox.setVgrow(card, Priority.ALWAYS);

        // ---------- footer ----------
        showing.setStyle("-fx-font-size:14px; -fx-font-weight:bold; -fx-text-fill:-text;");
        Region fs = new Region();
        HBox.setHgrow(fs, Priority.ALWAYS);
        HBox footer = new HBox(pager, fs, showing);
        footer.setAlignment(Pos.CENTER_LEFT);

        error.setStyle("-fx-text-fill:#d93025; -fx-font-size:14px;");
        error.setManaged(false);
        error.setVisible(false);

        Label requestsTitle = new Label("Customer Requests");
        requestsTitle.setStyle("-fx-font-size:20px;-fx-font-weight:bold;-fx-text-fill:-text;");
        VBox requestCard = new VBox(10, requestsTitle, requestsBox);
        requestCard.setStyle("-fx-background-color:-card;-fx-background-radius:18;-fx-padding:16;");
        VBox content = new VBox(16, header, tabs, error, requestCard, card, footer);
        content.setPadding(new Insets(22, 28, 20, 28));
        root.setCenter(content);

        load();
        startRequestPolling(root);
        return root;
    }

    // ===================== data =====================
    private void load() {
        try {
            all = RentalRepository.all();
            error.setVisible(false);
            error.setManaged(false);
        } catch (SQLException ex) {
            all = List.of();
            error.setText("Cannot load rentals: " + ex.getMessage());
            error.setVisible(true);
            error.setManaged(true);
        }
        loadRequests();
        render();
    }

    private void loadRequests() {
        requestsBox.getChildren().clear();
        try {
            List<RentalRequestRepository.Request> requests = RentalRequestRepository.pending();
            requestSignature = RentalRequestRepository.signature();
            if (requests.isEmpty()) {
                Label none = new Label("No customer requests are waiting for review.");
                none.setStyle("-fx-text-fill:-muted;-fx-padding:8 2;"); requestsBox.getChildren().add(none); return;
            }
            for (RentalRequestRepository.Request request : requests) {
                Label who = new Label(request.customer() + "  ·  " + request.vehicle() + " (" + request.plate() + ")  ·  " + request.start() + " to " + request.end());
                who.setStyle("-fx-font-size:14px;-fx-font-weight:bold;-fx-text-fill:-text;");
                Button approve = new Button("Set Price & Approve");
                approve.setStyle("-fx-background-color:#16834a;-fx-text-fill:white;-fx-font-weight:bold;-fx-background-radius:8;");
                approve.setOnAction(e -> reviewRequest(request));
                Button decline = new Button("Decline");
                decline.setStyle("-fx-background-color:#fff0f0;-fx-text-fill:#c62828;-fx-font-weight:bold;-fx-background-radius:8;");
                decline.setOnAction(e -> {
                    decline.setDisable(true);
                    try {
                        RentalRequestRepository.decline(request.id());
                        Ui.alert(Alert.AlertType.INFORMATION, "Request declined", "The customer rental request was declined and removed from the pending list.");
                    } catch (SQLException ex) {
                        Ui.alert(Alert.AlertType.ERROR, "Could not decline request", ex.getMessage());
                    } finally { load(); }
                });
                HBox row = new HBox(12, who, new Region(), approve, decline);
                HBox.setHgrow(row.getChildren().get(1), Priority.ALWAYS); row.setAlignment(Pos.CENTER_LEFT);
                row.setPadding(new Insets(10)); row.setStyle("-fx-background-color:-alt;-fx-background-radius:10;");
                requestsBox.getChildren().add(row);
            }
        } catch (SQLException ex) {
            Label failed = new Label("Could not load customer requests: " + ex.getMessage());
            failed.setStyle("-fx-text-fill:#c62828;"); requestsBox.getChildren().add(failed);
        }
    }

    private void startRequestPolling(BorderPane pageRoot) {
        Timeline poll = new Timeline();
        poll.getKeyFrames().add(new KeyFrame(Duration.seconds(5), e -> {
            if (pageRoot.getScene() == null || pageRoot.getScene().getRoot() != pageRoot) { poll.stop(); return; }
            try {
                String current = RentalRequestRepository.signature();
                if (!current.equals(requestSignature)) load();
            } catch (SQLException ignored) { }
        }));
        poll.setCycleCount(Animation.INDEFINITE);
        poll.play();
    }

    private void reviewRequest(RentalRequestRepository.Request request) {
        TextInputDialog dialog = new TextInputDialog("");
        dialog.setTitle("Set rental price");
        dialog.setHeaderText(request.vehicle() + " for " + request.customer());
        dialog.setContentText("Daily price in PHP (₱):");
        dialog.showAndWait().ifPresent(value -> {
            try {
                BigDecimal daily = new BigDecimal(value.trim());
                if (daily.signum() <= 0) throw new NumberFormatException();
                RentalRequestRepository.approve(request.id(), daily);
                load();
            } catch (NumberFormatException ex) {
                Ui.alert(Alert.AlertType.WARNING, "Invalid price", "Enter a valid amount greater than zero.");
            } catch (SQLException ex) {
                Ui.alert(Alert.AlertType.ERROR, "Could not approve request", ex.getMessage()); load();
            }
        });
    }

    private boolean matches(RentalRepository.Rental r) {
        return switch (filter) {
            case "Ongoing" -> r.status().equals("Ongoing") || r.status().equals("Overdue");
            case "Completed" -> r.status().equals("Returned");
            case "Cancelled" -> r.status().equals("Cancelled");
            default -> true;
        };
    }

    private void render() {
        List<RentalRepository.Rental> rows = all.stream().filter(this::matches).toList();
        int total = rows.size();
        int pages = Math.max(1, (int) Math.ceil(total / (double) PAGE_SIZE));
        page = Math.min(page, pages - 1);
        int from = page * PAGE_SIZE;
        int to = Math.min(total, from + PAGE_SIZE);

        rowsBox.getChildren().clear();
        if (total == 0) {
            Label none = new Label("No rentals found.");
            none.setStyle("-fx-font-size:15px; -fx-text-fill:-muted; -fx-padding:24;");
            rowsBox.getChildren().add(none);
        }
        for (int i = from; i < to; i++) rowsBox.getChildren().add(rentalRow(rows.get(i), i % 2 == 0));

        showing.setText(total == 0 ? "Showing 0 of 0" : "Showing " + (from + 1) + "-" + to + " of " + total);

        pager.getChildren().clear();
        pager.getChildren().add(pageButton("‹", false, page > 0, () -> { page--; render(); }));
        for (int p = 0; p < pages; p++) {
            final int target = p;
            pager.getChildren().add(pageButton(String.valueOf(p + 1), p == page, true, () -> { page = target; render(); }));
        }
        pager.getChildren().add(pageButton("›", false, page < pages - 1, () -> { page++; render(); }));
    }

    // ===================== table pieces =====================
    private GridPane grid() {
        GridPane g = new GridPane();
        for (double w : new double[]{11, 17, 19, 15, 15, 14, 9}) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(w);
            g.getColumnConstraints().add(cc);
        }
        RowConstraints rc = new RowConstraints();
        rc.setMinHeight(36);
        rc.setValignment(VPos.CENTER);
        g.getRowConstraints().add(rc);
        g.setPadding(new Insets(10, 16, 10, 16));
        return g;
    }

    private Node headerRow() {
        GridPane g = grid();
        g.setStyle("-fx-background-color:-alt; -fx-background-radius:12;");
        String[] names = {"Rental ID", "Vehicle", "Customer", "Start Date", "End Date", "Status", "Actions"};
        for (int i = 0; i < names.length; i++) {
            Label l = cell(names[i], true);
            g.add(l, i, 0);
            if (i == names.length - 1) GridPane.setHalignment(l, HPos.CENTER);
        }
        return g;
    }

    private Node rentalRow(RentalRepository.Rental r, boolean shaded) {
        GridPane g = grid();
        g.setStyle("-fx-background-color:" + (shaded ? "-alt" : "-card") + "; -fx-background-radius:12;");
        g.add(cell(rentalId(r), true), 0, 0);
        g.add(cell(r.vehicle(), false), 1, 0);
        g.add(cell(r.customer(), false), 2, 0);
        g.add(cell(r.rentalDate().format(DATE_FMT), false), 3, 0);
        g.add(cell(r.returnDate().format(DATE_FMT), false), 4, 0);
        Label badge = statusBadge(r.status());
        g.add(badge, 5, 0);
        GridPane.setHalignment(badge, HPos.LEFT);
        Button eye = eyeButton(r);
        g.add(eye, 6, 0);
        GridPane.setHalignment(eye, HPos.CENTER);
        return g;
    }

    private Label cell(String text, boolean bold) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size:14px; -fx-text-fill:-text;" + (bold ? " -fx-font-weight:bold;" : ""));
        return l;
    }

    private Label statusBadge(String status) {
        String text = status.equals("Returned") ? "Completed" : status;
        String bg, fg;
        switch (status) {
            case "Ongoing" -> { bg = "#dff5e8"; fg = "#1e9e55"; }
            case "Returned" -> { bg = "#dbe9ff"; fg = "#1f5fd0"; }
            case "Cancelled" -> { bg = "#fde4e4"; fg = "#d93025"; }
            default -> { bg = "#fff0d9"; fg = "#c77700"; }   // Overdue
        }
        Label l = new Label(text);
        l.setMaxWidth(Region.USE_PREF_SIZE);
        l.setStyle("-fx-background-color:" + bg + "; -fx-text-fill:" + fg + "; -fx-font-weight:bold; -fx-font-size:13px;" +
                "-fx-background-radius:14; -fx-padding:5 14 5 14;");
        return l;
    }

    private Button eyeButton(RentalRepository.Rental r) {
        Button b = new Button();
        b.setGraphic(NavBar.svg(EYE, BLUE, 0.8));
        b.setPrefSize(32, 32);
        b.setMinSize(32, 32);
        b.setMaxSize(32, 32);
        b.setCursor(javafx.scene.Cursor.HAND);
        b.setStyle("-fx-background-color:#e3eeff; -fx-background-radius:16; -fx-padding:0;");
        b.setOnAction(e -> showDetails(r));
        return b;
    }

    private void styleTab(ToggleButton b) {
        String base = "-fx-background-radius:12; -fx-font-size:14px; -fx-font-weight:bold; -fx-padding:9 28 9 28;";
        b.setStyle(b.isSelected()
                ? "-fx-background-color:" + BLUE + "; -fx-text-fill:white;" + base
                : "-fx-background-color:-card; -fx-text-fill:-text;" + base);
    }

    private Button pageButton(String text, boolean active, boolean enabled, Runnable action) {
        Button b = new Button(text);
        b.setPrefSize(34, 34);
        b.setMinSize(34, 34);
        b.setDisable(!enabled && !active);
        b.setCursor(javafx.scene.Cursor.HAND);
        b.setStyle("-fx-background-radius:9; -fx-font-weight:bold; -fx-font-size:14px; -fx-padding:0;" +
                (active ? "-fx-background-color:" + BLUE + "; -fx-text-fill:white;"
                        : "-fx-background-color:-card; -fx-text-fill:" + BLUE + ";"));
        b.setOnAction(e -> action.run());
        return b;
    }

    private static String rentalId(RentalRepository.Rental r) { return String.format("RNT-%03d", r.id()); }

    // ===================== actions =====================
    private interface Db { void run() throws SQLException; }

    private void perform(Db op) {
        try {
            op.run();
        } catch (SQLException ex) {
            Ui.alert(Alert.AlertType.ERROR, "Action failed", ex.getMessage());
        }
        load();
    }

    private void showDetails(RentalRepository.Rental r) {
        boolean active = r.status().equals("Ongoing") || r.status().equals("Overdue");
        Alert a = new Alert(Alert.AlertType.NONE);
        a.setTitle("VeloRent");
        a.setHeaderText(rentalId(r) + " · " + (r.status().equals("Returned") ? "Completed" : r.status()));
        a.setContentText("Customer:  " + r.customer() + "\n" +
                "Vehicle:     " + r.vehicle() + "\n" +
                "Start date:  " + r.rentalDate().format(DATE_FMT) + "\n" +
                "End date:    " + r.returnDate().format(DATE_FMT));

        ButtonType returned = new ButtonType("Mark as Returned", ButtonBar.ButtonData.LEFT);
        ButtonType cancel = new ButtonType("Cancel Rental", ButtonBar.ButtonData.LEFT);
        ButtonType close = new ButtonType("Close", ButtonBar.ButtonData.CANCEL_CLOSE);
        if (active) a.getButtonTypes().setAll(returned, cancel, close);
        else a.getButtonTypes().setAll(close);

        Optional<ButtonType> choice = a.showAndWait();
        if (choice.isEmpty()) return;
        if (choice.get() == returned) {
            perform(() -> RentalRepository.markReturned(r.id()));
        } else if (choice.get() == cancel) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Cancel " + rentalId(r) + "? The vehicle will become available again.",
                    ButtonType.YES, ButtonType.NO);
            confirm.setTitle("VeloRent");
            confirm.setHeaderText("Cancel rental");
            if (confirm.showAndWait().filter(b -> b == ButtonType.YES).isPresent())
                perform(() -> RentalRepository.cancel(r.id()));
        }
    }

    private void newRental() {
        List<Vehicle> available;
        try {
            available = VehicleRepository.findAll().stream().filter(v -> "Available".equals(v.status())).toList();
        } catch (SQLException ex) {
            Ui.alert(Alert.AlertType.ERROR, "Database unavailable", "Could not load vehicles.");
            return;
        }
        if (available.isEmpty()) {
            Ui.alert(Alert.AlertType.INFORMATION, "No vehicles available", "All vehicles are currently rented.");
            return;
        }

        TextField customer = new TextField();
        customer.setPromptText("Customer name");
        ComboBox<Vehicle> vehicle = new ComboBox<>(FXCollections.observableArrayList(available));
        vehicle.setConverter(new StringConverter<>() {
            @Override public String toString(Vehicle v) { return v == null ? "" : v.name() + " (" + v.plate() + ")"; }
            @Override public Vehicle fromString(String s) { return null; }
        });
        vehicle.getSelectionModel().selectFirst();
        vehicle.setMaxWidth(Double.MAX_VALUE);
        DatePicker start = new DatePicker(LocalDate.now());
        DatePicker end = new DatePicker(LocalDate.now().plusDays(1));

        GridPane form = new GridPane();
        form.setHgap(14);
        form.setVgap(12);
        form.setPadding(new Insets(10, 6, 4, 6));
        form.addRow(0, new Label("Customer"), customer);
        form.addRow(1, new Label("Vehicle"), vehicle);
        form.addRow(2, new Label("Start date"), start);
        form.addRow(3, new Label("End date"), end);
        GridPane.setHgrow(customer, Priority.ALWAYS);

        ButtonType create = new ButtonType("Create Rental", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("VeloRent");
        dialog.setHeaderText("New Rental");
        dialog.getDialogPane().getButtonTypes().addAll(create, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(form);

        Button ok = (Button) dialog.getDialogPane().lookupButton(create);
        ok.addEventFilter(ActionEvent.ACTION, ev -> {
            String name = customer.getText() == null ? "" : customer.getText().trim();
            if (name.isEmpty() || vehicle.getValue() == null || start.getValue() == null || end.getValue() == null) {
                Ui.alert(Alert.AlertType.WARNING, "Missing information", "Please fill in all fields.");
                ev.consume();
                return;
            }
            if (!end.getValue().isAfter(start.getValue())) {
                Ui.alert(Alert.AlertType.WARNING, "Invalid dates", "The end date must be after the start date.");
                ev.consume();
                return;
            }
            try {
                RentalRepository.create(name, vehicle.getValue().id(), start.getValue(), end.getValue());
            } catch (SQLException ex) {
                Ui.alert(Alert.AlertType.ERROR, "Could not create rental", ex.getMessage());
                ev.consume();
            }
        });

        if (dialog.showAndWait().filter(b -> b == create).isPresent()) load();
    }
}
