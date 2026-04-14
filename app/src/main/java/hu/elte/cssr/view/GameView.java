package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.Economy;
import hu.elte.cssr.model.GameMap;
import javafx.animation.FadeTransition;
import javafx.animation.TranslateTransition;
import javafx.animation.ParallelTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;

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
        rightPanel = new RightPanelView(gameMap, controller, tiles -> {
            if (mapView != null) mapView.centerOnTiles(tiles);
        }); // need to add a third argument for lambda functions
        mapView    = new MapView(gameMap, controller,
            msg -> statusLabel.setText(msg),
            (tx, ty) -> statusLabel.setText(toolbar.getStatusPrefix() + "   |   Cursor: (" + tx + ", " + ty + ")")
        );
        mapView.setVehicleManager(controller.getVehicleManager());
        mapView.setTrafficLightConfigOpener(tl -> {
            TrafficLightConfigDialog dlg = new TrafficLightConfigDialog(tl);
            dlg.setOnRemove(() -> {
                controller.removeTrafficLight(tl.getTile().getX(), tl.getTile().getY());
                mapView.redraw();
            });
            javafx.scene.layout.StackPane overlay = dlg.build(() -> hideOverlay(dlg.getOverlay()));
            showOverlay(overlay);
        });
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
        rightPanel.refresh();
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

    public void showToast(String text, boolean isIncome) {
        if (sceneRoot == null) return;
        Label toast = new Label(text);
        toast.setStyle(
            "-fx-background-color: " + (isIncome ? "#1a4a2a" : "#4a1a1a") + ";" +
            "-fx-text-fill: " + (isIncome ? "#60ff90" : "#ff6060") + ";" +
            "-fx-font-size: 15; -fx-font-weight: bold;" +
            "-fx-padding: 8 18 8 18;" +
            "-fx-background-radius: 6;" +
            "-fx-border-color: " + (isIncome ? "#27ae60" : "#e05050") + ";" +
            "-fx-border-radius: 6; -fx-border-width: 1.5;"
        );
        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 80, 0));
        sceneRoot.getChildren().add(toast);
        TranslateTransition slide = new TranslateTransition(Duration.millis(200), toast);
        slide.setFromY(20); slide.setToY(0);
        FadeTransition fadeIn = new FadeTransition(Duration.millis(150), toast);
        fadeIn.setFromValue(0); fadeIn.setToValue(1);
        FadeTransition fadeOut = new FadeTransition(Duration.millis(400), toast);
        fadeOut.setFromValue(1); fadeOut.setToValue(0);
        fadeOut.setDelay(Duration.millis(900));
        fadeOut.setOnFinished(e -> sceneRoot.getChildren().remove(toast));
        new ParallelTransition(slide, fadeIn).play();
        fadeOut.play();
    }
}