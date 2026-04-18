package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.MapSize;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.stage.Stage;

public class NewGameSetupView {
    private final Stage stage;
    private final GameController controller;

    public NewGameSetupView(Stage stage, GameController controller) {
        this.stage = stage;
        this.controller = controller;
    }

    public Scene createScene() {
        Text title = new Text("New Game");
        title.setFont(Font.font(20));

        Label sizeLabel = new Label("Map Size");
        ToggleGroup sizeGroup = new ToggleGroup();
        RadioButton small  = new RadioButton("Small  (40×25)");
        RadioButton medium = new RadioButton("Medium (80×50)");
        RadioButton large  = new RadioButton("Large  (150×90)");
        small.setToggleGroup(sizeGroup);
        medium.setToggleGroup(sizeGroup);
        large.setToggleGroup(sizeGroup);
        medium.setSelected(true);

        Label capitalLabel = new Label("Starting Capital: $50,000 (fixed)");

        Button start = new Button("Start Game");
        Button back  = new Button("Main Menu");
        start.setPrefWidth(160);
        back.setPrefWidth(160);

        start.setOnAction(e -> {
            MapSize size = small.isSelected() ? MapSize.SMALL
                    : large.isSelected() ? MapSize.LARGE
                    : MapSize.MEDIUM;
            controller.startNewGame(stage, size);
        });
        back.setOnAction(e -> controller.showMainMenu(stage));

        VBox root = new VBox(16, title, sizeLabel, small, medium, large, capitalLabel, start, back);
        root.setAlignment(Pos.CENTER_LEFT);
        root.setStyle("-fx-padding: 40;");
        return WindowDecorator.decorate(stage, root, "Mini Transport Tycoon — New Game", 800, 600);
    }
}