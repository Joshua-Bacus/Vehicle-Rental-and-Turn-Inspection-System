package com.velorent.dashboard;

import com.velorent.auth.AuthenticatedUser;
import com.velorent.shared.NavBar;
import com.velorent.shared.ThemeManager;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Full live list of the database events recorded today. */
public final class DashboardActivityView {
    private final AuthenticatedUser account;
    private final VBox rows = new VBox(9);
    private final TextField search = new TextField();
    private final Label status = new Label();
    private String signature = "";
    private Timeline poll;

    public DashboardActivityView(AuthenticatedUser account) { this.account=account; }

    public Parent build() {
        BorderPane root=new BorderPane();root.setStyle(ThemeManager.palette(ThemeManager.isDark(account)));
        root.setTop(NavBar.create(account,"Dashboard"));
        Label title=new Label("Today's Activity");title.setFont(Font.font("Segoe UI",FontWeight.BOLD,28));title.setStyle("-fx-text-fill:-text;");
        Label date=new Label(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.ENGLISH)));
        date.setStyle("-fx-text-fill:-muted;");
        search.setPromptText("Search today's activity");HBox.setHgrow(search,Priority.ALWAYS);
        Button refresh=new Button("Refresh");refresh.setOnAction(e->load());
        HBox tools=new HBox(10,search,refresh);tools.setAlignment(Pos.CENTER_LEFT);
        VBox card=new VBox(12,tools,status,rows);card.setPadding(new Insets(18));card.setStyle("-fx-background-color:-card;-fx-background-radius:14;");
        VBox content=new VBox(10,title,date,card);content.setPadding(new Insets(24));
        ScrollPane scroll=new ScrollPane(content);scroll.setFitToWidth(true);scroll.setStyle("-fx-background:transparent;-fx-background-color:transparent;");root.setCenter(scroll);
        if(!account.isPrivileged()){
            rows.getChildren().setAll(new Label("Administrator access is required."));
        } else {
            search.textProperty().addListener((o,a,b)->load());load();startPolling(root);
        }
        return root;
    }

    private void load() {
        rows.getChildren().clear();
        try {
            List<ActivityRepository.Event> all=ActivityRepository.today(account);signature=all.toString();
            String q=search.getText()==null?"":search.getText().trim().toLowerCase(Locale.ROOT);
            List<ActivityRepository.Event> found=all.stream().filter(e->(e.title()+" "+e.detail()).toLowerCase(Locale.ROOT).contains(q)).toList();
            if(found.isEmpty()){
                Label empty=new Label(all.isEmpty()?"No activity has been recorded today yet.":"No activity matches your search.");
                empty.setStyle("-fx-text-fill:-muted;-fx-padding:16;");rows.getChildren().add(empty);
            }
            for(ActivityRepository.Event event:found) rows.getChildren().add(eventRow(event));
            status.setText("Showing "+found.size()+" of "+all.size()+" events today");status.setStyle("-fx-text-fill:-muted;");
        } catch(SQLException ex) {
            Label error=new Label("Today's activity could not be loaded from MySQL: "+ex.getMessage());
            error.setWrapText(true);error.setStyle("-fx-text-fill:#c62828;");rows.getChildren().setAll(error);status.setText("Database unavailable");
        }
    }

    private Node eventRow(ActivityRepository.Event event) {
        boolean dark=ThemeManager.isDark(account);
        Label title=new Label(event.title());title.setFont(Font.font("Segoe UI",FontWeight.BOLD,15));title.setStyle("-fx-text-fill:"+(dark?"#e8eefb":"#10294f")+";");
        Label detail=new Label(event.detail());detail.setWrapText(true);detail.setStyle("-fx-text-fill:"+(dark?"#b8c8df":"#526782")+";");
        Label time=new Label(event.at().format(DateTimeFormatter.ofPattern("h:mm a")));time.setStyle("-fx-text-fill:#1769e0;-fx-font-weight:bold;");
        VBox text=new VBox(4,title,detail);HBox.setHgrow(text,Priority.ALWAYS);
        HBox row=new HBox(14,text,time);row.setAlignment(Pos.CENTER_LEFT);row.setPadding(new Insets(13));
        row.setStyle("-fx-background-color:"+(dark?"#1d2c48":"#f2f6fc")+";-fx-background-radius:10;");return row;
    }

    private void startPolling(BorderPane root) {
        poll=new Timeline(new KeyFrame(Duration.seconds(5),e->{
            if(root.getScene()==null||root.getScene().getRoot()!=root){poll.stop();return;}
            try{String current=ActivityRepository.signature(account);if(!current.equals(signature))load();}
            catch(SQLException ex){status.setText("Database unavailable");}
        }));poll.setCycleCount(Animation.INDEFINITE);poll.play();
    }
}
