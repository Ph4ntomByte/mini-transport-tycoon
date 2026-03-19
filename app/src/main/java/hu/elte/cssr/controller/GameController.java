package hu.elte.cssr.controller;

import hu.elte.cssr.model.Economy;
import hu.elte.cssr.model.GameMap;
import hu.elte.cssr.model.MapSize;
import hu.elte.cssr.view.GameView;
import hu.elte.cssr.view.MainMenuView;
import hu.elte.cssr.view.NewGameSetupView;
import javafx.stage.Stage;

public class GameController {
    private GameMap gameMap;
    private Economy economy;

    public void showMainMenu(Stage stage) {
        MainMenuView view = new MainMenuView(stage, this);
        stage.setScene(view.createScene());
        stage.setTitle("Mini Transport Tycoon");
        stage.show();
    }

    public void showNewGameSetup(Stage stage) {
        NewGameSetupView view = new NewGameSetupView(stage, this);
        stage.setScene(view.createScene());
    }

    public void showLoadGame(Stage stage) {
        // TODO: Issue #8 — persistence
    }

    public void startNewGame(Stage stage, MapSize size) {
        gameMap = new GameMap(size.width, size.height);
        economy = new Economy();
        GameView view = new GameView(stage, this, gameMap, economy);
        stage.setScene(view.createScene());
        stage.setTitle("Mini Transport Tycoon — Playing");
    }

    public GameMap getGameMap() { return gameMap; }


    public Economy getEconomy() { return economy; }
}