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
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Root view for an active game session.  Assembles the top bar, left toolbar, scrollable map,
 * right panel, minimap, and status bar into a single JavaFX scene.  Also owns the toast
 * notification overlay.
 */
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
        
        VBox rightSide = new VBox(rightPanel.build(), mapView.getMinimap());
        mapView.getMinimap().setStyle("-fx-border-color: " + C_BORDER + "; -fx-border-width: 1 0 0 0;"); // Canvas doesn't support setStyle easily, wait.
        // I will just put Minimap in a Pane.
        Pane minimapContainer = new Pane(mapView.getMinimap());
        minimapContainer.setStyle(
            "-fx-background-color: " + C_PANEL + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 0 0 1 1;"
        );
        rightSide = new VBox(minimapContainer, rightPanel.build());
        VBox.setVgrow(rightSide.getChildren().get(1), Priority.ALWAYS);
        game.setRight(rightSide);
        
        game.setBottom(buildStatusBar());
        game.setStyle("-fx-background-color: " + C_MAP_BG + ";");

        sceneRoot = new StackPane(game);
        stage.setMinWidth(1024);
        stage.setMinHeight(640);
        return WindowDecorator.decorate(stage, sceneRoot, "Mini Transport Tycoon — Playing", 1280, 720);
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
    public javafx.stage.Stage getStage() { return stage; }

    public void showOverlay(StackPane overlay) {
        if (!sceneRoot.getChildren().contains(overlay))
            sceneRoot.getChildren().add(overlay);
    }

    public void hideOverlay(StackPane overlay) {
        sceneRoot.getChildren().remove(overlay);
    }

    // Single reusable toast label — update in place rather than adding new nodes
    private Label  activeToast;
    private javafx.animation.Timeline toastTimeline;

    public void showToast(String text, boolean isIncome) {
        if (sceneRoot == null) return;

        // Cancel any running hide timer
        if (toastTimeline != null) toastTimeline.stop();

        if (activeToast == null) {
            activeToast = new Label();
            StackPane.setAlignment(activeToast, Pos.BOTTOM_CENTER);
            StackPane.setMargin(activeToast, new Insets(0, 0, 80, 0));
            activeToast.setOpacity(0);
            sceneRoot.getChildren().add(activeToast);
        }

        activeToast.setText(text);
        activeToast.setStyle(
            "-fx-background-color: " + (isIncome ? "#1a4a2a" : "#4a1a1a") + ";" +
            "-fx-text-fill: " + (isIncome ? "#60ff90" : "#ff6060") + ";" +
            "-fx-font-size: 15; -fx-font-weight: bold;" +
            "-fx-padding: 8 18 8 18; -fx-background-radius: 6;" +
            "-fx-border-color: " + (isIncome ? "#27ae60" : "#e05050") + ";" +
            "-fx-border-radius: 6; -fx-border-width: 1.5;"
        );
        activeToast.setOpacity(1);

        // Auto-hide after 1.2s
        toastTimeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(Duration.millis(1200),
                e -> {
                    FadeTransition ft = new FadeTransition(Duration.millis(300), activeToast);
                    ft.setFromValue(1); ft.setToValue(0);
                    ft.play();
                })
        );
        toastTimeline.play();
    }
}