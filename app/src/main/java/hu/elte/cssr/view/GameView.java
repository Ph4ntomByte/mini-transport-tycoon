package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.Economy;
import hu.elte.cssr.model.GameMap;
import hu.elte.cssr.model.Route;
import hu.elte.cssr.model.Tile;
import hu.elte.cssr.model.TileType;
import hu.elte.cssr.model.Vehicle;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;

import java.util.List;

public class GameView {

    private static final int    BASE_TILE_SIZE = 32;

    private static final String C_TOPBAR     = "#12172b";
    private static final String C_PANEL      = "#1a2035";
    private static final String C_PANEL_ITEM = "#212840";
    private static final String C_BORDER     = "#2e3a55";
    private static final String C_TEXT       = "#dce4f5";
    private static final String C_TEXT_DIM   = "#6a7a9a";
    private static final String C_ACCENT     = "#4e8fff";
    private static final String C_GREEN      = "#27ae60";
    private static final String C_GREEN_DIM  = "#1a6b3c";
    private static final String C_GOLD       = "#f0c040";
    private static final String C_STATUS_BG  = "#0e1220";
    private static final String C_MAP_BG     = "#0a0e1a";

    private enum Tool {
        NONE("None", ""),
        BUILD_ROAD("Build Road", "$5,000"),
        DEMOLISH_ROAD("Demolish Road", "+$2,500"),
        PLACE_STOP("Place Stop", "$10,000"),
        REMOVE_STOP("Remove Stop", "+$5,000");

        final String label;
        final String cost;
        Tool(String label, String cost) { this.label = label; this.cost = cost; }
    }

    private final Stage          stage;
    private final GameController controller;
    private final GameMap        gameMap;
    @SuppressWarnings("unused")
    private final Economy        economy;

    private Canvas mapCanvas;
    private Pane   mapViewport;

    private double panX = 0, panY = 0;
    private boolean centredOnLoad = false;
    private double dragAnchorX, dragAnchorY;
    private boolean wasDragged = false;

    private Tool   selectedTool = Tool.NONE;
    private Button buildRoadBtn, demolishRoadBtn, placeStopBtn, removeStopBtn;

    private final Label capitalLabel = new Label("$50,000");
    private final Label speedLabel   = new Label("1×");
    private final Label timeLabel    = new Label("00:00");
    private final Label statusLabel  = new Label("No tool selected   |   Cursor: (0, 0)");

    private VBox routesListBox;
    private VBox vehiclesListBox;

    private StackPane sceneRoot;

    public GameView(Stage stage, GameController controller, GameMap gameMap, Economy economy) {
        this.stage      = stage;
        this.controller = controller;
        this.gameMap    = gameMap;
        this.economy    = economy;
    }

    public Scene createScene() {
        BorderPane game = new BorderPane();
        game.setTop(buildTopBar());
        game.setLeft(buildLeftToolPanel());
        game.setCenter(buildMapArea());
        game.setRight(buildRightInfoPanel());
        game.setBottom(buildStatusBar());
        game.setStyle("-fx-background-color: " + C_MAP_BG + ";");

        sceneRoot = new StackPane(game);

        stage.setMinWidth(1024);
        stage.setMinHeight(640);
        stage.setMaximized(true);

        return new Scene(sceneRoot, 1280, 720);
    }

    public void showOverlay(StackPane overlay) {
        if (!sceneRoot.getChildren().contains(overlay)) {
            sceneRoot.getChildren().add(overlay);
        }
    }

    public void hideOverlay(StackPane overlay) {
        sceneRoot.getChildren().remove(overlay);
    }

    private HBox buildTopBar() {
        HBox capitalBox = statBox("CAPITAL", capitalLabel, C_GOLD);
        HBox speedBox   = statBox("SPEED",   speedLabel,   C_ACCENT);
        HBox timeBox    = statBox("TIME",     timeLabel,    C_TEXT);

        Button pause = ctrlButton("⏸ Pause");
        Button x1    = ctrlButton("1×");
        Button x2    = ctrlButton("2×");
        Button x4    = ctrlButton("4×");

        pause.setOnAction(e -> controller.setPaused());
        x1.setOnAction(e -> controller.setNormalSpeed());
        x2.setOnAction(e -> controller.setFastSpeed());
        x4.setOnAction(e -> controller.setVeryFastSpeed());

        Button save = ctrlButton("💾 Save");
        Button load = ctrlButton("📂 Load");
        Button menu = ctrlButton("⚙ Menu");
        menu.setOnAction(e -> controller.showMainMenu(stage));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bar = new HBox(14,
            capitalBox, speedBox, timeBox,
            spacer,
            pause, x1, x2, x4,
            barSep(), save, load, barSep(), menu
        );
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(8, 14, 8, 14));
        bar.setStyle(
            "-fx-background-color: " + C_TOPBAR + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 0 0 1 0;"
        );
        return bar;
    }

    private HBox statBox(String header, Label valueLabel, String colour) {
        Label h = new Label(header);
        h.setStyle("-fx-font-size: 9; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT_DIM + ";");
        valueLabel.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: " + colour + ";");
        VBox inner = new VBox(1, h, valueLabel);
        inner.setAlignment(Pos.CENTER_LEFT);
        HBox box = new HBox(inner);
        box.setPadding(new Insets(4, 12, 4, 12));
        box.setStyle(
            "-fx-background-color: " + C_PANEL_ITEM + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-radius: 4;" +
            "-fx-background-radius: 4;"
        );
        return box;
    }

    private Button ctrlButton(String text) {
        Button b = new Button(text);
        b.setStyle(
            "-fx-background-color: " + C_PANEL_ITEM + ";" +
            "-fx-text-fill: " + C_TEXT + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-radius: 3;" +
            "-fx-background-radius: 3;" +
            "-fx-padding: 5 10;" +
            "-fx-font-size: 11;" +
            "-fx-cursor: hand;"
        );
        return b;
    }

    private Label barSep() {
        Label l = new Label("|");
        l.setStyle("-fx-text-fill: " + C_BORDER + "; -fx-padding: 0 4;");
        return l;
    }

    private VBox buildLeftToolPanel() {
        Label header = panelHeader("TOOLS");

        buildRoadBtn    = toolButton("🔨 Build Road",    "$5,000",  Tool.BUILD_ROAD);
        demolishRoadBtn = toolButton("💥 Demolish Road", "+$2,500", Tool.DEMOLISH_ROAD);
        placeStopBtn    = toolButton("🚏 Place Stop",    "$10,000", Tool.PLACE_STOP);
        removeStopBtn   = toolButton("✕ Remove Stop",   "+$5,000", Tool.REMOVE_STOP);

        for (Button btn : new Button[]{buildRoadBtn, demolishRoadBtn, placeStopBtn, removeStopBtn}) {
            btn.setMaxWidth(Double.MAX_VALUE);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox panel = new VBox(6, header, styledSeparator(), buildRoadBtn, demolishRoadBtn, placeStopBtn, removeStopBtn, spacer, costHeader, costs);
        panel.setPadding(new Insets(10, 8, 10, 8));
        panel.setPrefWidth(140);
        panel.setStyle(
            "-fx-background-color: " + C_PANEL + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 0 1 0 0;"
        );
        return panel;
    }

    private Button toolButton(String text, String cost, Tool tool) {
        Button btn = new Button(text + "\n" + cost);
        btn.setStyle(toolBtnStyle(false));
        btn.setOnAction(e -> selectTool(tool));
        return btn;
    }

    private String toolBtnStyle(boolean active) {
        if (active) return
            "-fx-background-color: " + C_GREEN_DIM + ";" +
            "-fx-text-fill: #a0ffb0;" +
            "-fx-border-color: " + C_GREEN + ";" +
            "-fx-border-radius: 4;" +
            "-fx-background-radius: 4;" +
            "-fx-border-width: 1;" +
            "-fx-padding: 7 8;" +
            "-fx-font-size: 10;" +
            "-fx-cursor: hand;" +
            "-fx-alignment: center-left;";
        return
            "-fx-background-color: " + C_PANEL_ITEM + ";" +
            "-fx-text-fill: " + C_TEXT + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-radius: 4;" +
            "-fx-background-radius: 4;" +
            "-fx-border-width: 1;" +
            "-fx-padding: 7 8;" +
            "-fx-font-size: 10;" +
            "-fx-cursor: hand;" +
            "-fx-alignment: center-left;";
    }

    private HBox costLine(String name, String cost) {
        Label n = new Label(name);
        n.setStyle("-fx-font-size: 9; -fx-text-fill: " + C_TEXT_DIM + ";");
        Label c = new Label(cost);
        c.setStyle("-fx-font-size: 9; -fx-text-fill: " + C_GOLD + ";");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox row = new HBox(n, sp, c);
        row.setPadding(new Insets(1, 2, 1, 2));
        return row;
    }

    private VBox buildRightInfoPanel() {
        Label routesHeader = panelHeader("ROUTES");

        routesListBox = new VBox(4);

        Label vehiclesHeader = panelHeader("VEHICLES");
        vehiclesHeader.setPadding(new Insets(6, 0, 0, 0));

        vehiclesListBox = new VBox(4);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox panel = new VBox(6, routesHeader, routesListBox, styledSeparator(), vehiclesHeader, vehiclesListBox, spacer);
        panel.setPadding(new Insets(10, 8, 10, 8));
        panel.setPrefWidth(170);
        panel.setStyle(
            "-fx-background-color: " + C_PANEL + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 0 0 0 1;"
        );

        refreshRightPanel();
        return panel;
    }

    private void refreshRightPanel() {
        if (routesListBox == null || vehiclesListBox == null) return;

        routesListBox.getChildren().clear();
        vehiclesListBox.getChildren().clear();

        List<Route> routes = gameMap.getRoutes();
        if (routes.isEmpty()) {
            routesListBox.getChildren().add(emptyHint("No routes yet"));
        } else {
            for (int i = 0; i < routes.size(); i++) {
                routesListBox.getChildren().add(routeCard(i + 1, routes.get(i)));
            }
        }

        boolean anyVehicle = false;
        for (Route r : routes) {
            Vehicle v = r.getAssignedVehicle();
            if (v != null) {
                anyVehicle = true;
                vehiclesListBox.getChildren().add(vehicleCard(v));
            }
        }
        if (!anyVehicle) vehiclesListBox.getChildren().add(emptyHint("No vehicles yet"));
    }

    private VBox routeCard(int index, Route r) {
        Vehicle v = r.getAssignedVehicle();
        String vText = v != null ? "Vehicle #" + v.getId() : "No vehicle";

        Label title = new Label("Route " + index);
        title.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");

        Label stops = new Label(r.getStops().size() + " stop(s)");
        stops.setStyle("-fx-font-size: 9; -fx-text-fill: " + C_TEXT_DIM + ";");

        Label vLabel = new Label(vText);
        vLabel.setStyle("-fx-font-size: 9; -fx-text-fill: " + (v != null ? C_GREEN : C_TEXT_DIM) + ";");

        VBox card = new VBox(2, title, stops, vLabel);
        card.setPadding(new Insets(6, 8, 6, 8));
        card.setStyle(
            "-fx-background-color: " + C_PANEL_ITEM + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-radius: 4;" +
            "-fx-background-radius: 4;"
        );
        return card;
    }

    private VBox vehicleCard(Vehicle v) {
        Label title = new Label("Vehicle #" + v.getId());
        title.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");

        Label cargo = new Label("Cargo: " + v.getCargo() + " / " + v.getCapacity());
        cargo.setStyle("-fx-font-size: 9; -fx-text-fill: " + C_TEXT_DIM + ";");

        String goodsText = v.getAcceptedGoods() != null ? v.getAcceptedGoods().name() : "General";
        Label goods = new Label(goodsText);
        goods.setStyle("-fx-font-size: 9; -fx-text-fill: " + C_GOLD + ";");

        VBox card = new VBox(2, title, cargo, goods);
        card.setPadding(new Insets(6, 8, 6, 8));
        card.setStyle(
            "-fx-background-color: " + C_PANEL_ITEM + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-radius: 4;" +
            "-fx-background-radius: 4;"
        );
        return card;
    }

    private Label emptyHint(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + "; -fx-font-style: italic; -fx-padding: 4 4;");
        return l;
    }

    private void selectTool(Tool tool) {
        selectedTool = tool;
        buildRoadBtn.setStyle(toolBtnStyle(tool    == Tool.BUILD_ROAD));
        demolishRoadBtn.setStyle(toolBtnStyle(tool == Tool.DEMOLISH_ROAD));
        placeStopBtn.setStyle(toolBtnStyle(tool    == Tool.PLACE_STOP));
        removeStopBtn.setStyle(toolBtnStyle(tool   == Tool.REMOVE_STOP));
        if (mapViewport != null) {
            mapViewport.setCursor(tool == Tool.NONE ? Cursor.OPEN_HAND : Cursor.CROSSHAIR);
        }
        updateStatusText(0, 0);
    }

    private Pane buildMapArea() {
        int canvasW = gameMap.getWidth()  * BASE_TILE_SIZE;
        int canvasH = gameMap.getHeight() * BASE_TILE_SIZE;

        mapCanvas = new Canvas(canvasW, canvasH);
        drawMap(mapCanvas.getGraphicsContext2D());

        mapViewport = new Pane(mapCanvas);
        mapViewport.setStyle("-fx-background-color: " + C_MAP_BG + ";");
        mapViewport.setCursor(Cursor.OPEN_HAND);

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(mapViewport.widthProperty());
        clip.heightProperty().bind(mapViewport.heightProperty());
        mapViewport.setClip(clip);

        mapViewport.setOnMousePressed(e -> {
            dragAnchorX = e.getX() - panX;
            dragAnchorY = e.getY() - panY;
            wasDragged  = false;
            mapViewport.setCursor(Cursor.CLOSED_HAND);
        });

        mapViewport.setOnMouseDragged(e -> {
            double newPX = e.getX() - dragAnchorX;
            double newPY = e.getY() - dragAnchorY;
            double dist  = Math.abs(newPX - panX) + Math.abs(newPY - panY);
            if (dist > 3) wasDragged = true;
            panX = clampPanX(newPX);
            panY = clampPanY(newPY);
            applyTransform();
            int tx = (int) ((e.getX() - panX) / BASE_TILE_SIZE);
            int ty = (int) ((e.getY() - panY) / BASE_TILE_SIZE);
            updateStatusText(tx, ty);
        });

        mapViewport.setOnMouseReleased(e -> {
            mapViewport.setCursor(selectedTool == Tool.NONE ? Cursor.OPEN_HAND : Cursor.CROSSHAIR);
            if (!wasDragged) {
                int tx = (int) ((e.getX() - panX) / BASE_TILE_SIZE);
                int ty = (int) ((e.getY() - panY) / BASE_TILE_SIZE);
                boolean ok = false;
                switch (selectedTool) {
                    case BUILD_ROAD    -> ok = controller.buildRoad(tx, ty);
                    case DEMOLISH_ROAD -> ok = controller.demolishRoad(tx, ty);
                    case PLACE_STOP    -> ok = controller.placeStop(tx, ty);
                    case REMOVE_STOP   -> ok = controller.removeStop(tx, ty);
                    default            -> {}
                }
                if (ok) redrawMap();
            }
        });

        mapViewport.setOnMouseMoved(e -> {
            int tx = (int) ((e.getX() - panX) / BASE_TILE_SIZE);
            int ty = (int) ((e.getY() - panY) / BASE_TILE_SIZE);
            updateStatusText(tx, ty);
        });

        mapViewport.setOnScroll(e -> {
            panX = clampPanX(panX + e.getDeltaX());
            panY = clampPanY(panY + e.getDeltaY());
            applyTransform();
        });



        mapViewport.widthProperty().addListener((obs, o, n) -> {
            if (!centredOnLoad && n.doubleValue() > 0) {
                centreView();
                centredOnLoad = true;
            } else {
                panX = clampPanX(panX);
                applyTransform();
            }
        });
        mapViewport.heightProperty().addListener((obs, o, n) -> {
            if (!centredOnLoad) {
                centreView();
                centredOnLoad = true;
            } else {
                panY = clampPanY(panY);
                applyTransform();
            }
        });

        return mapViewport;
    }

    private void applyTransform() {
        mapCanvas.setTranslateX(panX);
        mapCanvas.setTranslateY(panY);
    }

    private void centreView() {
        double viewW   = mapViewport.getWidth();
        double viewH   = mapViewport.getHeight();
        double canvasW = gameMap.getWidth()  * BASE_TILE_SIZE;
        double canvasH = gameMap.getHeight() * BASE_TILE_SIZE;
        panX = clampPanX((viewW - canvasW) / 2.0);
        panY = clampPanY((viewH - canvasH) / 2.0);
        applyTransform();
    }


    private double clampPanX(double px) {
        double viewW   = mapViewport.getWidth();
        double canvasW = gameMap.getWidth() * BASE_TILE_SIZE;
        double minPan  = Math.min(0, viewW - canvasW);
        return Math.min(0, Math.max(minPan, px));
    }

    private double clampPanY(double py) {
        double viewH   = mapViewport.getHeight();
        double canvasH = gameMap.getHeight() * BASE_TILE_SIZE;
        double minPan  = Math.min(0, viewH - canvasH);
        return Math.min(0, Math.max(minPan, py));
    }

    private void updateStatusText(int tx, int ty) {
        String toolPart = selectedTool == Tool.NONE
            ? "No tool selected"
            : selectedTool.label + "  (" + selectedTool.cost + ")";
        statusLabel.setText(toolPart + "   |   Cursor: (" + tx + ", " + ty + ")");
    }

    private HBox buildStatusBar() {
        statusLabel.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");
        HBox bar = new HBox(statusLabel);
        bar.setPadding(new Insets(5, 12, 5, 12));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setStyle(
            "-fx-background-color: " + C_STATUS_BG + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 1 0 0 0;"
        );
        return bar;
    }

    public void updateTopBar(String capitalText, String speedText, String timeText) {
        capitalLabel.setText(capitalText.replace("Capital: ", ""));
        speedLabel.setText(speedText.replace("Speed: ", ""));
        timeLabel.setText(timeText.replace("Time: ", ""));
        refreshRightPanel();
    }

    public void redrawMap() {
        if (mapCanvas != null) drawMap(mapCanvas.getGraphicsContext2D());
    }

    private void drawMap(GraphicsContext gc) {
        gc.setTextAlign(TextAlignment.CENTER);

        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                Tile   tile = gameMap.getTile(x, y);
                double px   = x * BASE_TILE_SIZE;
                double py   = y * BASE_TILE_SIZE;
                drawBaseTile(gc, tile, x, y, px, py);
            }
        }

        drawCityBlocks(gc);
        drawFacilityBlocks(gc);

        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                Tile   tile = gameMap.getTile(x, y);
                double px   = x * BASE_TILE_SIZE;
                double py   = y * BASE_TILE_SIZE;
                drawOverlays(gc, tile, px, py);

            }
        }
    }

    private void drawBaseTile(GraphicsContext gc, Tile tile, int x, int y, double px, double py) {
        double T = BASE_TILE_SIZE;
        switch (tile.getType()) {
            case ROAD -> drawRoadTile(gc, x, y, px, py);
            case CITY, FACILITY -> {
                drawGrassTile(gc, x, y, px, py);
            }
            case FOREST -> drawForestTile(gc, x, y, px, py);
            case WATER  -> drawWaterTile(gc, px, py);
            case GARAGE -> {
                drawGrassTile(gc, x, y, px, py);
                gc.setFill(Color.rgb(180, 100, 0));
                gc.fillRect(px + 3, py + 3, T - 6, T - 6);
                gc.setFill(Color.rgb(220, 140, 20));
                gc.fillRect(px + 5, py + 5, T - 10, T - 10);
                gc.setFill(Color.WHITE);
                gc.setFont(Font.font("SansSerif", FontWeight.BOLD, 9));
                gc.fillText("G", px + T / 2.0, py + T / 2.0 + 3);
            }
            default -> drawGrassTile(gc, x, y, px, py);
        }
        gc.setLineWidth(1);
        gc.setLineDashes(0);
    }

    private void drawGrassTile(GraphicsContext gc, int x, int y, double px, double py) {
        double T = BASE_TILE_SIZE;
        int variant = (x * 3 + y * 7) % 4;
        Color base = switch (variant) {
            case 0 -> Color.rgb(92, 148, 62);
            case 1 -> Color.rgb(86, 140, 58);
            case 2 -> Color.rgb(98, 155, 66);
            default -> Color.rgb(88, 144, 60);
        };
        gc.setFill(base);
        gc.fillRect(px, py, T, T);
        if ((x + y) % 5 == 0) {
            gc.setFill(Color.rgb(78, 130, 50, 0.5));
            gc.fillOval(px + 4, py + 6, 5, 3);
            gc.fillOval(px + 14, py + 2, 4, 2);
            gc.fillOval(px + 22, py + 10, 5, 3);
        }
        if ((x * 5 + y * 3) % 7 == 0) {
            gc.setFill(Color.rgb(110, 170, 72, 0.4));
            gc.fillOval(px + T - 8, py + T - 6, 6, 4);
        }
    }

    private void drawForestTile(GraphicsContext gc, int x, int y, double px, double py) {
        double T = BASE_TILE_SIZE;
        drawGrassTile(gc, x, y, px, py);
        hu.elte.cssr.model.Tile tile = gameMap.getTile(x, y);
        int count = (tile != null && tile.getTreeCount() > 0) ? tile.getTreeCount() : 1;

        int[][] positions = switch (count) {
            case 1 -> new int[][]{{16, 8}};
            case 2 -> new int[][]{{8, 6}, {20, 10}};
            case 3 -> new int[][]{{6, 5}, {18, 4}, {10, 14}};
            default -> new int[][]{{4, 4}, {18, 4}, {4, 16}, {18, 16}};
        };

        for (int[] pos : positions) {
            double tx = px + pos[0];
            double ty = py + pos[1];
            double hs = T * 0.30;
            gc.setFill(Color.rgb(100, 60, 20));
            gc.fillRect(tx + hs / 2 - 1.5, ty + hs * 1.6, 3, 5);
            gc.setFill(Color.rgb(25, 80, 25));
            gc.fillPolygon(
                new double[]{tx, tx + hs / 2, tx + hs},
                new double[]{ty + hs * 1.2, ty, ty + hs * 1.2}, 3);
            gc.setFill(Color.rgb(35, 105, 35));
            gc.fillPolygon(
                new double[]{tx + 1, tx + hs / 2, tx + hs - 1},
                new double[]{ty + hs * 0.9, ty - hs * 0.2, ty + hs * 0.9}, 3);
            gc.setFill(Color.rgb(50, 130, 40));
            gc.fillPolygon(
                new double[]{tx + 2, tx + hs / 2, tx + hs - 2},
                new double[]{ty + hs * 0.65, ty - hs * 0.4, ty + hs * 0.65}, 3);
        }
    }

    private void drawWaterTile(GraphicsContext gc, double px, double py) {
        double T  = BASE_TILE_SIZE;
        double cy = py + T / 2.0;
        gc.setFill(Color.rgb(40, 100, 200));
        gc.fillRect(px, py, T, T);
        gc.setFill(Color.rgb(55, 120, 220));
        gc.fillRect(px, py, T, T * 0.5);
        gc.setFill(Color.rgb(70, 140, 235, 0.4));
        gc.fillRect(px, py + T * 0.25, T, T * 0.15);
        gc.setStroke(Color.rgb(180, 220, 255, 0.5));
        gc.setLineWidth(1.5);
        gc.strokeLine(px + 3,  cy - 3, px + 11, cy - 5);
        gc.strokeLine(px + 14, cy - 3, px + 26, cy - 5);
        gc.strokeLine(px + 3,  cy + 4, px + 11, cy + 2);
        gc.strokeLine(px + 14, cy + 4, px + 26, cy + 2);
    }

    private boolean isRoadConnected(int x, int y) {
        if (!gameMap.inBounds(x, y)) return false;
        TileType t = gameMap.getTile(x, y).getType();
        return t == TileType.ROAD;
    }

    private void drawRoadTile(GraphicsContext gc, int x, int y, double px, double py) {
        boolean N = isRoadConnected(x, y - 1);
        boolean S = isRoadConnected(x, y + 1);
        boolean E = isRoadConnected(x + 1, y);
        boolean W = isRoadConnected(x - 1, y);

        double T  = BASE_TILE_SIZE;
        double cx = px + T / 2.0;
        double cy = py + T / 2.0;
        double rb = T * 0.30;

        gc.setFill(Color.rgb(68, 68, 72));
        gc.fillRect(px, py, T, T);

        gc.setFill(Color.rgb(85, 85, 89));

        boolean vert  = N || S;
        boolean horiz = E || W;

        if (horiz) {
            gc.fillRect(px, cy - rb, T, rb * 2);
            gc.setFill(Color.rgb(105, 105, 110));
            gc.fillRect(px, cy - rb, T, 1.5);
            gc.fillRect(px, cy + rb - 1.5, T, 1.5);
            if (!vert) {
                gc.setStroke(Color.rgb(230, 215, 60, 0.7));
                gc.setLineDashes(5, 4);
                gc.setLineWidth(1.5);
                gc.strokeLine(px + 2, cy, px + T - 2, cy);
                gc.setLineDashes(0);
            }
        }
        if (vert) {
            gc.setFill(Color.rgb(85, 85, 89));
            gc.fillRect(cx - rb, py, rb * 2, T);
            gc.setFill(Color.rgb(105, 105, 110));
            gc.fillRect(cx - rb, py, 1.5, T);
            gc.fillRect(cx + rb - 1.5, py, 1.5, T);
            if (!horiz) {
                gc.setStroke(Color.rgb(230, 215, 60, 0.7));
                gc.setLineDashes(5, 4);
                gc.setLineWidth(1.5);
                gc.strokeLine(cx, py + 2, cx, py + T - 2);
                gc.setLineDashes(0);
            }
        }
        if (horiz && vert) {
            gc.setFill(Color.rgb(85, 85, 89));
            gc.fillRect(cx - rb, cy - rb, rb * 2, rb * 2);
            int connections = (N?1:0)+(S?1:0)+(E?1:0)+(W?1:0);
            if (connections >= 3) {
                gc.setFill(Color.rgb(255, 255, 255, 0.55));
                gc.fillOval(cx - 3, cy - 3, 6, 6);
            }
            if (!N) { gc.setFill(Color.rgb(68, 68, 72)); gc.fillRect(cx - rb, py, rb * 2, cy - rb - py); }
            if (!S) { gc.setFill(Color.rgb(68, 68, 72)); gc.fillRect(cx - rb, cy + rb, rb * 2, py + T - cy - rb); }
            if (!E) { gc.setFill(Color.rgb(68, 68, 72)); gc.fillRect(cx + rb, cy - rb, px + T - cx - rb, rb * 2); }
            if (!W) { gc.setFill(Color.rgb(68, 68, 72)); gc.fillRect(px, cy - rb, cx - rb - px, rb * 2); }
        }

        gc.setLineDashes(0);
        gc.setLineWidth(1);
    }

    private void drawCityBlocks(GraphicsContext gc) {
        boolean[][] visited = new boolean[gameMap.getWidth()][gameMap.getHeight()];
        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                if (visited[x][y] || gameMap.getTile(x, y).getType() != TileType.CITY) continue;
                int endX = x, endY = y;
                while (endX + 1 < gameMap.getWidth()  && gameMap.getTile(endX + 1, y).getType() == TileType.CITY) endX++;
                while (endY + 1 < gameMap.getHeight() && gameMap.getTile(x, endY + 1).getType() == TileType.CITY) endY++;
                for (int bx = x; bx <= endX; bx++)
                    for (int by = y; by <= endY; by++) visited[bx][by] = true;

                double px = x * BASE_TILE_SIZE;
                double py = y * BASE_TILE_SIZE;
                double bw = (endX - x + 1) * BASE_TILE_SIZE;
                double bh = (endY - y + 1) * BASE_TILE_SIZE;
                int seed = x * 17 + y * 31;

                gc.setFill(Color.rgb(80, 80, 85));
                gc.fillRect(px, py, bw, bh);
                gc.setFill(Color.rgb(90, 90, 96));
                gc.fillRect(px, py, bw, 3);
                gc.fillRect(px, py + bh - 3, bw, 3);
                gc.fillRect(px, py, 3, bh);
                gc.fillRect(px + bw - 3, py, 3, bh);

                double buildingY = py + bh * 0.05;
                double maxBuildingH = bh * 0.88;
                double bx2 = px + 4;
                int bi = 0;
                while (bx2 + 8 < px + bw - 4) {
                    int h = (int)(maxBuildingH * (0.35 + 0.65 * ((seed * (bi + 3)) % 100) / 100.0));
                    int w = 8 + (seed * (bi + 7)) % 10;
                    if (bx2 + w > px + bw - 4) break;

                    int r = 140 + (seed * bi) % 60;
                    int g = 150 + (seed * (bi+1)) % 50;
                    int b = 170 + (seed * (bi+2)) % 55;
                    gc.setFill(Color.rgb(r, g, b));
                    gc.fillRect(bx2, py + bh - h, w, h);

                    gc.setFill(Color.rgb(r - 20, g - 20, b - 15));
                    gc.fillRect(bx2, py + bh - h, w, 3);
                    gc.fillRect(bx2, py + bh - h, 2, h);

                    gc.setFill(Color.rgb(255, 240, 140, 0.8));
                    for (int row = 0; row < h - 6; row += 6) {
                        for (int col = 2; col < w - 3; col += 5) {
                            if ((seed + row + col) % 3 != 0)
                                gc.fillRect(bx2 + col, py + bh - h + 4 + row, 3, 4);
                        }
                    }

                    gc.setFill(Color.rgb(200, 220, 255, 0.15));
                    gc.fillRect(bx2 + w - 3, py + bh - h, 3, h);

                    bx2 += w + 2;
                    bi++;
                }

                gc.setStroke(Color.rgb(120, 160, 255, 0.6));
                gc.setLineWidth(1.5);
                gc.strokeRect(px + 0.5, py + 0.5, bw - 1, bh - 1);
                gc.setLineWidth(1);
            }
        }
    }

    private void drawFacilityBlocks(GraphicsContext gc) {
        boolean[][] visited = new boolean[gameMap.getWidth()][gameMap.getHeight()];
        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                if (visited[x][y] || gameMap.getTile(x, y).getType() != TileType.FACILITY) continue;
                int endX = x, endY = y;
                while (endX + 1 < gameMap.getWidth()  && gameMap.getTile(endX + 1, y).getType() == TileType.FACILITY) endX++;
                while (endY + 1 < gameMap.getHeight() && gameMap.getTile(x, endY + 1).getType() == TileType.FACILITY) endY++;
                for (int bx = x; bx <= endX; bx++)
                    for (int by = y; by <= endY; by++) visited[bx][by] = true;

                double px = x * BASE_TILE_SIZE;
                double py = y * BASE_TILE_SIZE;
                double bw = (endX - x + 1) * BASE_TILE_SIZE;
                double bh = (endY - y + 1) * BASE_TILE_SIZE;

                gc.setFill(Color.rgb(72, 55, 38));
                gc.fillRect(px, py, bw, bh);

                gc.setFill(Color.rgb(110, 85, 55));
                gc.fillRect(px + 3, py + bh * 0.35, bw - 6, bh * 0.55);

                gc.setFill(Color.rgb(130, 100, 65));
                gc.fillRect(px + 3, py + bh * 0.35, bw - 6, 4);

                gc.setFill(Color.rgb(55, 55, 60));
                double ch1X = px + bw * 0.28;
                double ch2X = px + bw * 0.62;
                double chW  = bw * 0.10;
                double chH  = bh * 0.48;
                gc.fillRect(ch1X, py + bh * 0.05, chW, chH);
                gc.fillRect(ch2X, py + bh * 0.08, chW, chH * 0.9);

                gc.setFill(Color.rgb(70, 70, 75));
                gc.fillRect(ch1X - 2, py + bh * 0.05, chW + 4, 3);
                gc.fillRect(ch2X - 2, py + bh * 0.08, chW + 4, 3);

                gc.setFill(Color.rgb(200, 200, 210, 0.25));
                gc.fillOval(ch1X - 3, py + bh * 0.02, chW + 6, chW + 4);
                gc.fillOval(ch2X - 3, py + bh * 0.05, chW + 6, chW + 4);

                gc.setFill(Color.rgb(90, 70, 45, 0.6));
                double wSize = 5;
                gc.fillRect(px + bw * 0.12, py + bh * 0.48, wSize, wSize);
                gc.fillRect(px + bw * 0.22, py + bh * 0.48, wSize, wSize);
                gc.fillRect(px + bw * 0.68, py + bh * 0.48, wSize, wSize);
                gc.fillRect(px + bw * 0.78, py + bh * 0.48, wSize, wSize);

                gc.setStroke(Color.rgb(180, 130, 60, 0.7));
                gc.setLineWidth(1.5);
                gc.strokeRect(px + 0.5, py + 0.5, bw - 1, bh - 1);
                gc.setLineWidth(1);
            }
        }
    }

    private void drawOverlays(GraphicsContext gc, Tile tile, double px, double py) {
        if (tile.hasStop() && tile.getType() == TileType.ROAD) {
            double T  = BASE_TILE_SIZE;
            double cx = px + T / 2.0;
            double cy = py + T / 2.0;
            gc.setFill(Color.rgb(0, 80, 200, 0.9));
            gc.fillRoundRect(cx - 7, py + 3, 14, 10, 3, 3);
            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("SansSerif", FontWeight.BOLD, 7));
            gc.fillText("BUS", cx, py + 11);
            gc.setFill(Color.rgb(80, 80, 85));
            gc.fillRect(cx - 1, py + 13, 2, T - 16);
        }
        gc.setLineWidth(1);
        gc.setLineDashes(0);
    }

    private Label panelHeader(String text) {
        Label l = new Label(text);
        l.setStyle(
            "-fx-font-size: 10;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: " + C_ACCENT + ";" +
            "-fx-letter-spacing: 1;"
        );
        return l;
    }

    private Separator styledSeparator() {
        Separator s = new Separator();
        s.setStyle("-fx-background-color: " + C_BORDER + ";");
        return s;
    }
}