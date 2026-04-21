package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class MainMenuView {

    private final Stage          stage;
    private final GameController controller;
    private final boolean        hasActiveGame;

    public MainMenuView(Stage stage, GameController controller, boolean hasActiveGame) {
        this.stage         = stage;
        this.controller    = controller;
        this.hasActiveGame = hasActiveGame;
    }

    public MainMenuView(Stage stage, GameController controller) {
        this(stage, controller, false);
    }

    public Scene createScene() {
        StackPane root = new StackPane();
        root.setStyle("-fx-background-color: #080c18;");
        root.getChildren().add(buildCard());
        Scene scene = WindowDecorator.decorate(stage, root, "Mini Transport Tycoon", 1280, 720);
        stage.setMaximized(true);
        return scene;
    }

    private VBox buildCard() {
        Label subtitle = new Label("TRANSPORT SIMULATION");
        subtitle.setStyle(
            "-fx-font-size: 11; -fx-font-weight: bold;" +
            "-fx-text-fill: #4e8fff; -fx-letter-spacing: 3;"
        );

        Label title = new Label("Mini Transport Tycoon");
        title.setStyle(
            "-fx-font-size: 28; -fx-font-weight: bold; -fx-text-fill: #f0c040;"
        );

        Region sep = new Region();
        sep.setPrefHeight(1);
        sep.setPrefWidth(300);
        sep.setStyle("-fx-background-color: #2e3a55;");

        VBox buttons = new VBox(10);
        buttons.setAlignment(Pos.CENTER);

        if (hasActiveGame) {
            Button resume = menuBtn("▶  Resume Game", "#0a3a1a", "#27ae60", "#a0ffb0");
            resume.setOnAction(e -> controller.resumeGame(stage));
            buttons.getChildren().add(resume);

            Separator divider = new Separator();
            divider.setStyle("-fx-background-color: #2e3a55;");
            divider.setMaxWidth(280);
            VBox.setMargin(divider, new Insets(2, 0, 2, 0));
            buttons.getChildren().add(divider);
        }

        Button newGame  = menuBtn("＋  New Game",          "#1a2035", "#2e3a55", "#dce4f5");
        Button loadGame = menuBtn("📂  Load Saved Game",   "#1a2035", "#2e3a55", "#dce4f5");
        Button exit     = menuBtn("✕  Exit to Desktop",    "#3a0a0a", "#e05050", "#ffaaaa");

        newGame.setOnAction(e  -> controller.showNewGameSetup(stage));
        loadGame.setOnAction(e -> controller.showLoadGame(stage));
        exit.setOnAction(e     -> stage.close());

        buttons.getChildren().addAll(newGame, loadGame, exit);

        Label footer = new Label("ELTE — CSSR Team — 2025/2026");
        footer.setStyle("-fx-font-size: 10; -fx-text-fill: #3a4a6a;");

        VBox card = new VBox(14, subtitle, title, sep, buttons, footer);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(44, 56, 36, 56));
        card.setMaxWidth(400);
        card.setStyle(
            "-fx-background-color: #111827;" +
            "-fx-border-color: #1e2d4a;" +
            "-fx-border-width: 1;" +
            "-fx-border-radius: 10;" +
            "-fx-background-radius: 10;"
        );
        VBox.setMargin(sep,     new Insets(4, 0, 6, 0));
        VBox.setMargin(footer,  new Insets(16, 0, 0, 0));
        return card;
    }

    private Button menuBtn(String text, String bg, String border, String fg) {
        Button b = new Button(text);
        b.setPrefWidth(280);
        b.setPrefHeight(44);
        b.setStyle(
            "-fx-background-color: " + bg + ";" +
            "-fx-text-fill: " + fg + ";" +
            "-fx-border-color: " + border + ";" +
            "-fx-border-radius: 5;" +
            "-fx-background-radius: 5;" +
            "-fx-border-width: 1;" +
            "-fx-font-size: 13;" +
            "-fx-cursor: hand;" +
            "-fx-alignment: center-left;" +
            "-fx-padding: 0 0 0 18;"
        );
        b.setOnMouseEntered(e -> b.setOpacity(0.80));
        b.setOnMouseExited(e  -> b.setOpacity(1.0));
        return b;
    }
}