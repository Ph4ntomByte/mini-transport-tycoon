package hu.elte.cssr.controller;

import hu.elte.cssr.model.*;
import hu.elte.cssr.view.GameView;
import hu.elte.cssr.view.MainMenuView;
import hu.elte.cssr.view.NewGameSetupView;
import javafx.animation.AnimationTimer;
import javafx.stage.Stage;

import java.util.List;

public class GameController {

    // ── Build costs ───────────────────────────────────────────────────────────
    private static final int STARTING_CAPITAL        = 500_000;
    private static final int ROAD_BUILD_COST         =   5_000;
    private static final int ROAD_FOREST_EXTRA_COST  =   3_000;
    private static final int ROAD_DEMOLISH_REFUND    =   2_500;
    private static final int STOP_BUILD_COST         =  10_000;
    private static final int STOP_DEMOLISH_REFUND    =   5_000;
    private static final int GARAGE_BUILD_COST       =  25_000;
    private static final int TRAFFIC_LIGHT_COST      =   8_000;
    private static final int TRAFFIC_LIGHT_REFUND    =   4_000;

    // ── Vehicle purchase prices ───────────────────────────────────────────────
    public static final int MINI_BUS_COST    = 15_000;
    public static final int COACH_BUS_COST   = 40_000;
    public static final int SMALL_TRUCK_COST = 12_000;
    public static final int LARGE_TRUCK_COST = 35_000;

    // ── State ─────────────────────────────────────────────────────────────────
    private GameMap        gameMap;
    private Economy        economy;
    private TimeManager    timeManager;
    private VehicleManager vehicleManager;
    private GameView       currentGameView;
    private ForestManager  forestManager;
    private AnimationTimer gameLoop;
    private long           lastFrameNanos;
    private boolean        bankruptcyShown = false;
    private long           lastToastTimeMs = 0;
    private static final long TOAST_INTERVAL_MS = 800;
    private int            pendingIncomeAmt = 0;
    private String         pendingIncomeLabel = "";

    // ── Navigation ────────────────────────────────────────────────────────────

    public boolean hasActiveGame() {
        return currentGameView != null && gameMap != null;
    }

    public void resumeGame(Stage stage) {
        if (!hasActiveGame()) return;

        stage.hide();
        stage.setScene(currentGameView.createScene());
        stage.setTitle("Mini Transport Tycoon — Playing");
        stage.setMaximized(true);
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
        javafx.geometry.Rectangle2D screen = javafx.stage.Screen.getPrimary().getVisualBounds();
        stage.setX(screen.getMinX());
        stage.setY(screen.getMinY());
        stage.setWidth(screen.getWidth());
        stage.setHeight(screen.getHeight());
        stage.setScene(view.createScene());
        stage.show();
    }

    public void showLoadGame(Stage stage) {
        stopGameLoop();
        SaveManager saveManager = new SaveManager();
        List<String> saves = saveManager.listSaveSlots();
        hu.elte.cssr.view.SaveLoadView view =
                new hu.elte.cssr.view.SaveLoadView(stage, this, saves, false);
        stage.setScene(view.createScene());
    }

    public void showSaveGame(Stage stage) {
        if (!hasActiveGame()) return;

        stopGameLoop();
        SaveManager saveManager = new SaveManager();
        List<String> saves = saveManager.listSaveSlots();
        hu.elte.cssr.view.SaveLoadView view =
                new hu.elte.cssr.view.SaveLoadView(stage, this, saves, true);
        stage.setScene(view.createScene());
    }

    public void performSave(String saveName) {
        if (!hasActiveGame()) return;

        GameState state = new GameState(gameMap, economy, timeManager, vehicleManager, forestManager);
        SaveManager sm = new SaveManager();

        try {
            sm.saveGame(state, saveName);
            if (currentGameView != null) {
                currentGameView.showToast("Game saved as '" + saveName + "'", true);
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (currentGameView != null) {
                currentGameView.showToast("Failed to save game", false);
            }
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

            stage.setResizable(true);
            javafx.geometry.Rectangle2D screen = javafx.stage.Screen.getPrimary().getVisualBounds();
            stage.setX(screen.getMinX());
            stage.setY(screen.getMinY());
            stage.setWidth(screen.getWidth());
            stage.setHeight(screen.getHeight());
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

        this.bankruptcyShown = false;
        this.economy         = new Economy(STARTING_CAPITAL);
        this.gameMap         = new GameMap(size.width, size.height);
        this.timeManager     = new TimeManager();
        this.vehicleManager  = new VehicleManager();
        this.vehicleManager.setToastCallback((msg, income) -> {
            if (currentGameView != null) currentGameView.showToast(msg, income);
        });

        new WaterGenerator(this.gameMap, size.width * 31L + size.height).generate();
        this.forestManager = new ForestManager(this.gameMap);

        currentGameView = new GameView(stage, this, gameMap, economy);

        stage.hide();
        stage.setResizable(true);
        stage.setScene(currentGameView.createScene());
        stage.setTitle("Mini Transport Tycoon — Playing");
        stage.setMaximized(true);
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
                if (lastFrameNanos == 0L) {
                    lastFrameNanos = now;
                    return;
                }

                float delta = (now - lastFrameNanos) / 1_000_000_000.0f;
                lastFrameNanos = now;

                timeManager.update(delta);
                int ticks = timeManager.consumeReadyTicks();
                int maxTicksPerFrame = 10;

                for (int i = 0; i < Math.min(ticks, maxTicksPerFrame); i++) {
                    updateSimulationTick();
                }

                if (currentGameView != null) {
                    currentGameView.redrawMap();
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
        float dt = TimeManager.TICK_DURATION_SECONDS;

        for (City c : gameMap.getCities()) {
            c.update(dt, gameMap);
        }

        for (IndustrialFacility f : gameMap.getFacilities()) {
            f.update(dt);
        }

        if (forestManager != null) {
            forestManager.update(dt);
        }

        gameMap.updateTrafficLights(dt);
        vehicleManager.updateAll(dt, gameMap);

        processGoodsTransfers();
        deductMaintenanceCosts(dt);
        checkBankruptcy();
    }

    // ── Maintenance ───────────────────────────────────────────────────────────

    private void deductMaintenanceCosts(float dt) {
        for (Vehicle v : vehicleManager.getVehicles()) {
            economy.deductCost(v.getMaintenanceCost() * dt / 60f);
        }
    }

    // ── Bankruptcy ────────────────────────────────────────────────────────────

    private void checkBankruptcy() {
        if (bankruptcyShown || economy.getCapital() >= 0) return;

        bankruptcyShown = true;
        stopGameLoop();

        if (currentGameView != null) {
            currentGameView.showToast("BANKRUPT — Game Over!", false);
        }

        javafx.application.Platform.runLater(() -> {
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.WARNING
            );
            alert.setTitle("Bankrupt");
            alert.setHeaderText("You have gone bankrupt!");
            alert.setContentText("Your capital fell below $0.\nMaintain fewer vehicles or deliver more goods.");
            alert.showAndWait();

            Stage s = currentGameView.getStage();
            currentGameView = null;
            showMainMenu(s);
        });
    }

    // ── Goods & Passenger transfers ───────────────────────────────────────────

    private void processGoodsTransfers() {
        for (Stop stop : gameMap.getStops()) {
            Tile t = stop.getTile();
            int x = t.getX(), y = t.getY();
            int[][] dirs = {{0,1},{0,-1},{1,0},{-1,0}};

            for (int[] d : dirs) {
                int nx = x + d[0], ny = y + d[1];
                if (!gameMap.inBounds(nx, ny)) continue;
                Tile nb = gameMap.getTile(nx, ny);

                if (nb.getType() == TileType.FACILITY) {
                    IndustrialFacility fac = getFacilityAt(nx, ny);
                    if (fac == null) continue;

                    if (fac.getConsumes().isEmpty() && fac.getStock() > 0
                            && stopHasActiveVehicle(stop)) {
                        int taken = fac.takeStock(Math.min(fac.getStock(), 5));
                        stop.loadGoods(fac.getProduces(), taken);
                    }

                    if (!fac.getConsumes().isEmpty()) {
                        for (GoodsType g : fac.getConsumes()) {
                            int waiting = stop.getWaitingGoods(g);
                            if (waiting > 0) {
                                int take = Math.min(waiting, 5);
                                stop.unloadGoods(g, take);
                                fac.deliverInput(g, take);
                            }
                        }

                        if (fac.getStock() > 0 && stopHasActiveVehicle(stop)) {
                            int taken = fac.takeStock(Math.min(fac.getStock(), 5));
                            stop.loadGoods(fac.getProduces(), taken);
                        }
                    }
                }

                if (nb.getType() == TileType.CITY) {
                    City city = getCityAt(nx, ny);
                    if (city == null) continue;

                    int passDemand  = city.getDemand(GoodsType.PASSENGERS);
                    int currentPass = stop.getWaitingGoods(GoodsType.PASSENGERS);
                    if (passDemand > 0 && currentPass < 20) {
                        stop.loadGoods(GoodsType.PASSENGERS, 1);
                    }

                    for (GoodsType g : GoodsType.values()) {
                        if (g == GoodsType.PASSENGERS) continue;

                        int waiting = stop.getWaitingGoods(g);
                        if (waiting <= 0) continue;

                        int cityDemand = city.getDemand(g);
                        if (cityDemand <= 0) continue;

                        int deliver = Math.min(waiting, 10);
                        stop.unloadGoods(g, deliver);
                        city.receiveDelivery(g, deliver);

                        int income = deliver * 500;
                        economy.addIncome(income);
                        pendingIncomeAmt += income;
                        pendingIncomeLabel = deliver + " " + g.name() + " delivered";

                        refreshGameHud();
                    }
                }
            }
        }
    }

    private boolean stopHasActiveVehicle(Stop stop) {
        for (Route r : gameMap.getRoutes()) {
            if (r.getAssignedVehicle() != null && r.getStops().contains(stop)) {
                return true;
            }
        }
        return false;
    }

    private boolean isAdjacentToCity(Stop stop) {
        int x = stop.getTile().getX();
        int y = stop.getTile().getY();

        int[][] dirs = {{0,1},{0,-1},{1,0},{-1,0}};
        for (int[] d : dirs) {
            if (!gameMap.inBounds(x + d[0], y + d[1])) continue;
            if (gameMap.getTile(x + d[0], y + d[1]).getType() == TileType.CITY) return true;
        }
        return false;
    }

    private IndustrialFacility getFacilityAt(int x, int y) {
        Tile tile = gameMap.getTile(x, y);
        for (IndustrialFacility f : gameMap.getFacilities()) {
            if (f.getOccupiedTiles().contains(tile)) return f;
        }
        return null;
    }

    private City getCityAt(int x, int y) {
        Tile tile = gameMap.getTile(x, y);
        for (City c : gameMap.getCities()) {
            if (c.getOccupiedTiles().contains(tile)) return c;
        }
        return null;
    }

    // ── HUD ───────────────────────────────────────────────────────────────────

    private void refreshGameHud() {
        if (currentGameView == null || timeManager == null) return;

        currentGameView.updateTopBar(
                "Capital: $" + String.format("%,.0f", economy.getCapital()),
                timeManager.getSpeedText(),
                timeManager.getTimeText()
        );

        if (pendingIncomeAmt > 0) {
            long now = System.currentTimeMillis();

            if (now - lastToastTimeMs >= TOAST_INTERVAL_MS) {
                currentGameView.showToast(
                        pendingIncomeLabel + "  +$" + String.format("%,d", pendingIncomeAmt),
                        true
                );
                pendingIncomeAmt = 0;
                pendingIncomeLabel = "";
                lastToastTimeMs = now;
            }
        }
    }

    // ── Speed controls ────────────────────────────────────────────────────────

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

    // ── Road ──────────────────────────────────────────────────────────────────

    public boolean buildRoad(int x, int y) {
        if (!gameMap.canBuildRoad(x, y)) return false;

        Tile t = gameMap.getTile(x, y);
        int cost = ROAD_BUILD_COST;

        if (t != null && t.getType() == TileType.FOREST) {
            cost += ROAD_FOREST_EXTRA_COST;
        }

        if (economy.getCapital() < cost) return false;

        if (gameMap.buildRoad(x, y)) {
            economy.deductCost(cost);
            refreshGameHud();

            if (currentGameView != null) {
                currentGameView.showToast("-$" + String.format("%,d", cost), false);
            }

            return true;
        }

        return false;
    }

    public boolean demolishRoad(int x, int y) {
        if (!gameMap.canDemolishRoad(x, y)) return false;

        if (gameMap.demolishRoad(x, y)) {
            economy.addIncome(ROAD_DEMOLISH_REFUND);
            refreshGameHud();

            if (currentGameView != null) {
                currentGameView.showToast("+$" + String.format("%,d", ROAD_DEMOLISH_REFUND), true);
            }

            return true;
        }

        return false;
    }

    // ── Stops ─────────────────────────────────────────────────────────────────

    public boolean placeStop(int x, int y) {
        if (!gameMap.canPlaceStop(x, y)) return false;
        if (economy.getCapital() < STOP_BUILD_COST) return false;

        if (gameMap.placeStop(x, y)) {
            economy.deductCost(STOP_BUILD_COST);
            refreshGameHud();

            if (currentGameView != null) {
                currentGameView.showToast("-$" + String.format("%,d", STOP_BUILD_COST), false);
                currentGameView.refreshRightPanel();
            }

            return true;
        }

        return false;
    }

    public boolean removeStop(int x, int y) {
        if (!gameMap.removeStop(x, y)) return false;

        economy.addIncome(STOP_DEMOLISH_REFUND);
        refreshGameHud();

        if (currentGameView != null) {
            currentGameView.showToast("+$" + String.format("%,d", STOP_DEMOLISH_REFUND), true);
            currentGameView.refreshRightPanel();
        }

        return true;
    }

    // ── Bridges ───────────────────────────────────────────────────────────────

    public boolean buildBridge(int x, int y, BridgeType type) {
        if (economy.getCapital() < type.cost) return false;

        if (gameMap.buildBridge(x, y, type)) {
            economy.deductCost(type.cost);
            refreshGameHud();

            if (currentGameView != null) {
                currentGameView.showToast("-$" + String.format("%,d", type.cost) + " " + type.displayName, false);
            }

            return true;
        }

        return false;
    }

    public boolean canBuildBridge(int x, int y, BridgeType type) {
        return economy.getCapital() >= type.cost && gameMap.canBuildBridge(x, y, type);
    }

    // ── Routes ────────────────────────────────────────────────────────────────

    public Route createRoute(List<Stop> stops) {
        Route route = gameMap.createRoute(stops);

        if (route != null && currentGameView != null) {
            currentGameView.refreshRightPanel();
        }

        return route;
    }

    public void deleteRoute(Route route) {
        if (route.getAssignedVehicle() != null) {
            vehicleManager.removeVehicle(route.getAssignedVehicle());
        }

        gameMap.removeRoute(route);

        if (currentGameView != null) {
            currentGameView.refreshRightPanel();
        }
    }

    // ── Vehicles (garage-first) ───────────────────────────────────────────────

    private int getVehicleCost(String vehicleType) {
        return switch (vehicleType) {
            case "MiniBus"    -> MINI_BUS_COST;
            case "CoachBus"   -> COACH_BUS_COST;
            case "SmallTruck" -> SMALL_TRUCK_COST;
            case "LargeTruck" -> LARGE_TRUCK_COST;
            default           -> Integer.MAX_VALUE;
        };
    }

    private Vehicle createVehicleInstance(String vehicleType, GoodsType goodsType) {
        return switch (vehicleType) {
            case "MiniBus"    -> new MiniBus();
            case "CoachBus"   -> new CoachBus();
            case "SmallTruck" -> new SmallTruck(goodsType != null ? goodsType : GoodsType.IRON_ORE);
            case "LargeTruck" -> new LargeTruck(goodsType != null ? goodsType : GoodsType.IRON_ORE);
            default           -> null;
        };
    }

    // NEW: buy vehicle into a specific garage
    public Vehicle buyVehicleForGarage(Garage garage, String vehicleType, GoodsType goodsType) {
        if (garage == null) return null;

        int cost = getVehicleCost(vehicleType);
        if (economy.getCapital() < cost) return null;

        Vehicle v = createVehicleInstance(vehicleType, goodsType);
        if (v == null) return null;

        economy.deductCost(cost);

        v.setCurrentTile(garage.getTile());
        garage.addVehicle(v);
        vehicleManager.addVehicle(v);

        if (currentGameView != null) {
            currentGameView.showToast("-$" + String.format("%,d", cost) + "  " + vehicleType, false);
            currentGameView.refreshRightPanel();
        }

        refreshGameHud();
        return v;
    }

    // NEW: assign an existing vehicle to a route
    public boolean assignVehicleToRoute(Vehicle vehicle, Route route) {
    if (vehicle == null || route == null) return false;
    if (route.getStops().size() < 2) return false;
    if (route.getAssignedVehicle() != null) return false;

    // 🔥 ensure vehicle is not already on another route
    if (vehicle.getCurrentRoute() != null) {
        vehicle.getCurrentRoute().assignVehicle(null);
    }

    Stop first = route.getStops().get(0);

    vehicle.setCurrentRoute(route);
    vehicle.setCurrentTargetStop(first);

    vehicle.setOnDeliveryCallback((g, amount) -> {
        if (g == GoodsType.PASSENGERS && vehicle.getCurrentTargetStop() != null
                && isAdjacentToCity(vehicle.getCurrentTargetStop())) {

            int income = amount * 200;
            economy.addIncome(income);

            if (currentGameView != null) {
                currentGameView.showToast(
                        amount + " passengers arrived  +$" + String.format("%,d", income),
                        true
                );
            }

            refreshGameHud();
        }
    });

    route.assignVehicle(vehicle);

    if (currentGameView != null) {
        currentGameView.refreshRightPanel();
    }

    return true;
}

    // Keep old method working so older UI does not instantly break
    public boolean buyAndAssignVehicle(Route route, String vehicleType, GoodsType goodsType) {
        if (route == null) return false;
        if (gameMap.getGarages().isEmpty()) return false;

        Garage garage = gameMap.getGarages().get(0);
        Vehicle vehicle = buyVehicleForGarage(garage, vehicleType, goodsType);
        if (vehicle == null) return false;

        return assignVehicleToRoute(vehicle, route);
    }



    public void removeVehicleFromRoute(Route route) {
    if (route == null) return;

    Vehicle v = route.getAssignedVehicle();
    if (v != null) {
        route.assignVehicle(null);
        v.setCurrentRoute(null);

        if (currentGameView != null) {
            currentGameView.refreshRightPanel();
        }
    }

    refreshGameHud();
}

public boolean sellVehicle(Vehicle vehicle) {
    if (vehicle == null) return false;

    // 🔥 detach from route safely
    if (vehicle.getCurrentRoute() != null) {
        Route route = vehicle.getCurrentRoute();
        if (route.getAssignedVehicle() == vehicle) {
            route.assignVehicle(null);
        }
        vehicle.setCurrentRoute(null);
    }

    // 🔥 remove from garage
    if (vehicle.getHomeGarage() != null) {
        vehicle.getHomeGarage().removeVehicle(vehicle);
    }

    // 🔥 remove from manager
    vehicleManager.removeVehicle(vehicle);

    // 🔥 consistent refund
    int baseCost = switch (vehicle.getTypeName()) {
        case "MiniBus"    -> MINI_BUS_COST;
        case "CoachBus"   -> COACH_BUS_COST;
        case "SmallTruck" -> SMALL_TRUCK_COST;
        case "LargeTruck" -> LARGE_TRUCK_COST;
        default           -> 0;
    };

    int refund = (int) (baseCost * 0.5f);
    economy.addIncome(refund);

    if (currentGameView != null) {
        currentGameView.showToast("+$" + String.format("%,d", refund) + " Vehicle Sold", true);
        currentGameView.refreshRightPanel();
    }

    refreshGameHud();
    return true;
}

    // ── Traffic Lights ────────────────────────────────────────────────────────

    public boolean placeTrafficLight(int x, int y) {
        if (!gameMap.canPlaceTrafficLight(x, y)) return false;
        if (economy.getCapital() < TRAFFIC_LIGHT_COST) return false;

        if (gameMap.placeTrafficLight(x, y)) {
            economy.deductCost(TRAFFIC_LIGHT_COST);
            refreshGameHud();

            if (currentGameView != null) {
                currentGameView.showToast("-$" + String.format("%,d", TRAFFIC_LIGHT_COST) + " Traffic Light", false);
            }

            return true;
        }

        return false;
    }

    public boolean removeTrafficLight(int x, int y) {
        if (!gameMap.removeTrafficLight(x, y)) return false;

        economy.addIncome(TRAFFIC_LIGHT_REFUND);
        refreshGameHud();

        if (currentGameView != null) {
            currentGameView.showToast("+$" + String.format("%,d", TRAFFIC_LIGHT_REFUND), true);
        }

        return true;
    }

    // ── Garage ────────────────────────────────────────────────────────────────

    public boolean buildGarage(int x, int y) {
        if (!gameMap.canPlaceGarage(x, y)) return false;
        if (economy.getCapital() < GARAGE_BUILD_COST) return false;

        if (gameMap.placeGarage(x, y)) {
            economy.deductCost(GARAGE_BUILD_COST);
            refreshGameHud();

            if (currentGameView != null) {
                currentGameView.refreshRightPanel();
            }

            return true;
        }

        return false;
    }

    public boolean canBuildGarage(int x, int y) {
        return economy.getCapital() >= GARAGE_BUILD_COST && gameMap.canPlaceGarage(x, y);
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    public GameMap getGameMap() {
        return gameMap;
    }

    public VehicleManager getVehicleManager() {
        return vehicleManager;
    }

    public TimeManager getTimeManager() {
        return timeManager;
    }

    public float getCapital() {
        return economy.getCapital();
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

    public boolean canPlaceTrafficLight(int x, int y) {
        return economy.getCapital() >= TRAFFIC_LIGHT_COST && gameMap.canPlaceTrafficLight(x, y);
    }

    public boolean canRemoveTrafficLight(int x, int y) {
        Tile tile = gameMap.getTile(x, y);
        return tile != null && tile.hasTrafficLight();
    }
}

