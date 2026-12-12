package com.velorent.auth;

import com.velorent.app.Main;
import com.velorent.shared.Ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class RegisterView {
    private final AuthPresenter presenter = new AuthPresenter();

    public Parent build() {
        StackPane brand = Ui.brandPanel(230, false, "Drive Your Journey with VeloRent!");

        Ui.IconField fullName = new Ui.IconField("👤", "Full Name");
        Ui.IconField email = new Ui.IconField("✉", "Email Address");
        Ui.IconField address = new Ui.IconField("⌂", "Home Address (optional)");
        address.getField().setTextFormatter(new javafx.scene.control.TextFormatter<String>(change -> change.getControlNewText().length() <= 255 ? change : null));
        Ui.IconField username = new Ui.IconField("👤", "Username");
        fullName.getField().setTextFormatter(new javafx.scene.control.TextFormatter<String>(change -> change.getControlNewText().length() <= 15 ? change : null));
        username.getField().setTextFormatter(new javafx.scene.control.TextFormatter<String>(change -> change.getControlNewText().length() <= 15 ? change : null));
        Ui.PasswordInput password = new Ui.PasswordInput("Password");
        Ui.PasswordInput confirm = new Ui.PasswordInput("Confirm Password");

        Button register = Ui.primaryButton("👤+  Register");
        register.setDefaultButton(true);
        register.setOnAction(e -> doRegister(fullName.getText(), email.getText(),
                username.getText(), address.getText(), password.getText(), confirm.getText()));

        Button back = Ui.outlineButton("←  Back to Login");
        back.setOnAction(e -> Main.showLogin());

        VBox form = new VBox(12,
                Ui.iconBadge("👤+", false),
                Ui.title("Create Account", 30),
                Ui.subtitle("Join VeloRent and start renting today!"),
                fullName, email, address, username, password, confirm,
                register, Ui.orDivider(), back);
        form.setAlignment(Pos.TOP_CENTER);
        form.setPadding(new Insets(24, 28, 20, 28));
        form.getStyleClass().add("form-panel");
        HBox.setHgrow(form, Priority.ALWAYS);

        return new HBox(brand, form);
    }

    private void doRegister(String name, String email, String user, String address, String pass, String confirm) {
        if (name.isBlank() || email.isBlank() || user.isBlank() || pass.isBlank()) {
            Ui.alert(Alert.AlertType.WARNING, "Missing information", "Please fill in all fields.");
        } else if (name.trim().length() > 15 || user.trim().length() > 15) {
            Ui.alert(Alert.AlertType.WARNING, "Input too long", "Name and username can be up to 15 characters each.");
        } else if (!email.matches("^[\\w.+-]+@[\\w-]+\\.[\\w.-]+$")) {
            Ui.alert(Alert.AlertType.WARNING, "Invalid email", "Please enter a valid email address.");
        } else if (pass.length() < 6) {
            Ui.alert(Alert.AlertType.WARNING, "Weak password", "Password must be at least 6 characters.");
        } else if (!pass.equals(confirm)) {
            Ui.alert(Alert.AlertType.ERROR, "Passwords don't match", "Please re-enter your password.");
        } else {
            try {
                presenter.register(name.trim(), email.trim(), user.trim(), address.trim(), pass);
                Ui.alert(Alert.AlertType.INFORMATION, "Success", "Account created for " + user + ". You can now sign in.");
                Main.showLogin();
            } catch (java.sql.SQLIntegrityConstraintViolationException ex) {
                Ui.alert(Alert.AlertType.ERROR, "Account already exists", "That email or username is already registered.");
            } catch (java.sql.SQLException ex) {
                Ui.alert(Alert.AlertType.ERROR, "Database unavailable", "Start XAMPP MySQL and import database.sql before registering.");
            }
        }
    }
}
