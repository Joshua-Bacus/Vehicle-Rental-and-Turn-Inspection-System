package com.velorent.settings;

import com.velorent.app.Main;
import com.velorent.auth.AuthService;
import com.velorent.auth.AuthenticatedUser;
import com.velorent.shared.NavBar;
import com.velorent.shared.NotificationPreferences;
import com.velorent.shared.ThemeManager;
import com.velorent.shared.Ui;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Role-aware preferences screen. Admin-only controls are not created for customer accounts. */
public class SettingsView {
    private final SettingsPresenter presenter = new SettingsPresenter();
    private final AuthenticatedUser account;
    private final BorderPane page = new BorderPane();
    private final VBox content = new VBox(16);
    private final List<Button> menuButtons = new ArrayList<>();
    private Button selectedMenu;
    private Timeline poll;

    public SettingsView(AuthenticatedUser account) { this.account = account; }

    // ================= STYLES (colors come from the theme palette set on the page root) =================
    private static final String FONT = "-fx-font-family:'Segoe UI';";
    private static final String MENU_ON  = "-fx-background-color:linear-gradient(to right,#4b8df8,#2774ed);-fx-text-fill:white;-fx-font-weight:bold;-fx-padding:10 12;-fx-background-radius:8;-fx-cursor:hand;";
    private static final String MENU_OFF = "-fx-background-color:transparent;-fx-text-fill:-muted;-fx-font-weight:bold;-fx-padding:10 12;-fx-background-radius:8;-fx-cursor:hand;";
    private static final String MENU_HOVER = "-fx-background-color:-alt;-fx-text-fill:#2f86ff;-fx-font-weight:bold;-fx-padding:10 12;-fx-background-radius:8;-fx-cursor:hand;";

    private static final String INPUT = FONT + "-fx-font-size:14px;-fx-text-fill:-text;-fx-prompt-text-fill:#97a6bd;" +
            "-fx-background-color:-alt;-fx-background-radius:10;-fx-border-color:-border;-fx-border-radius:10;" +
            "-fx-border-width:1.2;-fx-padding:10 14 10 14;";
    private static final String INPUT_FOCUS = FONT + "-fx-font-size:14px;-fx-text-fill:-text;-fx-prompt-text-fill:#97a6bd;" +
            "-fx-background-color:-card;-fx-background-radius:10;-fx-border-color:#2774ed;-fx-border-radius:10;" +
            "-fx-border-width:1.6;-fx-padding:10 14 10 14;-fx-effect:dropshadow(gaussian,rgba(39,116,237,0.22),8,0,0,0);";
    private static final String BTN_PRIMARY = FONT + "-fx-background-color:linear-gradient(to right,#1f6feb,#2f86ff);-fx-text-fill:white;" +
            "-fx-font-size:14px;-fx-font-weight:bold;-fx-background-radius:10;-fx-padding:11 28 11 28;-fx-cursor:hand;" +
            "-fx-effect:dropshadow(gaussian,rgba(31,111,235,0.35),10,0,0,3);";
    private static final String BTN_PRIMARY_HOVER = FONT + "-fx-background-color:linear-gradient(to right,#1a60d0,#2878ee);-fx-text-fill:white;" +
            "-fx-font-size:14px;-fx-font-weight:bold;-fx-background-radius:10;-fx-padding:11 28 11 28;-fx-cursor:hand;" +
            "-fx-effect:dropshadow(gaussian,rgba(31,111,235,0.45),14,0,0,4);";

    private static final String I_GEAR = "M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58a.49.49 0 0 0 .12-.61l-1.92-3.32a.488.488 0 0 0-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54a.484.484 0 0 0-.48-.41h-3.84c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96c-.22-.08-.47 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58a.49.49 0 0 0-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32c.12-.22.07-.47-.12-.61l-2.01-1.58zM12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6 3.6 1.62 3.6 3.6-1.62 3.6-3.6 3.6z";
    private static final String I_LOCK = "M18 8h-1V6a5 5 0 0 0-10 0v2H6a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V10a2 2 0 0 0-2-2zM9 6a3 3 0 0 1 6 0v2H9V6z";
    private static final String I_BELL = "M12 22c1.1 0 2-.9 2-2h-4c0 1.1.89 2 2 2zm6-6v-5c0-3.07-1.64-5.64-4.5-6.32V4c0-.83-.67-1.5-1.5-1.5s-1.5.67-1.5 1.5v.68C7.63 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2-2z";
    private static final String I_THEME = "M12 3a9 9 0 0 0 0 18c.83 0 1.5-.67 1.5-1.5 0-.39-.15-.74-.39-1.01-.23-.26-.38-.61-.38-.99 0-.83.67-1.5 1.5-1.5H16c2.76 0 5-2.24 5-5 0-4.42-4.03-8-9-8z";
    private static final String I_PEOPLE = "M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z";
    private static final String I_DB = "M2 20h20v-4H2v4zm2-3h2v2H4v-2zM2 4v4h20V4H2zm4 3H4V5h2v2zm-4 7h20v-4H2v4zm2-3h2v2H4v-2z";
    private static final String I_HELP = "M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2zM7 9h10v2H7V9zm6 5H7v-2h6v2zm4-6H7V6h10v2z";
    private static final String I_SEND = "M2.01 21L23 12 2.01 3 2 10l15 2-15 2z";

    // ================= PAGE =================
    public Parent build() {
        applyTheme();
        page.setTop(NavBar.create(account, "Settings"));

        VBox menu = new VBox(6);
        menu.setPadding(new Insets(12)); menu.setPrefWidth(220); menu.setMinWidth(220); menu.setMaxWidth(220);
        menu.setAlignment(Pos.TOP_LEFT);
        menu.setMaxHeight(Region.USE_PREF_SIZE);
        menu.setStyle("-fx-background-color:-card;-fx-background-radius:14;");

        content.setMinWidth(0);
        content.setPadding(new Insets(24));
        content.setAlignment(Pos.TOP_LEFT);
        VBox settingsPanel = new VBox(content);
        settingsPanel.setMinWidth(0);
        settingsPanel.setMaxWidth(Double.MAX_VALUE);
        settingsPanel.setMaxHeight(Double.MAX_VALUE);
        settingsPanel.setStyle("-fx-background-color:-card;-fx-background-radius:14;");
        VBox.setVgrow(content, Priority.ALWAYS);

        HBox body = new HBox(16, menu, settingsPanel);
        body.setPadding(new Insets(18, 24, 24, 24));
        body.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(settingsPanel, Priority.ALWAYS);

        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setStyle("-fx-background:transparent;-fx-background-color:transparent;");
        page.setCenter(scroll);

        addMenu(menu, "General", I_GEAR, () -> showProfile());
        addMenu(menu, "Change password", I_LOCK, () -> showPassword());
        addMenu(menu, "Notifications", I_BELL, () -> showNotifications());
        addMenu(menu, "Appearance", I_THEME, () -> showAppearance());
        if (isAdmin()) {
            addMenu(menu, "User management", I_PEOPLE, () -> showUserManagement());
            addMenu(menu, "System configuration", I_GEAR, () -> showSystemConfiguration());
            addMenu(menu, "Database backup", I_DB, () -> showBackup());
        }
        addMenu(menu, "Help & Support", I_HELP, () -> showHelp());
        showProfile();
        return page;
    }

    /** Applies this account's saved theme (light / dark / system) to the whole page. */
    private void applyTheme() {
        page.setStyle(ThemeManager.palette(ThemeManager.isDark(account)));
        refreshMenuColors();
    }

    private void addMenu(VBox menu, String name, String iconPath, Runnable action) {
        Button b = new Button(name);
        b.setGraphic(NavBar.svg(iconPath, "#5a6f8f", 0.8));
        b.setGraphicTextGap(12);
        b.setMaxWidth(Double.MAX_VALUE); b.setAlignment(Pos.CENTER_LEFT);
        b.setStyle(MENU_OFF);
        b.setOnMouseEntered(e -> { if (b != selectedMenu) b.setStyle(MENU_HOVER); });
        b.setOnMouseExited(e -> { if (b != selectedMenu) b.setStyle(MENU_OFF); });
        b.setOnAction(e -> { selectMenu(b); action.run(); });
        menuButtons.add(b);
        menu.getChildren().add(b);
        if (selectedMenu == null) selectMenu(b);
    }

    private void selectMenu(Button button) {
        if (selectedMenu != null) selectedMenu.setStyle(MENU_OFF);
        selectedMenu = button;
        selectedMenu.setStyle(MENU_ON);
        refreshMenuColors();
    }

    private void refreshMenuColors() {
        String off = ThemeManager.isDark(account) ? "#9db0cf" : "#5a6f8f";
        for (Button b : menuButtons) {
            if (b.getGraphic() instanceof Group g && !g.getChildren().isEmpty() && g.getChildren().get(0) instanceof SVGPath p)
                p.setFill(Color.web(b == selectedMenu ? "white" : off));
        }
    }

    private boolean isAdmin() { return "admin".equals(account.role()); }

    // ================= STYLE HELPERS =================
    private void section(String title, String detail) {
        stopPoll();
        content.getChildren().clear();
        content.setSpacing(0);
        Label h = new Label(title);
        h.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, 24));
        h.setStyle("-fx-text-fill:-text;");
        Label d = new Label(detail);
        d.setFont(Font.font("Segoe UI", 14));
        d.setStyle("-fx-text-fill:-muted;");
        d.setWrapText(true);
        Region line = new Region();
        line.setMinHeight(1); line.setPrefHeight(1); line.setMaxHeight(1);
        line.setStyle("-fx-background-color:-line;");
        VBox.setMargin(d, new Insets(4, 0, 16, 0));
        VBox.setMargin(line, new Insets(0, 0, 22, 0));
        content.getChildren().addAll(h, d, line);
    }

    private Label caption(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        l.setStyle("-fx-text-fill:-muted;");
        return l;
    }

    private void style(TextInputControl f) {
        f.setStyle(INPUT);
        f.setMaxWidth(Double.MAX_VALUE);
        f.focusedProperty().addListener((o, a, focused) -> f.setStyle(focused ? INPUT_FOCUS : INPUT));
    }

    private TextField field(String prompt, String value) {
        TextField f = new TextField(value); f.setPromptText(prompt); style(f); return f;
    }

    private PasswordField password(String prompt) {
        PasswordField f = new PasswordField(); f.setPromptText(prompt); style(f); return f;
    }

    private VBox group(String caption, Control input) {
        VBox g = new VBox(7, caption(caption), input);
        g.setMaxWidth(460);
        return g;
    }

    private void add(Node... nodes) {
        for (Node n : nodes) VBox.setMargin(n, new Insets(0, 0, 18, 0));
        content.getChildren().addAll(nodes);
    }

    private Button primary(String text) {
        Button b = new Button(text);
        b.setCursor(Cursor.HAND);
        b.setStyle(BTN_PRIMARY);
        b.setOnMouseEntered(e -> b.setStyle(BTN_PRIMARY_HOVER));
        b.setOnMouseExited(e -> b.setStyle(BTN_PRIMARY));
        return b;
    }

    private ComboBox<String> combo(String... items) {
        ComboBox<String> c = new ComboBox<>();
        c.getItems().addAll(items);
        c.setValue(items[0]);
        c.setMaxWidth(Double.MAX_VALUE);
        c.setStyle(FONT + "-fx-font-size:14px;-fx-background-color:-alt;-fx-background-radius:10;" +
                "-fx-border-color:-border;-fx-border-radius:10;-fx-border-width:1.2;-fx-padding:4 6 4 6;-fx-cursor:hand;");
        c.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setStyle(FONT + "-fx-font-size:14px;-fx-text-fill:-text;");
            }
        });
        return c;
    }

    private HBox toggleRow(String title, String desc, boolean selected, CheckBox box) {
        box.setSelected(selected);
        Label t = new Label(title);
        t.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        t.setStyle("-fx-text-fill:-text;");
        Label d = new Label(desc);
        d.setFont(Font.font("Segoe UI", 13));
        d.setStyle("-fx-text-fill:-muted;");
        VBox texts = new VBox(2, t, d);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox row = new HBox(12, texts, sp, box);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(14, 18, 14, 18));
        row.setMaxWidth(460);
        row.setStyle("-fx-background-color:-alt;-fx-background-radius:12;-fx-border-color:-line;-fx-border-radius:12;");
        return row;
    }

    private Label badge(String text) {
        Label l = new Label(text.toUpperCase());
        l.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        l.setStyle("-fx-text-fill:#1457c9;-fx-background-color:#d9e8fb;-fx-background-radius:20;-fx-padding:4 14 4 14;");
        return l;
    }

    private void info(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Segoe UI", 14));
        l.setWrapText(true);
        l.setMaxWidth(460);
        l.setStyle("-fx-text-fill:-text;-fx-background-color:-alt;-fx-background-radius:12;-fx-padding:16 18 16 18;");
        add(l);
    }

    // ================= SECTIONS =================
    private void showProfile() {
        section("Profile", "Your account details.");
        TextField name = field("Name", account.name());
        TextField user = field("Username", account.username());
        user.setTextFormatter(new TextFormatter<String>(change -> change.getControlNewText().length() <= 15 ? change : null));
        HBox role = new HBox(10, caption("Role"), badge(account.role()));
        role.setAlignment(Pos.CENTER_LEFT);
        Button save = primary("Save Profile");
        save.setOnAction(e -> {
            String updatedName = name.getText().trim();
            String updatedUsername = user.getText().trim();
            if (updatedName.isEmpty() || updatedUsername.isEmpty()) {
                Ui.alert(Alert.AlertType.WARNING, "Missing information", "Name and username are required.");
                return;
            }
            if (updatedName.length() > 15 || updatedUsername.length() > 15) {
                Ui.alert(Alert.AlertType.WARNING, "Input too long", "Name and username can be up to 15 characters each.");
                return;
            }
            try {
                if (presenter.updateProfile(account, updatedName, updatedUsername)) {
                    Main.showSettings(new AuthenticatedUser(account.id(), updatedName, updatedUsername, account.role()));
                    Ui.alert(Alert.AlertType.INFORMATION, "Profile saved", "Your profile was updated.");
                } else {
                    Ui.alert(Alert.AlertType.ERROR, "Profile not saved", "The account could not be found.");
                }
            } catch (java.sql.SQLIntegrityConstraintViolationException ex) {
                Ui.alert(Alert.AlertType.ERROR, "Username unavailable", "That username is already in use.");
            } catch (java.sql.SQLException ex) {
                Ui.alert(Alert.AlertType.ERROR, "Database unavailable", "Could not save your profile. Check that XAMPP MySQL is running.");
            }
        });
        add(group("Name", name), group("Username", user), role);
        add(save);
    }

    private void showPassword() {
        section("Change password", "Choose a new password for your account.");
        PasswordField old = password("Enter current password");
        PasswordField next = password("At least 6 characters");
        PasswordField confirm = password("Re-enter new password");
        Button save = primary("Update Password");
        save.setOnAction(e -> {
            if (next.getText().length() < 6 || !next.getText().equals(confirm.getText())) {
                Ui.alert(Alert.AlertType.WARNING, "Check password", "New passwords must match and be at least 6 characters."); return;
            }
            try {
                if (presenter.changePassword(account, old.getText(), next.getText()))
                    Ui.alert(Alert.AlertType.INFORMATION, "Password updated", "Your password has been changed.");
                else Ui.alert(Alert.AlertType.ERROR, "Password not changed", "The current password is incorrect.");
            } catch (Exception ex) { Ui.alert(Alert.AlertType.ERROR, "Database unavailable", "Could not update your password."); }
        });
        add(group("Current password", old), group("New password", next), group("Confirm new password", confirm));
        add(save);
    }

    private void showNotifications() {
        section("Notifications", "Choose which live in-app alerts you want to receive.");
        CheckBox enabled = new CheckBox(); enabled.setSelected(NotificationPreferences.enabled(account));
        CheckBox rentalUpdates = new CheckBox(); rentalUpdates.setSelected(NotificationPreferences.rentalUpdates(account));
        CheckBox vehicleIssues = new CheckBox(); vehicleIssues.setSelected(NotificationPreferences.vehicleIssues(account));
        add(toggleRow("Enable notifications", "Show new rental and vehicle issue alerts.", true, enabled),
                toggleRow("Rental updates", "Get alerted when customer rental requests change.", true, rentalUpdates));
        if (account.isPrivileged()) add(toggleRow("Vehicle issue reports", "Alert the admin dashboard when a customer reports a problem.", true, vehicleIssues));
        CheckBox sound = new CheckBox(); sound.setSelected(NotificationPreferences.sound(account));
        if (account.isPrivileged()) add(toggleRow("Notification sound", "Play a short sound for new admin dashboard alerts.", true, sound));
        Button save = primary("Save Settings");
        save.setOnAction(e -> {
            NotificationPreferences.save(account, enabled.isSelected(), rentalUpdates.isSelected(), vehicleIssues.isSelected(), sound.isSelected());
            Ui.alert(Alert.AlertType.INFORMATION, "Notifications", "Your notification preferences were saved on this computer.");
        });
        add(save);
    }

    private void showAppearance() {
        section("Appearance", "Choose the visual style for VeloRent. Your choice is saved for your account.");
        ComboBox<String> theme = combo("Light", "Dark", "System default");
        theme.setValue(ThemeManager.mode(account));
        Label saved = new Label();
        saved.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        saved.setStyle("-fx-text-fill:#16a34a;");
        Button save = primary("Save Settings");
        save.setOnAction(e -> {
            ThemeManager.setMode(account, theme.getValue());
            applyTheme();
            saved.setText("✓ Theme applied");
        });
        HBox row = new HBox(14, save, saved);
        row.setAlignment(Pos.CENTER_LEFT);
        VBox g = new VBox(7, caption("Theme"), theme); g.setMaxWidth(460);
        add(g);
        add(row);
    }

    private void showUserManagement() {
        if (!isAdmin()) { denied(); return; }
        section("User management", "Customer profiles from the local database. Admins can set a new customer password.");
        TextField search = field("Search name, email, or username", "");
        VBox rows = new VBox(10);
        Label feedback = caption("");
        Button refresh = primary("Refresh Customers");
        Runnable load = () -> {
            rows.getChildren().clear();
            try {
                List<AuthService.CustomerAccount> customers = AuthService.customers(account.id());
                String query = search.getText() == null ? "" : search.getText().trim().toLowerCase(java.util.Locale.ROOT);
                List<AuthService.CustomerAccount> filtered = customers.stream().filter(c ->
                        (c.name()+" "+c.email()+" "+c.username()+" "+(c.address()==null?"":c.address()))
                                .toLowerCase(java.util.Locale.ROOT).contains(query)).toList();
                if (filtered.isEmpty()) {
                    Label none = caption(customers.isEmpty() ? "No customer accounts are registered yet." : "No customers match your search.");
                    rows.getChildren().add(none);
                }
                for (AuthService.CustomerAccount customer : filtered) {
                    Label name = new Label(customer.name()); name.setStyle("-fx-font-size:16px;-fx-font-weight:bold;-fx-text-fill:-text;");
                    Label identity = new Label(customer.email()+"  ·  @"+customer.username());
                    identity.setStyle("-fx-text-fill:-muted;");
                    Label address = new Label("Address: "+(customer.address()==null||customer.address().isBlank()?"Not provided":customer.address()));
                    address.setWrapText(true); address.setStyle("-fx-text-fill:-text;");
                    Button reset = new Button("Change Password"); reset.setStyle(BTN_PRIMARY); reset.setCursor(Cursor.HAND);
                    reset.setOnAction(e -> changeCustomerPassword(customer));
                    VBox details = new VBox(5, name, identity, address);
                    HBox card = new HBox(14, details, new Region(), reset); card.setAlignment(Pos.CENTER_LEFT);
                    HBox.setHgrow(details, Priority.ALWAYS); HBox.setHgrow(card.getChildren().get(1), Priority.ALWAYS);
                    card.setPadding(new Insets(14)); card.setStyle("-fx-background-color:-alt;-fx-background-radius:12;-fx-border-color:-line;-fx-border-radius:12;");
                    rows.getChildren().add(card);
                }
                feedback.setText("Showing "+filtered.size()+" of "+customers.size()+" customers");
                feedback.setStyle("-fx-text-fill:-muted;");
            } catch (java.sql.SQLException ex) {
                feedback.setText("Could not load customer profiles: "+ex.getMessage());
                feedback.setStyle("-fx-text-fill:#c62828;");
            }
        };
        search.textProperty().addListener((o,a,b)->load.run());
        refresh.setOnAction(e->load.run());
        add(group("Find a customer", search), refresh, feedback, rows);
        load.run();
    }

    private void changeCustomerPassword(AuthService.CustomerAccount customer) {
        PasswordField next = password("At least 6 characters");
        PasswordField confirm = password("Re-enter new password");
        GridPane form = new GridPane(); form.setHgap(10); form.setVgap(10); form.setPadding(new Insets(12));
        form.addRow(0, caption("New password"), next);
        form.addRow(1, caption("Confirm password"), confirm);
        ButtonType save = new ButtonType("Set Password", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = new Dialog<>(); dialog.setTitle("Change customer password");
        dialog.setHeaderText("Set a new password for "+customer.name()+" (@"+customer.username()+")");
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(form);
        Button saveButton = (Button) dialog.getDialogPane().lookupButton(save);
        saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            if (next.getText().length()<6 || !next.getText().equals(confirm.getText())) {
                Ui.alert(Alert.AlertType.WARNING, "Check password", "Both fields must match and contain at least 6 characters.");
                event.consume(); return;
            }
            try {
                AuthService.adminSetCustomerPassword(account.id(), customer.id(), next.getText());
                Ui.alert(Alert.AlertType.INFORMATION, "Password updated", "The customer can now sign in with the new password.");
            } catch (java.sql.SQLException ex) {
                Ui.alert(Alert.AlertType.ERROR, "Password not changed", ex.getMessage()); event.consume();
            }
        });
        dialog.showAndWait();
    }

    private void showSystemConfiguration() {
        if (!isAdmin()) { denied(); return; }
        section("System configuration", "Local application preferences.");
        TextField system = field("System name", "VeloRent");
        ComboBox<String> currency = combo("PHP (₱)", "USD ($)");
        ComboBox<String> zone = combo("Asia/Manila (GMT+8)", "Asia/Shanghai (GMT+8)", "UTC");
        Button save = primary("Save Settings");
        save.setOnAction(e -> Ui.alert(Alert.AlertType.INFORMATION, "Settings", "System settings saved for this session."));
        VBox c = new VBox(7, caption("Currency"), currency); c.setMaxWidth(460);
        VBox z = new VBox(7, caption("Time zone"), zone); z.setMaxWidth(460);
        add(group("System name", system), c, z);
        add(toggleRow("Enable notifications", "Allow system-wide alerts.", true, new CheckBox()),
                toggleRow("Auto backup", "Back up the database automatically.", false, new CheckBox()));
        add(save);
    }

    private void showBackup() {
        if (!isAdmin()) { denied(); return; }
        section("Database backup", "Create a local SQL dump using the XAMPP mysqldump utility.");
        Button backup = primary("Create Backup");
        backup.setOnAction(e -> {
            try {
                File out = new File(System.getProperty("user.home"), "velorent-backup-" + System.currentTimeMillis() + ".sql");
                Process process = new ProcessBuilder("mysqldump", "-h", "localhost", "-u", "root", "velorent", "-r", out.getAbsolutePath()).redirectErrorStream(true).start();
                int code = process.waitFor();
                if (code == 0) Ui.alert(Alert.AlertType.INFORMATION, "Backup created", "Saved to: " + out.getAbsolutePath());
                else Ui.alert(Alert.AlertType.ERROR, "Backup failed", "mysqldump failed. Check XAMPP and PATH configuration.");
            } catch (IOException | InterruptedException ex) {
                Thread.currentThread().interrupt();
                Ui.alert(Alert.AlertType.ERROR, "Backup failed", "Could not run mysqldump. Ensure XAMPP's mysql/bin folder is on PATH.");
            }
        });
        add(backup);
    }

    private void denied() {
        section("Access denied", "This settings section is available to administrators only.");
    }

    // ================= HELP & SUPPORT: chatbot + admin chat =================
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MMM d, h:mm a");

    private void showHelp() {
        if (isAdmin()) {
            section("Help & Support", "Reply to messages from your customers.");
            showAdminChat();
        } else {
            section("Help & Support", "Ask VeloBot for quick answers, or leave a message for an admin. Replies appear here.");
            showUserChat();
        }
    }

    private void stopPoll() { if (poll != null) { poll.stop(); poll = null; } }

    private void startPoll(Runnable tick) {
        stopPoll();
        poll = new Timeline(new KeyFrame(Duration.seconds(3), e -> {
            if (page.getScene() == null || page.getScene().getRoot() != page) { stopPoll(); return; }
            tick.run();
        }));
        poll.setCycleCount(Animation.INDEFINITE);
        poll.play();
    }

    private <T> void bg(Callable<T> work, Consumer<T> ok, Consumer<Exception> fail) {
        Thread t = new Thread(() -> {
            try { T r = work.call(); Platform.runLater(() -> ok.accept(r)); }
            catch (Exception ex) { Platform.runLater(() -> fail.accept(ex)); }
        }, "support-io");
        t.setDaemon(true);
        t.start();
    }

    private void showUserChat() {
        Chat chat = new Chat("user", true);
        chat.open(account.id());
        VBox.setVgrow(chat.root, Priority.ALWAYS);
        content.getChildren().add(chat.root);
        startPoll(chat::refresh);
    }

    private void showAdminChat() {
        Chat chat = new Chat("admin", false);
        VBox threads = new VBox(6);
        ScrollPane threadScroll = new ScrollPane(threads);
        threadScroll.setFitToWidth(true);
        threadScroll.setPrefWidth(250); threadScroll.setMinWidth(250); threadScroll.setMaxWidth(250);
        threadScroll.setStyle("-fx-background:transparent;-fx-background-color:transparent;");
        Label empty = new Label("No conversations yet.");
        empty.setStyle("-fx-text-fill:-muted;" + FONT + "-fx-font-size:14px;-fx-padding:12;");
        threads.getChildren().add(empty);

        String[] signature = {""};
        Runnable loadThreads = () -> bg(presenter::supportThreads, list -> {
            StringBuilder sig = new StringBuilder();
            for (var t : list) sig.append(t.userId()).append(':').append(t.lastMessage()).append(':').append(t.at()).append('|');
            sig.append(chat.userId);
            if (sig.toString().equals(signature[0])) return;
            signature[0] = sig.toString();
            threads.getChildren().clear();
            if (list.isEmpty()) { threads.getChildren().add(empty); return; }
            if (chat.userId < 0) { chat.open(list.get(0).userId(), list.get(0).name()); signature[0] = ""; }
            for (var t : list) threads.getChildren().add(threadRow(t, chat, signature));
        }, ex -> chat.showError());
        loadThreads.run();

        HBox split = new HBox(16, threadScroll, chat.root);
        HBox.setHgrow(chat.root, Priority.ALWAYS);
        VBox.setVgrow(split, Priority.ALWAYS);
        content.getChildren().add(split);
        startPoll(() -> { loadThreads.run(); chat.refresh(); });
    }

    private Node threadRow(AuthService.SupportThread t, Chat chat, String[] signature) {
        boolean selected = t.userId() == chat.userId;
        Label name = new Label(t.name());
        name.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        name.setStyle("-fx-text-fill:-text;");
        String preview = t.lastMessage().length() > 34 ? t.lastMessage().substring(0, 34) + "…" : t.lastMessage();
        Label last = new Label(preview.replace('\n', ' '));
        last.setFont(Font.font("Segoe UI", 12));
        last.setStyle("-fx-text-fill:-muted;");
        Label time = new Label(t.at().format(TIME));
        time.setFont(Font.font("Segoe UI", 11));
        time.setStyle("-fx-text-fill:-muted;");
        VBox box = new VBox(2, name, last, time);
        box.setPadding(new Insets(10, 14, 10, 14));
        box.setCursor(Cursor.HAND);
        box.setStyle(selected
                ? "-fx-background-color:-alt;-fx-background-radius:10;-fx-border-color:#2774ed;-fx-border-radius:10;-fx-border-width:0 0 0 3;"
                : "-fx-background-color:transparent;-fx-background-radius:10;");
        box.setOnMouseClicked(e -> { chat.open(t.userId(), t.name()); signature[0] = ""; });
        return box;
    }

    /** One conversation: message bubbles + input box. */
    private final class Chat {
        final VBox root = new VBox(0);
        private final VBox list = new VBox(10);
        private final ScrollPane scroll = new ScrollPane(list);
        private final TextField input = new TextField();
        private final Label title = new Label("VeloRent Support");
        private final Label status = new Label();
        private final String me;
        private final boolean bot;
        int userId = -1;
        private String lastKey = "";

        Chat(String me, boolean bot) {
            this.me = me; this.bot = bot;

            title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
            title.setStyle("-fx-text-fill:-text;");
            Label online = new Label(bot ? "Chatbot + admin team" : "Customer conversation");
            online.setFont(Font.font("Segoe UI", 12));
            online.setStyle("-fx-text-fill:-muted;");
            StackPane avatar = new StackPane(NavBar.svg(I_HELP, "white", 1.0));
            avatar.setMinSize(40, 40); avatar.setMaxSize(40, 40);
            avatar.setStyle("-fx-background-color:linear-gradient(to bottom right,#1f6feb,#2f86ff);-fx-background-radius:20;");
            HBox head = new HBox(12, avatar, new VBox(1, title, online));
            head.setAlignment(Pos.CENTER_LEFT);
            head.setPadding(new Insets(14, 18, 14, 18));
            head.setStyle("-fx-border-color:transparent transparent -line transparent;-fx-border-width:0 0 1 0;");

            list.setPadding(new Insets(16, 18, 16, 18));
            scroll.setFitToWidth(true);
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scroll.setStyle("-fx-background:transparent;-fx-background-color:transparent;");
            VBox.setVgrow(scroll, Priority.ALWAYS);

            status.setFont(Font.font("Segoe UI", 12));
            status.setStyle("-fx-text-fill:#d93025;");
            status.setManaged(false); status.setVisible(false);
            status.setPadding(new Insets(0, 18, 6, 18));

            input.setPromptText(bot ? "Type your message…" : "Type your reply…");
            input.setStyle(INPUT);
            input.focusedProperty().addListener((o, a, f) -> input.setStyle(f ? INPUT_FOCUS : INPUT));
            input.setDisable(!bot);
            HBox.setHgrow(input, Priority.ALWAYS);
            Button send = new Button("Send");
            send.setGraphic(NavBar.svg(I_SEND, "white", 0.7));
            send.setGraphicTextGap(8);
            send.setCursor(Cursor.HAND);
            send.setStyle(BTN_PRIMARY);
            send.setOnMouseEntered(e -> send.setStyle(BTN_PRIMARY_HOVER));
            send.setOnMouseExited(e -> send.setStyle(BTN_PRIMARY));
            send.setOnAction(e -> send());
            input.setOnAction(e -> send());
            HBox bar = new HBox(10, input, send);
            bar.setAlignment(Pos.CENTER);
            bar.setPadding(new Insets(12, 18, 14, 18));
            bar.setStyle("-fx-border-color:-line transparent transparent transparent;-fx-border-width:1 0 0 0;");

            root.getChildren().addAll(head, scroll, status, bar);
            root.setMinHeight(430);
            root.setPrefHeight(480);
            root.setStyle("-fx-background-color:-card;-fx-background-radius:14;-fx-border-color:-border;-fx-border-radius:14;");
            if (!bot) renderPlaceholder("Select a conversation to reply.");
        }

        void open(int uid) { open(uid, null); }

        void open(int uid, String customerName) {
            userId = uid; lastKey = "";
            input.setDisable(false);
            if (customerName != null) title.setText(customerName);
            refresh();
        }

        void showError() {
            status.setText("Cannot reach the database. Start XAMPP MySQL and try again.");
            status.setManaged(true); status.setVisible(true);
        }

        void refresh() {
            if (userId < 0) return;
            int uid = userId;
            bg(() -> presenter.supportMessages(uid), msgs -> {
                if (uid != userId) return;
                status.setManaged(false); status.setVisible(false);
                render(msgs);
            }, ex -> showError());
        }

        private void send() {
            String text = input.getText() == null ? "" : input.getText().trim();
            if (text.isEmpty() || userId < 0) return;
            input.clear();
            int uid = userId;
            bg(() -> {
                presenter.addSupportMessage(uid, me, text);
                if (bot) presenter.addSupportMessage(uid, "bot", botReply(text));
                return null;
            }, r -> refresh(), ex -> showError());
        }

        private void render(List<AuthService.SupportMessage> msgs) {
            String key = msgs.size() + ":" + (msgs.isEmpty() ? 0 : msgs.get(msgs.size() - 1).id());
            if (key.equals(lastKey)) return;
            lastKey = key;
            list.getChildren().clear();
            if (bot) list.getChildren().add(bubble("bot", "Hi " + account.name() + "! I'm VeloBot. Ask me about renting, returns, payments or your account. " +
                    "If I can't help, an admin will reply to you here.", null));
            if (!bot && msgs.isEmpty()) renderPlaceholder("No messages yet.");
            for (var m : msgs) list.getChildren().add(bubble(m.sender(), m.message(), m.at().format(TIME)));
            Platform.runLater(() -> scroll.setVvalue(1.0));
        }

        private void renderPlaceholder(String text) {
            Label l = new Label(text);
            l.setFont(Font.font("Segoe UI", 14));
            l.setStyle("-fx-text-fill:-muted;");
            list.getChildren().setAll(l);
        }

        private Node bubble(String sender, String text, String time) {
            boolean mine = sender.equals(me);
            String who = switch (sender) {
                case "bot" -> "VeloBot";
                case "admin" -> "Admin";
                default -> mine ? "You" : (title.getText());
            };
            Label author = new Label(who + (time == null ? "" : "  ·  " + time));
            author.setFont(Font.font("Segoe UI", 11));
            author.setStyle("-fx-text-fill:-muted;");
            Label msg = new Label(text);
            msg.setWrapText(true);
            msg.setMaxWidth(380);
            msg.setFont(Font.font("Segoe UI", 14));
            msg.setPadding(new Insets(10, 14, 10, 14));
            msg.setStyle(mine
                    ? "-fx-text-fill:white;-fx-background-color:linear-gradient(to right,#1f6feb,#2f86ff);-fx-background-radius:16 16 4 16;"
                    : "-fx-text-fill:-text;-fx-background-color:-alt;-fx-background-radius:16 16 16 4;-fx-border-color:-line;-fx-border-radius:16 16 16 4;");
            VBox box = new VBox(3, author, msg);
            box.setAlignment(mine ? Pos.TOP_RIGHT : Pos.TOP_LEFT);
            HBox row = new HBox(box);
            row.setAlignment(mine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
            return row;
        }
    }

    private static String botReply(String text) {
        String t = text.toLowerCase();
        if (t.matches("(?s).*\\b(hi|hello|hey)\\b.*")) return "Hello! How can I help you today?";
        if (t.contains("forgot")) return "On the login screen, click \"Forgot Password?\" and enter your email to get a reset link.";
        if (t.contains("password")) return "You can change your password in Settings → Change password.";
        if (t.contains("return") || t.contains("overdue") || t.contains("late"))
            return "Vehicles should be returned by the return date on your rental. Late returns are marked Overdue.";
        if (t.contains("price") || t.contains("rate") || t.contains("cost") || t.contains("pay"))
            return "Rates depend on the vehicle and rental length. An admin can give you an exact quote.";
        if (t.contains("rent") || t.contains("book") || t.contains("reserve"))
            return "To rent a vehicle, open the Rental tab, choose an available vehicle and pick your dates.";
        return "Thanks for your message! I've passed it on to an admin, who will reply here soon.";
    }
}
