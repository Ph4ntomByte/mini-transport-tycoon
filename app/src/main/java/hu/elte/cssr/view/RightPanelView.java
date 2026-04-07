package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.GameMap;
import hu.elte.cssr.model.GoodsType;
import hu.elte.cssr.model.Route;
import hu.elte.cssr.model.Stop;
import hu.elte.cssr.model.Vehicle;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.layout.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

class RightPanelView implements ViewConstants {

    private final GameMap gameMap;
    private final GameController controller;

    private VBox routesListBox;
    private VBox vehiclesListBox;
    private VBox stopPickerBox;
    private Button createRouteBtn;
    private Label routeHintLabel;
    private final Map<Stop, CheckBox> stopChecks = new LinkedHashMap<>();
    private String stopListSignature = "";

    RightPanelView(GameMap gameMap, GameController controller) {
        this.gameMap = gameMap;
        this.controller = controller;
    }

    VBox build() {
        Label routeCreatorHeader = panelHeader("ROUTE CREATOR");
        stopPickerBox = new VBox(3);
        stopPickerBox.setPadding(new Insets(2, 0, 2, 0));
        ScrollPane stopScroll = panelScroll(stopPickerBox);
        stopScroll.setPrefViewportHeight(110);
        stopScroll.setMinHeight(95);
        stopScroll.setMaxHeight(130);

        createRouteBtn = new Button("Create Route from Selected Stops");
        createRouteBtn.setMaxWidth(Double.MAX_VALUE);
        createRouteBtn.setStyle(actionBtnStyle());
        createRouteBtn.setOnAction(e -> createRouteFromSelection());

        routeHintLabel = new Label("Select 2+ stops to create a circular route.");
        routeHintLabel.setWrapText(true);
        routeHintLabel.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");

        Label routesHeader   = panelHeader("ROUTES");
        Label vehiclesHeader = panelHeader("VEHICLES");
        vehiclesHeader.setPadding(new Insets(6, 0, 0, 0));

        routesListBox   = new VBox(4);
        vehiclesListBox = new VBox(4);

        ScrollPane routesScroll = panelScroll(routesListBox);
        routesScroll.setPrefViewportHeight(175);
        routesScroll.setMinHeight(140);

        ScrollPane vehiclesScroll = panelScroll(vehiclesListBox);
        vehiclesScroll.setMinHeight(140);
        VBox.setVgrow(vehiclesScroll, Priority.ALWAYS);

        VBox panel = new VBox(6,
            routeCreatorHeader,
            stopScroll,
            createRouteBtn,
            routeHintLabel,
            styledSeparator(),
            routesHeader, routesScroll,
            styledSeparator(),
            vehiclesHeader, vehiclesScroll
        );
        panel.setPadding(new Insets(12, 10, 12, 10));
        panel.setFillWidth(true);
        panel.setPrefWidth(220);
        panel.setMinWidth(220);
        panel.setMaxWidth(220);
        panel.setStyle(
            "-fx-background-color: " + C_PANEL + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 0 0 0 1;"
        );

        refresh();
        return panel;
    }

    void refresh() {
        if (routesListBox == null || vehiclesListBox == null) return;
        routesListBox.getChildren().clear();
        vehiclesListBox.getChildren().clear();

        String newSignature = buildStopListSignature();
        if (!newSignature.equals(stopListSignature)) {
            rebuildStopSelector();
            stopListSignature = newSignature;
        }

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

    private VBox routeCard(int index, Route r) {
        Vehicle v = r.getAssignedVehicle();
        Label title  = new Label("Route " + index);
        title.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");
        Label stops  = new Label(r.getStops().size() + " stop(s)");
        stops.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");
        Label vLabel = new Label(v != null ? v.getTypeName() + " #" + v.getId() : "No vehicle");
        vLabel.setStyle("-fx-font-size: 11; -fx-text-fill: " + (v != null ? C_GREEN : C_TEXT_DIM) + ";");

        VBox card = new VBox(6, title, stops, vLabel);

        if (v == null) {
            ComboBox<String> vehicleType = new ComboBox<>(FXCollections.observableArrayList(
                "MiniBus", "CoachBus", "SmallTruck", "LargeTruck"
            ));
            vehicleType.getSelectionModel().selectFirst();
            vehicleType.setMaxWidth(Double.MAX_VALUE);
            vehicleType.setStyle(comboStyle());

            ComboBox<GoodsType> goodsType = new ComboBox<>(FXCollections.observableArrayList(
                GoodsType.IRON_ORE, GoodsType.WOOD, GoodsType.COAL, GoodsType.STEEL
            ));
            goodsType.getSelectionModel().selectFirst();
            goodsType.setMaxWidth(Double.MAX_VALUE);
            goodsType.setStyle(comboStyle());

            vehicleType.valueProperty().addListener((obs, oldV, newV) -> {
                boolean truck = "SmallTruck".equals(newV) || "LargeTruck".equals(newV);
                goodsType.setDisable(!truck);
            });
            goodsType.setDisable(true);

            Button assignBtn = new Button("Assign Vehicle");
            assignBtn.setMaxWidth(Double.MAX_VALUE);
            assignBtn.setStyle(actionBtnStyle());
            assignBtn.setOnAction(e -> {
                String type = vehicleType.getValue();
                GoodsType goods = ("SmallTruck".equals(type) || "LargeTruck".equals(type)) ? goodsType.getValue() : null;
                boolean ok = controller.buyAndAssignVehicle(r, type, goods);
                routeHintLabel.setText(ok ? "Vehicle assigned to Route " + index + "." : "Vehicle assignment failed.");
                refresh();
            });

            card.getChildren().addAll(vehicleType, goodsType, assignBtn);
        } else {
            Button removeVehicleBtn = new Button("Remove Vehicle");
            removeVehicleBtn.setMaxWidth(Double.MAX_VALUE);
            removeVehicleBtn.setStyle(actionBtnStyle());
            removeVehicleBtn.setOnAction(e -> {
                controller.removeVehicleFromRoute(r);
                routeHintLabel.setText("Vehicle removed from Route " + index + ".");
                refresh();
            });
            card.getChildren().add(removeVehicleBtn);
        }

        Button deleteRouteBtn = new Button("Delete Route");
        deleteRouteBtn.setMaxWidth(Double.MAX_VALUE);
        deleteRouteBtn.setStyle(dangerBtnStyle());
        deleteRouteBtn.setOnAction(e -> {
            controller.deleteRoute(r);
            routeHintLabel.setText("Route " + index + " deleted.");
            refresh();
        });
        card.getChildren().add(deleteRouteBtn);

        card.setPadding(new Insets(8, 10, 8, 10));
        card.setStyle(
            "-fx-background-color: " + C_PANEL_ITEM + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-radius: 4; -fx-background-radius: 4;"
        );
        return card;
    }

    private void rebuildStopSelector() {
        if (stopPickerBox == null || createRouteBtn == null) return;

        Set<String> selected = stopChecks.entrySet().stream()
            .filter(e -> e.getValue().isSelected())
            .map(e -> stopKey(e.getKey()))
            .collect(Collectors.toSet());

        stopChecks.clear();
        stopPickerBox.getChildren().clear();

        List<Stop> stops = gameMap.getStops();
        if (stops.isEmpty()) {
            stopPickerBox.getChildren().add(emptyHint("No stops yet"));
        } else {
            for (int i = 0; i < stops.size(); i++) {
                Stop stop = stops.get(i);
                CheckBox cb = new CheckBox(stopDisplay(i, stop));
                cb.setStyle("-fx-text-fill: " + C_TEXT + "; -fx-font-size: 11;");
                cb.setSelected(selected.contains(stopKey(stop)));
                cb.selectedProperty().addListener((obs, oldV, newV) -> updateCreateRouteButtonState());
                stopChecks.put(stop, cb);
                stopPickerBox.getChildren().add(cb);
            }
        }

        updateCreateRouteButtonState();
    }

    private String buildStopListSignature() {
        StringBuilder sb = new StringBuilder();
        for (Stop stop : gameMap.getStops()) {
            sb.append(stop.getTile().getX()).append(':').append(stop.getTile().getY()).append(';');
        }
        return sb.toString();
    }

    private void createRouteFromSelection() {
        List<Stop> selectedStops = stopChecks.entrySet().stream()
            .filter(e -> e.getValue().isSelected())
            .map(Map.Entry::getKey)
            .collect(Collectors.toList());

        Route route = controller.createRoute(selectedStops);
        if (route == null) {
            routeHintLabel.setText("Route creation failed. Select at least 2 stops.");
            return;
        }

        for (CheckBox cb : stopChecks.values()) {
            cb.setSelected(false);
        }
        routeHintLabel.setText("Route created with " + selectedStops.size() + " stops.");
        refresh();
    }

    private void updateCreateRouteButtonState() {
        long count = stopChecks.values().stream().filter(CheckBox::isSelected).count();
        createRouteBtn.setDisable(count < 2);
    }

    private String stopDisplay(int index, Stop stop) {
        return "Stop " + (index + 1) + "  (" + stop.getTile().getX() + ", " + stop.getTile().getY() + ")";
    }

    private String stopKey(Stop stop) {
        return stop.getTile().getX() + ":" + stop.getTile().getY();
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

    private ScrollPane panelScroll(Region content) {
        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sp.setPannable(true);
        sp.setStyle(
            "-fx-background: transparent;" +
            "-fx-background-color: transparent;" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-radius: 4;"
        );
        return sp;
    }

    private String comboStyle() {
        return
            "-fx-background-color: " + C_PANEL_ITEM + ";" +
            "-fx-text-fill: " + C_TEXT + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-background-radius: 4; -fx-border-radius: 4;";
    }

    private String actionBtnStyle() {
        return
            "-fx-background-color: " + C_GREEN_DIM + ";" +
            "-fx-text-fill: #a0ffb0;" +
            "-fx-border-color: " + C_GREEN + ";" +
            "-fx-border-width: 1;" +
            "-fx-border-radius: 4; -fx-background-radius: 4;" +
            "-fx-padding: 7 10; -fx-font-size: 11; -fx-cursor: hand;";
    }

    private String dangerBtnStyle() {
        return
            "-fx-background-color: #4a2330;" +
            "-fx-text-fill: #ffb6c1;" +
            "-fx-border-color: #b24563;" +
            "-fx-border-width: 1;" +
            "-fx-border-radius: 4; -fx-background-radius: 4;" +
            "-fx-padding: 7 10; -fx-font-size: 11; -fx-cursor: hand;";
    }
}