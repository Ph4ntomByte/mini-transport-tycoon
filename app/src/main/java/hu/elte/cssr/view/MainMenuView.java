package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.stage.Stage;

public class MainMenuView {
    private final Stage stage;
    private final GameController controller;

    public MainMenuView(Stage stage, GameController controller) {
        this.stage = stage;
        this.controller = controller;
    }

    public Scene createScene() {
        Text title = new Text("Mini Transport Tycoon");
        title.setFont(Font.font(24));

        Button newGame = new Button("New Game");
        Button loadGame = new Button("Load Saved Game");
        Button exit = new Button("Exit to Desktop");

        for (Button b : new Button[]{newGame, loadGame, exit}) {
            b.setPrefWidth(200);
            b.setPrefHeight(40);
        }

        newGame.setOnAction(e -> controller.showNewGameSetup(stage));
        loadGame.setOnAction(e -> controller.showLoadGame(stage));
        exit.setOnAction(e -> stage.close());

        VBox root = new VBox(20, title, newGame, loadGame, exit);
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-padding: 60;");
        return new Scene(root, 480, 360);
    }
}