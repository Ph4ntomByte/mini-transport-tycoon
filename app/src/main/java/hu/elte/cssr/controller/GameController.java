package hu.elte.cssr.controller;

import hu.elte.cssr.model.GameMap;
import hu.elte.cssr.model.GameSpeed;
import hu.elte.cssr.model.MapSize;
import hu.elte.cssr.model.TimeManager;
import hu.elte.cssr.model.ToolType;
import hu.elte.cssr.view.GameView;
import hu.elte.cssr.view.MainMenuView;
import hu.elte.cssr.view.NewGameSetupView;
import javafx.animation.AnimationTimer;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.stage.Stage;

public class GameController {
    private static final int STARTING_CAPITAL = 50_000;

    private GameMap gameMap;
    private TimeManager timeManager;
    private GameView currentGameView;
    private AnimationTimer gameLoop;
    private long lastFrameNanos;
    private int capital = STARTING_CAPITAL;

    private ToolType activeTool = ToolType.BUILD_ROAD;

    private final ObservableList<String> activeRoutes =
            FXCollections.observableArrayList();

    private final ObservableList<String> activeVehicles =
            FXCollections.observableArrayList();

    public void showMainMenu(Stage stage) {
        stopGameLoop();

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
        // TODO: persistence milestone
    }

    public void startNewGame(Stage stage, MapSize size) {
        stopGameLoop();

        capital = STARTING_CAPITAL;
        gameMap = new GameMap(size.width, size.height);
        timeManager = new TimeManager();
        activeTool = ToolType.BUILD_ROAD;

        currentGameView = new GameView(stage, this, gameMap);
        stage.setScene(currentGameView.createScene());
        stage.setTitle("Mini Transport Tycoon — Playing");
        stage.show();

        refreshGameHud();
        refreshView();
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
        // Placeholder for future simulation systems:
        // vehicles, economy, city growth, forests, traffic lights, etc.
    }

    private void refreshGameHud() {
        if (currentGameView != null && timeManager != null) {
            currentGameView.updateTopBar(
                    "Capital: $" + String.format("%,d", capital),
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

    public void setActiveTool(ToolType tool) {
        if (tool == null) return;
        activeTool = tool;
        refreshView();
    }

    public ToolType getActiveTool() {
        return activeTool;
    }

    public ObservableList<String> getActiveRoutes() {
        return activeRoutes;
    }

    public ObservableList<String> getActiveVehicles() {
        return activeVehicles;
    }

    public void handleTileClick(int x, int y) {
        if (gameMap == null || currentGameView == null) return;

        boolean changed = false;
        String message;

        switch (activeTool) {
            case BUILD_ROAD -> {
                changed = gameMap.buildRoad(x, y);
                message = changed
                        ? "Built road at (" + x + ", " + y + ")"
                        : "Cannot build road at (" + x + ", " + y + ")";
            }
            case DEMOLISH -> {
                changed = gameMap.demolish(x, y);
                message = changed
                        ? "Demolished tile at (" + x + ", " + y + ")"
                        : "Nothing removable at (" + x + ", " + y + ")";
            }
            case PLACE_STOP -> {
                changed = gameMap.placeStop(x, y);
                message = changed
                        ? "Placed stop at (" + x + ", " + y + ")"
                        : "Stops can only be placed on road tiles";
            }
            case ROUTES -> {
                message = "Route editor not implemented yet";
            }
            case VEHICLES -> {
                message = "Vehicle purchase panel not implemented yet";
            }
            case NONE -> {
                message = "No active tool selected";
            }
            default -> {
                message = "Unknown tool";
            }
        }

        if (changed) {
            currentGameView.redrawMap();
        }

        currentGameView.setStatusMessage(message, x, y);
        currentGameView.updateToolSelection(activeTool);
    }

    public void updateCursor(int x, int y) {
        if (currentGameView != null) {
            currentGameView.setStatusMessage(null, x, y);
        }
    }

    public void refreshView() {
        if (currentGameView != null) {
            currentGameView.updateToolSelection(activeTool);
            currentGameView.redrawMap();
            currentGameView.refreshSidePanel();
        }
    }

    public GameMap getGameMap() {
        return gameMap;
    }

    public TimeManager getTimeManager() {
        return timeManager;
    }

    public int getCapital() {
        return capital;
    }
}