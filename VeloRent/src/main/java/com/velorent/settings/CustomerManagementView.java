package com.velorent.settings;

import com.velorent.auth.AuthService;
import com.velorent.auth.AuthenticatedUser;
import com.velorent.shared.NavBar;
import com.velorent.shared.ThemeManager;
import com.velorent.shared.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

/** Admin customer directory backed by local MySQL customer profiles. */
public final class CustomerManagementView {
    private final AuthenticatedUser account;
    private final VBox customerRows = new VBox(10);
    private final TextField search = new TextField();
    private final Label status = new Label();

    public CustomerManagementView(AuthenticatedUser account) { this.account = account; }

    public Parent build() {
        BorderPane root = new BorderPane();
        boolean dark = ThemeManager.isDark(account);
        String fg = dark ? "#e8eefb" : "#10294f";
        root.setStyle(ThemeManager.palette(dark));
        root.setTop(NavBar.create(account, "Customers"));
        Label title = new Label("Customers"); title.setStyle("-fx-font-size:30px;-fx-font-weight:bold;-fx-text-fill:"+fg+";");
        Label subtitle = new Label("Customer accounts and profile information stored in MySQL."); subtitle.setStyle("-fx-text-fill:-muted;-fx-font-size:14px;");
        search.setPromptText("Search name, email, username, or address");
        search.setMaxWidth(Double.MAX_VALUE);
        Button refresh = new Button("Refresh"); refresh.setOnAction(e -> load());
        HBox controls = new HBox(10, search, refresh); controls.setAlignment(Pos.CENTER_LEFT); HBox.setHgrow(search, Priority.ALWAYS);
        VBox card = new VBox(12, controls, status, customerRows); card.setPadding(new Insets(18));
        card.setStyle("-fx-background-color:-card;-fx-background-radius:14;");
        VBox content = new VBox(14, title, subtitle, card); content.setPadding(new Insets(24));
        ScrollPane scroll = new ScrollPane(content); scroll.setFitToWidth(true); scroll.setStyle("-fx-background:transparent;-fx-background-color:transparent;");
        root.setCenter(scroll);
        search.textProperty().addListener((o,a,b) -> load());
        if (!"admin".equals(account.role())) {
            customerRows.getChildren().setAll(new Label("Only administrators can manage customer profiles."));
        } else load();
        return root;
    }

    private void load() {
        if (!"admin".equals(account.role())) return;
        customerRows.getChildren().clear();
        try {
            List<AuthService.CustomerAccount> all = AuthService.customers(account.id());
            String q = search.getText()==null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
            List<AuthService.CustomerAccount> found = all.stream().filter(c ->
                    (c.name()+" "+c.email()+" "+c.username()+" "+(c.address()==null?"":c.address())).toLowerCase(Locale.ROOT).contains(q)).toList();
            if (found.isEmpty()) {
                Label empty = new Label(all.isEmpty()?"No customer accounts found in the database.":"No customers match your search.");
                empty.setStyle("-fx-text-fill:-muted;-fx-padding:16;"); customerRows.getChildren().add(empty);
            }
            for (AuthService.CustomerAccount customer : found) customerRows.getChildren().add(customerCard(customer));
            status.setText("Showing "+found.size()+" of "+all.size()+" customers"); status.setStyle("-fx-text-fill:-muted;");
        } catch (SQLException ex) {
            status.setText("Could not load customers: "+ex.getMessage()); status.setStyle("-fx-text-fill:#c62828;");
        }
    }

    private Node customerCard(AuthService.CustomerAccount customer) {
        Label name = new Label(customer.name()); name.setStyle("-fx-text-fill:-text;-fx-font-weight:bold;-fx-font-size:16px;");
        Label email = new Label(customer.email()+"  ·  @"+customer.username()); email.setStyle("-fx-text-fill:-muted;");
        Label address = new Label("Address: "+(customer.address()==null||customer.address().isBlank()?"Not provided":customer.address()));
        address.setWrapText(true); address.setStyle("-fx-text-fill:-text;");
        Button profile = new Button("Profile Details"); profile.setOnAction(e -> showProfile(customer));
        Button password = new Button("Change Password"); password.setStyle("-fx-background-color:#1769e0;-fx-text-fill:white;-fx-font-weight:bold;");
        password.setOnAction(e -> changePassword(customer));
        VBox details = new VBox(5,name,email,address); HBox.setHgrow(details,Priority.ALWAYS);
        HBox row = new HBox(12,details,profile,password); row.setAlignment(Pos.CENTER_LEFT); row.setPadding(new Insets(14));
        row.setStyle("-fx-background-color:-alt;-fx-background-radius:10;-fx-border-color:-line;-fx-border-radius:10;");
        return row;
    }

    private void showProfile(AuthService.CustomerAccount customer) {
        Alert dialog = new Alert(Alert.AlertType.INFORMATION);
        dialog.setTitle("Customer profile"); dialog.setHeaderText(customer.name());
        dialog.setContentText("Name: "+customer.name()+"\nEmail: "+customer.email()+"\nUsername: @"+customer.username()+
                "\nAddress: "+(customer.address()==null||customer.address().isBlank()?"Not provided":customer.address())+"\nRole: "+customer.role());
        dialog.showAndWait();
    }

    private void changePassword(AuthService.CustomerAccount customer) {
        PasswordField next = new PasswordField(); next.setPromptText("At least 6 characters");
        PasswordField confirm = new PasswordField(); confirm.setPromptText("Confirm new password");
        VBox fields = new VBox(9,new Label("New password"),next,new Label("Confirm password"),confirm); fields.setPadding(new Insets(10));
        ButtonType change = new ButtonType("Set Password",ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = new Dialog<>(); dialog.setTitle("Change customer password");
        dialog.setHeaderText("Set a new password for "+customer.name()); dialog.getDialogPane().getButtonTypes().addAll(change,ButtonType.CANCEL);
        dialog.getDialogPane().setContent(fields);
        Button action=(Button)dialog.getDialogPane().lookupButton(change);
        action.addEventFilter(javafx.event.ActionEvent.ACTION,event->{
            if(next.getText().length()<6||!next.getText().equals(confirm.getText())){
                Ui.alert(Alert.AlertType.WARNING,"Check password","Both fields must match and contain at least 6 characters.");event.consume();return;
            }
            try{AuthService.adminSetCustomerPassword(account.id(),customer.id(),next.getText());
                Ui.alert(Alert.AlertType.INFORMATION,"Password updated","The customer can use the new password to sign in.");
            }catch(SQLException ex){Ui.alert(Alert.AlertType.ERROR,"Password not changed",ex.getMessage());event.consume();}
        });
        dialog.showAndWait();
    }
}
