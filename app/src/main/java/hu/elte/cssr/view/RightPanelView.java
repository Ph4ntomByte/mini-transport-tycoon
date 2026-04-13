package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.*;
import java.util.stream.Collectors;
import java.util.function.Consumer;

class RightPanelView implements ViewConstants {

    private final GameMap        gameMap;
    private final GameController controller;
    // From branch 1: callback to focus the map on a set of tiles
    private final Consumer<List<Tile>> onLocationSelected;

    private VBox   panelRoot;
    private VBox   contentArea;
    private Button tabRoutes, tabStops, tabVehicles, tabCities, tabFacilities;
    private Label  statusLabel;

    private enum Tab { ROUTES, STOPS, VEHICLES, CITIES, FACILITIES }
    private Tab activeTab = Tab.ROUTES;

    private final Map<Stop, CheckBox> stopChecks  = new LinkedHashMap<>();
    private String                    stopListSig = "";
    private Route                     assigningRoute = null;
    private int                       assigningIndex = 0;

    // Throttle guard from branch 1 — prevents UI thrashing on rapid game-tick refreshes
    private long lastRefresh = 0;

    RightPanelView(GameMap gameMap, GameController controller, Consumer<List<Tile>> onLocationSelected) {
        this.gameMap            = gameMap;
        this.controller         = controller;
        this.onLocationSelected = onLocationSelected;
    }

    VBox build() {
        tabRoutes     = tabBtn("Routes",     Tab.ROUTES);
        tabStops      = tabBtn("Stops",      Tab.STOPS);
        tabVehicles   = tabBtn("Vehicles",   Tab.VEHICLES);
        tabCities     = tabBtn("Cities",     Tab.CITIES);
        tabFacilities = tabBtn("Facilities", Tab.FACILITIES);

        // Two-row tab bar: first row Routes/Stops/Vehicles, second row Cities/Facilities
        HBox tabRow1 = new HBox(0, tabRoutes, tabStops, tabVehicles);
        HBox tabRow2 = new HBox(0, tabCities, tabFacilities);
        tabRow1.setStyle(tabBarStyle());
        tabRow2.setStyle(tabBarStyle() + "-fx-border-width: 0 0 1 0;");

        VBox tabBar = new VBox(tabRow1, tabRow2);
        tabBar.setStyle("-fx-background-color: #0e1220;");

        statusLabel = new Label("");
        statusLabel.setWrapText(true);
        statusLabel.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + "; -fx-padding: 2 10 2 10;");
        statusLabel.setMinHeight(18);

        contentArea = new VBox();
        contentArea.setFillWidth(true);
        VBox.setVgrow(contentArea, Priority.ALWAYS);

        panelRoot = new VBox(tabBar, statusLabel, contentArea);
        panelRoot.setFillWidth(true);
        panelRoot.setPrefWidth(230);
        panelRoot.setMinWidth(230);
        panelRoot.setMaxWidth(230);
        panelRoot.setStyle(
                "-fx-background-color: " + C_PANEL + ";" +
                        "-fx-border-color: " + C_BORDER + ";" +
                        "-fx-border-width: 0 0 0 1;"
        );

        selectTab(Tab.ROUTES);
        return panelRoot;
    }

    void refresh() {
        // Throttle: skip if called again within 200 ms (branch 1 guard)
        long now = System.currentTimeMillis();
        if (now - lastRefresh < 200) return;
        lastRefresh = now;

        if (contentArea == null) return;
        updateTabStyles();
        contentArea.getChildren().clear();
        switch (activeTab) {
            case ROUTES     -> buildRoutesTab();
            case STOPS      -> buildStopsTab();
            case VEHICLES   -> buildVehiclesTab();
            case CITIES     -> buildCitiesTab();
            case FACILITIES -> buildFacilitiesTab();
        }
    }

    private void selectTab(Tab tab) {
        activeTab      = tab;
        assigningRoute = null;
        // Reset throttle so a manual tab switch always renders immediately
        lastRefresh = 0;
        refresh();
    }

    private void updateTabStyles() {
        tabRoutes.setStyle(tabStyle(activeTab == Tab.ROUTES));
        tabStops.setStyle(tabStyle(activeTab == Tab.STOPS));
        tabVehicles.setStyle(tabStyle(activeTab == Tab.VEHICLES));
        tabCities.setStyle(tabStyle(activeTab == Tab.CITIES));
        tabFacilities.setStyle(tabStyle(activeTab == Tab.FACILITIES));
    }

    // ── ROUTES TAB ────────────────────────────────────────────────────────────

    private void buildRoutesTab() {
        if (assigningRoute != null) {
            buildAssignVehiclePanel();
            return;
        }

        List<Route> routes = gameMap.getRoutes();
        VBox list = new VBox(6);
        list.setPadding(new Insets(10, 10, 10, 10));

        if (routes.isEmpty()) {
            list.getChildren().add(emptyHint("No routes yet.\nGo to Stops tab to\ncreate a route."));
        } else {
            for (int i = 0; i < routes.size(); i++)
                list.getChildren().add(routeCard(i + 1, routes.get(i)));
        }

        ScrollPane scroll = scroll(list);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        contentArea.getChildren().add(scroll);
    }

    private VBox routeCard(int index, Route r) {
        Vehicle v = r.getAssignedVehicle();

        Label title = new Label("Route " + index);
        title.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");

        Label stopCount = new Label(r.getStops().size() + " stops");
        stopCount.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");

        VBox card = new VBox(5, title, stopCount);

        if (v != null) {
            Label vName = new Label("🚗 " + v.getTypeName() + " #" + v.getId());
            vName.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_GREEN + ";");

            ProgressBar cargoBar = new ProgressBar((double) v.getCargo() / v.getCapacity());
            cargoBar.setMaxWidth(Double.MAX_VALUE);
            cargoBar.setStyle("-fx-accent: " + C_GREEN + ";");

            Label cargoLbl = new Label(v.getCargo() + "/" + v.getCapacity());
            cargoLbl.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");

            Button removeBtn = smallBtn("Remove Vehicle");
            removeBtn.setOnAction(e -> {
                controller.removeVehicleFromRoute(r);
                setStatus("Vehicle removed.");
                refresh();
            });

            Button changeBtn = accentBtn("Change Vehicle");
            changeBtn.setOnAction(e -> {
                controller.removeVehicleFromRoute(r);
                assigningRoute = r;
                assigningIndex = index;
                lastRefresh = 0;
                refresh();
            });

            card.getChildren().addAll(vName, cargoBar, cargoLbl, removeBtn, changeBtn);
        } else {
            Label noV = new Label("No vehicle assigned");
            noV.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + "; -fx-font-style: italic;");

            Button assignBtn = accentBtn("+ Assign Vehicle");
            assignBtn.setOnAction(e -> {
                assigningRoute = r;
                assigningIndex = index;
                lastRefresh = 0;
                refresh();
            });
            assignBtn.setDisable(r.getStops().size() < 2);

            card.getChildren().addAll(noV, assignBtn);
        }

        Button delBtn = dangerBtn("Delete Route");
        delBtn.setOnAction(e -> {
            controller.deleteRoute(r);
            setStatus("Route " + index + " deleted.");
            lastRefresh = 0;
            refresh();
        });
        card.getChildren().add(delBtn);

        card.setPadding(new Insets(8, 10, 8, 10));
        card.setStyle(cardStyle());
        return card;
    }

    private void buildAssignVehiclePanel() {
        Label header = sectionHeader("ASSIGN VEHICLE → Route " + assigningIndex);

        record VehicleOption(String id, String label, String stats, String cost, GoodsType goods) {}

        List<VehicleOption> options = List.of(
                new VehicleOption("MiniBus",    "🚌 Mini Bus",    "Speed 1.2 · Cap 8 · Passengers",  "$15,000", null),
                new VehicleOption("CoachBus",   "🚌 Coach Bus",   "Speed 0.9 · Cap 20 · Passengers", "$40,000", null),
                new VehicleOption("SmallTruck", "🚛 Small Truck", "Speed 1.0 · Cap 5 · Cargo",       "$12,000", GoodsType.IRON_ORE),
                new VehicleOption("LargeTruck", "🚛 Large Truck", "Speed 0.7 · Cap 15 · Cargo",      "$35,000", GoodsType.IRON_ORE)
        );

        VBox list = new VBox(8);
        list.setPadding(new Insets(10, 10, 10, 10));
        list.getChildren().add(header);

        for (VehicleOption opt : options) {
            Label name  = new Label(opt.label());
            name.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");
            Label stats = new Label(opt.stats());
            stats.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");
            Label cost  = new Label(opt.cost());
            cost.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + C_GOLD + ";");

            ComboBox<GoodsType> goodsCombo = null;
            if (opt.goods() != null) {
                goodsCombo = new ComboBox<>();
                goodsCombo.getItems().addAll(GoodsType.IRON_ORE, GoodsType.WOOD, GoodsType.COAL, GoodsType.STEEL);
                goodsCombo.getSelectionModel().selectFirst();
                goodsCombo.setMaxWidth(Double.MAX_VALUE);
                goodsCombo.setStyle(comboStyle());
                goodsCombo.setButtonCell(styledListCell());
            }

            Button buyBtn = accentBtn("Buy & Assign  " + opt.cost());
            final ComboBox<GoodsType> finalGoods = goodsCombo;
            buyBtn.setOnAction(e -> {
                GoodsType g = finalGoods != null ? finalGoods.getValue() : null;
                boolean ok  = controller.buyAndAssignVehicle(assigningRoute, opt.id(), g);
                if (ok) {
                    assigningRoute = null;
                    setStatus("Vehicle assigned to route " + assigningIndex + ".");
                } else {
                    setStatus("Not enough capital.", true);
                }
                lastRefresh = 0;
                refresh();
            });

            VBox card = goodsCombo != null
                    ? new VBox(4, name, stats, cost, goodsCombo, buyBtn)
                    : new VBox(4, name, stats, cost, buyBtn);
            card.setPadding(new Insets(8, 10, 8, 10));
            card.setStyle(cardStyle());
            list.getChildren().add(card);
        }

        Button back = smallBtn("← Back to Routes");
        back.setOnAction(e -> { assigningRoute = null; lastRefresh = 0; refresh(); });
        list.getChildren().add(back);

        ScrollPane scroll = scroll(list);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        contentArea.getChildren().add(scroll);
    }

    // ── STOPS TAB ─────────────────────────────────────────────────────────────

    private void buildStopsTab() {
        List<Stop> stops = gameMap.getStops();

        String newSig = stops.stream()
                .map(s -> s.getTile().getX() + ":" + s.getTile().getY())
                .collect(Collectors.joining(";"));
        if (!newSig.equals(stopListSig)) {
            rebuildStopChecks(stops);
            stopListSig = newSig;
        }

        VBox list = new VBox(6);
        list.setPadding(new Insets(10, 10, 10, 10));
        list.getChildren().add(sectionHeader("SELECT STOPS FOR ROUTE"));

        if (stopPickerBox.getChildren().isEmpty()) {
            list.getChildren().add(emptyHint("Place stops on roads first\n(use Place Stop tool)."));
        } else {
            list.getChildren().add(stopPickerBox);
        }

        Button createBtn = accentBtn("Create Circular Route");
        createBtn.setMaxWidth(Double.MAX_VALUE);
        long selectedCount = stopChecks.values().stream().filter(CheckBox::isSelected).count();
        createBtn.setDisable(selectedCount < 2);
        createBtn.setOnAction(e -> createRoute());

        Label hint = new Label(selectedCount + " stop(s) selected — need 2+");
        hint.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");

        list.getChildren().addAll(new Separator(), hint, createBtn);

        ScrollPane scroll = scroll(list);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        contentArea.getChildren().add(scroll);
    }

    private VBox stopPickerBox = new VBox(4);

    private void rebuildStopChecks(List<Stop> stops) {
        Set<String> selected = stopChecks.entrySet().stream()
                .filter(e -> e.getValue().isSelected())
                .map(e -> e.getKey().getTile().getX() + ":" + e.getKey().getTile().getY())
                .collect(Collectors.toSet());

        stopChecks.clear();
        stopPickerBox.getChildren().clear();

        for (int i = 0; i < stops.size(); i++) {
            Stop   s   = stops.get(i);
            String key = s.getTile().getX() + ":" + s.getTile().getY();
            CheckBox cb = new CheckBox("Stop " + (i + 1) + "  (" + s.getTile().getX() + ", " + s.getTile().getY() + ")");
            cb.setStyle("-fx-text-fill: " + C_TEXT + "; -fx-font-size: 11;");
            cb.setSelected(selected.contains(key));
            cb.selectedProperty().addListener((obs, o, n) -> { lastRefresh = 0; refresh(); });
            stopChecks.put(s, cb);
            stopPickerBox.getChildren().add(cb);
        }
    }

    private void createRoute() {
        List<Stop> sel = stopChecks.entrySet().stream()
                .filter(e -> e.getValue().isSelected())
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        Route r = controller.createRoute(sel);
        if (r == null) {
            setStatus("Failed — stops not connected by road.", true);
        } else {
            stopChecks.values().forEach(cb -> cb.setSelected(false));
            setStatus("Route created with " + sel.size() + " stops.");
            selectTab(Tab.ROUTES);
        }
    }

    // ── VEHICLES TAB ──────────────────────────────────────────────────────────

    private void buildVehiclesTab() {
        VBox list = new VBox(6);
        list.setPadding(new Insets(10, 10, 10, 10));
        list.getChildren().add(sectionHeader("ACTIVE VEHICLES"));

        boolean any = false;
        for (Route r : gameMap.getRoutes()) {
            Vehicle v = r.getAssignedVehicle();
            if (v == null) continue;
            any = true;

            Label name = new Label(v.getTypeName() + " #" + v.getId());
            name.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");

            Label goods = new Label(v.getAcceptedGoods() != null ? v.getAcceptedGoods().name() : "Passengers");
            goods.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_GOLD + ";");

            ProgressBar bar = new ProgressBar(v.getCapacity() > 0 ? (double) v.getCargo() / v.getCapacity() : 0);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.setStyle("-fx-accent: " + C_GREEN + ";");

            Label cargo = new Label("Cargo: " + v.getCargo() + "/" + v.getCapacity());
            cargo.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");

            Label speed = new Label("Speed: " + v.getSpeed() + "  |  Maint: $" + (int) v.getMaintenanceCost());
            speed.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");

            VBox card = new VBox(4, name, goods, bar, cargo, speed);
            card.setPadding(new Insets(8, 10, 8, 10));
            card.setStyle(cardStyle() + "-fx-cursor: hand;");

            // From branch 1: click to focus the map on the vehicle's current tile
            if (v.getCurrentTile() != null) {
                card.setOnMousePressed(e ->
                        onLocationSelected.accept(Collections.singletonList(v.getCurrentTile()))
                );
            }

            list.getChildren().add(card);
        }

        if (!any) list.getChildren().add(emptyHint("No vehicles in service.\nAssign vehicles to routes."));

        ScrollPane scroll = scroll(list);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        contentArea.getChildren().add(scroll);
    }

    // ── CITIES TAB (from branch 1) ────────────────────────────────────────────

    private void buildCitiesTab() {
        List<City> cities = gameMap.getCities();
        VBox list = new VBox(6);
        list.setPadding(new Insets(10, 10, 10, 10));
        list.getChildren().add(sectionHeader("CITIES"));

        if (cities.isEmpty()) {
            list.getChildren().add(emptyHint("No cities on map."));
        } else {
            for (City c : cities)
                list.getChildren().add(cityCard(c));
        }

        ScrollPane scroll = scroll(list);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        contentArea.getChildren().add(scroll);
    }

    private VBox cityCard(City c) {
        Label title = new Label(c.getName() + " (Pop " + c.getPopulation() + ")");
        title.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");

        VBox details = new VBox(2);
        for (GoodsType type : GoodsType.values()) {
            // Raw materials are produced, not demanded by cities
            if (type == GoodsType.IRON_ORE || type == GoodsType.WOOD || type == GoodsType.COAL) continue;
            int dem = c.getDemand(type);
            Label dl = new Label(type.name() + " Demand: " + dem);
            dl.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");
            details.getChildren().add(dl);
        }

        VBox card = new VBox(4, title, details);
        card.setPadding(new Insets(8, 10, 8, 10));
        card.setStyle(cardStyle() + "-fx-cursor: hand;");

        // From branch 1: click to focus the map on the city's tiles
        if (!c.getOccupiedTiles().isEmpty()) {
            card.setOnMousePressed(e -> onLocationSelected.accept(c.getOccupiedTiles()));
        }
        return card;
    }

    // ── FACILITIES TAB (from branch 1) ────────────────────────────────────────

    private void buildFacilitiesTab() {
        List<IndustrialFacility> facilities = gameMap.getFacilities();
        VBox list = new VBox(6);
        list.setPadding(new Insets(10, 10, 10, 10));
        list.getChildren().add(sectionHeader("INDUSTRIAL FACILITIES"));

        if (facilities.isEmpty()) {
            list.getChildren().add(emptyHint("No facilities on map."));
        } else {
            for (IndustrialFacility f : facilities)
                list.getChildren().add(facilityCard(f));
        }

        ScrollPane scroll = scroll(list);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        contentArea.getChildren().add(scroll);
    }

    private VBox facilityCard(IndustrialFacility f) {
        Label title = new Label(f.getName());
        title.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: " + C_GOLD + ";");

        Label stock = new Label("Stock: " + f.getStock() + " / " + f.getMaxStock());
        stock.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");

        Label produces = new Label("Produces: " + f.getProduces().name());
        produces.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_GREEN + ";");
        produces.setWrapText(true);

        VBox card = new VBox(4, title, stock, produces);

        for (GoodsType ct : f.getConsumes()) {
            Label consumes = new Label("Needs " + ct.name() + ": " + f.getInputStock(ct));
            consumes.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_ACCENT + ";");
            consumes.setWrapText(true);
            card.getChildren().add(consumes);
        }

        card.setPadding(new Insets(8, 10, 8, 10));
        card.setStyle(cardStyle() + "-fx-cursor: hand;");

        // From branch 1: click to focus the map on the facility's tiles
        if (!f.getOccupiedTiles().isEmpty()) {
            card.setOnMousePressed(e -> onLocationSelected.accept(f.getOccupiedTiles()));
        }
        return card;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void setStatus(String msg) { setStatus(msg, false); }
    private void setStatus(String msg, boolean error) {
        if (statusLabel == null) return;
        statusLabel.setText(msg);
        statusLabel.setStyle("-fx-font-size: 10; -fx-text-fill: " +
                (error ? "#ff6060" : C_TEXT_DIM) + "; -fx-padding: 2 10 2 10;");
    }

    private Button tabBtn(String text, Tab tab) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(b, Priority.ALWAYS);
        b.setOnAction(e -> selectTab(tab));
        b.setStyle(tabStyle(false));
        return b;
    }

    private String tabBarStyle() {
        return "-fx-background-color: #0e1220;" +
                "-fx-border-color: " + C_BORDER + ";";
    }

    private String tabStyle(boolean active) {
        return active
                ? "-fx-background-color: " + C_PANEL + "; -fx-text-fill: " + C_ACCENT + "; -fx-font-weight: bold;" +
                "-fx-font-size: 11; -fx-border-color: " + C_ACCENT + "; -fx-border-width: 0 0 2 0; -fx-padding: 8 4; -fx-cursor: hand;"
                : "-fx-background-color: #0e1220; -fx-text-fill: " + C_TEXT_DIM + "; -fx-font-size: 11;" +
                "-fx-border-color: transparent; -fx-border-width: 0 0 2 0; -fx-padding: 8 4; -fx-cursor: hand;";
    }

    private Label sectionHeader(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + "; -fx-padding: 0 0 4 0;");
        return l;
    }

    private Button accentBtn(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color: " + C_GREEN_DIM + "; -fx-text-fill: #a0ffb0;" +
                "-fx-border-color: " + C_GREEN + "; -fx-border-width: 1; -fx-border-radius: 4;" +
                "-fx-background-radius: 4; -fx-padding: 7 10; -fx-font-size: 11; -fx-cursor: hand;");
        return b;
    }

    private Button smallBtn(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color: " + C_PANEL_ITEM + "; -fx-text-fill: " + C_TEXT_DIM + ";" +
                "-fx-border-color: " + C_BORDER + "; -fx-border-width: 1; -fx-border-radius: 4;" +
                "-fx-background-radius: 4; -fx-padding: 5 8; -fx-font-size: 10; -fx-cursor: hand;");
        return b;
    }

    private Button dangerBtn(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color: #4a2330; -fx-text-fill: #ffb6c1;" +
                "-fx-border-color: #b24563; -fx-border-width: 1; -fx-border-radius: 4;" +
                "-fx-background-radius: 4; -fx-padding: 6 10; -fx-font-size: 11; -fx-cursor: hand;");
        return b;
    }

    private Label emptyHint(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + "; -fx-font-style: italic;");
        l.setWrapText(true);
        return l;
    }

    private ScrollPane scroll(Region content) {
        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sp.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        return sp;
    }

    private String cardStyle() {
        return "-fx-background-color: " + C_PANEL_ITEM + "; -fx-border-color: " + C_BORDER + ";" +
                "-fx-border-radius: 4; -fx-background-radius: 4;";
    }

    private String comboStyle() {
        return "-fx-background-color: #2a3550; -fx-text-fill: #dce4f5;" +
                "-fx-border-color: " + C_BORDER + "; -fx-border-width: 1;" +
                "-fx-background-radius: 4; -fx-border-radius: 4; -fx-font-size: 12;";
    }

    private <T> ListCell<T> styledListCell() {
        return new ListCell<>() {
            @Override protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.toString());
                setStyle("-fx-text-fill: #dce4f5; -fx-background-color: #2a3550; -fx-font-size: 12;");
            }
        };
    }
}