package com.velorent.shared;

import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.scene.transform.Scale;

/** Shared UI building blocks. */
public final class Ui {
    private Ui() {}

    /** Left blue branding panel: cars/skyline background, swoosh logo, VeloRent text. */
    public static StackPane brandPanel(double width, boolean large, String tagline) {
        StackPane panel = new StackPane();
        panel.setPrefWidth(width);
        panel.setMinWidth(width);
        panel.setMinHeight(0);   // the big background image must not stretch the panel past the window
        panel.setBackground(new Background(new BackgroundFill(
                new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                        new Stop(0, Color.web("#0b63c9")),
                        new Stop(1, Color.web("#0a3d91"))),
                CornerRadii.EMPTY, Insets.EMPTY)));

        // Keep the background image inside the panel
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(panel.widthProperty());
        clip.heightProperty().bind(panel.heightProperty());
        panel.setClip(clip);

        // Background picture (cars + skyline), anchored at the bottom
        var bgUrl = Ui.class.getResource("/images/cars.png");
        if (bgUrl != null) {
            ImageView bg = coverImage(new Image(bgUrl.toExternalForm()), panel);
            panel.getChildren().add(bg);
        }

        // Swoosh car logo
        VBox box = new VBox(large ? 8 : 6);
        box.setAlignment(Pos.TOP_CENTER);
        box.setPadding(new Insets(large ? 60 : 50, 20, 0, 20));
        box.setPickOnBounds(false);

        var swooshUrl = Ui.class.getResource("/images/logo_car.png");
        if (swooshUrl != null) {
            ImageView swoosh = new ImageView(new Image(swooshUrl.toExternalForm()));
            swoosh.setPreserveRatio(true);
            swoosh.setFitWidth(large ? 480 : 300);
            box.getChildren().add(swoosh);
        }

        double logoSize = large ? 84 : 52;
        Text velo = new Text("Velo");
        velo.setFill(Color.WHITE);
        velo.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, FontPosture.ITALIC, logoSize));
        Text rent = new Text("Rent");
        rent.setFill(Color.web("#0a1a33")); // same navy as the "Welcome Back!" title
        rent.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, FontPosture.ITALIC, logoSize));
        TextFlow logo = new TextFlow(velo, rent);
        logo.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        Label sub = new Label("Vehicle Rental System");
        sub.setTextFill(Color.WHITE);
        sub.setFont(Font.font("Segoe UI", FontWeight.BOLD, FontPosture.ITALIC, large ? 30 : 18));

        Label tag = new Label(tagline);
        tag.setTextFill(Color.WHITE);
        tag.setWrapText(true);
        tag.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        tag.setFont(Font.font("Segoe UI", FontPosture.ITALIC, large ? 24 : 16));

        box.getChildren().addAll(logo, sub, tag);

        // On short windows the text block would run into the cars: scale it down (never below 70%)
        var fitScale = Bindings.createDoubleBinding(
                () -> Math.min(1.0, Math.max(0.7, panel.getHeight() / 820.0)),
                panel.heightProperty());
        Scale fit = new Scale();
        fit.xProperty().bind(fitScale);
        fit.yProperty().bind(fitScale);
        fit.pivotXProperty().bind(box.widthProperty().divide(2));
        fit.setPivotY(0);
        box.getTransforms().add(fit);

        panel.getChildren().add(box);
        return panel;
    }


    /** Image that scales to COVER the container (fills it, crops the overflow), anchored bottom-center. */
    public static ImageView coverImage(Image img, Region container) {
        ImageView iv = new ImageView(img);
        iv.setPreserveRatio(true);
        iv.setSmooth(true);
        iv.fitWidthProperty().bind(Bindings.createDoubleBinding(
                () -> img.getWidth() * Math.max(
                        container.getWidth() / img.getWidth(),
                        container.getHeight() / img.getHeight()),
                container.widthProperty(), container.heightProperty()));
        StackPane.setAlignment(iv, Pos.BOTTOM_CENTER);
        return iv;
    }

    /** Clip a region to its own bounds so oversized children don't spill out. */
    public static void clipToBounds(Region r) {
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(r.widthProperty());
        clip.heightProperty().bind(r.heightProperty());
        r.setClip(clip);
    }

    /** Round blue car icon (image). Use above titles instead of iconBadge if you like. */
    public static Node carBadge(double size) {
        var url = Ui.class.getResource("/images/car_badge.png");
        if (url == null) return iconBadge("🚗", true);
        ImageView iv = new ImageView(new Image(url.toExternalForm()));
        iv.setPreserveRatio(true);
        iv.setFitWidth(size);
        return iv;
    }

    /** Circle icon header. */
    public static Node iconBadge(String symbol, boolean circle) {
        Label l = new Label(symbol);
        l.setStyle("-fx-font-size: 34px; -fx-text-fill: white;");
        StackPane sp = new StackPane(l);
        sp.setPrefSize(76, 76);
        sp.setMaxSize(76, 76);
        sp.setStyle("-fx-background-color: #1565c0; -fx-background-radius: " + (circle ? 38 : 18) + ";");
        return sp;
    }

    public static Label title(String text, int size) {
        Label l = new Label(text);
        l.getStyleClass().add("title");
        l.setStyle("-fx-font-size: " + size + "px;");
        return l;
    }

    public static Label subtitle(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("subtitle");
        l.setWrapText(true);
        l.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        return l;
    }

    public static Button primaryButton(String text) {
        Button b = new Button(text);
        b.getStyleClass().add("btn-primary");
        b.setMaxWidth(Double.MAX_VALUE);
        return b;
    }

    public static Button outlineButton(String text) {
        Button b = new Button(text);
        b.getStyleClass().add("btn-outline");
        b.setMaxWidth(Double.MAX_VALUE);
        return b;
    }

    /** "—— OR ——" divider. */
    public static HBox orDivider() {
        Region l = new Region(), r = new Region();
        l.getStyleClass().add("divider");
        r.getStyleClass().add("divider");
        HBox.setHgrow(l, Priority.ALWAYS);
        HBox.setHgrow(r, Priority.ALWAYS);
        Label or = new Label("OR");
        or.setStyle("-fx-font-weight: bold; -fx-text-fill: #1b2a41;");
        HBox h = new HBox(10, l, or, r);
        h.setAlignment(Pos.CENTER);
        return h;
    }

    public static void alert(Alert.AlertType type, String header, String msg) {
        Alert a = new Alert(type);
        a.setTitle("VeloRent");
        a.setHeaderText(header);
        a.setContentText(msg);
        a.showAndWait();
    }

    // ---------- input widgets ----------

    /** Icon + text field in a rounded box. */
    public static class IconField extends HBox {
        protected final TextField field = new TextField();

        public IconField(String icon, String prompt) {
            Label ic = new Label(icon);
            ic.getStyleClass().add("field-icon");
            field.setPromptText(prompt);
            field.getStyleClass().add("field-input");
            HBox.setHgrow(field, Priority.ALWAYS);
            init(ic, field);
        }

        protected IconField() {}

        protected void init(Node... nodes) {
            getStyleClass().add("field");
            setAlignment(Pos.CENTER_LEFT);
            setSpacing(8);
            getChildren().addAll(nodes);
            focusWithinListener();
        }

        private void focusWithinListener() {
            addEventFilter(javafx.scene.input.MouseEvent.MOUSE_CLICKED, e -> {});
            focusWithinProperty().addListener((o, a, focused) -> {
                if (focused) getStyleClass().add("field-focused");
                else getStyleClass().remove("field-focused");
            });
        }

        public String getText() { return field.getText(); }
        public TextField getField() { return field; }
    }

    /** Icon + password field with show/hide toggle. */
    public static class PasswordInput extends IconField {
        private final PasswordField pw = new PasswordField();
        private final TextField visible = new TextField();

        public PasswordInput(String prompt) {
            super();
            Label ic = new Label("🔒");
            ic.getStyleClass().add("field-icon");

            pw.setPromptText(prompt);
            visible.setPromptText(prompt);
            pw.getStyleClass().add("field-input");
            visible.getStyleClass().add("field-input");
            visible.textProperty().bindBidirectional(pw.textProperty());
            visible.setVisible(false);
            visible.setManaged(false);

            StackPane inputs = new StackPane(pw, visible);
            HBox.setHgrow(inputs, Priority.ALWAYS);

            Button eye = new Button("🙈");
            eye.getStyleClass().add("eye-btn");
            eye.setFocusTraversable(false);
            eye.setOnAction(e -> {
                boolean show = !visible.isVisible();
                visible.setVisible(show);
                visible.setManaged(show);
                pw.setVisible(!show);
                pw.setManaged(!show);
                eye.setText(show ? "👁" : "🙈");
            });
            init(ic, inputs, eye);
        }

        @Override public String getText() { return pw.getText(); }
    }
}
