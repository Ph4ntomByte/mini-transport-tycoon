package hu.elte.cssr.view;

import hu.elte.cssr.model.*;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.*;

class InformationPanelView implements ViewConstants {

    private final GameMap gameMap;
    private final DetailsPanelView detailsPanel;
    private final GoodsLegendView goodsLegend;

    private VBox currentView;
    private Button detailsBtn;
    private Button goodsBtn;

    InformationPanelView(GameMap gameMap) {
        this.gameMap = gameMap;
        this.detailsPanel = new DetailsPanelView(gameMap);
        this.goodsLegend = new GoodsLegendView();
    }

    VBox build() {
        // Build views
        VBox detailsView = detailsPanel.build();
        VBox goodsView = goodsLegend.build();

        // Create tab buttons
        detailsBtn = tabButton("DETAILS", true);
        goodsBtn = tabButton("GOODS", false);

        // Create a container to switch between views
        StackPane viewContainer = new StackPane();
        viewContainer.setPrefHeight(400);

        detailsBtn.setOnAction(e -> switchView(viewContainer, detailsView, goodsView, true));
        goodsBtn.setOnAction(e -> switchView(viewContainer, detailsView, goodsView, false));

        // Start with details view
        viewContainer.getChildren().add(detailsView);

        HBox tabBar = new HBox(detailsBtn, goodsBtn);
        tabBar.setStyle(
            "-fx-background-color: " + C_PANEL + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 0 0 1 0;"
        );

        VBox panel = new VBox(0, tabBar, viewContainer);
        panel.setPrefWidth(220);

        return panel;
    }

    private void switchView(StackPane container, VBox detailsView, VBox goodsView, boolean showDetails) {
        container.getChildren().clear();
        if (showDetails) {
            container.getChildren().add(detailsView);
            detailsBtn.setStyle(activeTabStyle());
            goodsBtn.setStyle(inactiveTabStyle());
        } else {
            container.getChildren().add(goodsView);
            detailsBtn.setStyle(inactiveTabStyle());
            goodsBtn.setStyle(activeTabStyle());
        }
    }

    private Button tabButton(String text, boolean active) {
        Button btn = new Button(text);
        btn.setPrefWidth(110);
        btn.setPrefHeight(32);
        btn.setStyle(active ? activeTabStyle() : inactiveTabStyle());
        return btn;
    }

    private String activeTabStyle() {
        return "-fx-font-size: 11; -fx-font-weight: bold;" +
               "-fx-background-color: " + C_ACCENT + ";" +
               "-fx-text-fill: " + C_PANEL + ";" +
               "-fx-border-width: 0;";
    }

    private String inactiveTabStyle() {
        return "-fx-font-size: 11; -fx-background-color: " + C_PANEL + ";" +
               "-fx-text-fill: " + C_TEXT_DIM + ";" +
               "-fx-border-width: 0;";
    }

    void selectCity(City city) {
        detailsPanel.selectCity(city);
    }

    void selectFacility(IndustrialFacility facility) {
        detailsPanel.selectFacility(facility);
    }

    void clearSelection() {
        detailsPanel.clearSelection();
    }

    void update() {
        detailsPanel.update();
    }
}
