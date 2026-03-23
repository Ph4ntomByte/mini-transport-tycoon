package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.GameMap;
import hu.elte.cssr.model.Route;
import hu.elte.cssr.model.Stop;
import hu.elte.cssr.model.Tile;
import hu.elte.cssr.model.TileType;
import hu.elte.cssr.model.Vehicle;
import hu.elte.cssr.model.SmallTruck;
import hu.elte.cssr.model.LargeTruck;
import hu.elte.cssr.model.MiniBus;
import hu.elte.cssr.model.CoachBus;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.scene.control.ScrollPane;

import java.util.ArrayList;
import java.util.List;

public class GameView {
    private static final int TILE_SIZE = 24;

    private final Stage stage;
    private final GameController controller;
    private final GameMap gameMap;
    private Canvas canvas;

    private final Label capitalLabel = new Label("Capital: $50,000");
    private final Label speedLabel   = new Label("Speed: 1×");
    private final Label statusLabel  = new Label("Tool: Road  |  Cursor: (0, 0)");

    private enum Tool { ROAD, STOP, ROUTE, ASSIGN_VEHICLE }
    private Tool currentTool = Tool.ROAD;
    private final List<Stop> routeStops = new ArrayList<>();

    public GameView(Stage stage, GameController controller, GameMap gameMap) {
        this.stage = stage;
        this.controller = controller;
        this.gameMap = gameMap;
    }

    public Scene createScene() {
        BorderPane root = new BorderPane();
        root.setTop(buildTopBar());
        root.setCenter(buildMapArea());
        root.setLeft(buildToolBar());
        root.setBottom(buildStatusBar());
        return new Scene(root, 960, 650);
    }

    private HBox buildTopBar() {
        Button pause = new Button("Pause");
        Button x1    = new Button("1×");
        Button x2    = new Button("2×");
        Button x4    = new Button("4×");
        Button save  = new Button("Save");
        Button load  = new Button("Load");
        Button menu  = new Button("Main Menu");

        pause.setOnAction(e -> {
            boolean p = !controller.isPaused();
            controller.setPaused(p);
            pause.setText(p ? "Resume" : "Pause");
        });
        x1.setOnAction(e -> { controller.setSpeedMultiplier(1.0f); speedLabel.setText("Speed: 1×"); });
        x2.setOnAction(e -> { controller.setSpeedMultiplier(2.0f); speedLabel.setText("Speed: 2×"); });
        x4.setOnAction(e -> { controller.setSpeedMultiplier(4.0f); speedLabel.setText("Speed: 4×"); });
        menu.setOnAction(e -> controller.showMainMenu(stage));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bar = new HBox(10, capitalLabel, new Label("|"), speedLabel, spacer,
                pause, x1, x2, x4, new Label("|"), save, load, new Label("|"), menu);
        bar.setStyle("-fx-padding: 6 10; -fx-background-color: #e0e0e0; -fx-border-color: #999; -fx-border-width: 0 0 1 0;");
        return bar;
    }

    private VBox buildToolBar() {
        Button roadBtn   = new Button("Road");
        Button stopBtn   = new Button("Stop");
        Button routeBtn  = new Button("Route");
        Button assignBtn = new Button("Assign");
        for (Button b : new Button[]{roadBtn, stopBtn, routeBtn, assignBtn}) { b.setPrefWidth(70); }
        roadBtn.setOnAction(e -> { currentTool = Tool.ROAD; routeStops.clear(); });
        stopBtn.setOnAction(e -> { currentTool = Tool.STOP; routeStops.clear(); });
        routeBtn.setOnAction(e -> { currentTool = Tool.ROUTE; routeStops.clear(); });
        assignBtn.setOnAction(e -> { currentTool = Tool.ASSIGN_VEHICLE; routeStops.clear(); });

        Label vehicleLabel = new Label("Vehicles:");
        Button smallTruck = new Button("SmallTruck");
        Button largeTruck = new Button("LargeTruck");
        Button miniBus    = new Button("MiniBus");
        Button coachBus   = new Button("CoachBus");
        for (Button b : new Button[]{smallTruck, largeTruck, miniBus, coachBus}) {
            b.setPrefWidth(70);
            b.setStyle("-fx-font-size: 9;");
        }
        smallTruck.setOnAction(e -> assignVehicleToLastRoute(new SmallTruck()));
        largeTruck.setOnAction(e -> assignVehicleToLastRoute(new LargeTruck()));
        miniBus.setOnAction(e -> assignVehicleToLastRoute(new MiniBus()));
        coachBus.setOnAction(e -> assignVehicleToLastRoute(new CoachBus()));

        Button finishRoute = new Button("Finish Route");
        finishRoute.setPrefWidth(70);
        finishRoute.setStyle("-fx-font-size: 9;");
        finishRoute.setOnAction(e -> {
            if (routeStops.size() >= 2) {
                Route route = controller.createRoute(new ArrayList<>(routeStops));
                if (route != null) { statusLabel.setText("Route created with " + routeStops.size() + " stops!"); }
                routeStops.clear();
            } else {
                statusLabel.setText("Need at least 2 stops for a route.");
            }
        });

        VBox toolbar = new VBox(8, new Label("Tools:"), roadBtn, stopBtn, routeBtn,
                new Separator(), finishRoute,
                new Separator(), vehicleLabel, smallTruck, largeTruck, miniBus, coachBus);
        toolbar.setStyle("-fx-padding: 8; -fx-background-color: #f0f0f0; -fx-border-color: #999; -fx-border-width: 0 1 0 0;");
        return toolbar;
    }

    private void assignVehicleToLastRoute(Vehicle vehicle) {
        List<Route> routes = gameMap.getRoutes();
        if (routes.isEmpty()) { statusLabel.setText("Create a route first!"); return; }
        for (Route route : routes) {
            if (route.getAssignedVehicle() == null) {
                controller.assignVehicleToRoute(vehicle, route);
                statusLabel.setText(vehicle.getClass().getSimpleName() + " assigned to route!");
                return;
            }
        }
        statusLabel.setText("All routes already have vehicles.");
    }

    private ScrollPane buildMapArea() {
        int canvasW = gameMap.getWidth()  * TILE_SIZE;
        int canvasH = gameMap.getHeight() * TILE_SIZE;
        canvas = new Canvas(canvasW, canvasH);
        drawMap(canvas.getGraphicsContext2D());

        canvas.setOnMouseMoved(e -> {
            int tx = (int)(e.getX() / TILE_SIZE);
            int ty = (int)(e.getY() / TILE_SIZE);
            String toolName = switch (currentTool) {
                case ROAD -> "Road";
                case STOP -> "Stop";
                case ROUTE -> "Route (" + routeStops.size() + " selected)";
                case ASSIGN_VEHICLE -> "Assign Vehicle";
            };
            statusLabel.setText("Tool: " + toolName + "  |  Cursor: (" + tx + ", " + ty + ")");
        });

        canvas.setOnMouseClicked(e -> {
            int tx = (int)(e.getX() / TILE_SIZE);
            int ty = (int)(e.getY() / TILE_SIZE);
            handleClick(tx, ty);
        });

        Pane pane = new Pane(canvas);
        ScrollPane scroll = new ScrollPane(pane);
        scroll.setFitToWidth(false);
        return scroll;
    }

    private void handleClick(int tx, int ty) {
        switch (currentTool) {
            case ROAD -> { if (gameMap.buildRoad(tx, ty)) redraw(); }
            case STOP -> {
                Stop stop = gameMap.buildStop(tx, ty);
                if (stop != null) { statusLabel.setText("Stop placed at (" + tx + ", " + ty + ")"); redraw(); }
                else { statusLabel.setText("Can only place stops on roads."); }
            }
            case ROUTE -> {
                Stop clicked = findStopAt(tx, ty);
                if (clicked != null && !routeStops.contains(clicked)) {
                    routeStops.add(clicked);
                    statusLabel.setText("Route: " + routeStops.size() + " stop(s) selected. Click 'Finish Route' when done.");
                } else if (clicked == null) {
                    statusLabel.setText("Click on a stop tile to add it to the route.");
                }
            }
            case ASSIGN_VEHICLE -> {
                Stop clicked = findStopAt(tx, ty);
                if (clicked != null && !clicked.getRoutes().isEmpty()) {
                    statusLabel.setText("Route found. Use vehicle buttons to assign.");
                } else {
                    statusLabel.setText("Click on a stop that belongs to a route.");
                }
            }
        }
    }

    private Stop findStopAt(int x, int y) {
        Tile tile = gameMap.getTile(x, y);
        if (tile == null) return null;
        for (Stop stop : gameMap.getStops()) {
            if (stop.getTile() == tile) return stop;
        }
        return null;
    }

    private HBox buildStatusBar() {
        HBox bar = new HBox(statusLabel);
        bar.setStyle("-fx-padding: 4 10; -fx-background-color: #e0e0e0; -fx-border-color: #999; -fx-border-width: 1 0 0 0;");
        return bar;
    }

    public void redraw() {
        if (canvas == null) return;
        drawMap(canvas.getGraphicsContext2D());
    }

    private void drawMap(GraphicsContext gc) {
        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                Tile tile = gameMap.getTile(x, y);
                gc.setFill(colorFor(tile.getType()));
                gc.fillRect(x * TILE_SIZE, y * TILE_SIZE, TILE_SIZE, TILE_SIZE);
                gc.setStroke(Color.LIGHTGRAY);
                gc.strokeRect(x * TILE_SIZE, y * TILE_SIZE, TILE_SIZE, TILE_SIZE);
            }
        }
        if (controller.getVehicleManager() != null) {
            for (Vehicle v : controller.getVehicleManager().getVehicles()) {
                Tile t = v.getCurrentTile();
                if (t != null) {
                    gc.setFill(vehicleColor(v));
                    double inset = 4;
                    gc.fillOval(t.getX() * TILE_SIZE + inset, t.getY() * TILE_SIZE + inset,
                            TILE_SIZE - 2 * inset, TILE_SIZE - 2 * inset);
                    gc.setStroke(Color.BLACK);
                    gc.strokeOval(t.getX() * TILE_SIZE + inset, t.getY() * TILE_SIZE + inset,
                            TILE_SIZE - 2 * inset, TILE_SIZE - 2 * inset);
                }
            }
        }
        gc.setStroke(Color.RED);
        gc.setLineWidth(2);
        for (Stop stop : routeStops) {
            Tile t = stop.getTile();
            gc.strokeRect(t.getX() * TILE_SIZE + 1, t.getY() * TILE_SIZE + 1, TILE_SIZE - 2, TILE_SIZE - 2);
        }
        gc.setLineWidth(1);
    }

    private Color vehicleColor(Vehicle v) {
        if (v instanceof SmallTruck) return Color.DARKRED;
        if (v instanceof LargeTruck) return Color.DARKBLUE;
        if (v instanceof MiniBus) return Color.DARKORANGE;
        if (v instanceof CoachBus) return Color.PURPLE;
        return Color.BLACK;
    }

    private Color colorFor(TileType type) {
        return switch (type) {
            case ROAD     -> Color.GRAY;
            case CITY     -> Color.STEELBLUE;
            case FACILITY -> Color.SIENNA;
            case WATER    -> Color.CORNFLOWERBLUE;
            case FOREST   -> Color.FORESTGREEN;
            case BRIDGE   -> Color.DARKGRAY;
            case STOP     -> Color.YELLOW;
            case GARAGE   -> Color.ORANGE;
            default       -> Color.LIGHTGREEN;
        };
    }
}