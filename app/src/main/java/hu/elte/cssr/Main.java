package hu.elte.cssr;

import hu.elte.cssr.controller.GameController;
import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application {
    @Override
    public void start(Stage stage) {
        GameController controller = new GameController();
        controller.showMainMenu(stage);
    }

    public static void main(String[] args) {
        launch(args);
    }
}