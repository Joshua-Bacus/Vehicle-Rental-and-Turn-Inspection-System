package com.velorent.auth;

import com.velorent.app.Main;
import com.velorent.shared.Ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import java.util.prefs.Preferences;

public class LoginView {
    private final AuthPresenter presenter = new AuthPresenter();

    private static final Preferences LOGIN_PREFS = Preferences.userRoot().node("com/velorent/login");

    private static final String PERSON = "M12 12a5 5 0 1 0 0-10 5 5 0 0 0 0 10zm0 2c-4 0-8 2-8 5v3h16v-3c0-3-4-5-8-5z";
    private static final String LOCK = "M18 8h-1V6a5 5 0 0 0-10 0v2H6a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V10a2 2 0 0 0-2-2zM9 6a3 3 0 0 1 6 0v2H9V6z";
    private static final String EYE = "M12 4.5C7 4.5 2.7 7.6 1 12c1.7 4.4 6 7.5 11 7.5s9.3-3.1 11-7.5c-1.7-4.4-6-7.5-11-7.5zM12 17a5 5 0 1 1 0-10 5 5 0 0 1 0 10zm0-8a3 3 0 1 0 0 6 3 3 0 0 0 0-6z";
    private static final String EYE_OFF = "M12 7c2.76 0 5 2.24 5 5 0 .65-.13 1.26-.36 1.83l2.92 2.92c1.51-1.26 2.7-2.89 3.43-4.75-1.73-4.39-6-7.5-11-7.5-1.4 0-2.74.25-3.98.7l2.16 2.16C10.74 7.13 11.35 7 12 7zM2 4.27l2.28 2.28.46.46C3.08 8.3 1.78 10.02 1 12c1.73 4.39 6 7.5 11 7.5 1.55 0 3.03-.3 4.38-.84l.42.42L19.73 22 21 20.73 3.27 3 2 4.27zM7.53 9.8l1.55 1.55c-.05.21-.08.43-.08.65 0 1.66 1.34 3 3 3 .22 0 .44-.03.65-.08l1.55 1.55c-.67.33-1.41.53-2.2.53-2.76 0-5-2.24-5-5 0-.79.2-1.53.53-2.2zm4.31-.78l3.15 3.15.02-.16c0-1.66-1.34-3-3-3l-.17.01z";
    private static final String LOGIN = "M11 7L9.6 8.4l2.6 2.6H2v2h10.2l-2.6 2.6L11 17l5-5-5-5zm9 12h-8v2h8c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2h-8v2h8v14z";
    private static final String PERSON_ADD = "M15 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm-9-2V7H4v3H1v2h3v3h2v-3h3v-2H6zm9 4c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z";
    private static final String SHIELD = "M12 1L3 5v6c0 5.55 3.84 10.74 9 12 5.16-1.26 9-6.45 9-12V5l-9-4zm-2 16l-4-4 1.41-1.41L10 14.17l6.59-6.59L18 9l-8 8z";

    private static final String NAVY = "#0a1a33";

    private static final String FIELD_STYLE =
            "-fx-background-color: transparent; -fx-background-insets: 0; -fx-border-color: transparent;" +
                    "-fx-focus-color: transparent; -fx-faint-focus-color: transparent;" +
                    "-fx-font-size: 16px; -fx-text-fill: #1b2b44; -fx-prompt-text-fill: #7b8da8;";

    public HBox build() {
        StackPane left = Ui.brandPanel(560, true, "Rent. Drive. Go Further.");
        StackPane right = buildRight();
        HBox.setHgrow(right, Priority.ALWAYS);
        return new HBox(left, right);
    }

    // ===================== RIGHT SIDE =====================
    private StackPane buildRight() {
        StackPane right = new StackPane();
        right.setMinSize(0, 0);          // background image must never force the size
        right.setPrefWidth(10);
        right.setStyle("-fx-background-color: linear-gradient(to bottom, #dcebff, #f3f8ff);");
        Ui.clipToBounds(right);

        // soft background: stripes + faded skyline
        var bgUrl = getClass().getResource("/images/login_bg.png");
        if (bgUrl != null) {
            right.getChildren().add(Ui.coverImage(new Image(bgUrl.toExternalForm()), right));
        }

        // ---------- floating card ----------
        Label title = new Label("Welcome Back!");
        title.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, 34));
        title.setTextFill(Color.web(NAVY));

        Label subtitle = new Label("Sign in to continue to VeloRent");
        subtitle.setFont(Font.font("Segoe UI", 16));
        subtitle.setTextFill(Color.web("#2c4a6e"));

        // Username
        TextField user = new TextField();
        user.setPromptText("Username");
        user.setStyle(FIELD_STYLE);
        user.setText(LOGIN_PREFS.get("rememberedUsername", ""));
        HBox userBox = fieldBox(icon(PERSON, "#0b2a55"), user, null);

        // Password (hidden + visible versions, toggled by the eye)
        PasswordField pass = new PasswordField();
        pass.setPromptText("Password");
        pass.setStyle(FIELD_STYLE);
        TextField passVisible = new TextField();
        passVisible.setPromptText("Password");
        passVisible.setStyle(FIELD_STYLE);
        passVisible.textProperty().bindBidirectional(pass.textProperty());
        passVisible.setVisible(false);
        passVisible.setManaged(false);
        StackPane passStack = new StackPane(pass, passVisible);

        SVGPath eyeIcon = icon(EYE_OFF, "#4a6488");   // slashed eye = password hidden
        Button eyeBtn = new Button();
        eyeBtn.setGraphic(eyeIcon);
        eyeBtn.setStyle("-fx-background-color: transparent; -fx-padding: 0;");
        eyeBtn.setCursor(Cursor.HAND);
        eyeBtn.setFocusTraversable(false);
        eyeBtn.setOnAction(e -> {
            boolean show = !passVisible.isVisible();
            passVisible.setVisible(show);
            passVisible.setManaged(show);
            pass.setVisible(!show);
            pass.setManaged(!show);
            eyeIcon.setContent(show ? EYE : EYE_OFF);
        });
        HBox passBox = fieldBox(icon(LOCK, "#0b2a55"), passStack, eyeBtn);

        Label error = new Label();
        error.setTextFill(Color.web("#d93025"));
        error.setManaged(false);
        error.setVisible(false);

        // Remember me + forgot password
        CheckBox remember = new CheckBox("Remember me");
        remember.setSelected(LOGIN_PREFS.getBoolean("rememberMe", false));
        remember.setFont(Font.font("Segoe UI", 14));
        remember.setTextFill(Color.web(NAVY));
        remember.selectedProperty().addListener((obs, wasSelected, selected) -> {
            if (!selected) {
                LOGIN_PREFS.remove("rememberedUsername");
                LOGIN_PREFS.putBoolean("rememberMe", false);
                flushLoginPreferences();
            }
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Hyperlink forgot = new Hyperlink("Forgot Password?");
        forgot.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        forgot.setTextFill(Color.web("#0a6ce0"));
        forgot.setBorder(Border.EMPTY);
        forgot.setPadding(Insets.EMPTY);
        forgot.setOnAction(e -> Main.showForgot());
        HBox rememberRow = new HBox(remember, spacer, forgot);
        rememberRow.setAlignment(Pos.CENTER_LEFT);

        // Login button
        Button login = new Button("Login");
        login.setGraphic(icon(LOGIN, "white"));
        login.setGraphicTextGap(12);
        login.setMaxWidth(Double.MAX_VALUE);
        login.setPrefHeight(54);
        login.setCursor(Cursor.HAND);
        login.setStyle("-fx-background-color: linear-gradient(to right, #0b5ed7, #1b86f0);" +
                "-fx-background-radius: 30; -fx-text-fill: white;" +
                "-fx-font-size: 19px; -fx-font-weight: bold;");
        login.setOnAction(e -> {
            if (user.getText().isBlank() || pass.getText().isBlank()) {
                error.setText("Enter your username/email and password."); error.setVisible(true); error.setManaged(true); return;
            }
            login.setDisable(true);
            try {
                AuthenticatedUser authenticated = presenter.login(user.getText().trim(), pass.getText());
                if (authenticated == null) {
                    error.setText("Invalid username/email or password."); error.setVisible(true); error.setManaged(true);
                } else {
                    if (remember.isSelected()) {
                        LOGIN_PREFS.put("rememberedUsername", user.getText().trim());
                        LOGIN_PREFS.putBoolean("rememberMe", true);
                    } else {
                        LOGIN_PREFS.remove("rememberedUsername");
                        LOGIN_PREFS.putBoolean("rememberMe", false);
                    }
                    flushLoginPreferences();
                    Main.showDashboard(authenticated);
                }
            } catch (java.sql.SQLException ex) {
                error.setText("Cannot connect to local MySQL. Start XAMPP MySQL and import database.sql.");
                error.setVisible(true); error.setManaged(true);
            } finally { login.setDisable(false); }
        });
        pass.setOnAction(e -> login.fire());
        passVisible.setOnAction(e -> login.fire());
        user.setOnAction(e -> login.fire());

        // OR divider
        Region l1 = thinLine(), l2 = thinLine();
        HBox.setHgrow(l1, Priority.ALWAYS);
        HBox.setHgrow(l2, Priority.ALWAYS);
        Label or = new Label("OR");
        or.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        or.setTextFill(Color.web("#2c4a6e"));
        HBox orRow = new HBox(12, l1, or, l2);
        orRow.setAlignment(Pos.CENTER);

        // Create account button
        Button create = new Button("Create an Account");
        create.setGraphic(icon(PERSON_ADD, "#0b3d91"));
        create.setGraphicTextGap(12);
        create.setMaxWidth(Double.MAX_VALUE);
        create.setPrefHeight(52);
        create.setCursor(Cursor.HAND);
        create.setStyle("-fx-background-color: white; -fx-border-color: #0b5ed7;" +
                "-fx-border-width: 1.5; -fx-border-radius: 30; -fx-background-radius: 30;" +
                "-fx-text-fill: #0b3d91; -fx-font-size: 17px; -fx-font-weight: bold;");
        create.setOnAction(e -> Main.showRegister());

        VBox card = new VBox(12, title, subtitle, userBox, passBox, error,
                rememberRow, login, orRow, create);
        card.setAlignment(Pos.TOP_CENTER);
        card.setPadding(new Insets(62, 34, 26, 34));
        card.setStyle("-fx-background-color: rgba(255,255,255,0.96); -fx-background-radius: 26;" +
                "-fx-border-color: #d3e2f6; -fx-border-radius: 26; -fx-border-width: 1;");
        card.setEffect(new DropShadow(32, 0, 10, Color.rgb(11, 94, 215, 0.18)));
        VBox.setMargin(title, new Insets(0, 0, -6, 0));
        VBox.setMargin(subtitle, new Insets(0, 0, 8, 0));

        // round car badge straddling the top edge of the card, with a line on each side
        ImageView badgeImg = new ImageView(new Image(
                getClass().getResource("/images/car_badge.png").toExternalForm()));
        badgeImg.setFitWidth(92);
        badgeImg.setPreserveRatio(true);
        badgeImg.setSmooth(true);
        StackPane badge = new StackPane(badgeImg);
        badge.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        badge.setPadding(new Insets(4));
        badge.setStyle("-fx-background-color: white; -fx-background-radius: 100;");
        badge.setEffect(new DropShadow(14, 0, 4, Color.rgb(11, 94, 215, 0.30)));

        Region lineL = accentLine(true), lineR = accentLine(false);
        HBox.setHgrow(lineL, Priority.ALWAYS);
        HBox.setHgrow(lineR, Priority.ALWAYS);
        HBox badgeRow = new HBox(12, lineL, badge, lineR);
        badgeRow.setAlignment(Pos.CENTER);
        badgeRow.setPadding(new Insets(0, 30, 0, 30));
        badgeRow.setPickOnBounds(false);
        badgeRow.setMaxHeight(Region.USE_PREF_SIZE);   // else StackPane stretches it and it floats mid-card
        badgeRow.setTranslateY(-46);

        StackPane cardWrap = new StackPane(card, badgeRow);
        StackPane.setAlignment(card, Pos.TOP_CENTER);
        StackPane.setAlignment(badgeRow, Pos.TOP_CENTER);
        cardWrap.setMaxWidth(470);
        cardWrap.setMaxHeight(Region.USE_PREF_SIZE);
        StackPane.setMargin(cardWrap, new Insets(56, 36, 56, 36));   // top room for the badge, bottom room for the footer
        StackPane.setAlignment(cardWrap, Pos.CENTER);

        // ---------- footer ----------
        Region fl = footerLine(true), fr = footerLine(false);
        HBox.setHgrow(fl, Priority.ALWAYS);
        HBox.setHgrow(fr, Priority.ALWAYS);
        Label brandLbl = new Label("VeloRent");
        brandLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        brandLbl.setTextFill(Color.web("#0b5ed7"));
        Label bar = new Label("|");
        bar.setTextFill(Color.web("#7b8da8"));
        Label desc = new Label("Vehicle Rental Management");
        desc.setFont(Font.font("Segoe UI", 13));
        desc.setTextFill(Color.web("#2c4a6e"));
        SVGPath shield = icon(SHIELD, "#0b5ed7");
        HBox footer = new HBox(10, fl, shield, brandLbl, bar, desc, fr);
        footer.setAlignment(Pos.CENTER);
        footer.setMaxWidth(560);
        footer.setMaxHeight(Region.USE_PREF_SIZE);     // else it stretches and sits on top of the card
        footer.setPickOnBounds(false);
        StackPane.setAlignment(footer, Pos.BOTTOM_CENTER);
        StackPane.setMargin(footer, new Insets(0, 24, 18, 24));

        right.getChildren().addAll(cardWrap, footer);
        return right;
    }

    // ===================== helpers =====================
    private HBox fieldBox(javafx.scene.Node icon, javafx.scene.Node field, javafx.scene.Node trailing) {
        HBox box = new HBox(14, icon, field);
        HBox.setHgrow(field, Priority.ALWAYS);
        if (trailing != null) box.getChildren().add(trailing);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(0, 18, 0, 20));
        box.setPrefHeight(50);
        box.setMinHeight(50);
        box.setStyle("-fx-background-color: #f4f8fe; -fx-background-radius: 30;" +
                "-fx-border-color: #c3d2e8; -fx-border-radius: 30; -fx-border-width: 1.2;");
        return box;
    }

    private Region thinLine() {
        Region r = new Region();
        r.setMinHeight(1); r.setPrefHeight(1); r.setMaxHeight(1);
        r.setStyle("-fx-background-color: #c3d2e8;");
        return r;
    }

    /** Blue line that fades out toward the card edge. */
    private Region accentLine(boolean left) {
        Region r = new Region();
        r.setMinHeight(2); r.setPrefHeight(2); r.setMaxHeight(2);
        r.setStyle(left
                ? "-fx-background-color: linear-gradient(to right, transparent, #1565c0);"
                : "-fx-background-color: linear-gradient(to right, #1565c0, transparent);");
        return r;
    }

    private Region footerLine(boolean left) {
        Region r = new Region();
        r.setMinHeight(1); r.setPrefHeight(1); r.setMaxHeight(1);
        r.setStyle(left
                ? "-fx-background-color: linear-gradient(to right, transparent, #5b86c4);"
                : "-fx-background-color: linear-gradient(to right, #5b86c4, transparent);");
        return r;
    }

    private SVGPath icon(String path, String color) {
        SVGPath p = new SVGPath();
        p.setContent(path);
        p.setFill(Color.web(color));
        return p;
    }

    private static void flushLoginPreferences() {
        try { LOGIN_PREFS.flush(); }
        catch (java.util.prefs.BackingStoreException ex) {
            System.err.println("Could not save Remember me preference: " + ex.getMessage());
        }
    }
}
