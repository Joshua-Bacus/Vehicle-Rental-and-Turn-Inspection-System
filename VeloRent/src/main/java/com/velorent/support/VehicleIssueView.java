package com.velorent.support;

import com.velorent.app.Main;
import com.velorent.auth.AuthenticatedUser;
import com.velorent.shared.NavBar;
import com.velorent.shared.ThemeManager;
import com.velorent.shared.Ui;
import com.velorent.vehicles.Vehicle;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;
import java.sql.SQLException;
import java.util.List;

public final class VehicleIssueView {
    private final AuthenticatedUser user;
    private final BorderPane root=new BorderPane();
    private final VBox rows=new VBox(9);
    private final ComboBox<Vehicle> vehicle=new ComboBox<>();
    private final TextArea description=new TextArea();
    private String signature="";

    public VehicleIssueView(AuthenticatedUser user){this.user=user;}

    public Parent build(){
        boolean dark=ThemeManager.isDark(user);
        String bg=dark?"#0e1626":"#edf4ff", card=dark?"#17233a":"#ffffff", text=dark?"#e8eefb":"#10294f", muted=dark?"#9db0cf":"#62748f";
        root.setStyle("-fx-background-color:"+bg+";");
        if(!"admin".equals(user.role())&& !"user".equals(user.role())){
            root.setTop(NavBar.create(user,"Reports"));
            Label denied=new Label("Only admins can review all customer reports.");denied.setStyle("-fx-text-fill:"+text+";-fx-font-size:17px;");
            root.setCenter(new StackPane(denied));return root;
        }
        root.setTop(NavBar.create(user,user.isPrivileged()?"Reports":"Report"));
        Label title=new Label(user.isPrivileged()?"Vehicle Issue Reports":"Report a Vehicle Problem");
        title.setFont(Font.font("Segoe UI",FontWeight.BOLD,28));title.setStyle("-fx-text-fill:"+text+";");
        Label subtitle=new Label(user.isPrivileged()?"Review customer reports and update their status.":"Tell us about a problem with a vehicle on your active rental.");
        subtitle.setStyle("-fx-text-fill:"+muted+";");
        VBox heading=new VBox(4,title,subtitle);heading.setPadding(new Insets(22,26,12,26));
        VBox content=new VBox(15,heading);
        if(!user.isPrivileged()) content.getChildren().add(customerForm(card,text,muted));
        Label listTitle=new Label(user.isPrivileged()?"Incoming reports":"My reports");
        listTitle.setFont(Font.font("Segoe UI",FontWeight.BOLD,18));listTitle.setStyle("-fx-text-fill:"+text+";");
        VBox listCard=new VBox(12,listTitle,rows);listCard.setPadding(new Insets(18));listCard.setStyle("-fx-background-color:"+card+";-fx-background-radius:14;");
        content.getChildren().add(listCard);content.setPadding(new Insets(0,26,26,26));
        ScrollPane scroll=new ScrollPane(content);scroll.setFitToWidth(true);scroll.setStyle("-fx-background:transparent;-fx-background-color:transparent;");
        root.setCenter(scroll);
        load();
        Timeline poll=new Timeline(new KeyFrame(Duration.seconds(5),e->{if(root.getScene()!=null&&root.getScene().getRoot()==root)refreshIfChanged();}));
        poll.setCycleCount(Animation.INDEFINITE);poll.play();
        return root;
    }

    private VBox customerForm(String card,String text,String muted){
        vehicle.setPromptText("Select a rented vehicle");vehicle.setMaxWidth(Double.MAX_VALUE);
        vehicle.setConverter(new javafx.util.StringConverter<>(){
            public String toString(Vehicle v){return v==null?"":v.name()+" · "+v.plate();}
            public Vehicle fromString(String s){return null;}
        });
        description.setPromptText("Describe the issue, when it started, and any warning lights or sounds.");
        description.setWrapText(true);description.setPrefRowCount(4);
        Button submit=new Button("Create Report Ticket");submit.setStyle("-fx-background-color:#1769e0;-fx-text-fill:white;-fx-font-weight:bold;-fx-background-radius:8;-fx-padding:10 18;");
        submit.setOnAction(e->{
            if(vehicle.getValue()==null){Ui.alert(Alert.AlertType.WARNING,"Choose a vehicle","You can report an issue for an active rental.");return;}
            submit.setDisable(true);submit.setText("Creating ticket…");
            try{int ticketId=VehicleIssueRepository.create(user,vehicle.getValue().id(),description.getText());description.clear();
                Ui.alert(Alert.AlertType.INFORMATION,"Ticket created","Your report ticket is VR-"+String.format(java.util.Locale.ROOT,"%06d",ticketId)+". You can follow its status under My reports.");load();}
            catch(SQLException ex){Ui.alert(Alert.AlertType.ERROR,"Could not create ticket",ex.getMessage());}
            finally{submit.setDisable(false);submit.setText("Create Report Ticket");}
        });
        Label label=new Label("Vehicle");label.setStyle("-fx-text-fill:"+text+";-fx-font-weight:bold;");
        Label detail=new Label("Only vehicles in your active approved rentals are listed.");detail.setStyle("-fx-text-fill:"+muted+";");
        VBox form=new VBox(9,label,vehicle,detail,new Label("Problem details"),description,submit);form.setPadding(new Insets(18));form.setStyle("-fx-background-color:"+card+";-fx-background-radius:14;");
        return form;
    }

    private void load(){
        rows.getChildren().clear();
        try{
            if("admin".equals(user.role()))renderReports(VehicleIssueRepository.all(user));
            else{
                vehicle.getItems().setAll(VehicleIssueRepository.myRentedVehicles(user));
                renderReports(VehicleIssueRepository.mine(user));
            }
            signature=VehicleIssueRepository.signature(user);
        }catch(SQLException ex){rows.getChildren().add(new Label("Database unavailable: "+ex.getMessage()));}
    }

    private void renderReports(List<VehicleIssueRepository.Report> reports){
        rows.getChildren().clear();
        if(reports.isEmpty()){
            Label none=new Label("admin".equals(user.role())?"No vehicle issue reports yet.":"No reports submitted yet.");
            none.setStyle("-fx-text-fill:"+(ThemeManager.isDark(user)?"#b9c9e2":"#526782")+";");rows.getChildren().add(none);return;
        }
        boolean dark=ThemeManager.isDark(user);
        String primary=dark?"#e8eefb":"#10294f", secondary=dark?"#b8c8df":"#526782";
        for(var report:reports){
            Label title=new Label("VR-"+String.format(java.util.Locale.ROOT,"%06d",report.id())+" · "+report.vehicle()+" · "+report.plate()+" — "+report.customer());title.setStyle("-fx-text-fill:"+primary+";-fx-font-weight:bold;-fx-font-size:14px;");
            Label body=new Label(report.description());body.setWrapText(true);body.setMaxWidth(Double.MAX_VALUE);body.setStyle("-fx-text-fill:"+primary+";-fx-font-size:13px;");
            Label state=new Label(report.status());state.setStyle("-fx-font-weight:bold;-fx-text-fill:"+(report.status().equals("Resolved")?"#16834a":report.status().equals("Open")?"#b06a00":"#1769e0")+";");
            Label date=new Label("Reported "+report.createdAt());date.setStyle("-fx-text-fill:"+secondary+";-fx-font-size:12px;");
            Button details=new Button("View Details");details.setOnAction(e->showReportDetails(report));
            VBox copy=new VBox(5,title,body,date,state);copy.setMaxWidth(Double.MAX_VALUE);
            HBox row=new HBox(12,copy,new Region(),details);HBox.setHgrow(copy,Priority.ALWAYS);HBox.setHgrow(row.getChildren().get(1),Priority.ALWAYS);row.setPadding(new Insets(14));row.setAlignment(Pos.CENTER_LEFT);row.setStyle("-fx-background-color:"+(dark?"#1d2c48":"#f2f6fc")+";-fx-background-radius:10;");
            if("admin".equals(user.role())&&!report.status().equals("Resolved")){
                Button update=new Button(report.status().equals("Open")?"Mark In Progress":"Resolve");
                update.setOnAction(e->{try{VehicleIssueRepository.updateStatus(user,report.id(),report.status().equals("Open")?"In Progress":"Resolved");load();}catch(SQLException ex){Ui.alert(Alert.AlertType.ERROR,"Could not update report",ex.getMessage());}});
                row.getChildren().add(update);
            }
            rows.getChildren().add(row);
        }
    }

    private void showReportDetails(VehicleIssueRepository.Report report){
        boolean dark=ThemeManager.isDark(user);
        String primary=dark?"#e8eefb":"#10294f",secondary=dark?"#b8c8df":"#526782";
        Label reporter=new Label(report.customer());reporter.setStyle("-fx-text-fill:"+primary+";-fx-font-size:17px;-fx-font-weight:bold;");
        Label contact=new Label("Email: "+valueOr(report.customerEmail(),"Not provided")+"\nUsername: @"+valueOr(report.customerUsername(),"unknown")+"\nAddress: "+valueOr(report.customerAddress(),"Not provided"));
        contact.setStyle("-fx-text-fill:"+secondary+";-fx-font-size:13px;");contact.setWrapText(true);
        Label vehicleDetails=new Label("Vehicle: "+report.vehicle()+"\nPlate: "+report.plate()+"\nStatus: "+report.status()+"\nReported: "+report.createdAt());
        vehicleDetails.setStyle("-fx-text-fill:"+primary+";-fx-font-size:13px;");
        TextArea message=new TextArea(report.description());message.setEditable(false);message.setWrapText(true);message.setPrefRowCount(6);
        message.setStyle("-fx-control-inner-background:"+(dark?"#101b2e":"#ffffff")+";-fx-text-fill:"+primary+";-fx-highlight-fill:#1e7bff;");
        VBox content=new VBox(10,new Label("Reported by"),reporter,contact,new Separator(),vehicleDetails,new Label("Issue details"),message);
        content.setStyle("-fx-background-color:"+(dark?"#17233a":"#ffffff")+";");content.setPadding(new Insets(8));
        Dialog<ButtonType> dialog=new Dialog<>();dialog.setTitle("Vehicle report details");dialog.setHeaderText("Report #"+report.id());
        dialog.getDialogPane().setContent(content);dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setPrefWidth(520);dialog.showAndWait();
    }

    private static String valueOr(String value,String fallback){return value==null||value.isBlank()?fallback:value;}

        private void refreshIfChanged(){try{String now=VehicleIssueRepository.signature(user);if(!now.equals(signature))load();}catch(SQLException ignored){}}
}
