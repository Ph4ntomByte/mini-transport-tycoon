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
    private static final double ZOOM_MIN       = 0.4;
    private static final double ZOOM_MAX       = 2.5;
    private static final double ZOOM_STEP      = 0.12;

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
    private double zoom = 1.0;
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

        Label costHeader = new Label("COST REFERENCE");
        costHeader.setStyle("-fx-font-size: 9; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT_DIM + "; -fx-padding: 8 0 4 0;");

        VBox costs = new VBox(3,
            costLine("Build Road",    "$5,000"),
            costLine("Demolish Road", "+$2,500"),
            costLine("Place Stop",    "$10,000"),
            costLine("Remove Stop",   "+$5,000")
        );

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
            int tx = (int) ((e.getX() - panX) / tileSize());
            int ty = (int) ((e.getY() - panY) / tileSize());
            updateStatusText(tx, ty);
        });

        mapViewport.setOnMouseReleased(e -> {
            mapViewport.setCursor(selectedTool == Tool.NONE ? Cursor.OPEN_HAND : Cursor.CROSSHAIR);
            if (!wasDragged) {
                int tx = (int) ((e.getX() - panX) / tileSize());
                int ty = (int) ((e.getY() - panY) / tileSize());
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
            int tx = (int) ((e.getX() - panX) / tileSize());
            int ty = (int) ((e.getY() - panY) / tileSize());
            updateStatusText(tx, ty);
        });

        mapViewport.setOnScroll(e -> {
            double delta     = e.getDeltaY() > 0 ? ZOOM_STEP : -ZOOM_STEP;
            double newZoom   = Math.max(ZOOM_MIN, Math.min(ZOOM_MAX, zoom + delta));
            if (newZoom == zoom) return;
            double mouseX    = e.getX();
            double mouseY    = e.getY();
            double worldX    = (mouseX - panX) / tileSize();
            double worldY    = (mouseY - panY) / tileSize();
            zoom = newZoom;
            panX = clampPanX(mouseX - worldX * tileSize());
            panY = clampPanY(mouseY - worldY * tileSize());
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
        mapCanvas.setScaleX(zoom);
        mapCanvas.setScaleY(zoom);
        mapCanvas.setTranslateX(panX + (zoom - 1) * mapCanvas.getWidth()  / 2.0);
        mapCanvas.setTranslateY(panY + (zoom - 1) * mapCanvas.getHeight() / 2.0);
    }

    private void centreView() {
        double viewW   = mapViewport.getWidth();
        double viewH   = mapViewport.getHeight();
        double canvasW = gameMap.getWidth()  * tileSize();
        double canvasH = gameMap.getHeight() * tileSize();
        panX = clampPanX((viewW - canvasW) / 2.0);
        panY = clampPanY((viewH - canvasH) / 2.0);
        applyTransform();
    }

    private double tileSize() { return BASE_TILE_SIZE * zoom; }

    private double clampPanX(double px) {
        double viewW   = mapViewport.getWidth();
        double canvasW = gameMap.getWidth() * tileSize();
        double minPan  = Math.min(0, viewW - canvasW);
        return Math.min(0, Math.max(minPan, px));
    }

    private double clampPanY(double py) {
        double viewH   = mapViewport.getHeight();
        double canvasH = gameMap.getHeight() * tileSize();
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
                gc.setStroke(Color.rgb(0, 0, 0, 0.18));
                gc.setLineWidth(0.5);
                gc.strokeRect(px, py, BASE_TILE_SIZE, BASE_TILE_SIZE);
            }
        }
    }

    private void drawBaseTile(GraphicsContext gc, Tile tile, int x, int y, double px, double py) {
        switch (tile.getType()) {
            case ROAD -> {
                drawRoadTile(gc, x, y, px, py);
            }
            case CITY -> {
                gc.setFill(Color.rgb(60, 100, 150));
                gc.fillRect(px, py, BASE_TILE_SIZE, BASE_TILE_SIZE);
            }
            case FACILITY -> {
                gc.setFill(Color.rgb(90, 60, 30));
                gc.fillRect(px, py, BASE_TILE_SIZE, BASE_TILE_SIZE);
            }
            case FOREST -> {
                gc.setFill(Color.rgb(28, 85, 28));
                gc.fillRect(px, py, BASE_TILE_SIZE, BASE_TILE_SIZE);
                double cx = px + BASE_TILE_SIZE / 2.0;
                gc.setFill(Color.rgb(40, 140, 40));
                gc.fillPolygon(
                    new double[]{cx - 7, cx, cx + 7},
                    new double[]{py + 22, py + 7, py + 22}, 3);
                gc.setFill(Color.rgb(55, 160, 55));
                gc.fillPolygon(
                    new double[]{cx - 5, cx + 2, cx + 9},
                    new double[]{py + 20, py + 6, py + 20}, 3);
                gc.setFill(Color.rgb(100, 60, 20));
                gc.fillRect(cx - 1, py + 22, 3, 6);
            }
            case WATER -> {
                gc.setFill(Color.rgb(30, 80, 180));
                gc.fillRect(px, py, BASE_TILE_SIZE, BASE_TILE_SIZE);
                gc.setFill(Color.rgb(60, 120, 220));
                gc.fillRect(px, py, BASE_TILE_SIZE, BASE_TILE_SIZE / 2.0);
                double cy = py + BASE_TILE_SIZE / 2.0;
                gc.setStroke(Color.rgb(160, 210, 255, 0.7));
                gc.setLineWidth(1.5);
                gc.strokeLine(px + 3,  cy - 4, px + 12, cy - 7);
                gc.strokeLine(px + 14, cy - 4, px + 28, cy - 7);
                gc.strokeLine(px + 3,  cy + 3, px + 12, cy);
                gc.strokeLine(px + 14, cy + 3, px + 28, cy);
            }
            case GARAGE -> {
                gc.setFill(Color.rgb(180, 100, 0));
                gc.fillRect(px, py, BASE_TILE_SIZE, BASE_TILE_SIZE);
                gc.setFill(Color.rgb(220, 140, 20));
                gc.fillRect(px + 3, py + 3, BASE_TILE_SIZE - 6, BASE_TILE_SIZE - 6);
                gc.setFill(Color.WHITE);
                gc.setFont(Font.font("Monospace", FontWeight.BOLD, 13));
                gc.fillText("G", px + BASE_TILE_SIZE / 2.0, py + BASE_TILE_SIZE / 2.0 + 5);
            }
            default -> {
                boolean checker = (x + y) % 2 == 0;
                gc.setFill(checker ? Color.rgb(100, 160, 70) : Color.rgb(108, 168, 75));
                gc.fillRect(px, py, BASE_TILE_SIZE, BASE_TILE_SIZE);
            }
        }

        gc.setLineWidth(1);
        gc.setLineDashes(0);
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

        int connections = (N ? 1 : 0) + (S ? 1 : 0) + (E ? 1 : 0) + (W ? 1 : 0);

        double T  = BASE_TILE_SIZE;
        double cx = px + T / 2.0;
        double cy = py + T / 2.0;
        double rb = T * 0.28;
        double rm = T * 0.44;

        gc.setFill(Color.rgb(55, 55, 58));
        gc.fillRect(px, py, T, T);

        gc.setFill(Color.rgb(72, 72, 76));

        if (connections == 0 || connections == 1 || (!N && !S && E && W) || (N && S && !E && !W)) {
            boolean horiz = (E || W) && !N && !S;
            boolean vert  = (N || S) && !E && !W;
            boolean single = connections <= 1;

            if (horiz || (single && !N && !S)) {
                gc.fillRect(px, cy - rb, T, rb * 2);
                gc.setFill(Color.rgb(90, 90, 94));
                gc.fillRect(px, cy - rb, T, 2);
                gc.fillRect(px, cy + rb - 2, T, 2);
                gc.setStroke(Color.rgb(220, 210, 60, 0.55));
                gc.setLineDashes(4, 4);
                gc.setLineWidth(1);
                gc.strokeLine(px + 2, cy, px + T - 2, cy);
                gc.setLineDashes(0);
            } else {
                gc.fillRect(cx - rb, py, rb * 2, T);
                gc.setFill(Color.rgb(90, 90, 94));
                gc.fillRect(cx - rb, py, 2, T);
                gc.fillRect(cx + rb - 2, py, 2, T);
                gc.setStroke(Color.rgb(220, 210, 60, 0.55));
                gc.setLineDashes(4, 4);
                gc.setLineWidth(1);
                gc.strokeLine(cx, py + 2, cx, py + T - 2);
                gc.setLineDashes(0);
            }
        } else if (connections == 4) {
            gc.fillRect(px, cy - rb, T, rb * 2);
            gc.fillRect(cx - rb, py, rb * 2, T);
            gc.setFill(Color.rgb(90, 90, 94));
            gc.fillRect(px,       cy - rb,     T,  2);
            gc.fillRect(px,       cy + rb - 2, T,  2);
            gc.fillRect(cx - rb,  py,           2,  T);
            gc.fillRect(cx + rb - 2, py,        2,  T);
            gc.setFill(Color.rgb(72, 72, 76));
            gc.fillRect(cx - rb, cy - rb, rb * 2, rb * 2);
            gc.setFill(Color.rgb(220, 200, 60, 0.7));
            double d = T * 0.08;
            gc.fillOval(cx - d, cy - d, d * 2, d * 2);
        } else if (N && S && E && !W) {
            gc.fillRect(px, cy - rb, T, rb * 2);
            gc.fillRect(cx - rb, py, rb * 2, T);
            gc.setFill(Color.rgb(90, 90, 94));
            gc.fillRect(px,      cy - rb,     T,  2);
            gc.fillRect(px,      cy + rb - 2, T,  2);
            gc.fillRect(cx - rb, py,          2,  T);
            gc.fillRect(cx + rb - 2, py,      2,  T);
            gc.setFill(Color.rgb(55, 55, 58)); gc.fillRect(px, cy - rb, cx - rb - px, rb * 2);
            gc.setFill(Color.rgb(55, 55, 58));
            gc.fillRect(px, cy - rb, cx - rb - px, rb * 2);
            gc.setFill(Color.rgb(90, 90, 94));
            gc.fillRect(cx - rb, cy - rb, 2, rb * 2);
        } else if (N && S && W && !E) {
            gc.fillRect(px, cy - rb, T, rb * 2);
            gc.fillRect(cx - rb, py, rb * 2, T);
            gc.setFill(Color.rgb(55, 55, 58));
            gc.fillRect(cx + rb, cy - rb, px + T - (cx + rb), rb * 2);
            gc.setFill(Color.rgb(90, 90, 94));
            gc.fillRect(cx + rb - 2, cy - rb, 2, rb * 2);
            gc.fillRect(cx - rb, py, 2, T);
            gc.fillRect(cx + rb - 2, py, 2, T);
            gc.fillRect(px, cy - rb, T, 2);
            gc.fillRect(px, cy + rb - 2, T, 2);
        } else if (E && W && N && !S) {
            gc.fillRect(px, cy - rb, T, rb * 2);
            gc.fillRect(cx - rb, py, rb * 2, T);
            gc.setFill(Color.rgb(55, 55, 58));
            gc.fillRect(cx - rb, cy + rb, rb * 2, py + T - (cy + rb));
            gc.setFill(Color.rgb(90, 90, 94));
            gc.fillRect(px, cy - rb, T, 2);
            gc.fillRect(px, cy + rb - 2, T, 2);
            gc.fillRect(cx - rb, py, 2, T);
            gc.fillRect(cx + rb - 2, py, 2, T);
            gc.fillRect(cx - rb, cy + rb - 2, rb * 2, 2);
        } else if (E && W && S && !N) {
            gc.fillRect(px, cy - rb, T, rb * 2);
            gc.fillRect(cx - rb, py, rb * 2, T);
            gc.setFill(Color.rgb(55, 55, 58));
            gc.fillRect(cx - rb, py, rb * 2, cy - rb - py);
            gc.setFill(Color.rgb(90, 90, 94));
            gc.fillRect(px, cy - rb, T, 2);
            gc.fillRect(px, cy + rb - 2, T, 2);
            gc.fillRect(cx - rb, py, 2, T);
            gc.fillRect(cx + rb - 2, py, 2, T);
            gc.fillRect(cx - rb, cy - rb, rb * 2, 2);
        } else if (N && E && !S && !W) {
            gc.fillRect(cx - rb, py, rb * 2, cy + rb - py);
            gc.fillRect(cx - rb, cy - rb, px + T - (cx - rb), rb * 2);
            gc.setFill(Color.rgb(90, 90, 94));
            gc.fillRect(cx - rb, py, 2, cy + rb - py);
            gc.fillRect(cx + rb - 2, py, 2, cy - rb - py);
            gc.fillRect(cx - rb, cy - rb, T, 2);
            gc.fillRect(cx - rb, cy + rb - 2, px + T - (cx - rb), 2);
        } else if (N && W && !S && !E) {
            gc.fillRect(cx - rb, py, rb * 2, cy + rb - py);
            gc.fillRect(px, cy - rb, cx + rb - px, rb * 2);
            gc.setFill(Color.rgb(90, 90, 94));
            gc.fillRect(cx + rb - 2, py, 2, cy + rb - py);
            gc.fillRect(cx - rb, py, 2, cy - rb - py);
            gc.fillRect(px, cy - rb, cx + rb - px, 2);
            gc.fillRect(px, cy + rb - 2, cx + rb - px, 2);
        } else if (S && E && !N && !W) {
            gc.fillRect(cx - rb, cy - rb, rb * 2, py + T - (cy - rb));
            gc.fillRect(cx - rb, cy - rb, px + T - (cx - rb), rb * 2);
            gc.setFill(Color.rgb(90, 90, 94));
            gc.fillRect(cx - rb, cy - rb, 2, py + T - (cy - rb));
            gc.fillRect(cx + rb - 2, cy + rb - 2, 2, py + T - (cy + rb - 2));
            gc.fillRect(cx - rb, cy - rb, px + T - (cx - rb), 2);
            gc.fillRect(cx - rb, cy + rb - 2, px + T - (cx - rb), 2);
        } else if (S && W && !N && !E) {
            gc.fillRect(cx - rb, cy - rb, rb * 2, py + T - (cy - rb));
            gc.fillRect(px, cy - rb, cx + rb - px, rb * 2);
            gc.setFill(Color.rgb(90, 90, 94));
            gc.fillRect(cx + rb - 2, cy - rb, 2, py + T - (cy - rb));
            gc.fillRect(cx - rb, cy + rb - 2, 2, py + T - (cy + rb - 2));
            gc.fillRect(px, cy - rb, cx + rb - px, 2);
            gc.fillRect(px, cy + rb - 2, cx + rb - px, 2);
        } else {
            boolean horiz = E || W;
            boolean vert  = N || S;
            if (horiz) {
                gc.fillRect(px, cy - rb, T, rb * 2);
                gc.setFill(Color.rgb(90, 90, 94));
                gc.fillRect(px, cy - rb, T, 2);
                gc.fillRect(px, cy + rb - 2, T, 2);
                gc.setStroke(Color.rgb(220, 210, 60, 0.55));
                gc.setLineDashes(4, 4); gc.setLineWidth(1);
                gc.strokeLine(px + 2, cy, px + T - 2, cy);
                gc.setLineDashes(0);
            }
            if (vert) {
                gc.fillRect(cx - rb, py, rb * 2, T);
                gc.setFill(Color.rgb(90, 90, 94));
                gc.fillRect(cx - rb, py, 2, T);
                gc.fillRect(cx + rb - 2, py, 2, T);
                gc.setStroke(Color.rgb(220, 210, 60, 0.55));
                gc.setLineDashes(4, 4); gc.setLineWidth(1);
                gc.strokeLine(cx, py + 2, cx, py + T - 2);
                gc.setLineDashes(0);
            }
        }

        gc.setLineDashes(0);
        gc.setLineWidth(1);
    }

    private void drawCityBlocks(GraphicsContext gc) {
        boolean[][] visited = new boolean[gameMap.getWidth()][gameMap.getHeight()];

        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                if (visited[x][y]) continue;
                if (gameMap.getTile(x, y).getType() != TileType.CITY) continue;

                int endX = x, endY = y;
                while (endX + 1 < gameMap.getWidth() && gameMap.getTile(endX + 1, y).getType() == TileType.CITY) endX++;
                while (endY + 1 < gameMap.getHeight() && gameMap.getTile(x, endY + 1).getType() == TileType.CITY) endY++;

                for (int bx = x; bx <= endX; bx++)
                    for (int by = y; by <= endY; by++)
                        visited[bx][by] = true;

                double px  = x * BASE_TILE_SIZE;
                double py  = y * BASE_TILE_SIZE;
                double bw  = (endX - x + 1) * BASE_TILE_SIZE;
                double bh  = (endY - y + 1) * BASE_TILE_SIZE;

                gc.setFill(Color.rgb(45, 80, 140));
                gc.fillRect(px, py, bw, bh);

                gc.setFill(Color.rgb(65, 100, 160));
                gc.fillRect(px, py + bh - 10, bw, 10);

                int numBuildings = (int)(bw / 22);
                for (int i = 0; i < numBuildings; i++) {
                    double bx2 = px + 4 + i * 22;
                    double bHeight = 10 + (i % 3) * 8;
                    gc.setFill(Color.rgb(160 + i * 10, 195 + i * 5, 240));
                    gc.fillRect(bx2, py + bh - 10 - bHeight, 14, bHeight);
                    gc.setFill(Color.rgb(255, 240, 100, 0.85));
                    gc.fillRect(bx2 + 2, py + bh - 10 - bHeight + 3, 3, 3);
                    gc.fillRect(bx2 + 7, py + bh - 10 - bHeight + 3, 3, 3);
                    if (bHeight > 16) {
                        gc.fillRect(bx2 + 2, py + bh - 10 - bHeight + 9, 3, 3);
                        gc.fillRect(bx2 + 7, py + bh - 10 - bHeight + 9, 3, 3);
                    }
                }

                gc.setStroke(Color.rgb(100, 150, 220, 0.9));
                gc.setLineWidth(2);
                gc.strokeRect(px + 1, py + 1, bw - 2, bh - 2);

                gc.setFill(Color.rgb(220, 235, 255));
                gc.setFont(Font.font("SansSerif", FontWeight.BOLD, Math.min(11, bw / 4)));
                gc.setTextAlign(TextAlignment.CENTER);
                gc.fillText("CITY", px + bw / 2.0, py + 12);
                gc.setLineWidth(1);
            }
        }
    }

    private void drawFacilityBlocks(GraphicsContext gc) {
        boolean[][] visited = new boolean[gameMap.getWidth()][gameMap.getHeight()];

        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                if (visited[x][y]) continue;
                if (gameMap.getTile(x, y).getType() != TileType.FACILITY) continue;

                int endX = x, endY = y;
                while (endX + 1 < gameMap.getWidth() && gameMap.getTile(endX + 1, y).getType() == TileType.FACILITY) endX++;
                while (endY + 1 < gameMap.getHeight() && gameMap.getTile(x, endY + 1).getType() == TileType.FACILITY) endY++;

                for (int bx = x; bx <= endX; bx++)
                    for (int by = y; by <= endY; by++)
                        visited[bx][by] = true;

                double px = x * BASE_TILE_SIZE;
                double py = y * BASE_TILE_SIZE;
                double bw = (endX - x + 1) * BASE_TILE_SIZE;
                double bh = (endY - y + 1) * BASE_TILE_SIZE;

                gc.setFill(Color.rgb(85, 55, 25));
                gc.fillRect(px, py, bw, bh);

                gc.setFill(Color.rgb(160, 110, 55));
                gc.fillRect(px + 4, py + bh - 16, bw - 8, 14);

                gc.setFill(Color.rgb(100, 100, 110));
                gc.fillRect(px + bw * 0.25 - 3, py + bh * 0.25, 7, bh * 0.5);
                gc.fillRect(px + bw * 0.65 - 3, py + bh * 0.18, 7, bh * 0.55);

                gc.setFill(Color.rgb(200, 200, 200, 0.35));
                gc.fillOval(px + bw * 0.25 - 4, py + bh * 0.22 - 6, 10, 10);
                gc.fillOval(px + bw * 0.65 - 4, py + bh * 0.15 - 6, 10, 10);

                gc.setStroke(Color.rgb(200, 130, 50, 0.9));
                gc.setLineWidth(2);
                gc.strokeRect(px + 1, py + 1, bw - 2, bh - 2);

                gc.setFill(Color.rgb(240, 200, 140));
                gc.setFont(Font.font("SansSerif", FontWeight.BOLD, Math.min(10, bw / 4)));
                gc.setTextAlign(TextAlignment.CENTER);
                gc.fillText("FACILITY", px + bw / 2.0, py + 12);
                gc.setLineWidth(1);
            }
        }
    }

    private void drawOverlays(GraphicsContext gc, Tile tile, double px, double py) {
        if (tile.hasStop() && tile.getType() == TileType.ROAD) {
            double cx = px + BASE_TILE_SIZE / 2.0;
            double cy = py + BASE_TILE_SIZE / 2.0;
            gc.setFill(Color.rgb(255, 220, 0, 0.9));
            gc.fillOval(px + 7, py + 7, BASE_TILE_SIZE - 14, BASE_TILE_SIZE - 14);
            gc.setStroke(Color.rgb(200, 120, 0));
            gc.setLineWidth(1.5);
            gc.strokeOval(px + 7, py + 7, BASE_TILE_SIZE - 14, BASE_TILE_SIZE - 14);
            gc.setFill(Color.rgb(60, 30, 0));
            gc.setFont(Font.font("Monospace", FontWeight.BOLD, 10));
            gc.fillText("S", cx, cy + 4);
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