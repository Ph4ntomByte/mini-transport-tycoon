package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.Economy;
import hu.elte.cssr.model.GameMap;
import hu.elte.cssr.model.Route;
import hu.elte.cssr.model.Tile;
import hu.elte.cssr.model.TileType;
import hu.elte.cssr.model.Vehicle;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;

public class GameView {
    private static final int TILE_SIZE = 32;

    private enum Tool {
        NONE("None", ""),
        BUILD_ROAD("Build Road", " - $5,000"),
        DEMOLISH_ROAD("Demolish Road", " - $2,500 refund"),
        PLACE_STOP("Place Stop", " - $10,000"),
        REMOVE_STOP("Remove Stop", " - $5,000 refund");

        final String name;
        final String cost;

        Tool(String name, String cost) {
            this.name = name;
            this.cost = cost;
        }
    }

    private final Stage stage;
    private final GameController controller;
    private final GameMap gameMap;
    private Economy economy;

    private final Label capitalLabel = new Label("Capital: $50,000");
    private final Label speedLabel   = new Label("Speed: 1×");
    private final Label timeLabel    = new Label("Time: 00:00");
    private final Label statusLabel  = new Label("Tool: None  |  Cursor: (0, 0)");
    private Canvas mapCanvas;
    private Tool selectedTool = Tool.NONE;
    private Button buildRoadBtn, demolishRoadBtn, placeStopBtn, removeStopBtn;

    private VBox routesListBox;
    private VBox vehiclesListBox;

    public GameView(Stage stage, GameController controller, GameMap gameMap, Economy economy) {
        this.stage = stage;
        this.controller = controller;
        this.gameMap = gameMap;
        this.economy = economy;
    }

    public Scene createScene() {
        BorderPane root = new BorderPane();
        root.setTop(buildTopBar());
        root.setLeft(buildLeftToolPanel());
        root.setCenter(buildMapArea());
        root.setRight(buildRightInfoPanel());
        root.setBottom(buildStatusBar());

        stage.setMinWidth(1024);
        stage.setMinHeight(640);
        stage.setMaximized(true);

        return new Scene(root, 1280, 720);
    }

    private HBox buildTopBar() {
        Button pause = new Button("Pause");
        Button x1    = new Button("1×");
        Button x2    = new Button("2×");
        Button x4    = new Button("4×");
        Button save  = new Button("Save");
        Button load  = new Button("Load");
        Button menu  = new Button("Main Menu");

        pause.setOnAction(e -> controller.setPaused());
        x1.setOnAction(e -> controller.setNormalSpeed());
        x2.setOnAction(e -> controller.setFastSpeed());
        x4.setOnAction(e -> controller.setVeryFastSpeed());
        menu.setOnAction(e -> controller.showMainMenu(stage));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bar = new HBox(
                10,
                capitalLabel,
                new Label("|"),
                speedLabel,
                new Label("|"),
                timeLabel,
                spacer,
                pause, x1, x2, x4,
                new Label("|"),
                save, load,
                new Label("|"),
                menu
        );

        bar.setStyle("-fx-padding: 6 10; -fx-background-color: #e0e0e0; -fx-border-color: #999; -fx-border-width: 0 0 1 0;");
        return bar;
    }

    private VBox buildLeftToolPanel() {
        Label header = new Label("TOOLS");
        header.setFont(Font.font("System", FontWeight.BOLD, 12));
        header.setStyle("-fx-padding: 6 0 4 0;");

        buildRoadBtn    = makeToolButton("Build Road\n($5K)",      Tool.BUILD_ROAD);
        demolishRoadBtn = makeToolButton("Demolish Road\n(+$2.5K)", Tool.DEMOLISH_ROAD);
        placeStopBtn    = makeToolButton("Place Stop\n($10K)",     Tool.PLACE_STOP);
        removeStopBtn   = makeToolButton("Remove Stop\n(+$5K)",    Tool.REMOVE_STOP);

        VBox panel = new VBox(6, header, buildRoadBtn, demolishRoadBtn, placeStopBtn, removeStopBtn);
        panel.setStyle("-fx-padding: 8; -fx-background-color: #d4d4d4; -fx-border-color: #999; -fx-border-width: 0 1 0 0;");
        panel.setPrefWidth(120);

        for (javafx.scene.Node node : new javafx.scene.Node[]{buildRoadBtn, demolishRoadBtn, placeStopBtn, removeStopBtn}) {
            ((Button) node).setMaxWidth(Double.MAX_VALUE);
        }

        return panel;
    }

    private Button makeToolButton(String text, Tool tool) {
        Button btn = new Button(text);
        btn.setStyle("-fx-padding: 8; -fx-font-size: 10;");
        btn.setOnAction(e -> selectTool(tool));
        return btn;
    }

    private VBox buildRightInfoPanel() {
        Label routesHeader = new Label("ROUTES");
        routesHeader.setFont(Font.font("System", FontWeight.BOLD, 12));
        routesHeader.setStyle("-fx-padding: 6 0 4 0;");

        routesListBox = new VBox(4);
        routesListBox.setStyle("-fx-padding: 0 0 8 0;");

        Label vehiclesHeader = new Label("VEHICLES");
        vehiclesHeader.setFont(Font.font("System", FontWeight.BOLD, 12));
        vehiclesHeader.setStyle("-fx-padding: 6 0 4 0;");

        vehiclesListBox = new VBox(4);

        VBox panel = new VBox(4, routesHeader, routesListBox, vehiclesHeader, vehiclesListBox);
        panel.setStyle("-fx-padding: 8; -fx-background-color: #d4d4d4; -fx-border-color: #999; -fx-border-width: 0 0 0 1;");
        panel.setPrefWidth(160);

        refreshRightPanel();
        return panel;
    }

    private void refreshRightPanel() {
        routesListBox.getChildren().clear();
        vehiclesListBox.getChildren().clear();

        java.util.List<Route> routes = gameMap.getRoutes();
        if (routes.isEmpty()) {
            routesListBox.getChildren().add(makeInfoLabel("No routes"));
        } else {
            for (int i = 0; i < routes.size(); i++) {
                Route r = routes.get(i);
                String vInfo = r.getAssignedVehicle() != null
                        ? " [V#" + r.getAssignedVehicle().getId() + "]"
                        : " [no vehicle]";
                routesListBox.getChildren().add(makeInfoLabel("Route " + (i + 1) + vInfo));
                routesListBox.getChildren().add(makeInfoLabel("  " + r.getStops().size() + " stops", true));
            }
        }

        boolean anyVehicle = false;
        for (Route r : routes) {
            Vehicle v = r.getAssignedVehicle();
            if (v != null) {
                anyVehicle = true;
                String cargo = v.getCargo() + "/" + v.getCapacity();
                vehiclesListBox.getChildren().add(makeInfoLabel("V#" + v.getId() + " cargo:" + cargo));
            }
        }
        if (!anyVehicle) {
            vehiclesListBox.getChildren().add(makeInfoLabel("No vehicles"));
        }
    }

    private Label makeInfoLabel(String text) {
        return makeInfoLabel(text, false);
    }

    private Label makeInfoLabel(String text, boolean secondary) {
        Label lbl = new Label(text);
        lbl.setWrapText(true);
        lbl.setStyle(secondary
                ? "-fx-font-size: 10; -fx-text-fill: #555;"
                : "-fx-font-size: 10;");
        return lbl;
    }

    private void selectTool(Tool tool) {
        selectedTool = tool;
        String normal   = "-fx-padding: 8; -fx-font-size: 10;";
        String selected = "-fx-padding: 8; -fx-font-size: 10; -fx-base: #4CAF50;";
        buildRoadBtn.setStyle(tool    == Tool.BUILD_ROAD    ? selected : normal);
        demolishRoadBtn.setStyle(tool == Tool.DEMOLISH_ROAD ? selected : normal);
        placeStopBtn.setStyle(tool    == Tool.PLACE_STOP    ? selected : normal);
        removeStopBtn.setStyle(tool   == Tool.REMOVE_STOP   ? selected : normal);
    }

    private ScrollPane buildMapArea() {
        int canvasW = gameMap.getWidth()  * TILE_SIZE;
        int canvasH = gameMap.getHeight() * TILE_SIZE;

        mapCanvas = new Canvas(canvasW, canvasH);
        drawMap(mapCanvas.getGraphicsContext2D());

        mapCanvas.setOnMouseMoved(e -> {
            int tx = (int) (e.getX() / TILE_SIZE);
            int ty = (int) (e.getY() / TILE_SIZE);
            String toolInfo = selectedTool == Tool.NONE ? "Tool: None" : "Tool: " + selectedTool.name + selectedTool.cost;
            statusLabel.setText(toolInfo + "  |  Cursor: (" + tx + ", " + ty + ")");
        });

        mapCanvas.setOnMouseClicked(e -> {
            int tx = (int) (e.getX() / TILE_SIZE);
            int ty = (int) (e.getY() / TILE_SIZE);

            boolean ok = false;
            switch (selectedTool) {
                case BUILD_ROAD    -> ok = controller.buildRoad(tx, ty);
                case DEMOLISH_ROAD -> ok = controller.demolishRoad(tx, ty);
                case PLACE_STOP    -> ok = controller.placeStop(tx, ty);
                case REMOVE_STOP   -> ok = controller.removeStop(tx, ty);
                default            -> {}
            }
            if (ok) redrawMap();
        });

        Pane pane = new Pane(mapCanvas);
        pane.setMinSize(canvasW, canvasH);
        pane.setMaxSize(canvasW, canvasH);

        ScrollPane scroll = new ScrollPane(pane);
        scroll.setFitToWidth(false);
        scroll.setFitToHeight(false);
        scroll.setStyle("-fx-background-color: #1e1e1e;");
        return scroll;
    }

    private HBox buildStatusBar() {
        HBox bar = new HBox(statusLabel);
        bar.setStyle("-fx-padding: 4 10; -fx-background-color: #e0e0e0; -fx-border-color: #999; -fx-border-width: 1 0 0 0;");
        return bar;
    }

    public void updateTopBar(String capitalText, String speedText, String timeText) {
        capitalLabel.setText(capitalText);
        speedLabel.setText(speedText);
        timeLabel.setText(timeText);
        refreshRightPanel();
    }

    public void redrawMap() {
        if (mapCanvas != null) {
            drawMap(mapCanvas.getGraphicsContext2D());
        }
    }

    private void drawMap(GraphicsContext gc) {
        gc.setTextAlign(TextAlignment.CENTER);

        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                Tile tile = gameMap.getTile(x, y);
                double px = x * TILE_SIZE;
                double py = y * TILE_SIZE;

                drawTile(gc, tile, px, py);

                gc.setStroke(Color.rgb(0, 0, 0, 0.12));
                gc.setLineWidth(1);
                gc.strokeRect(px, py, TILE_SIZE, TILE_SIZE);
            }
        }
    }

    private void drawTile(GraphicsContext gc, Tile tile, double px, double py) {
        TileType type = tile.getType();
        double cx = px + TILE_SIZE / 2.0;
        double cy = py + TILE_SIZE / 2.0;

        switch (type) {
            case ROAD -> {
                gc.setFill(Color.rgb(100, 100, 100));
                gc.fillRect(px, py, TILE_SIZE, TILE_SIZE);
                gc.setStroke(Color.rgb(220, 220, 220, 0.7));
                gc.setLineWidth(1);
                gc.strokeLine(cx, py + 4, cx, py + TILE_SIZE - 4);
            }
            case CITY -> {
                gc.setFill(Color.rgb(70, 130, 180));
                gc.fillRect(px, py, TILE_SIZE, TILE_SIZE);
                gc.setFill(Color.rgb(200, 230, 255));
                gc.fillRect(px + 4,  py + 11, 7,  10);
                gc.fillRect(px + 13, py + 7,  6,  14);
                gc.fillRect(px + 21, py + 14, 7,  7);
            }
            case FACILITY -> {
                gc.setFill(Color.rgb(139, 90, 43));
                gc.fillRect(px, py, TILE_SIZE, TILE_SIZE);
                gc.setFill(Color.rgb(210, 160, 100));
                gc.fillRect(px + 5,  py + 14, 18, 10);
                gc.fillRect(px + 8,  py + 8,  4,  7);
                gc.fillRect(px + 18, py + 5,  4,  10);
            }
            case FOREST -> {
                gc.setFill(Color.rgb(34, 100, 34));
                gc.fillRect(px, py, TILE_SIZE, TILE_SIZE);
                gc.setFill(Color.rgb(60, 160, 60));
                gc.fillPolygon(
                    new double[]{cx - 8, cx - 1, cx - 14},
                    new double[]{py + 22, py + 8, py + 22}, 3);
                gc.fillPolygon(
                    new double[]{cx + 8, cx + 14, cx + 1},
                    new double[]{py + 22, py + 8, py + 22}, 3);
            }
            case WATER -> {
                gc.setFill(Color.rgb(65, 105, 225));
                gc.fillRect(px, py, TILE_SIZE, TILE_SIZE);
                gc.setStroke(Color.rgb(135, 180, 255, 0.8));
                gc.setLineWidth(2);
                gc.strokeLine(px + 4,  cy - 3, px + 13, cy - 6);
                gc.strokeLine(px + 15, cy - 3, px + 27, cy - 6);
                gc.strokeLine(px + 4,  cy + 4, px + 13, cy + 1);
                gc.strokeLine(px + 15, cy + 4, px + 27, cy + 1);
            }
            case GARAGE -> {
                gc.setFill(Color.rgb(220, 140, 0));
                gc.fillRect(px, py, TILE_SIZE, TILE_SIZE);
                gc.setFill(Color.WHITE);
                gc.setFont(Font.font("Monospace", 11));
                gc.fillText("G", cx, cy + 4);
            }
            default -> {  // EMPTY
                gc.setFill(Color.rgb(144, 200, 100));
                gc.fillRect(px, py, TILE_SIZE, TILE_SIZE);
            }
        }

        if (tile.hasStop() && type == TileType.ROAD) {
            gc.setFill(Color.YELLOW);
            gc.fillOval(px + 7, py + 7, TILE_SIZE - 14, TILE_SIZE - 14);
            gc.setStroke(Color.DARKORANGE);
            gc.setLineWidth(1.5);
            gc.strokeOval(px + 7, py + 7, TILE_SIZE - 14, TILE_SIZE - 14);
            gc.setFill(Color.BLACK);
            gc.setFont(Font.font("Monospace", 10));
            gc.fillText("S", cx, cy + 4);
        }

        gc.setLineWidth(1);
    }
}
