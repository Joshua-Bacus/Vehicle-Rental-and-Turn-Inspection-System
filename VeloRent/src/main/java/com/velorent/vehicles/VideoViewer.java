package com.velorent.vehicles;

import com.velorent.shared.Ui;

import javafx.animation.AnimationTimer;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

/** Plays a vehicle's 360 video on loop. Drag left or right to scrub, click to pause or play. */
final class VideoViewer {

    private static final Path UPLOAD_DIR = Path.of("uploads", "videos");
    private static final long MAX_BYTES = 50L * 1024 * 1024;
    private static final double W = 640, H = 390;
    private static final long SEEK_INTERVAL_NANOS = 60_000_000L;   // about 16 seeks per second while dragging

    private VideoViewer() {}

    static boolean isVideo(String path) {
        if (path == null) return false;
        String p = path.toLowerCase(Locale.ROOT);
        return p.endsWith(".mp4") || p.endsWith(".m4v");
    }

    /** Copies the chosen MP4 into the uploads folder and returns its stored path. */
    static String store(File src) throws IOException {
        if (!isVideo(src.getName())) throw new IOException("Please choose an MP4 video file.");
        if (src.length() > MAX_BYTES) throw new IOException("This video is over 50 MB. Shorten it or lower the quality.");
        Files.createDirectories(UPLOAD_DIR);
        Path target = UPLOAD_DIR.resolve(UUID.randomUUID() + ".mp4");
        Files.copy(src.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
        return target.toString().replace('\\', '/');
    }

    static void show(String videoPath, String vehicleName) {
        Media media;
        try {
            media = new Media(Path.of(videoPath).toUri().toString());
        } catch (RuntimeException ex) {
            Ui.alert(Alert.AlertType.ERROR, "Video unavailable",
                    "This video can't be played. Convert it to MP4 (H.264) and upload it again.");
            return;
        }

        MediaPlayer player = new MediaPlayer(media);
        player.setMute(true);
        player.setAutoPlay(true);
        player.setCycleCount(MediaPlayer.INDEFINITE);

        MediaView view = new MediaView(player);
        view.setPreserveRatio(true);
        view.setFitWidth(W);
        view.setFitHeight(H);

        Label hint = new Label("Drag to scrub · Click to pause or play");
        hint.setStyle("-fx-text-fill:#9aa6b8; -fx-font-size:13px; -fx-padding:10;");
        hint.setMouseTransparent(true);

        StackPane box = new StackPane(view, hint);
        StackPane.setAlignment(hint, Pos.BOTTOM_CENTER);
        box.setPrefSize(W, H);
        box.setStyle("-fx-background-color:#1a1a1a;");

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("VeloRent - 360 Video");
        dialog.setHeaderText(vehicleName + " (drag to scrub)");
        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().setAll(ButtonType.CLOSE);
        dialog.setResizable(true);

        player.setOnError(() -> {
            dialog.close();
            Ui.alert(Alert.AlertType.ERROR, "Video unavailable",
                    player.getError() == null ? "Could not play this video." : player.getError().getMessage());
        });

        double[] pressX = {0};
        double[] startTime = {0};
        double[] target = {0};
        double[] lastSought = {-1};
        boolean[] wasPlaying = {false};
        boolean[] moved = {false};
        boolean[] scrubbing = {false};
        long[] lastSeek = {0};

        // Seeks at a limited rate while dragging, so the video never has to keep up with every mouse move
        AnimationTimer seekTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (scrubbing[0] && now - lastSeek[0] >= SEEK_INTERVAL_NANOS
                        && Math.abs(target[0] - lastSought[0]) > 0.01) {
                    lastSeek[0] = now;
                    lastSought[0] = target[0];
                    player.seek(Duration.seconds(target[0]));
                }
            }
        };
        seekTimer.start();
        dialog.setOnHidden(e -> {
            seekTimer.stop();
            player.dispose();
        });

        box.setOnMousePressed(e -> {
            pressX[0] = e.getSceneX();
            startTime[0] = player.getCurrentTime().toSeconds();
            target[0] = startTime[0];
            wasPlaying[0] = player.getStatus() == MediaPlayer.Status.PLAYING;
            moved[0] = false;
            scrubbing[0] = true;
            player.pause();
        });

        box.setOnMouseDragged(e -> {
            double dx = e.getSceneX() - pressX[0];
            if (Math.abs(dx) > 4) moved[0] = true;
            double length = lengthSeconds(player);
            if (!moved[0] || Double.isNaN(length) || box.getWidth() == 0) return;
            // Dragging across the full width moves through the whole video
            target[0] = clamp(startTime[0] + dx / box.getWidth() * length, 0, length);
        });

        box.setOnMouseReleased(e -> {
            scrubbing[0] = false;
            if (!moved[0]) {
                // A click: if it was playing, the press paused it, so stay paused. Otherwise play.
                if (!wasPlaying[0]) player.play();
                return;
            }
            player.seek(Duration.seconds(target[0]));
            if (wasPlaying[0]) player.play();
        });

        dialog.showAndWait();
    }

    private static double lengthSeconds(MediaPlayer p) {
        Duration d = p.getTotalDuration();
        if (d == null || d.isUnknown() || d.isIndefinite()) return Double.NaN;
        return d.toSeconds();
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
