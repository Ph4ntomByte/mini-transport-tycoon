package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.GameMap;
import hu.elte.cssr.model.Tile;
import hu.elte.cssr.model.TileType;
import hu.elte.cssr.model.ToolType;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.util.EnumMap;
import java.util.Map;

public class GameView {
    private static final int TILE_SIZE = 24;

    private final Stage stage;
    private final GameController controller;
    private final GameMap gameMap;

    private final Label capitalLabel = new Label("Capital: $50,000");
    private final Label speedLabel   = new Label("Speed: 1×");
    private final Label timeLabel    = new Label("Time: 00:00");
    private final Label statusLabel  = new Label("Tool: Build Road  |  Cursor: (0, 0)  |  Ready");

    private final ListView<String> routesListView = new ListView<>();
    private final ListView<String> vehiclesListView = new ListView<>();

    private final Map<ToolType, Button> toolButtons = new EnumMap<>(ToolType.class);

    private Canvas mapCanvas;

    public GameView(Stage stage, GameController controller, GameMap gameMap) {
        this.stage = stage;
        this.controller = controller;
        this.gameMap = gameMap;
    }

    public Scene createScene() {
        BorderPane root = new BorderPane();
        root.setTop(buildTopBar());
        root.setLeft(buildLeftToolBar());
        root.setCenter(buildMapArea());
        root.setRight(buildRightSidePanel());
        root.setBottom(buildStatusBar());

        Scene scene = new Scene(root, 1180, 700);
        refreshSidePanel();
        updateToolSelection(controller.getActiveTool());
        return scene;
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

        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(6, 10, 6, 10));
        bar.setStyle("-fx-background-color: #e0e0e0; -fx-border-color: #999; -fx-border-width: 0 0 1 0;");
        return bar;
    }

    private VBox buildLeftToolBar() {
        Label title = new Label("Tools");
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        VBox box = new VBox(
                10,
                title,
                createToolButton(ToolType.BUILD_ROAD),
                createToolButton(ToolType.DEMOLISH),
                createToolButton(ToolType.PLACE_STOP),
                createToolButton(ToolType.ROUTES),
                createToolButton(ToolType.VEHICLES)
        );

        box.setPrefWidth(150);
        box.setMinWidth(150);
        box.setPadding(new Insets(12));
        box.setStyle("-fx-background-color: #f4f4f4; -fx-border-color: #999; -fx-border-width: 0 1 0 0;");
        return box;
    }

    private Button createToolButton(ToolType tool) {
        Button button = new Button(tool.getDisplayName());
        button.setMaxWidth(Double.MAX_VALUE);
        button.setPrefHeight(38);
        button.setOnAction(e -> controller.setActiveTool(tool));
        toolButtons.put(tool, button);
        return button;
    }

    private VBox buildRightSidePanel() {
        Label title = new Label("Management");
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        Label routesLabel = new Label("Active Routes");
        routesLabel.setStyle("-fx-font-weight: bold;");

        routesListView.setPlaceholder(new Label("No routes yet"));
        routesListView.setPrefHeight(220);

        Label vehiclesLabel = new Label("Active Vehicles");
        vehiclesLabel.setStyle("-fx-font-weight: bold;");

        vehiclesListView.setPlaceholder(new Label("No vehicles yet"));
        vehiclesListView.setPrefHeight(220);

        VBox box = new VBox(
                10,
                title,
                routesLabel,
                routesListView,
                vehiclesLabel,
                vehiclesListView
        );

        box.setPrefWidth(250);
        box.setMinWidth(250);
        box.setPadding(new Insets(12));
        box.setStyle("-fx-background-color: #f8f8f8; -fx-border-color: #999; -fx-border-width: 0 0 0 1;");
        return box;
    }

    private ScrollPane buildMapArea() {
        int canvasW = gameMap.getWidth() * TILE_SIZE;
        int canvasH = gameMap.getHeight() * TILE_SIZE;

        mapCanvas = new Canvas(canvasW, canvasH);
        drawMap(mapCanvas.getGraphicsContext2D());

        mapCanvas.setOnMouseMoved(e -> {
            int tx = (int) (e.getX() / TILE_SIZE);
            int ty = (int) (e.getY() / TILE_SIZE);
            controller.updateCursor(tx, ty);
        });

        mapCanvas.setOnMouseClicked(e -> {
            int tx = (int) (e.getX() / TILE_SIZE);
            int ty = (int) (e.getY() / TILE_SIZE);
            controller.handleTileClick(tx, ty);
        });

        Pane pane = new Pane(mapCanvas);

        ScrollPane scroll = new ScrollPane(pane);
        scroll.setFitToWidth(false);
        scroll.setFitToHeight(false);
        scroll.setPannable(true);
        return scroll;
    }

    private HBox buildStatusBar() {
        HBox bar = new HBox(statusLabel);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(4, 10, 4, 10));
        bar.setStyle("-fx-background-color: #e0e0e0; -fx-border-color: #999; -fx-border-width: 1 0 0 0;");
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

    public void refreshSidePanel() {
        routesListView.setItems(controller.getActiveRoutes());
        vehiclesListView.setItems(controller.getActiveVehicles());
    }

    public void updateToolSelection(ToolType activeTool) {
        for (Map.Entry<ToolType, Button> entry : toolButtons.entrySet()) {
            if (entry.getKey() == activeTool) {
                entry.getValue().setStyle("-fx-background-color: #4a90e2; -fx-text-fill: white; -fx-font-weight: bold;");
            } else {
                entry.getValue().setStyle("");
            }
        }
    }

    public void setStatusMessage(String customMessage, int x, int y) {
        String message = (customMessage == null || customMessage.isBlank())
                ? "Ready"
                : customMessage;

        statusLabel.setText(
                "Tool: " + controller.getActiveTool().getDisplayName() +
                "  |  Cursor: (" + x + ", " + y + ")" +
                "  |  " + message
        );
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
    }

    private Color colorFor(TileType type) {
        return switch (type) {
            case ROAD     -> Color.GRAY;
            case CITY     -> Color.STEELBLUE;
            case FACILITY -> Color.SIENNA;
            case WATER    -> Color.CORNFLOWERBLUE;
            case FOREST   -> Color.FORESTGREEN;
            case STOP     -> Color.GOLD;
            case GARAGE   -> Color.ORANGE;
            default       -> Color.LIGHTGREEN;
        };
    }
}