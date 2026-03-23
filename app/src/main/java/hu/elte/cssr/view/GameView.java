package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.Economy;
import hu.elte.cssr.model.GameMap;
import hu.elte.cssr.model.Tile;
import hu.elte.cssr.model.TileType;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class GameView {
    private static final int TILE_SIZE = 24;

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



    public GameView(Stage stage, GameController controller, GameMap gameMap, Economy economy) {
        this.stage = stage;
        this.controller = controller;
        this.gameMap = gameMap;
        this.economy = economy;
    }

    public Scene createScene() {
        BorderPane root = new BorderPane();
        root.setTop(buildTopBar());
        root.setCenter(buildMapArea());
        root.setBottom(buildStatusBar());
        return new Scene(root, 900, 620);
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

        // Tool buttons
        buildRoadBtn = new Button("Build Road\n($5K)");
        buildRoadBtn.setStyle("-fx-padding: 8; -fx-font-size: 10;");
        buildRoadBtn.setOnAction(e -> selectTool(Tool.BUILD_ROAD));

        demolishRoadBtn = new Button("Demolish Road\n(+$2.5K)");
        demolishRoadBtn.setStyle("-fx-padding: 8; -fx-font-size: 10;");
        demolishRoadBtn.setOnAction(e -> selectTool(Tool.DEMOLISH_ROAD));

        placeStopBtn = new Button("Place Stop\n($10K)");
        placeStopBtn.setStyle("-fx-padding: 8; -fx-font-size: 10;");
        placeStopBtn.setOnAction(e -> selectTool(Tool.PLACE_STOP));

        removeStopBtn = new Button("Remove Stop\n(+$5K)");
        removeStopBtn.setStyle("-fx-padding: 8; -fx-font-size: 10;");
        removeStopBtn.setOnAction(e -> selectTool(Tool.REMOVE_STOP));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bar = new HBox(
                10,
                buildRoadBtn, demolishRoadBtn, placeStopBtn, removeStopBtn,
                new Label("|"),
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

    private void selectTool(Tool tool) {
        selectedTool = tool;
        // Update button styles
        buildRoadBtn.setStyle(tool == Tool.BUILD_ROAD ? "-fx-padding: 8; -fx-font-size: 10; -fx-base: #4CAF50;" : "-fx-padding: 8; -fx-font-size: 10;");
        demolishRoadBtn.setStyle(tool == Tool.DEMOLISH_ROAD ? "-fx-padding: 8; -fx-font-size: 10; -fx-base: #4CAF50;" : "-fx-padding: 8; -fx-font-size: 10;");
        placeStopBtn.setStyle(tool == Tool.PLACE_STOP ? "-fx-padding: 8; -fx-font-size: 10; -fx-base: #4CAF50;" : "-fx-padding: 8; -fx-font-size: 10;");
        removeStopBtn.setStyle(tool == Tool.REMOVE_STOP ? "-fx-padding: 8; -fx-font-size: 10; -fx-base: #4CAF50;" : "-fx-padding: 8; -fx-font-size: 10;");
    }

    private ScrollPane buildMapArea() {
        int canvasW = gameMap.getWidth() * TILE_SIZE;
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

            boolean actionSuccessful = false;
            switch (selectedTool) {
                case BUILD_ROAD:
                    actionSuccessful = controller.buildRoad(tx, ty);
                    break;
                case DEMOLISH_ROAD:
                    actionSuccessful = controller.demolishRoad(tx, ty);
                    break;
                case PLACE_STOP:
                    actionSuccessful = controller.placeStop(tx, ty);
                    break;
                case REMOVE_STOP:
                    actionSuccessful = controller.removeStop(tx, ty);
                    break;
                default:
                    break;
            }

            if (actionSuccessful) {
                drawMap(mapCanvas.getGraphicsContext2D());
            }
        });

        Pane pane = new Pane(mapCanvas);
        ScrollPane scroll = new ScrollPane(pane);
        scroll.setFitToWidth(false);
        scroll.setFitToHeight(false);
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
    }

    public void redrawMap() {
        if (mapCanvas != null) {
            drawMap(mapCanvas.getGraphicsContext2D());
        }
    }

    private void drawMap(GraphicsContext gc) {
        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                Tile tile = gameMap.getTile(x, y);
                
                // Draw base tile color
                if (tile.hasStop() && tile.getType() == TileType.ROAD) {
                    gc.setFill(Color.YELLOW); // Show stops as yellow on roads
                } else {
                    gc.setFill(colorFor(tile.getType()));
                }
                
                gc.fillRect(x * TILE_SIZE, y * TILE_SIZE, TILE_SIZE, TILE_SIZE);
                gc.setStroke(Color.LIGHTGRAY);
                gc.strokeRect(x * TILE_SIZE, y * TILE_SIZE, TILE_SIZE, TILE_SIZE);
            }
        }
    }

    private Color colorFor(TileType type) {
        return switch (type) {
            case ROAD     -> Color.GRAY;
            case CITY     -> Color.STEELBLUE;
            case FACILITY -> Color.SIENNA;
            case WATER    -> Color.CORNFLOWERBLUE;
            case FOREST   -> Color.FORESTGREEN;
            case STOP     -> Color.YELLOW;
            case GARAGE   -> Color.ORANGE;
            default       -> Color.LIGHTGREEN;
        };
    }
}