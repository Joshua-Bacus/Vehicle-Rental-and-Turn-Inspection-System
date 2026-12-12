package com.velorent.rentals;

import com.velorent.app.Main;
import com.velorent.auth.AuthenticatedUser;
import com.velorent.shared.NavBar;
import com.velorent.shared.ThemeManager;
import com.velorent.shared.Ui;
import com.velorent.vehicles.Vehicle;
import com.velorent.vehicles.VehicleRepository;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import java.io.File;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Customer vehicle picker and MySQL-backed rental request page. */
public final class CustomerRentalView {
    private final AuthenticatedUser user;
    private final String bg, card, alt, text, muted, line;
    private final TextField search = new TextField();
    private final DatePicker pickup = new DatePicker(LocalDate.now());
    private final DatePicker returns = new DatePicker(LocalDate.now().plusDays(1));
    private final GridPane vehicleGrid = new GridPane();
    private final VBox requestRows = new VBox(8);
    private final Label selectedName = new Label("Choose a vehicle");
    private final Label selectedPlate = new Label("");
    private final Label dateSummary = new Label();
    private final Label status = new Label();
    private final Label quote = new Label("Price set by admin after review");
    private final Button confirm = new Button("✓   Submit Rental Request");
    private final Button help = new Button("Help me choose");
    private final BorderPane root = new BorderPane();
    private final List<Vehicle> available = new ArrayList<>();
    private Vehicle selected;
    private String vehicleSignature = "", requestSignature = "";

    public CustomerRentalView(AuthenticatedUser user) {
        this.user = user;
        boolean dark = ThemeManager.isDark(user);
        bg = dark ? "#0e1626" : "#edf4ff"; card = dark ? "#17233a" : "#ffffff";
        alt = dark ? "#1d2c48" : "#f5f8fd"; text = dark ? "#e8eefb" : "#10294f";
        muted = dark ? "#9db0cf" : "#62748f"; line = dark ? "#34476b" : "#dce6f3";
    }

    public Parent build() {
        root.setStyle("-fx-background-color:" + bg + ";");
        root.setTop(NavBar.create(user, "Rental"));
        if (user.isPrivileged()) {
            root.setCenter(new StackPane(new Label("Customer rental requests are available to customer accounts.")));
            return root;
        }
        Label title = label("Rent a Vehicle", 29, true);
        Label subtitle = label("Choose a vehicle and your rental dates. The admin will set the price and review your request.", 14, false);
        VBox heading = new VBox(3, title, subtitle);
        heading.setPadding(new Insets(20, 24, 10, 24));

        VBox left = buildVehiclePicker();
        VBox right = buildRentalDetails();
        HBox columns = new HBox(16, left, right);
        HBox.setHgrow(left, Priority.ALWAYS); left.setMaxWidth(Double.MAX_VALUE);
        columns.setPadding(new Insets(8, 24, 24, 24));
        VBox body = new VBox(4, heading, columns, requestsSection());
        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background:transparent;-fx-background-color:transparent;");
        root.setCenter(scroll);

        pickup.valueProperty().addListener((o,a,b) -> updateSummary());
        returns.valueProperty().addListener((o,a,b) -> updateSummary());
        search.textProperty().addListener((o,a,b) -> renderVehicles());
        confirm.setOnAction(e -> submit());
        help.setOnAction(e -> showRentalHelper());
        reload();
        startLivePolling();
        updateSummary();
        return root;
    }

    private VBox buildVehiclePicker() {
        Label section = label("🚘  Available Vehicles", 17, true);
        search.setPromptText("⌕  Search vehicle...");
        search.setStyle(fieldStyle());
        help.setStyle("-fx-background-color:#e7f0ff;-fx-text-fill:#1769e0;-fx-font-weight:bold;-fx-background-radius:8;-fx-padding:9 12;-fx-cursor:hand;");
        HBox top = new HBox(12, section, help, new Region(), search);
        HBox.setHgrow(top.getChildren().get(2), Priority.ALWAYS);
        top.setAlignment(Pos.CENTER_LEFT);
        vehicleGrid.setHgap(12); vehicleGrid.setVgap(12);
        VBox box = new VBox(14, top, vehicleGrid);
        box.setPadding(new Insets(18));
        box.setStyle(panelStyle());
        VBox.setVgrow(vehicleGrid, Priority.ALWAYS);
        return box;
    }

    private VBox buildRentalDetails() {
        Label heading = label("▦  Rental Details", 17, true);
        selectedName.setFont(Font.font("Segoe UI", FontWeight.BOLD, 17)); selectedName.setStyle("-fx-text-fill:"+text+";");
        selectedPlate.setStyle("-fx-text-fill:"+muted+";");
        Label price = label("Rental price", 13, true);
        quote.setStyle("-fx-text-fill:#1769e0;-fx-font-weight:bold;");
        Label pick = label("Pick-up Date", 13, true);
        Label ret = label("Return Date", 13, true);
        pickup.setMaxWidth(Double.MAX_VALUE); returns.setMaxWidth(Double.MAX_VALUE);
        pickup.setStyle(fieldStyle()); returns.setStyle(fieldStyle());
        dateSummary.setWrapText(true);
        dateSummary.setStyle("-fx-background-color:"+(ThemeManager.isDark(user)?"#203653":"#e8f1ff")+";-fx-text-fill:#1769e0;-fx-padding:12;-fx-background-radius:10;");
        status.setWrapText(true); status.setStyle("-fx-text-fill:"+muted+";");
        confirm.setMaxWidth(Double.MAX_VALUE); confirm.setStyle("-fx-background-color:#1769e0;-fx-text-fill:white;-fx-font-weight:bold;-fx-background-radius:9;-fx-padding:13 15;-fx-cursor:hand;");
        VBox box = new VBox(11, heading, selectedName, selectedPlate, price, quote, pick, pickup, ret, returns, dateSummary, status, confirm);
        box.setPadding(new Insets(18)); box.setPrefWidth(340); box.setMinWidth(300); box.setStyle(panelStyle());
        return box;
    }

    private Node requestsSection() {
        Label title = label("My Rental Requests", 18, true);
        Label note = label("Your request will show the admin's price and decision here.", 13, false);
        VBox box = new VBox(10, title, note, requestRows);
        box.setPadding(new Insets(18)); box.setStyle(panelStyle());
        VBox.setMargin(box, new Insets(0,24,24,24));
        return box;
    }

    private void reload() {
        try {
            available.clear();
            for (Vehicle v : VehicleRepository.findAll()) if ("Available".equalsIgnoreCase(v.status())) available.add(v);
            vehicleSignature = VehicleRepository.signature();
            if (selected != null && available.stream().noneMatch(v -> v.id()==selected.id())) selected = null;
            renderVehicles(); renderRequests();
        } catch (SQLException ex) {
            status.setText("Could not connect to the vehicle database. Start MySQL in XAMPP.");
        }
    }

    private void renderVehicles() {
        vehicleGrid.getChildren().clear();
        List<Vehicle> found = available.stream().filter(v -> search.getText()==null || search.getText().isBlank() ||
                (v.name()+" "+v.plate()+" "+v.type()).toLowerCase(Locale.ROOT).contains(search.getText().trim().toLowerCase(Locale.ROOT))).toList();
        int cols = 3;
        for (int i=0;i<found.size();i++) vehicleGrid.add(vehicleCard(found.get(i)), i%cols, i/cols);
        if (found.isEmpty()) {
            Label empty = label(available.isEmpty()?"No vehicles are currently available.":"No vehicles match your search.",14,false);
            vehicleGrid.add(empty,0,0);
        }
        if (selected != null) { selectedName.setText(selected.name()); selectedPlate.setText("Plate: "+selected.plate()+" · "+selected.seatCapacity()+" seats"); }
        else { selectedName.setText("Choose a vehicle"); selectedPlate.setText(""); }
    }

    private Node vehicleCard(Vehicle v) {
        VBox cardBox = new VBox(7);
        ImageView image = vehicleImage(v.imagePath());
        StackPane imagePane = new StackPane(image); imagePane.setMinHeight(105); imagePane.setStyle("-fx-background-color:"+alt+";-fx-background-radius:9;");
        Label name = label(v.name(),15,true); Label plate = label("Plate: "+v.plate(),12,false);
        Label capacity = label(v.seatCapacity()+" seats",12,false);
        VBox vehicleInfo = new VBox(2,plate,capacity);
        Label avail = new Label("● Available"); avail.setStyle("-fx-text-fill:#159455;-fx-background-color:#dff6e9;-fx-background-radius:14;-fx-padding:4 9;-fx-font-weight:bold;");
        HBox foot = new HBox(vehicleInfo, new Region(), avail); HBox.setHgrow(foot.getChildren().get(1),Priority.ALWAYS); foot.setAlignment(Pos.CENTER_LEFT);
        cardBox.getChildren().addAll(imagePane,name,foot); cardBox.setPadding(new Insets(9));
        cardBox.setStyle("-fx-background-color:"+card+";-fx-background-radius:12;-fx-border-color:"+(selected!=null&&selected.id()==v.id()?"#1877ff":line)+";-fx-border-radius:12;-fx-border-width:"+(selected!=null&&selected.id()==v.id()?2:1)+";");
        cardBox.setCursor(javafx.scene.Cursor.HAND);
        cardBox.setOnMouseClicked(e->{selected=v;renderVehicles();updateSummary();});
        return cardBox;
    }

    private ImageView vehicleImage(String path) {
        Image img = null;
        if (path != null) { File f = new File(path); if (f.exists()) { Image candidate=new Image(f.toURI().toString(),220,110,true,true,true); if (!candidate.isError()) img=candidate; } }
        if (img == null) { var url=getClass().getResource("/images/cars.png"); if(url!=null) img=new Image(url.toExternalForm(),220,110,true,true,true); }
        ImageView iv=new ImageView(); if(img!=null) iv.setImage(img); iv.setFitWidth(220);iv.setFitHeight(110);iv.setPreserveRatio(true);return iv;
    }

    private void updateSummary() {
        if (pickup.getValue()==null || returns.getValue()==null) { dateSummary.setText("Choose pickup and return dates."); confirm.setDisable(true); return; }
        long days=ChronoUnit.DAYS.between(pickup.getValue(),returns.getValue());
        dateSummary.setText(days>0?"Rental duration: "+days+" day"+(days==1?"":"s"):"Return date must be after pickup date.");
        confirm.setDisable(selected==null || days<=0 || pickup.getValue().isBefore(LocalDate.now()));
    }

    private void submit() {
        if(selected==null) return;
        try {
            RentalRequestRepository.create(user.id(),user.name(),selected.id(),pickup.getValue(),returns.getValue());
            Ui.alert(Alert.AlertType.INFORMATION,"Request submitted","Your rental request was sent to the admin. The price will appear here after it is reviewed.");
            status.setText("Request sent. The admin will set the price and approve or decline it.");
            renderRequests();
        } catch(SQLException ex) { Ui.alert(Alert.AlertType.ERROR,"Could not submit request",ex.getMessage()); reload(); }
    }

    private void renderRequests() {
        try {
            List<RentalRequestRepository.Request> rows=RentalRequestRepository.mine(user.id());
            requestSignature=RentalRequestRepository.signature();
            requestRows.getChildren().clear();
            if(rows.isEmpty()) { requestRows.getChildren().add(label("No requests yet.",13,false)); return; }
            for(var r:rows) {
                Label detail=label(r.vehicle()+" · "+r.start()+" to "+r.end(),13,false);
                String priceText=r.dailyRate()==null?"Price pending":String.format(Locale.US,"₱%,.2f/day · Total ₱%,.2f",r.dailyRate(),r.total());
                Label p=label(priceText,13,true); Label s=label(r.status(),13,true);
                s.setStyle("-fx-text-fill:"+(r.status().equals("Approved")?"#16834a":r.status().equals("Declined")?"#d93025":"#b06a00")+";");
                HBox row=new HBox(12, new VBox(3,label(r.vehicle(),14,true),detail,p),new Region(),s); HBox.setHgrow(row.getChildren().get(1),Priority.ALWAYS);
                row.setAlignment(Pos.CENTER_LEFT); row.setPadding(new Insets(11)); row.setStyle("-fx-background-color:"+alt+";-fx-background-radius:9;"); requestRows.getChildren().add(row);
            }
        } catch(SQLException ex) { status.setText("Could not load your requests from MySQL."); }
    }


    private void showRentalHelper() {
        if (available.isEmpty()) {
            Ui.alert(Alert.AlertType.INFORMATION,"No vehicles available","There are no available vehicles to match right now.");
            return;
        }
        ComboBox<String> model=new ComboBox<>();
        model.getItems().add("Any model");
        available.stream().map(Vehicle::name).distinct().sorted().forEach(model.getItems()::add);
        model.setValue("Any model");
        ComboBox<Integer> seats=new ComboBox<>();
        available.stream().map(Vehicle::seatCapacity).distinct().sorted().forEach(seats.getItems()::add);
        if (seats.getItems().isEmpty()) seats.getItems().addAll(1,2,3,4,5,6,7,8,9,10,11,12);
        seats.setValue(seats.getItems().stream().filter(n->n>=4).findFirst().orElse(seats.getItems().get(0)));
        seats.setPromptText("Seats needed");
        GridPane form=new GridPane();form.setHgap(12);form.setVgap(10);form.setPadding(new Insets(8));
        form.addRow(0,label("Seats needed",13,true),seats);
        form.addRow(1,label("Preferred model",13,true),model);
        ButtonType find=new ButtonType("Find Vehicle",ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog=new Dialog<>();dialog.setTitle("Help me choose");
        dialog.setHeaderText("Choose the seating capacity and model you need.");
        dialog.getDialogPane().getButtonTypes().addAll(find,ButtonType.CANCEL);
        dialog.getDialogPane().setContent(form);
        if(dialog.showAndWait().filter(b->b==find).isEmpty())return;
        if(seats.getValue()==null||model.getValue()==null){
            Ui.alert(Alert.AlertType.WARNING,"Choose your preferences","Choose a seat count and preferred model.");return;
        }
        String wanted=model.getValue();
        List<Vehicle> matching=available.stream()
                .filter(v->v.seatCapacity()>=seats.getValue())
                .filter(v->"Any model".equals(wanted)||v.name().equalsIgnoreCase(wanted))
                .sorted(java.util.Comparator.comparingInt((Vehicle v)->Math.abs(v.seatCapacity()-seats.getValue()))
                        .thenComparing(Vehicle::name))
                .toList();
        if(matching.isEmpty()){
            Ui.alert(Alert.AlertType.INFORMATION,"No matching vehicle","No available vehicle matches that model and seat capacity. Try a different choice.");return;
        }
        selected=matching.get(0);
        renderVehicles();
        updateSummary();
        status.setText("Found "+selected.name()+" with "+selected.seatCapacity()+" seats. Choose your rental dates to continue.");
        selectedName.requestFocus();
    }
    private void startLivePolling() {
        Timeline poll=new Timeline(new KeyFrame(Duration.seconds(5),e->{
            if(root.getScene()==null||root.getScene().getRoot()!=root) return;
            try { String v=VehicleRepository.signature(); if(!v.equals(vehicleSignature)) reload();
                String r=RentalRequestRepository.signature(); if(!r.equals(requestSignature)) renderRequests();
            } catch(SQLException ignored) { }
        })); poll.setCycleCount(Animation.INDEFINITE);poll.play();
    }

    private Label label(String value,double size,boolean bold) { Label l=new Label(value); l.setWrapText(true); l.setFont(Font.font("Segoe UI",bold?FontWeight.BOLD:FontWeight.NORMAL,size)); l.setStyle("-fx-text-fill:"+(bold?text:muted)+";");return l; }
    private String panelStyle(){return "-fx-background-color:"+card+";-fx-background-radius:14;-fx-border-color:"+line+";-fx-border-radius:14;";}
    private String fieldStyle(){return "-fx-background-color:"+card+";-fx-background-radius:8;-fx-border-color:"+line+";-fx-border-radius:8;-fx-text-fill:"+text+";";}
}
