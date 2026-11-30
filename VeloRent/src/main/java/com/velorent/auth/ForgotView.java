package com.velorent.auth;

import com.velorent.app.Main;
import com.velorent.shared.Ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class ForgotView {

    public Parent build() {
        StackPane brand = Ui.brandPanel(230, false, "Reset Your Password Get Back on the Road!");

        Ui.IconField email = new Ui.IconField("✉", "Email Address");

        Button send = Ui.primaryButton("✈  Send Reset Link");
        send.setDefaultButton(true);
        send.setOnAction(e -> {
            if (!email.getText().matches("^[\\w.+-]+@[\\w-]+\\.[\\w.-]+$")) {
                Ui.alert(Alert.AlertType.WARNING, "Invalid email", "Please enter a valid email address.");
                return;
            }
            // TODO: trigger your password-reset email here
            Ui.alert(Alert.AlertType.INFORMATION, "Reset link sent",
                    "If " + email.getText() + " is registered, a reset link is on its way.");
        });

        Button back = Ui.outlineButton("←  Back to Login");
        back.setOnAction(e -> Main.showLogin());

        Label info = new Label("ⓘ  Check your email inbox (including Spam folder).");
        info.getStyleClass().add("info-box");
        info.setWrapText(true);
        info.setMaxWidth(Double.MAX_VALUE);

        VBox form = new VBox(16,
                Ui.iconBadge("🔒", false),
                Ui.title("Forgot Password?", 30),
                Ui.subtitle("Enter your email address and we'll send you a reset link."),
                email, send, Ui.orDivider(), back, info);
        form.setAlignment(Pos.TOP_CENTER);
        form.setPadding(new Insets(40, 28, 20, 28));
        form.getStyleClass().add("form-panel");
        HBox.setHgrow(form, Priority.ALWAYS);

        return new HBox(brand, form);
    }
}
