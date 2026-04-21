package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

class RightPanelView implements ViewConstants {

    private final GameMap        gameMap;
    private final GameController controller;

    private VBox   panelRoot;
    private VBox   contentArea;
    private Button tabRoutes, tabMap;
    private Label  statusLabel;

    private final PanelWidgets    w            = new PanelWidgets();
    private final RoutesTabView   routesTab;
    private final MapInfoTabView  mapInfoTab;

    private enum Tab { ROUTES, MAP }
    private Tab activeTab = Tab.ROUTES;

    RightPanelView(GameMap gameMap, GameController controller) {
        this.gameMap    = gameMap;
        this.controller = controller;
        this.routesTab  = new RoutesTabView(gameMap, controller, w, this::refresh, this::setStatus);
        this.mapInfoTab = new MapInfoTabView(gameMap, controller, w);
    }

    VBox build() {
        tabRoutes = tabBtn("Routes",   Tab.ROUTES);
        tabMap    = tabBtn("Map Info", Tab.MAP);

        HBox tabBar = new HBox(0, tabRoutes, tabMap);
        tabBar.setStyle("-fx-background-color: #0e1220; -fx-border-color: " + C_BORDER + "; -fx-border-width: 0 0 1 0;");

        statusLabel = new Label("");
        statusLabel.setWrapText(true);
        statusLabel.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + "; -fx-padding: 2 10 2 10;");
        statusLabel.setMinHeight(18);

        contentArea = new VBox();
        contentArea.setFillWidth(true);
        VBox.setVgrow(contentArea, Priority.ALWAYS);

        panelRoot = new VBox(tabBar, statusLabel, contentArea);
        panelRoot.setFillWidth(true);
        panelRoot.setPrefWidth(240);
        panelRoot.setMinWidth(240);
        panelRoot.setMaxWidth(240);
        panelRoot.setStyle(
            "-fx-background-color: " + C_PANEL + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 0 0 0 1;"
        );

        selectTab(Tab.ROUTES);
        return panelRoot;
    }

    void refresh() {
        if (contentArea == null) return;
        tabRoutes.setStyle(tabStyle(activeTab == Tab.ROUTES));
        tabMap.setStyle(tabStyle(activeTab == Tab.MAP));
        contentArea.getChildren().clear();
        switch (activeTab) {
            case ROUTES -> routesTab.buildContent(contentArea);
            case MAP    -> mapInfoTab.buildContent(contentArea);
        }
    }

    private void selectTab(Tab tab) {
        activeTab = tab;
        routesTab.resetState();
        refresh();
    }

    private void setStatus(String msg, boolean error) {
        if (statusLabel == null) return;
        statusLabel.setText(msg);
        statusLabel.setStyle("-fx-font-size: 10; -fx-text-fill: " + (error ? "#ff6060" : C_TEXT_DIM) + "; -fx-padding: 2 10 2 10;");
    }

    private Button tabBtn(String text, Tab tab) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(b, Priority.ALWAYS);
        b.setOnAction(e -> selectTab(tab));
        b.setStyle(tabStyle(false));
        return b;
    }

    private String tabStyle(boolean active) {
        return active
            ? "-fx-background-color: " + C_PANEL + "; -fx-text-fill: " + C_ACCENT + "; -fx-font-weight: bold;" +
              "-fx-font-size: 11; -fx-border-color: " + C_ACCENT + "; -fx-border-width: 0 0 2 0; -fx-padding: 8 4; -fx-cursor: hand;"
            : "-fx-background-color: #0e1220; -fx-text-fill: " + C_TEXT_DIM + "; -fx-font-size: 11;" +
              "-fx-border-color: transparent; -fx-border-width: 0 0 2 0; -fx-padding: 8 4; -fx-cursor: hand;";
    }
}
