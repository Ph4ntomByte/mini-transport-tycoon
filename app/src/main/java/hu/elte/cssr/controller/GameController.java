package hu.elte.cssr.controller;

import hu.elte.cssr.model.GameMap;
import hu.elte.cssr.model.MapSize;
import hu.elte.cssr.model.Route;
import hu.elte.cssr.model.Stop;
import hu.elte.cssr.model.Tile;
import hu.elte.cssr.model.Vehicle;
import hu.elte.cssr.model.VehicleManager;
import hu.elte.cssr.view.GameView;
import hu.elte.cssr.view.MainMenuView;
import hu.elte.cssr.view.NewGameSetupView;
import javafx.animation.AnimationTimer;
import javafx.stage.Stage;

import java.util.List;

public class GameController {
    private GameMap gameMap;
    private VehicleManager vehicleManager;
    private AnimationTimer gameLoop;
    private boolean paused;
    private float speedMultiplier = 1.0f;
    private GameView currentGameView;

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
        // TODO: Issue #8 — persistence
    }

    public void startNewGame(Stage stage, MapSize size) {
        gameMap = new GameMap(size.width, size.height);
        vehicleManager = new VehicleManager();
        paused = false;
        speedMultiplier = 1.0f;
        GameView view = new GameView(stage, this, gameMap);
        currentGameView = view;
        stage.setScene(view.createScene());
        stage.setTitle("Mini Transport Tycoon — Playing");
        startGameLoop();
    }

    private void startGameLoop() {
        stopGameLoop();
        gameLoop = new AnimationTimer() {
            private long lastTime = 0;

            @Override
            public void handle(long now) {
                if (lastTime == 0) { lastTime = now; return; }
                if (paused) { lastTime = now; return; }
                float delta = (now - lastTime) / 1_000_000_000.0f;
                lastTime = now;
                delta *= speedMultiplier;
                vehicleManager.updateAll(delta, gameMap);
                if (currentGameView != null) { currentGameView.redraw(); }
            }
        };
        gameLoop.start();
    }

    private void stopGameLoop() {
        if (gameLoop != null) { gameLoop.stop(); gameLoop = null; }
    }

    public void setPaused(boolean paused) { this.paused = paused; }
    public boolean isPaused() { return paused; }
    public void setSpeedMultiplier(float multiplier) { this.speedMultiplier = multiplier; }
    public float getSpeedMultiplier() { return speedMultiplier; }

    public Route createRoute(List<Stop> stops) {
        return gameMap.createRoute(stops);
    }

    public void assignVehicleToRoute(Vehicle vehicle, Route route) {
        if (vehicle == null || route == null) return;
        if (route.getStops().isEmpty()) return;
        route.assignVehicle(vehicle);
        Stop firstStop = route.getStops().get(0);
        vehicle.setCurrentTile(firstStop.getTile());
        Stop secondStop = route.getNextStop(firstStop);
        vehicle.setCurrentTargetStop(secondStop);
        List<Tile> path = gameMap.findPath(firstStop.getTile(), secondStop.getTile());
        if (path != null) { vehicle.setPath(path); }
        vehicleManager.addVehicle(vehicle);
    }

    public GameMap getGameMap() { return gameMap; }
    public VehicleManager getVehicleManager() { return vehicleManager; }
}