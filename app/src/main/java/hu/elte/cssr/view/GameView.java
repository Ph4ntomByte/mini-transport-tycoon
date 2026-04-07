package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.Economy;
import hu.elte.cssr.model.GameMap;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class GameView implements ViewConstants {

    private final Stage          stage;
    private final GameController controller;
    private final GameMap        gameMap;

    private TopBarView     topBar;
    private ToolbarView    toolbar;
    private MapView        mapView;
    private RightPanelView rightPanel;

    private final Label statusLabel = new Label("No tool selected   |   Cursor: (0, 0)");
    private StackPane sceneRoot;

    public GameView(Stage stage, GameController controller, GameMap gameMap, Economy economy) {
        this.stage      = stage;
        this.controller = controller;
        this.gameMap    = gameMap;
    }

    public Scene createScene() {
        topBar     = new TopBarView(controller, stage);
        toolbar    = new ToolbarView();
        rightPanel = new RightPanelView(gameMap, controller);
        mapView    = new MapView(gameMap, controller,
            msg -> statusLabel.setText(msg),
            (tx, ty) -> statusLabel.setText(toolbar.getStatusPrefix() + "   |   Cursor: (" + tx + ", " + ty + ")")
        );
        toolbar.setOnToolChanged(() ->
            statusLabel.setText(toolbar.getStatusPrefix() + "   |   Cursor: (0, 0)")
        );

        BorderPane game = new BorderPane();
        game.setTop(topBar.build());
        game.setLeft(toolbar.build());
        game.setCenter(mapView.build(toolbar));
        game.setRight(rightPanel.build());
        game.setBottom(buildStatusBar());
        game.setStyle("-fx-background-color: " + C_MAP_BG + ";");

        sceneRoot = new StackPane(game);
        stage.setMinWidth(1024);
        stage.setMinHeight(640);
        return new Scene(sceneRoot, 1280, 720);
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
        topBar.update(capitalText, speedText, timeText);
    }

    public void refreshRightPanel() {
        if (rightPanel != null) {
            rightPanel.refresh();
        }
    }

    public void redrawMap() { mapView.redraw(); }

    public void showOverlay(StackPane overlay) {
        if (!sceneRoot.getChildren().contains(overlay))
            sceneRoot.getChildren().add(overlay);
    }

    public void hideOverlay(StackPane overlay) {
        sceneRoot.getChildren().remove(overlay);
    }
}