package hu.elte.cssr.controller;

import hu.elte.cssr.model.City;
import hu.elte.cssr.model.Economy;
import hu.elte.cssr.model.GameMap;
import hu.elte.cssr.model.GameSpeed;
import hu.elte.cssr.model.IndustrialFacility;
import hu.elte.cssr.model.MapSize;
import hu.elte.cssr.model.TimeManager;
import hu.elte.cssr.model.Tile;
import hu.elte.cssr.model.TileType;
import hu.elte.cssr.view.GameView;
import hu.elte.cssr.view.MainMenuView;
import hu.elte.cssr.view.NewGameSetupView;
import javafx.animation.AnimationTimer;
import javafx.stage.Stage;

public class GameController {
    private static final int STARTING_CAPITAL = 50_000;
    private static final int ROAD_BUILD_COST = 5_000;
    private static final int ROAD_DEMOLISH_REFUND = 2_500;
    private static final int STOP_BUILD_COST = 10_000;
    private static final int STOP_DEMOLISH_REFUND = 5_000;

    private GameMap gameMap;
    private Economy economy;
    private TimeManager timeManager;
    private GameView currentGameView;
    private AnimationTimer gameLoop;
    private long lastFrameNanos;


    public void showMainMenu(Stage stage) {
        stopGameLoop();

        MainMenuView view = new MainMenuView(stage, this);
        stage.setScene(view.createScene());
        stage.setTitle("Mini Transport Tycoon");
        stage.show();
    }

    public void showNewGameSetup(Stage stage) {
        MainMenuView unused = null; // keep style simple, no effect
        NewGameSetupView view = new NewGameSetupView(stage, this);
        stage.setScene(view.createScene());
    }

    public void showLoadGame(Stage stage) {
        // TODO: persistence milestone
    }

    public void startNewGame(Stage stage, MapSize size) {
        stopGameLoop();

        this.economy = new Economy(STARTING_CAPITAL);
        gameMap = new GameMap(size.width, size.height);
        GameView view = new GameView(stage, this, gameMap, economy);
        stage.setScene(view.createScene());
        timeManager = new TimeManager();

        currentGameView = new GameView(stage, this, gameMap, economy);
        stage.setScene(currentGameView.createScene());
        stage.setTitle("Mini Transport Tycoon — Playing");
        stage.show();

        refreshGameHud();
        startGameLoop();
    }

    private void startGameLoop() {
        lastFrameNanos = 0L;

        gameLoop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (lastFrameNanos == 0L) {
                    lastFrameNanos = now;
                    return;
                }

                float deltaSeconds = (now - lastFrameNanos) / 1_000_000_000.0f;
                lastFrameNanos = now;

                timeManager.update(deltaSeconds);

                int ticks = timeManager.consumeReadyTicks();
                for (int i = 0; i < ticks; i++) {
                    updateSimulationTick();
                }

                refreshGameHud();
            }
        };

        gameLoop.start();
    }

    private void stopGameLoop() {
        if (gameLoop != null) {
            gameLoop.stop();
            gameLoop = null;
        }
        lastFrameNanos = 0L;
    }

    private void updateSimulationTick() {
        float deltaTime = TimeManager.TICK_DURATION_SECONDS;
        for (City city : gameMap.getCities()) {
            city.update(deltaTime);
        }
        for (IndustrialFacility facility : gameMap.getFacilities()) {
            facility.update(deltaTime);
        }
    }

    private void refreshGameHud() {
        if (currentGameView != null && timeManager != null) {
            currentGameView.updateTopBar(
                    "Capital: $" + String.format("%,.0f", economy.getCapital()),
                    timeManager.getSpeedText(),
                    timeManager.getTimeText()
            );
        }
    }

    public void setPaused() {
        if (timeManager != null) {
            timeManager.pause();
            refreshGameHud();
        }
    }

    public void setNormalSpeed() {
        if (timeManager != null) {
            timeManager.setSpeed(GameSpeed.NORMAL);
            refreshGameHud();
        }
    }

    public void setFastSpeed() {
        if (timeManager != null) {
            timeManager.setSpeed(GameSpeed.FAST);
            refreshGameHud();
        }
    }

    public void setVeryFastSpeed() {
        if (timeManager != null) {
            timeManager.setSpeed(GameSpeed.VERY_FAST);
            refreshGameHud();
        }
    }

    public GameMap getGameMap() {
        return gameMap;
    }

    public TimeManager getTimeManager() {
        return timeManager;
    }

    public float getCapital() {
        return economy.getCapital();
    }

    // Road building with cost management
    public boolean buildRoad(int x, int y) {
        if (!gameMap.canBuildRoad(x, y)) return false;
        if (economy.getCapital() < ROAD_BUILD_COST) return false;

        if (gameMap.buildRoad(x, y)) {
            economy.deductCost(ROAD_BUILD_COST);
            refreshGameHud();
            return true;
        }
        return false;
    }

    // Road demolition with refund
    public boolean demolishRoad(int x, int y) {
        if (!gameMap.canDemolishRoad(x, y)) return false;

        if (gameMap.demolishRoad(x, y)) {
            economy.addIncome(ROAD_DEMOLISH_REFUND);
            refreshGameHud();
            return true;
        }
        return false;
    }

    // Stop placement with cost management
    public boolean placeStop(int x, int y) {
        if (!gameMap.canPlaceStop(x, y)) return false;
        if (economy.getCapital() < STOP_BUILD_COST) return false;

        if (gameMap.placeStop(x, y)) {
            economy.deductCost(STOP_BUILD_COST);
            refreshGameHud();
            return true;
        }
        return false;
    }

    // Stop removal with refund
    public boolean removeStop(int x, int y) {
        if (!gameMap.removeStop(x, y)) return false;
        economy.addIncome(STOP_DEMOLISH_REFUND);
        refreshGameHud();
        return true;
    }

    public boolean canBuildRoad(int x, int y) {
        return economy.getCapital() >= ROAD_BUILD_COST && gameMap.canBuildRoad(x, y);
    }

    public boolean canDemolishRoad(int x, int y) {
        return gameMap.canDemolishRoad(x, y);
    }

    public boolean canPlaceStop(int x, int y) {
        return economy.getCapital() >= STOP_BUILD_COST && gameMap.canPlaceStop(x, y);
    }

    public boolean canRemoveStop(int x, int y) {
        Tile tile = gameMap.getTile(x, y);
        return tile != null && tile.getType() == TileType.ROAD && tile.hasStop();
    }
}