package hu.elte.cssr.controller;

import hu.elte.cssr.model.*;
import hu.elte.cssr.view.GameView;
import hu.elte.cssr.view.MainMenuView;
import hu.elte.cssr.view.NewGameSetupView;
import javafx.animation.AnimationTimer;
import javafx.stage.Stage;

import java.util.List;

/**
 * Central game orchestrator. Owns game state (GameMap, Economy, TimeManager,
 * VehicleManager, ForestManager) and drives the JavaFX AnimationTimer game loop.
 * Build-action logic is delegated to {@link BuildActionHandler}.
 */
public class GameController {

    // ── Vehicle purchase prices ───────────────────────────────────────────────
    public static final int MINI_BUS_COST    = 15_000;
    public static final int COACH_BUS_COST   = 40_000;
    public static final int SMALL_TRUCK_COST = 12_000;
    public static final int LARGE_TRUCK_COST = 35_000;

    // ── State ─────────────────────────────────────────────────────────────────
    private GameMap           gameMap;
    private Economy           economy;
    private TimeManager       timeManager;
    private VehicleManager    vehicleManager;
    private GameView          currentGameView;
    private ForestManager     forestManager;
    private BuildActionHandler buildHandler;
    private AnimationTimer    gameLoop;
    private long              lastFrameNanos;
    private boolean           bankruptcyShown = false;
    private long              lastToastTimeMs = 0;
    private static final long TOAST_INTERVAL_MS = 800;
    private int               pendingIncomeAmt = 0;
    private String            pendingIncomeLabel = "";

    // ── Navigation ────────────────────────────────────────────────────────────

    /** @return true if a game is currently loaded and the GameView is active */
    public boolean hasActiveGame() {
        return currentGameView != null && gameMap != null;
    }

    /** Restores the game scene and resumes the game loop on the given stage. */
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

    /** Shows the main menu on the given stage and stops the game loop. */
    public void showMainMenu(Stage stage) {
        stopGameLoop();
        MainMenuView view = new MainMenuView(stage, this, hasActiveGame());
        stage.setScene(view.createScene());
        stage.setTitle("Mini Transport Tycoon");
        stage.show();
    }

    /** Shows the new-game setup screen on the given stage. */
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

    /** Shows the load-game screen on the given stage. */
    public void showLoadGame(Stage stage) {
        stopGameLoop();
        SaveManager saveManager = new SaveManager();
        List<String> saves = saveManager.listSaveSlots();
        hu.elte.cssr.view.SaveLoadView view =
                new hu.elte.cssr.view.SaveLoadView(stage, this, saves, false);
        stage.setScene(view.createScene());
    }

    /** Shows the save-game screen on the given stage. Does nothing if no active game. */
    public void showSaveGame(Stage stage) {
        if (!hasActiveGame()) return;

        stopGameLoop();
        SaveManager saveManager = new SaveManager();
        List<String> saves = saveManager.listSaveSlots();
        hu.elte.cssr.view.SaveLoadView view =
                new hu.elte.cssr.view.SaveLoadView(stage, this, saves, true);
        stage.setScene(view.createScene());
    }

    /** Saves the current game state to the named slot. Shows a toast on success or failure. */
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

    /** Loads the game from the named slot and transitions to the game scene. */
    public void performLoad(String saveName, Stage stage) {
        SaveManager sm = new SaveManager();

        try {
            GameState state = sm.loadGame(saveName);

            stopGameLoop();

            this.gameMap         = state.gameMap;
            this.economy         = state.economy;
            this.timeManager     = state.timeManager;
            this.vehicleManager  = state.vehicleManager;
            this.forestManager   = state.forestManager;
            this.buildHandler    = new BuildActionHandler(gameMap, economy);

            this.vehicleManager.setToastCallback((msg, income) -> {
                if (currentGameView != null) currentGameView.showToast(msg, income);
            });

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
            if (currentGameView != null) {
                currentGameView.showToast("Failed to load '" + saveName + "'", false);
            }
        }
    }

    /** Deletes the named save slot. */
    public void deleteSave(String saveName) {
        new SaveManager().deleteSave(saveName);
    }

    /** Initialises and starts a new game with the given map size. */
    public void startNewGame(Stage stage, MapSize size) {
        stopGameLoop();

        this.bankruptcyShown = false;
        this.economy         = new Economy(500_000);
        this.gameMap         = new GameMap(size.width, size.height);
        this.timeManager     = new TimeManager();
        this.vehicleManager  = new VehicleManager();
        this.buildHandler    = new BuildActionHandler(gameMap, economy);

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

    /** Pauses the game clock. */
    public void setPaused() {
        if (timeManager != null) {
            timeManager.pause();
            refreshGameHud();
        }
    }

    /** Sets game speed to 1×. */
    public void setNormalSpeed() {
        if (timeManager != null) {
            timeManager.setSpeed(GameSpeed.NORMAL);
            refreshGameHud();
        }
    }

    /** Sets game speed to 2×. */
    public void setFastSpeed() {
        if (timeManager != null) {
            timeManager.setSpeed(GameSpeed.FAST);
            refreshGameHud();
        }
    }

    /** Sets game speed to 4×. */
    public void setVeryFastSpeed() {
        if (timeManager != null) {
            timeManager.setSpeed(GameSpeed.VERY_FAST);
            refreshGameHud();
        }
    }

    // ── Build actions (delegated to BuildActionHandler) ───────────────────────

    /**
     * Attempts to build a road. Shows a toast with cost or failure reason.
     *
     * @return true if road was built successfully
     */
    public boolean buildRoad(int x, int y) {
        BuildActionHandler.BuildResult r = buildHandler.buildRoad(x, y);
        if (currentGameView != null) currentGameView.showToast(r.message(), r.isIncome());
        if (r.success()) refreshGameHud();
        return r.success();
    }

    /**
     * Attempts to demolish the road at (x, y). Shows a toast with refund or failure reason.
     *
     * @return true if road was demolished
     */
    public boolean demolishRoad(int x, int y) {
        BuildActionHandler.BuildResult r = buildHandler.demolishRoad(x, y);
        if (currentGameView != null) currentGameView.showToast(r.message(), r.isIncome());
        if (r.success()) refreshGameHud();
        return r.success();
    }

    /**
     * Attempts to place a stop. Shows a toast with cost or failure reason.
     *
     * @return true if stop was placed
     */
    public boolean placeStop(int x, int y) {
        BuildActionHandler.BuildResult r = buildHandler.placeStop(x, y);
        if (currentGameView != null) {
            currentGameView.showToast(r.message(), r.isIncome());
            if (r.success()) currentGameView.refreshRightPanel();
        }
        if (r.success()) refreshGameHud();
        return r.success();
    }

    /**
     * Attempts to remove the stop at (x, y). Shows a toast with refund or failure reason.
     *
     * @return true if stop was removed
     */
    public boolean removeStop(int x, int y) {
        BuildActionHandler.BuildResult r = buildHandler.removeStop(x, y);
        if (currentGameView != null) {
            currentGameView.showToast(r.message(), r.isIncome());
            if (r.success()) currentGameView.refreshRightPanel();
        }
        if (r.success()) refreshGameHud();
        return r.success();
    }

    /**
     * Attempts to build a bridge of the given type. Shows a toast with cost or failure reason.
     *
     * @return true if bridge was built
     */
    public boolean buildBridge(int x, int y, BridgeType type) {
        BuildActionHandler.BuildResult r = buildHandler.buildBridge(x, y, type);
        if (currentGameView != null) currentGameView.showToast(r.message(), r.isIncome());
        if (r.success()) refreshGameHud();
        return r.success();
    }

    /** @return true if the player can afford and the tile is valid for a bridge */
    public boolean canBuildBridge(int x, int y, BridgeType type) {
        return buildHandler.canBuildBridge(x, y, type);
    }

    /**
     * Attempts to build a garage. Shows a toast with cost or failure reason.
     *
     * @return true if garage was built
     */
    public boolean buildGarage(int x, int y) {
        BuildActionHandler.BuildResult r = buildHandler.buildGarage(x, y);
        if (currentGameView != null) {
            currentGameView.showToast(r.message(), r.isIncome());
            if (r.success()) currentGameView.refreshRightPanel();
        }
        if (r.success()) refreshGameHud();
        return r.success();
    }

    /** @return true if the player can afford and the tile is valid for a garage */
    public boolean canBuildGarage(int x, int y) {
        return buildHandler.canBuildGarage(x, y);
    }
    
    /**
     * Removes an existing garage and grants a partial refund.
     * @return true if garage was removed
     */
    public boolean removeGarage(int x, int y) {
        BuildActionHandler.BuildResult r = buildHandler.removeGarage(x, y);
        if (currentGameView != null) {
            currentGameView.showToast(r.message(), r.isIncome());
            if (r.success()) currentGameView.refreshRightPanel();
        }
        if (r.success()) refreshGameHud();
        return r.success();
    }

    /** @return true if at least one garage exists on the map */
    public boolean hasGarage() {
        return !gameMap.getGarages().isEmpty();
    }

    /**
     * Attempts to place a traffic light. Shows a toast with cost or failure reason.
     *
     * @return true if traffic light was placed
     */
    public boolean placeTrafficLight(int x, int y) {
        BuildActionHandler.BuildResult r = buildHandler.placeTrafficLight(x, y);
        if (currentGameView != null) currentGameView.showToast(r.message(), r.isIncome());
        if (r.success()) refreshGameHud();
        return r.success();
    }

    /**
     * Removes the traffic light at (x, y). Shows a toast with refund or failure reason.
     *
     * @return true if traffic light was removed
     */
    public boolean removeTrafficLight(int x, int y) {
        BuildActionHandler.BuildResult r = buildHandler.removeTrafficLight(x, y);
        if (currentGameView != null) currentGameView.showToast(r.message(), r.isIncome());
        if (r.success()) refreshGameHud();
        return r.success();
    }

    // ── Routes ────────────────────────────────────────────────────────────────

    /**
     * Creates a circular route through the given stops. Returns null if stops are not
     * all connected by road paths.
     */
    public Route createRoute(List<Stop> stops) {
        Route route = gameMap.createRoute(stops);

        if (route != null && currentGameView != null) {
            currentGameView.refreshRightPanel();
        }

        return route;
    }

    /**
     * Deletes the given route and removes its assigned vehicle (if any).
     */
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

    /**
     * Purchases a vehicle of the given type and places it in the specified garage.
     * Shows a toast with cost or failure reason.
     *
     * @return the new vehicle, or null if purchase failed
     */
    public Vehicle buyVehicleForGarage(Garage garage, String vehicleType, GoodsType goodsType) {
        if (garage == null) return null;

        int cost = getVehicleCost(vehicleType);
        if (economy.getCapital() < cost) {
            if (currentGameView != null)
                currentGameView.showToast("Not enough funds to buy " + vehicleType, false);
            return null;
        }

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

    /**
     * Assigns an existing garage vehicle to the given route.
     *
     * @return true if assignment succeeded
     */
    public boolean assignVehicleToRoute(Vehicle vehicle, Route route) {
        if (vehicle == null || route == null) return false;
        if (route.getStops().size() < 2) return false;
        if (route.getAssignedVehicle() != null) return false;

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

    /**
     * Buys a vehicle and immediately assigns it to the given route using the first garage.
     * Legacy helper — prefer {@link #buyVehicleForGarage} + {@link #assignVehicleToRoute}.
     *
     * @return true if purchase and assignment both succeeded
     */
    public boolean buyAndAssignVehicle(Route route, String vehicleType, GoodsType goodsType) {
        if (route == null) return false;
        if (gameMap.getGarages().isEmpty()) return false;

        Garage garage = gameMap.getGarages().get(0);
        Vehicle vehicle = buyVehicleForGarage(garage, vehicleType, goodsType);
        if (vehicle == null) return false;

        return assignVehicleToRoute(vehicle, route);
    }

    /**
     * Removes the vehicle assigned to the given route from the simulation.
     */
    public void removeVehicleFromRoute(Route route) {
        if (route == null) return;

        Vehicle v = route.getAssignedVehicle();
        if (v != null) {
            vehicleManager.removeVehicle(v);

            if (currentGameView != null) {
                currentGameView.refreshRightPanel();
            }
        }

        refreshGameHud();
    }

    /**
     * Sells the given vehicle for 50% of its purchase price.
     *
     * @return true if sale succeeded
     */
    public boolean sellVehicle(Vehicle vehicle) {
        if (vehicle == null) return false;

        vehicleManager.removeVehicle(vehicle);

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

    // ── Accessors ─────────────────────────────────────────────────────────────

    /** @return the current game map */
    public GameMap getGameMap() {
        return gameMap;
    }

    /** @return the vehicle manager */
    public VehicleManager getVehicleManager() {
        return vehicleManager;
    }

    /** @return the time manager */
    public TimeManager getTimeManager() {
        return timeManager;
    }

    /** @return the player's current capital */
    public float getCapital() {
        return economy.getCapital();
    }

    /** @return true if the player can afford a road and the tile is valid */
    public boolean canBuildRoad(int x, int y) {
        return buildHandler.canBuildRoad(x, y);
    }

    /** @return true if the road can be demolished */
    public boolean canDemolishRoad(int x, int y) {
        return buildHandler.canDemolishRoad(x, y);
    }

    /** @return true if a stop can be placed here with current funds */
    public boolean canPlaceStop(int x, int y) {
        return buildHandler.canPlaceStop(x, y);
    }

    /** @return true if there is a removable stop at (x, y) */
    public boolean canRemoveStop(int x, int y) {
        return buildHandler.canRemoveStop(x, y);
    }

    /** @return true if a traffic light can be placed here with current funds */
    public boolean canPlaceTrafficLight(int x, int y) {
        return buildHandler.canPlaceTrafficLight(x, y);
    }

    /** @return true if there is a traffic light to remove at (x, y) */
    public boolean canRemoveTrafficLight(int x, int y) {
        return buildHandler.canRemoveTrafficLight(x, y);
    }
}
