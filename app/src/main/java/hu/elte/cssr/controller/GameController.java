package hu.elte.cssr.controller;

import hu.elte.cssr.model.*;
import hu.elte.cssr.view.GameView;
import hu.elte.cssr.view.MainMenuView;
import hu.elte.cssr.view.NewGameSetupView;
import javafx.animation.AnimationTimer;
import javafx.stage.Stage;

import java.util.List;

public class GameController {

    // ── Build costs ─────────────────────────────────────────────────────────
    private static final int STARTING_CAPITAL    = 500_000;
    private static final int ROAD_BUILD_COST        = 5_000;
    private static final int ROAD_FOREST_EXTRA_COST = 3_000;
    private static final int ROAD_DEMOLISH_REFUND= 2_500;
    private static final int STOP_BUILD_COST     = 10_000;
    private static final int STOP_DEMOLISH_REFUND= 5_000;
    private static final int GARAGE_BUILD_COST = 25_000;

    // ── Vehicle purchase prices ──────────────────────────────────────────────
    public static final int MINI_BUS_COST    = 15_000;
    public static final int COACH_BUS_COST   = 40_000;
    public static final int SMALL_TRUCK_COST = 12_000;
    public static final int LARGE_TRUCK_COST = 35_000;

    // ── State ────────────────────────────────────────────────────────────────
    private GameMap        gameMap;
    private Economy        economy;
    private TimeManager    timeManager;
    private VehicleManager vehicleManager;
    private GameView       currentGameView;
    private hu.elte.cssr.model.ForestManager forestManager;
    private AnimationTimer gameLoop;
    private long           lastFrameNanos;

    // ── Navigation ───────────────────────────────────────────────────────────
    public boolean hasActiveGame() {
        return currentGameView != null && gameMap != null;
    }

    public void resumeGame(Stage stage) {
        if (!hasActiveGame()) return;
        stage.setScene(currentGameView.createScene());
        stage.setTitle("Mini Transport Tycoon — Playing");
        javafx.geometry.Rectangle2D screen = javafx.stage.Screen.getPrimary().getVisualBounds();
        stage.setX(screen.getMinX()); stage.setY(screen.getMinY());
        stage.setWidth(screen.getWidth()); stage.setHeight(screen.getHeight());
        stage.show();
        startGameLoop();
        refreshGameHud();
    }

    public void showMainMenu(Stage stage) {
        stopGameLoop();
        MainMenuView view = new MainMenuView(stage, this, hasActiveGame());
        stage.setScene(view.createScene());
        stage.setTitle("Mini Transport Tycoon");
        stage.show();
    }

    public void showNewGameSetup(Stage stage) {
        NewGameSetupView view = new NewGameSetupView(stage, this);
        stage.setScene(view.createScene());
    }

    public void showLoadGame(Stage stage) {
        stopGameLoop();
        SaveManager saveManager = new SaveManager();
        List<String> saves = saveManager.listSaveSlots();
        hu.elte.cssr.view.SaveLoadView view = new hu.elte.cssr.view.SaveLoadView(stage, this, saves, false);
        stage.setScene(view.createScene());
    }

    public void showSaveGame(Stage stage) {
        if (!hasActiveGame()) return;
        stopGameLoop();
        SaveManager saveManager = new SaveManager();
        List<String> saves = saveManager.listSaveSlots();
        hu.elte.cssr.view.SaveLoadView view = new hu.elte.cssr.view.SaveLoadView(stage, this, saves, true);
        stage.setScene(view.createScene());
    }

    public void performSave(String saveName) {
        if (!hasActiveGame()) return;
        GameState state = new GameState(gameMap, economy, timeManager, vehicleManager, forestManager);
        SaveManager sm = new SaveManager();
        try {
            sm.saveGame(state, saveName);
            if (currentGameView != null) currentGameView.showToast("Game saved as '" + saveName + "'", true);
        } catch (Exception e) {
            e.printStackTrace();
            if (currentGameView != null) currentGameView.showToast("Failed to save game", false);
        }
    }

    public void performLoad(String saveName, Stage stage) {
        SaveManager sm = new SaveManager();
        try {
            GameState state = sm.loadGame(saveName);
            stopGameLoop();
            this.gameMap = state.gameMap;
            this.economy = state.economy;
            this.timeManager = state.timeManager;
            this.vehicleManager = state.vehicleManager;
            this.forestManager = state.forestManager;
            currentGameView = new GameView(stage, this, gameMap, economy);

            // Re-bind views since we deserialized the model
            stage.setResizable(true);
            javafx.geometry.Rectangle2D screen = javafx.stage.Screen.getPrimary().getVisualBounds();
            stage.setX(screen.getMinX()); stage.setY(screen.getMinY());
            stage.setWidth(screen.getWidth()); stage.setHeight(screen.getHeight());
            stage.setScene(currentGameView.createScene());
            stage.setTitle("Mini Transport Tycoon — Playing");
            stage.show();

            refreshGameHud();
            startGameLoop();
            currentGameView.showToast("Game '" + saveName + "' loaded", true);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void deleteSave(String saveName) {
        new SaveManager().deleteSave(saveName);
    }

    public void startNewGame(Stage stage, MapSize size) {
        stopGameLoop();
        this.economy        = new Economy(STARTING_CAPITAL);
        this.gameMap        = new GameMap(size.width, size.height);
        this.timeManager    = new TimeManager();
        this.vehicleManager = new VehicleManager();
        new hu.elte.cssr.model.WaterGenerator(this.gameMap, size.width * 31L + size.height).generate();
        this.forestManager  = new hu.elte.cssr.model.ForestManager(this.gameMap);

        currentGameView = new GameView(stage, this, gameMap, economy);
        stage.setResizable(true);
        javafx.geometry.Rectangle2D screen = javafx.stage.Screen.getPrimary().getVisualBounds();
        stage.setX(screen.getMinX()); stage.setY(screen.getMinY());
        stage.setWidth(screen.getWidth()); stage.setHeight(screen.getHeight());
        stage.setScene(currentGameView.createScene());
        stage.setTitle("Mini Transport Tycoon — Playing");
        stage.show();

        refreshGameHud();
        startGameLoop();
    }

    // ── Game loop ─────────────────────────────────────────────────────────────
    private void startGameLoop() {
        lastFrameNanos = 0L;
        gameLoop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (lastFrameNanos == 0L) { lastFrameNanos = now; return; }
                float delta = (now - lastFrameNanos) / 1_000_000_000.0f;
                lastFrameNanos = now;
                timeManager.update(delta);
                int ticks = timeManager.consumeReadyTicks();
                for (int i = 0; i < ticks; i++) updateSimulationTick();
                refreshGameHud();
            }
        };
        gameLoop.start();
    }

    private void stopGameLoop() {
        if (gameLoop != null) { gameLoop.stop(); gameLoop = null; }
        lastFrameNanos = 0L;
    }

    private void updateSimulationTick() {
        float dt = TimeManager.TICK_DURATION_SECONDS;
        for (City              c : gameMap.getCities())     c.update(dt);
        for (IndustrialFacility f : gameMap.getFacilities()) f.update(dt);
        if (forestManager  != null) forestManager.update(dt);
        vehicleManager.updateAll(dt, gameMap);
        if (currentGameView != null) {
            currentGameView.redrawMap();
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

    // ── Speed controls ────────────────────────────────────────────────────────
    public void setPaused()       { if (timeManager != null) { timeManager.pause();                    refreshGameHud(); } }
    public void setNormalSpeed()  { if (timeManager != null) { timeManager.setSpeed(GameSpeed.NORMAL);    refreshGameHud(); } }
    public void setFastSpeed()    { if (timeManager != null) { timeManager.setSpeed(GameSpeed.FAST);      refreshGameHud(); } }
    public void setVeryFastSpeed(){ if (timeManager != null) { timeManager.setSpeed(GameSpeed.VERY_FAST); refreshGameHud(); } }

    // ── Road ──────────────────────────────────────────────────────────────────
    public boolean buildRoad(int x, int y) {
        if (!gameMap.canBuildRoad(x, y)) return false;
        Tile t = gameMap.getTile(x, y);
        int cost = ROAD_BUILD_COST;
        if (t != null && t.getType() == hu.elte.cssr.model.TileType.FOREST) cost += ROAD_FOREST_EXTRA_COST;
        if (economy.getCapital() < cost) return false;
        if (gameMap.buildRoad(x, y)) { economy.deductCost(cost); refreshGameHud();
            if (currentGameView != null) currentGameView.showToast("-$" + String.format("%,d", cost), false); return true; }
        return false;
    }

    public boolean demolishRoad(int x, int y) {
        if (!gameMap.canDemolishRoad(x, y)) return false;
        if (gameMap.demolishRoad(x, y)) { economy.addIncome(ROAD_DEMOLISH_REFUND); refreshGameHud();
            if (currentGameView != null) currentGameView.showToast("+$" + String.format("%,d", ROAD_DEMOLISH_REFUND), true); return true; }
        return false;
    }

    // ── Stops ─────────────────────────────────────────────────────────────────
    public boolean placeStop(int x, int y) {
        if (!gameMap.canPlaceStop(x, y)) return false;
        if (economy.getCapital() < STOP_BUILD_COST) return false;
        if (gameMap.placeStop(x, y)) {
            economy.deductCost(STOP_BUILD_COST);
            refreshGameHud();
            if (currentGameView != null) { currentGameView.showToast("-$" + String.format("%,d", STOP_BUILD_COST), false); currentGameView.refreshRightPanel(); }
            return true;
        }
        return false;
    }

    public boolean removeStop(int x, int y) {
        if (!gameMap.removeStop(x, y)) return false;
        economy.addIncome(STOP_DEMOLISH_REFUND);
        refreshGameHud();
        if (currentGameView != null) { currentGameView.showToast("+$" + String.format("%,d", STOP_DEMOLISH_REFUND), true); currentGameView.refreshRightPanel(); }
        return true;
    }

    // ── Bridges ───────────────────────────────────────────────────────────────
    public boolean buildBridge(int x, int y, hu.elte.cssr.model.BridgeType type) {
        if (economy.getCapital() < type.cost) return false;
        if (gameMap.buildBridge(x, y, type)) {
            economy.deductCost(type.cost);
            refreshGameHud();
            if (currentGameView != null) currentGameView.showToast("-$" + String.format("%,d", type.cost) + " " + type.displayName, false);
            return true;
        }
        return false;
    }

    public boolean canBuildBridge(int x, int y, hu.elte.cssr.model.BridgeType type) {
        return economy.getCapital() >= type.cost && gameMap.canBuildBridge(x, y, type);
    }

    // ── Routes ────────────────────────────────────────────────────────────────
    public Route createRoute(List<Stop> stops) {
        Route route = gameMap.createRoute(stops);
        if (route != null && currentGameView != null) currentGameView.refreshRightPanel();
        return route;
    }

    public void deleteRoute(Route route) {
        if (route.getAssignedVehicle() != null) {
            vehicleManager.removeVehicle(route.getAssignedVehicle());
        }
        gameMap.removeRoute(route);
        if (currentGameView != null) currentGameView.refreshRightPanel();
    }

    // ── Vehicles ──────────────────────────────────────────────────────────────
    /**
     * Purchases a vehicle of the given type and assigns it to a route.
     * vehicleType: "MiniBus" | "CoachBus" | "SmallTruck" | "LargeTruck"
     * goodsType: required for truck types, ignored for buses.
     */
    public boolean buyAndAssignVehicle(Route route, String vehicleType, GoodsType goodsType) {
        if (route == null || route.getStops().size() < 2) return false;
        if (route.getAssignedVehicle() != null) return false;

        int cost = switch (vehicleType) {
            case "MiniBus"    -> MINI_BUS_COST;
            case "CoachBus"   -> COACH_BUS_COST;
            case "SmallTruck" -> SMALL_TRUCK_COST;
            case "LargeTruck" -> LARGE_TRUCK_COST;
            default           -> Integer.MAX_VALUE;
        };
        if (economy.getCapital() < cost) return false;

        Vehicle v = switch (vehicleType) {
            case "MiniBus"    -> new MiniBus();
            case "CoachBus"   -> new CoachBus();
            case "SmallTruck" -> new SmallTruck(goodsType != null ? goodsType : GoodsType.IRON_ORE);
            case "LargeTruck" -> new LargeTruck(goodsType != null ? goodsType : GoodsType.IRON_ORE);
            default           -> null;
        };
        if (v == null) return false;

        economy.deductCost(cost);
        if (currentGameView != null) currentGameView.showToast("-$" + String.format("%,d", cost) + " · " + vehicleType, false);

        // Place vehicle at first stop, target second stop
        Stop first  = route.getStops().get(0);
        Stop second = route.getStops().get(1);
        v.setCurrentTile(first.getTile());
        v.setCurrentTargetStop(second);

        vehicleManager.addVehicle(v);
        route.assignVehicle(v);

        refreshGameHud();
        if (currentGameView != null) currentGameView.refreshRightPanel();
        return true;
    }

    public void removeVehicleFromRoute(Route route) {
        Vehicle v = route.getAssignedVehicle();
        if (v != null) {
            vehicleManager.removeVehicle(v);
            route.assignVehicle(null);
            refreshGameHud();
            if (currentGameView != null) currentGameView.refreshRightPanel();
        }
    }

    // ── Garage ────────────────────────────────────────────────────────────── 
    public boolean buildGarage (int x, int y) {
        if (!gameMap.canPlaceGarage(x, y)) return false;
        if (economy.getCapital() < GARAGE_BUILD_COST) return false;

        if (gameMap.placeGarage(x, y)) {
            economy.deductCost(GARAGE_BUILD_COST);
            refreshGameHud();
            return true;
        }
        return false;
    }

    public boolean canBuildGarage(int x, int y) {
    return economy.getCapital() >= GARAGE_BUILD_COST && gameMap.canPlaceGarage(x, y);
    }



    // ── Accessors ─────────────────────────────────────────────────────────────
    public GameMap        getGameMap()        { return gameMap; }
    public VehicleManager getVehicleManager() { return vehicleManager; }
    public TimeManager    getTimeManager()    { return timeManager; }
    public float          getCapital()        { return economy.getCapital(); }

    public boolean canBuildRoad(int x, int y)  { return economy.getCapital() >= ROAD_BUILD_COST  && gameMap.canBuildRoad(x, y); }
    public boolean canDemolishRoad(int x, int y){ return gameMap.canDemolishRoad(x, y); }
    public boolean canPlaceStop(int x, int y)   { return economy.getCapital() >= STOP_BUILD_COST  && gameMap.canPlaceStop(x, y); }
    public boolean canRemoveStop(int x, int y)  {
        Tile tile = gameMap.getTile(x, y);
        return tile != null && tile.getType() == TileType.ROAD && tile.hasStop();
    }
}