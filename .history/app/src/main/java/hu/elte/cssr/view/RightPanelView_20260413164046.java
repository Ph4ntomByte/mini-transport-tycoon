package hu.elte.cssr.view;

import hu.elte.cssr.model.*;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.*;

import java.util.List;

class RightPanelView implements ViewConstants {

    private final GameMap gameMap;
    private final InformationPanelView informationPanel;

    private VBox routesListBox;
    private VBox vehiclesListBox;
    private VBox routesAndVehiclesView;

    private Button routeVehiclesBtn;
    private Button infoBtn;
    private StackPane viewContainer;

    RightPanelView(GameMap gameMap) {
        this.gameMap = gameMap;
        this.informationPanel = new InformationPanelView(gameMap);
    }

    VBox build() {
        // Build the routes and vehicles view
        buildRoutesAndVehiclesView();
        
        // Build the information panel view
        VBox informationView = informationPanel.build();

        // Create tab buttons
        routeVehiclesBtn = tabButton("ROUTES", true);
        infoBtn = tabButton("INFO", false);

        // Create container to switch between views
        viewContainer = new StackPane();
        viewContainer.setPrefHeight(400);
        viewContainer.getChildren().add(routesAndVehiclesView);

        routeVehiclesBtn.setOnAction(e -> switchView(routesAndVehiclesView, infoBtn, routeVehiclesBtn));
        infoBtn.setOnAction(e -> switchView(informationView, routeVehiclesBtn, infoBtn));

        HBox tabBar = new HBox(routeVehiclesBtn, infoBtn);
        tabBar.setStyle(
            "-fx-background-color: " + C_PANEL + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 0 0 1 0;"
        );

        VBox panel = new VBox(0, tabBar, viewContainer);
        panel.setPrefWidth(220);
        panel.setStyle(
            "-fx-background-color: " + C_PANEL + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 0 0 0 1;"
        );

        refresh();
        return panel;
    }

    private void buildRoutesAndVehiclesView() {
        Label routesHeader   = panelHeader("ROUTES");
        Label vehiclesHeader = panelHeader("VEHICLES");
        vehiclesHeader.setPadding(new Insets(6, 0, 0, 0));

        routesListBox   = new VBox(4);
        vehiclesListBox = new VBox(4);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        routesAndVehiclesView = new VBox(6,
            routesHeader, routesListBox,
            styledSeparator(),
            vehiclesHeader, vehiclesListBox,
            spacer
        );
        routesAndVehiclesView.setPadding(new Insets(12, 10, 12, 10));
    }

    private void switchView(VBox newView, Button inactiveBtn, Button activeBtn) {
        viewContainer.getChildren().clear();
        viewContainer.getChildren().add(newView);
        activeBtn.setStyle(activeTabStyle());
        inactiveBtn.setStyle(inactiveTabStyle());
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

    void refresh() {
        if (routesListBox == null || vehiclesListBox == null) return;
        routesListBox.getChildren().clear();
        vehiclesListBox.getChildren().clear();

        List<Route> routes = gameMap.getRoutes();
        if (routes.isEmpty()) {
            routesListBox.getChildren().add(emptyHint("No routes yet"));
        } else {
            for (int i = 0; i < routes.size(); i++)
                routesListBox.getChildren().add(routeCard(i + 1, routes.get(i)));
        }

        boolean any = false;
        for (Route r : routes) {
            Vehicle v = r.getAssignedVehicle();
            if (v != null) { vehiclesListBox.getChildren().add(vehicleCard(v)); any = true; }
        }
        if (!any) vehiclesListBox.getChildren().add(emptyHint("No vehicles yet"));
    }

    void selectCity(City city) {
        informationPanel.selectCity(city);
        // Optionally switch to info tab
        // switchView(...);
    }

    void selectFacility(IndustrialFacility facility) {
        informationPanel.selectFacility(facility);
    }

    void clearSelection() {
        informationPanel.clearSelection();
    }

    void updateInfo() {
        informationPanel.update();
    }

    private VBox routeCard(int index, Route r) {
        Vehicle v = r.getAssignedVehicle();
        Label title  = new Label("Route " + index);
        title.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");
        Label stops  = new Label(r.getStops().size() + " stop(s)");
        stops.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");
        Label vLabel = new Label(v != null ? v.getTypeName() + " #" + v.getId() : "No vehicle");
        vLabel.setStyle("-fx-font-size: 11; -fx-text-fill: " + (v != null ? C_GREEN : C_TEXT_DIM) + ";");
        VBox card = new VBox(2, title, stops, vLabel);
        card.setPadding(new Insets(8, 10, 8, 10));
        card.setStyle(
            "-fx-background-color: " + C_PANEL_ITEM + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-radius: 4; -fx-background-radius: 4;"
        );
        return card;
    }

    private VBox vehicleCard(Vehicle v) {
        Label title = new Label(v.getTypeName() + " #" + v.getId());
        title.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");
        Label cargo = new Label("Load: " + v.getCargo() + "/" + v.getCapacity());
        cargo.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");
        Label goods = new Label(v.getAcceptedGoods() != null ? v.getAcceptedGoods().name() : "Any");
        goods.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_GOLD + ";");
        VBox card = new VBox(2, title, cargo, goods);
        card.setPadding(new Insets(8, 10, 8, 10));
        card.setStyle(
            "-fx-background-color: " + C_PANEL_ITEM + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-radius: 4; -fx-background-radius: 4;"
        );
        return card;
    }

    private Label emptyHint(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 12; -fx-text-fill: " + C_TEXT_DIM + "; -fx-font-style: italic; -fx-padding: 4 0;");
        l.setWrapText(true);
        return l;
    }

    private Label panelHeader(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + "; -fx-letter-spacing: 1;");
        return l;
    }

    private Separator styledSeparator() {
        Separator s = new Separator();
        s.setStyle("-fx-background-color: " + C_BORDER + ";");
        return s;
    }
}