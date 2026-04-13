package hu.elte.cssr.view;

import hu.elte.cssr.model.GameMap;
import hu.elte.cssr.model.Route;
import hu.elte.cssr.model.Vehicle;
import hu.elte.cssr.model.City;
import hu.elte.cssr.model.IndustrialFacility;
import hu.elte.cssr.model.GoodsType;
import hu.elte.cssr.model.Tile;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.*;

import java.util.List;
import java.util.function.Consumer;

class RightPanelView implements ViewConstants {

    private final GameMap gameMap;
    private final Consumer<List<Tile>> onLocationSelected;

    private VBox routesListBox;
    private VBox vehiclesListBox;
    private VBox citiesListBox;
    private VBox facilitiesListBox;

    RightPanelView(GameMap gameMap, Consumer<List<Tile>> onLocationSelected) {
        this.gameMap = gameMap;
        this.onLocationSelected = onLocationSelected;
    }

    VBox build() {
        Label routesHeader   = panelHeader("ROUTES");
        Label vehiclesHeader = panelHeader("VEHICLES");
        vehiclesHeader.setPadding(new Insets(6, 0, 0, 0));
        Label citiesHeader   = panelHeader("CITIES");
        citiesHeader.setPadding(new Insets(6, 0, 0, 0));
        Label facilitiesHeader = panelHeader("FACILITIES");
        facilitiesHeader.setPadding(new Insets(6, 0, 0, 0));

        routesListBox   = new VBox(4);
        vehiclesListBox = new VBox(4);
        citiesListBox   = new VBox(4);
        facilitiesListBox = new VBox(4);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox panel = new VBox(6,
            routesHeader, routesListBox,
            styledSeparator(),
            vehiclesHeader, vehiclesListBox,
            styledSeparator(),
            citiesHeader, citiesListBox,
            styledSeparator(),
            facilitiesHeader, facilitiesListBox,
            spacer
        );
        javafx.scene.control.ScrollPane scrollPane = new javafx.scene.control.ScrollPane(panel);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        
        VBox container = new VBox(scrollPane);
        container.setPadding(new Insets(12, 10, 12, 10));
        container.setPrefWidth(220);
        container.setStyle(
            "-fx-background-color: " + C_PANEL + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 0 0 0 1;"
        );

        refresh();
        return container;
    }

    private long lastRefresh = 0;

    void refresh() {
        long now = System.currentTimeMillis();
        if (now - lastRefresh < 200) return;
        lastRefresh = now;

        if (routesListBox == null || vehiclesListBox == null || citiesListBox == null || facilitiesListBox == null) return;
        routesListBox.getChildren().clear();
        vehiclesListBox.getChildren().clear();
        citiesListBox.getChildren().clear();
        facilitiesListBox.getChildren().clear();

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
        
        List<City> cities = gameMap.getCities();
        if (cities.isEmpty()) {
            citiesListBox.getChildren().add(emptyHint("No cities"));
        } else {
            for (City c : cities) {
                citiesListBox.getChildren().add(cityCard(c));
            }
        }
        
        List<IndustrialFacility> facilities = gameMap.getFacilities();
        if (facilities.isEmpty()) {
            facilitiesListBox.getChildren().add(emptyHint("No facilities"));
        } else {
            for (IndustrialFacility f : facilities) {
                facilitiesListBox.getChildren().add(facilityCard(f));
            }
        }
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
            "-fx-border-radius: 4; -fx-background-radius: 4; -fx-cursor: hand;"
        );
        if (v.getCurrentTile() != null) {
            card.setOnMousePressed(e -> onLocationSelected.accept(java.util.Collections.singletonList(v.getCurrentTile())));
        }
        return card;
    }

    private VBox cityCard(City c) {
        Label title = new Label(c.getName() + " (Pop " + c.getPopulation() + ")");
        title.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");
        VBox details = new VBox(2);
        for (GoodsType type : GoodsType.values()) {
            if (type == GoodsType.IRON_ORE || type == GoodsType.WOOD || type == GoodsType.COAL) continue;
            int dem = c.getDemand(type);
            Label dl = new Label(type.name() + " Demand: " + dem);
            dl.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");
            details.getChildren().add(dl);
        }
        VBox card = new VBox(2, title, details);
        card.setPadding(new Insets(8, 10, 8, 10));
        card.setStyle(
            "-fx-background-color: " + C_PANEL_ITEM + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-radius: 4; -fx-background-radius: 4; -fx-cursor: hand;"
        );
        if (!c.getOccupiedTiles().isEmpty()) {
            card.setOnMousePressed(e -> onLocationSelected.accept(c.getOccupiedTiles().get(0)));
        }
        return card;
    }

    private VBox facilityCard(IndustrialFacility f) {
        Label title = new Label(f.getName());
        title.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: " + C_GOLD + ";");
        Label stock = new Label("Stock: " + f.getStock() + " / " + f.getMaxStock());
        stock.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");
        
        VBox card = new VBox(2, title, stock);
        Label produces = new Label("Product: " + f.getProduces().name());
        produces.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_GREEN + ";");
        produces.setWrapText(true);
        card.getChildren().add(produces);
        
        for (GoodsType ct : f.getConsumes()) {
            Label consumes = new Label("Needs " + ct.name() + ": " + f.getInputStock(ct));
            consumes.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_ACCENT + ";");
            consumes.setWrapText(true);
            card.getChildren().add(consumes);
        }

        card.setPadding(new Insets(8, 10, 8, 10));
        card.setStyle(
            "-fx-background-color: " + C_PANEL_ITEM + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-radius: 4; -fx-background-radius: 4; -fx-cursor: hand;"
        );
        if (!f.getOccupiedTiles().isEmpty()) {
            card.setOnMousePressed(e -> onLocationSelected.accept(f.getOccupiedTiles().get(0)));
        }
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