package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.stage.Stage;

class TopBarView implements ViewConstants {

    private final GameController controller;
    private final Stage          stage;

    private final Label capitalLabel = new Label("$500,000");
    private final Label speedLabel   = new Label("1×");
    private final Label timeLabel    = new Label("00:00");

    TopBarView(GameController controller, Stage stage) {
        this.controller = controller;
        this.stage      = stage;
    }

    HBox build() {
        HBox capitalBox = statBox("CAPITAL", capitalLabel, C_GOLD);
        HBox speedBox   = statBox("SPEED",   speedLabel,   C_ACCENT);
        HBox timeBox    = statBox("TIME",     timeLabel,    C_TEXT);

        Button pause = ctrlButton("⏸ Pause");
        Button x1    = ctrlButton("1×");
        Button x2    = ctrlButton("2×");
        Button x4    = ctrlButton("4×");
        Button save  = ctrlButton("💾 Save");
        Button load  = ctrlButton("📂 Load");
        Button menu  = ctrlButton("⚙ Menu");

        pause.setOnAction(e -> controller.setPaused());
        x1.setOnAction(e    -> controller.setNormalSpeed());
        x2.setOnAction(e    -> controller.setFastSpeed());
        x4.setOnAction(e    -> controller.setVeryFastSpeed());
        save.setOnAction(e  -> controller.showSaveGame(stage));
        load.setOnAction(e  -> controller.showLoadGame(stage));
        save.setOnAction(e  -> controller.showSaveGame(stage));
        load.setOnAction(e  -> controller.showLoadGame(stage));
        menu.setOnAction(e  -> controller.showMainMenu(stage));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bar = new HBox(10,
            capitalBox, speedBox, timeBox, spacer,
            pause, x1, x2, x4, barSep(), save, load, barSep(), menu
        );
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10, 16, 10, 16));
        bar.setStyle(
            "-fx-background-color: " + C_TOPBAR + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 0 0 1 0;"
        );
        return bar;
    }

    void update(String capitalText, String speedText, String timeText) {
        capitalLabel.setText(capitalText.replace("Capital: ", ""));
        speedLabel.setText(speedText.replace("Speed: ", ""));
        timeLabel.setText(timeText.replace("Time: ", ""));
    }

    private HBox statBox(String header, Label valueLabel, String colour) {
        Label h = new Label(header);
        h.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT_DIM + ";");
        valueLabel.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: " + colour + ";");
        VBox inner = new VBox(1, h, valueLabel);
        inner.setAlignment(Pos.CENTER_LEFT);
        HBox box = new HBox(inner);
        box.setPadding(new Insets(6, 16, 6, 16));
        box.setStyle(
            "-fx-background-color: " + C_PANEL_ITEM + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-radius: 4; -fx-background-radius: 4;"
        );
        return box;
    }

    private Button ctrlButton(String text) {
        Button b = new Button(text);
        b.setStyle(
            "-fx-background-color: " + C_PANEL_ITEM + ";" +
            "-fx-text-fill: " + C_TEXT + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-radius: 3; -fx-background-radius: 3;" +
            "-fx-padding: 7 14; -fx-font-size: 13; -fx-cursor: hand;"
        );
        return b;
    }

    private Label barSep() {
        Label l = new Label("|");
        l.setStyle("-fx-text-fill: " + C_BORDER + "; -fx-padding: 0 4;");
        return l;
    }
}