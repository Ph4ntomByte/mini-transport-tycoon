package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.MapSize;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class NewGameSetupView implements ViewConstants {

    private final Stage          stage;
    private final GameController controller;

    public NewGameSetupView(Stage stage, GameController controller) {
        this.stage      = stage;
        this.controller = controller;
    }

    public Scene createScene() {
        StackPane root = new StackPane(buildCard());
        root.setStyle("-fx-background-color: #080c18;");
        stage.setMaximized(true);
        return new Scene(root);
    }

    private VBox buildCard() {
        Label subtitle = new Label("NEW GAME");
        subtitle.setStyle(
            "-fx-font-size: 11; -fx-font-weight: bold;" +
            "-fx-text-fill: #4e8fff; -fx-letter-spacing: 3;"
        );

        Label title = new Label("Game Setup");
        title.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: #f0c040;");

        Region sep = new Region();
        sep.setPrefHeight(1);
        sep.setStyle("-fx-background-color: #2e3a55;");

        // ── Map size ──────────────────────────────────────────────────────────
        Label sizeHead = sectionLabel("MAP SIZE");

        ToggleGroup sizeGroup = new ToggleGroup();
        RadioButton small  = styledRadio("Small   — 35×25 tiles   (quick game)",  sizeGroup);
        RadioButton medium = styledRadio("Medium — 70×45 tiles   (recommended)", sizeGroup);
        RadioButton large  = styledRadio("Large   — 110×70 tiles  (long game)",   sizeGroup);
        medium.setSelected(true);

        VBox sizeBox = new VBox(6, small, medium, large);
        sizeBox.setPadding(new Insets(10, 12, 10, 12));
        sizeBox.setStyle(
            "-fx-background-color: #1a2035;" +
            "-fx-border-color: #2e3a55;" +
            "-fx-border-radius: 5; -fx-background-radius: 5;"
        );

        // ── Capital ───────────────────────────────────────────────────────────
        Label capHead  = sectionLabel("STARTING CAPITAL");
        Label capValue = new Label("$500,000");
        capValue.setStyle("-fx-font-size: 20; -fx-font-weight: bold; -fx-text-fill: #f0c040;");
        Label capNote  = new Label("Fixed — cannot be changed");
        capNote.setStyle("-fx-font-size: 10; -fx-text-fill: #6a7a9a;");
        VBox capBox = new VBox(3, capValue, capNote);
        capBox.setPadding(new Insets(8, 12, 8, 12));
        capBox.setStyle(
            "-fx-background-color: #1a2035;" +
            "-fx-border-color: #2e3a55;" +
            "-fx-border-radius: 5; -fx-background-radius: 5;"
        );

        // ── Buttons ───────────────────────────────────────────────────────────
        Button start = menuBtn("▶  Start Game", "#0a3a1a", "#27ae60", "#a0ffb0");
        Button back  = menuBtn("←  Back",       "#1a2035", "#2e3a55", "#dce4f5");

        start.setOnAction(e -> {
            MapSize size = small.isSelected()  ? MapSize.SMALL
                         : large.isSelected()  ? MapSize.LARGE
                         : MapSize.MEDIUM;
            controller.startNewGame(stage, size);
        });
        back.setOnAction(e -> controller.showMainMenu(stage));

        // ── Card ──────────────────────────────────────────────────────────────
        VBox card = new VBox(12,
            subtitle, title, sep,
            sizeHead, sizeBox,
            capHead,  capBox,
            start, back
        );
        card.setAlignment(Pos.TOP_LEFT);
        card.setPadding(new Insets(40, 52, 36, 52));
        card.setMaxWidth(420);
        card.setStyle(
            "-fx-background-color: #111827;" +
            "-fx-border-color: #1e2d4a;" +
            "-fx-border-width: 1;" +
            "-fx-border-radius: 10;" +
            "-fx-background-radius: 10;"
        );

        VBox.setMargin(sep,      new Insets(2, 0, 4, 0));
        VBox.setMargin(sizeHead, new Insets(4, 0, 2, 0));
        VBox.setMargin(capHead,  new Insets(6, 0, 2, 0));
        VBox.setMargin(start,    new Insets(10, 0, 0, 0));

        return card;
    }

    private Label sectionLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 9; -fx-font-weight: bold; -fx-text-fill: #6a7a9a; -fx-letter-spacing: 1;");
        return l;
    }

    private RadioButton styledRadio(String text, ToggleGroup group) {
        RadioButton rb = new RadioButton(text);
        rb.setToggleGroup(group);
        rb.setStyle("-fx-text-fill: #dce4f5; -fx-font-size: 12;");
        return rb;
    }

    private Button menuBtn(String text, String bg, String border, String fg) {
        Button b = new Button(text);
        b.setPrefWidth(316);
        b.setPrefHeight(42);
        b.setStyle(
            "-fx-background-color: " + bg + ";" +
            "-fx-text-fill: " + fg + ";" +
            "-fx-border-color: " + border + ";" +
            "-fx-border-radius: 5; -fx-background-radius: 5;" +
            "-fx-border-width: 1; -fx-font-size: 13;" +
            "-fx-cursor: hand; -fx-alignment: center-left;" +
            "-fx-padding: 0 0 0 16;"
        );
        b.setOnMouseEntered(e -> b.setOpacity(0.82));
        b.setOnMouseExited(e  -> b.setOpacity(1.0));
        return b;
    }
}