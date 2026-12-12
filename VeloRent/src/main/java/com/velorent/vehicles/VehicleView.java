package com.velorent.vehicles;

import com.velorent.app.Main;
import com.velorent.auth.AuthenticatedUser;
import com.velorent.shared.NavBar;
import com.velorent.shared.ThemeManager;
import com.velorent.shared.Ui;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

/** Vehicle gallery backed by MySQL. Refreshes itself when the database changes. */
public class VehicleView {
    private final VehiclePresenter presenter = new VehiclePresenter();
    private static final int PAGE_SIZE = 6;
    private static final String[] TYPES = {"Sedan", "SUV", "Pickup", "Van", "MPV"};
    private static final String CAR = "M18.92 6.01C18.72 5.42 18.16 5 17.5 5h-11c-.66 0-1.21.42-1.42 1.01L3 12v8c0 .55.45 1 1 1h1c.55 0 1-.45 1-1v-1h12v1c0 .55.45 1 1 1h1c.55 0 1-.45 1-1v-8l-2.08-5.99zM6.5 16c-.83 0-1.5-.67-1.5-1.5S5.67 13 6.5 13s1.5.67 1.5 1.5S7.33 16 6.5 16zm11 0c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5zM5 11l1.5-4.5h11L19 11H5z";

    private final AuthenticatedUser account;
    private final String bg, card, alt, text, muted, border;

    private final BorderPane root = new BorderPane();
    private final TextField search = new TextField();
    private final ComboBox<String> statusFilter = new ComboBox<>();
    private final ComboBox<String> typeFilter = new ComboBox<>();
    private final GridPane grid = new GridPane();
    private final Label count = new Label();
    private final HBox pageButtons = new HBox(5);

    private List<Vehicle> all = List.of();
    private String lastSignature = "";
    private int page = 1;

    public VehicleView(AuthenticatedUser account) {
        this.account = account;
        boolean dark = ThemeManager.isDark(account);
        bg = dark ? "#0e1626" : "#f0f5fd";
        card = dark ? "#17233a" : "#ffffff";
        alt = dark ? "#1d2c48" : "#eef4fb";
        text = dark ? "#e8eefb" : "#10294f";
        muted = dark ? "#9db0cf" : "#62748f";
        border = dark ? "#34476b" : "#dce6f3";
    }

    public Parent build() {
        root.setStyle("-fx-background-color:" + bg + ";");
        root.setTop(NavBar.create(account, "Vehicles"));

        VBox body = new VBox(15, header(), filters(), grid, footer());
        body.setPadding(new Insets(18, 26, 18, 26));
        VBox.setVgrow(grid, Priority.ALWAYS);

        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background:transparent;-fx-background-color:transparent;");
        root.setCenter(scroll);

        search.textProperty().addListener((o, a, b) -> { page = 1; refresh(); });
        statusFilter.valueProperty().addListener((o, a, b) -> { page = 1; refresh(); });
        typeFilter.valueProperty().addListener((o, a, b) -> { page = 1; refresh(); });

        reload();
        startLivePolling();
        return root;
    }

    // ------------------------------------------------------------ data

    private void reload() {
        try {
            all = presenter.vehicles();
            lastSignature = presenter.signature();
            refresh();
        } catch (SQLException ex) {
            count.setText("Database unavailable. Start XAMPP MySQL.");
        }
    }

    /** Checks the database every 5 seconds and reloads only when something changed. */
    private void startLivePolling() {
        Timeline poll = new Timeline();
        poll.getKeyFrames().add(new KeyFrame(Duration.seconds(5), e -> {
            if (root.getScene() == null || root.getScene().getRoot() != root) { poll.stop(); return; }   // user left this page
            try {
                if (!presenter.signature().equals(lastSignature)) reload();
            } catch (SQLException ignored) {
                // keep showing the last loaded data
            }
        }));
        poll.setCycleCount(Animation.INDEFINITE);
        poll.play();
    }

    // ------------------------------------------------------------ layout

    private HBox header() {
        Label title = new Label("Vehicles");
        title.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, 27));
        title.setStyle("-fx-text-fill:" + text + ";");
        Label subtitle = new Label("Manage your rental vehicles.");
        subtitle.setStyle("-fx-text-fill:" + muted + ";");
        VBox textBox = new VBox(1, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(textBox, spacer);
        row.setAlignment(Pos.CENTER_LEFT);

        if (account.isPrivileged()) {
            Button add = new Button("＋  Add Vehicle");
            add.setStyle("-fx-background-color:#1769e0;-fx-text-fill:white;-fx-font-weight:bold;" +
                    "-fx-background-radius:9;-fx-padding:10 16;-fx-cursor:hand;");
            add.setOnAction(e -> openForm(null));
            row.getChildren().add(add);
        }
        return row;
    }

    private HBox filters() {
        String inputStyle = "-fx-background-color:" + card + ";-fx-background-radius:9;" +
                "-fx-border-color:" + border + ";-fx-border-radius:9;";
        search.setPromptText("⌕  Search vehicle (plate, model...)");
        search.setStyle(inputStyle + "-fx-padding:10 13;-fx-text-fill:" + text + ";");
        HBox.setHgrow(search, Priority.ALWAYS);

        statusFilter.getItems().setAll("All Status", "Available", "Rented");
        statusFilter.setValue("All Status");
        typeFilter.getItems().setAll("All Type", "Sedan", "SUV", "Pickup", "Van", "MPV");
        typeFilter.setValue("All Type");
        for (ComboBox<String> box : List.of(statusFilter, typeFilter)) {
            box.setPrefWidth(140);
            box.setStyle(inputStyle);
        }

        HBox row = new HBox(10, search, statusFilter, typeFilter);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void refresh() {
        String q = search.getText() == null ? "" : search.getText().trim().toLowerCase();
        String status = statusFilter.getValue();
        String type = typeFilter.getValue();

        List<Vehicle> filtered = all.stream()
                .filter(v -> q.isEmpty() || v.name().toLowerCase().contains(q) || v.plate().toLowerCase().contains(q))
                .filter(v -> status == null || status.equals("All Status") || v.status().equals(status))
                .filter(v -> type == null || type.equals("All Type") || v.type().equals(type))
                .toList();

        int pages = Math.max(1, (filtered.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.min(page, pages);

        grid.getChildren().clear();
        grid.getColumnConstraints().clear();
        grid.setHgap(12);
        grid.setVgap(12);
        for (int c = 0; c < 3; c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }
        List<Vehicle> visible = filtered.stream().skip((long) (page - 1) * PAGE_SIZE).limit(PAGE_SIZE).toList();
        for (int i = 0; i < visible.size(); i++) grid.add(vehicleCard(visible.get(i)), i % 3, i / 3);

        count.setText(filtered.isEmpty() ? "Showing 0 vehicles"
                : "Showing " + ((page - 1) * PAGE_SIZE + 1) + "-" + Math.min(page * PAGE_SIZE, filtered.size())
                + " of " + filtered.size());
        count.setStyle("-fx-text-fill:" + muted + ";-fx-font-size:11px;");

        pageButtons.getChildren().clear();
        pageButtons.getChildren().add(pageButton("‹", page > 1, () -> { page--; refresh(); }));
        for (int n = 1; n <= pages; n++) {
            int target = n;
            Button b = pageButton(String.valueOf(n), true, () -> { page = target; refresh(); });
            if (n == page) b.setStyle("-fx-background-color:#2678ed;-fx-text-fill:white;-fx-background-radius:6;-fx-min-width:27;-fx-min-height:27;");
            pageButtons.getChildren().add(b);
        }
        pageButtons.getChildren().add(pageButton("›", page < pages, () -> { page++; refresh(); }));
    }

    private VBox vehicleCard(Vehicle v) {
        StackPane picture = new StackPane();
        picture.setPrefHeight(120);
        picture.setStyle("-fx-background-color:" + alt + ";-fx-background-radius:11 11 0 0;");

        Image img = loadImage(v.imagePath());
        if (img != null) {
            ImageView iv = new ImageView(img);
            iv.setFitHeight(110);
            iv.setPreserveRatio(true);
            iv.setSmooth(true);
            picture.getChildren().add(iv);
        } else {
            picture.getChildren().add(NavBar.svg(CAR, "#8291a2", 5.3));
        }

        Label name = new Label(v.name());
        name.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        name.setStyle("-fx-text-fill:" + text + ";");
        Label plate = new Label("Plate: " + v.plate());
        plate.setFont(Font.font("Segoe UI", 11));
        plate.setStyle("-fx-text-fill:" + muted + ";");

        Label status = new Label(v.status());
        status.setFont(Font.font("Segoe UI", FontWeight.BOLD, 10));
        status.setStyle(v.status().equals("Available")
                ? "-fx-text-fill:#16945a;-fx-background-color:#dcf7e9;-fx-background-radius:12;-fx-padding:4 8;"
                : "-fx-text-fill:#2460c8;-fx-background-color:#e1edff;-fx-background-radius:12;-fx-padding:4 8;");

        Label seats = new Label(v.seatCapacity() + " seats");
        seats.setFont(Font.font("Segoe UI", 10));
        seats.setStyle("-fx-text-fill:" + muted + ";");
        VBox details = new VBox(2, name, plate, seats);
        HBox.setHgrow(details, Priority.ALWAYS);
        HBox bottom = new HBox(details, status);
        bottom.setAlignment(Pos.CENTER_LEFT);
        bottom.setPadding(new Insets(8, 10, 8, 10));

        VBox tile = new VBox(picture, bottom);
        tile.setStyle("-fx-background-color:" + card + ";-fx-background-radius:14;-fx-border-color:" + border +
                ";-fx-border-radius:14;-fx-effect:dropshadow(gaussian,rgba(31,75,130,0.10),10,0,0,3);");
        tile.setCursor(javafx.scene.Cursor.HAND);
        tile.setOnMouseClicked(e -> openDetails(v));

        if (account.isPrivileged()) {
            Button edit = miniButton("Edit", "#1769e0");
            edit.setOnAction(e -> openForm(v));
            Button delete = miniButton("Delete", "#d93025");
            delete.setOnAction(e -> confirmDelete(v));
            // consume clicks on the buttons so the tile's click (open 360 view) does not also fire
            edit.setOnMouseClicked(MouseEvent::consume);
            delete.setOnMouseClicked(MouseEvent::consume);
            HBox actions = new HBox(8, edit, delete);
            actions.setPadding(new Insets(0, 10, 10, 10));
            tile.getChildren().add(actions);
        }
        return tile;
    }

    private HBox footer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        pageButtons.setAlignment(Pos.CENTER);
        HBox row = new HBox(pageButtons, spacer, count);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private Button pageButton(String text, boolean enabled, Runnable action) {
        Button b = new Button(text);
        b.setDisable(!enabled);
        b.setOnAction(e -> action.run());
        b.setStyle("-fx-background-color:" + card + ";-fx-text-fill:" + muted + ";-fx-background-radius:6;" +
                "-fx-min-width:27;-fx-min-height:27;-fx-padding:2 6;");
        return b;
    }

    private Button miniButton(String text, String color) {
        Button b = new Button(text);
        b.setStyle("-fx-background-color:transparent;-fx-text-fill:" + color + ";-fx-font-weight:bold;" +
                "-fx-border-color:" + color + ";-fx-border-radius:7;-fx-background-radius:7;-fx-cursor:hand;");
        return b;
    }

    // ------------------------------------------------------------ viewing

    private void openDetails(Vehicle v) {
        if (VideoViewer.isVideo(v.modelPath())) {
            VideoViewer.show(v.modelPath(), v.name());
            return;
        }
        Image img = loadImage(v.imagePath());
        if (img != null) {
            ImageView iv = new ImageView(img);
            iv.setFitWidth(640);
            iv.setPreserveRatio(true);
            Dialog<Void> d = new Dialog<>();
            d.setTitle("VeloRent");
            d.setHeaderText(v.name() + " · " + v.plate());
            d.getDialogPane().setContent(iv);
            d.getDialogPane().getButtonTypes().setAll(ButtonType.CLOSE);
            d.showAndWait();
            return;
        }
        Ui.alert(Alert.AlertType.INFORMATION, v.name(),
                v.name() + "\nPlate: " + v.plate() + "\nSeats: " + v.seatCapacity() + "\nType: " + v.type() + "\nStatus: " + v.status()
                        + "\n\nNo 360 video uploaded yet.");
    }

    private static Image loadImage(String path) {
        if (path == null) return null;
        File f = new File(path);
        if (!f.exists()) return null;
        Image img = new Image(f.toURI().toString());
        return img.isError() ? null : img;
    }

    // ------------------------------------------------------------ admin actions

    private void openForm(Vehicle existing) {
        Dialog<Vehicle> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add Vehicle" : "Edit Vehicle");
        dialog.setHeaderText(existing == null ? "Enter vehicle details" : "Update " + existing.name());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField name = new TextField(existing == null ? "" : existing.name());
        name.setPromptText("Model name");
        TextField plate = new TextField(existing == null ? "" : existing.plate());
        plate.setPromptText("Plate number");

        ComboBox<String> type = new ComboBox<>(FXCollections.observableArrayList(TYPES));
        type.setValue(existing == null ? TYPES[0] : existing.type());
        ComboBox<String> status = new ComboBox<>(FXCollections.observableArrayList("Available", "Rented"));
        status.setValue(existing == null ? "Available" : existing.status());
        Spinner<Integer> seats = new Spinner<>(1, 50, existing == null ? 5 : existing.seatCapacity());
        seats.setEditable(false);

        File[] newImage = new File[1];
        File[] newVideo = new File[1];

        Label imgLabel = new Label(existing != null && existing.imagePath() != null ? "Current image kept" : "No image");
        Button pickImg = new Button("Choose image…");
        pickImg.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg"));
            File f = fc.showOpenDialog(root.getScene().getWindow());
            if (f != null) { newImage[0] = f; imgLabel.setText(f.getName()); }
        });

        Label videoLabel = new Label(existing != null && existing.modelPath() != null ? "Current 360 video kept" : "No 360 video");
        Button pickVideo = new Button("Choose 360 video…");
        pickVideo.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("MP4 video", "*.mp4", "*.m4v"));
            File f = fc.showOpenDialog(root.getScene().getWindow());
            if (f != null) { newVideo[0] = f; videoLabel.setText(f.getName()); }
        });

        VBox form = new VBox(10, name, plate, type, status,
                new Label("Passenger seat capacity"), seats,
                new HBox(8, pickImg, imgLabel),
                new HBox(8, pickVideo, videoLabel));
        form.setPadding(new Insets(12));
        dialog.getDialogPane().setContent(form);

        dialog.setResultConverter(btn -> btn == ButtonType.OK
                ? new Vehicle(0, name.getText().trim(), plate.getText().trim().toUpperCase(),
                type.getValue(), status.getValue(), null, null, seats.getValue())
                : null);

        dialog.showAndWait().ifPresent(draft -> save(existing, draft, newImage[0], newVideo[0]));
    }

    private void save(Vehicle existing, Vehicle draft, File newImage, File newVideo) {
        if (draft.name().isEmpty() || draft.plate().isEmpty()) {
            Ui.alert(Alert.AlertType.WARNING, "Missing information", "Model name and plate number are required.");
            return;
        }
        try {
            String imagePath = newImage != null ? presenter.storeImage(newImage)
                    : (existing == null ? null : existing.imagePath());
            String modelPath = newVideo != null ? presenter.storeVideo(newVideo)
                    : (existing == null ? null : existing.modelPath());

            Vehicle v = new Vehicle(existing == null ? 0 : existing.id(), draft.name(), draft.plate(),
                    draft.type(), draft.status(), imagePath, modelPath, draft.seatCapacity());
            if (existing == null) presenter.add(v);
            else presenter.update(v);
            reload();
        } catch (SQLIntegrityConstraintViolationException ex) {
            Ui.alert(Alert.AlertType.ERROR, "Duplicate plate", "A vehicle with that plate number already exists.");
        } catch (SQLException | IOException ex) {
            Ui.alert(Alert.AlertType.ERROR, "Save failed", ex.getMessage());
        }
    }

    private void confirmDelete(Vehicle v) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete " + v.name() + " (" + v.plate() + ")?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("VeloRent");
        confirm.setHeaderText("Delete vehicle");
        confirm.showAndWait().filter(b -> b == ButtonType.YES).ifPresent(b -> {
            try {
                presenter.delete(v.id());
                reload();
            } catch (SQLException ex) {
                Ui.alert(Alert.AlertType.ERROR, "Delete failed", ex.getMessage());
            }
        });
    }
}
