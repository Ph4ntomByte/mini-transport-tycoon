package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.*;
import java.util.stream.Collectors;

class RightPanelView implements ViewConstants {

    private final GameMap        gameMap;
    private final GameController controller;

    private VBox   panelRoot;
    private VBox   contentArea;
    private Button tabRoutes, tabStops, tabVehicles, tabCities, tabFacilities;
    private Label  statusLabel;

    private enum Tab { ROUTES, STOPS, VEHICLES, CITIES, FACILITIES }
    private Tab activeTab = Tab.ROUTES;

    private final Map<Stop, CheckBox> stopChecks      = new LinkedHashMap<>();
    private String                    stopListSig     = "";
    private Route                     assigningRoute  = null;
    private int                       assigningIndex  = 0;

    RightPanelView(GameMap gameMap, GameController controller) {
        this.gameMap    = gameMap;
        this.controller = controller;
    }

    VBox build() {
        tabRoutes     = tabBtn("Routes",     Tab.ROUTES);
        tabStops      = tabBtn("Stops",      Tab.STOPS);
        tabVehicles   = tabBtn("Vehicles",   Tab.VEHICLES);
        tabCities     = tabBtn("Cities",     Tab.CITIES);
        tabFacilities = tabBtn("Facilities", Tab.FACILITIES);

        HBox tabBar = new HBox(0, tabRoutes, tabStops, tabVehicles, tabCities, tabFacilities);
        tabBar.setStyle(
            "-fx-background-color: #0e1220;" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 0 0 1 0;"
        );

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
            removeBtn.setOnAction(e -> { controller.removeVehicleFromRoute(r); setStatus("Vehicle removed."); refresh(); });

            Button changeBtn = accentBtn("Change Vehicle");
            changeBtn.setOnAction(e -> {
                controller.removeVehicleFromRoute(r);
                assigningRoute = r;
                assigningIndex = index;
                refresh();
            });

            card.getChildren().addAll(vName, cargoBar, cargoLbl, removeBtn, changeBtn);
        } else {
            Label noV = new Label("No vehicle assigned");
            noV.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + "; -fx-font-style: italic;");

            Button assignBtn = accentBtn("+ Assign Vehicle");
            assignBtn.setOnAction(e -> { assigningRoute = r; assigningIndex = index; refresh(); });
            assignBtn.setDisable(r.getStops().size() < 2);

            card.getChildren().addAll(noV, assignBtn);
        }

        Button delBtn = dangerBtn("Delete Route");
        delBtn.setOnAction(e -> { controller.deleteRoute(r); setStatus("Route " + index + " deleted."); refresh(); });
        card.getChildren().add(delBtn);

        card.setPadding(new Insets(8, 10, 8, 10));
        card.setStyle(cardStyle());
        return card;
    }

    private void buildAssignVehiclePanel() {
        Label header = sectionHeader("ASSIGN VEHICLE → Route " + assigningIndex);

        record VehicleOption(String id, String label, String stats, String cost, GoodsType goods) {}

        List<VehicleOption> options = List.of(
            new VehicleOption("MiniBus",    "🚌 Mini Bus",    "Speed 1.2 · Cap 8 · Passengers",   "$15,000", null),
            new VehicleOption("CoachBus",   "🚌 Coach Bus",   "Speed 0.9 · Cap 20 · Passengers",  "$40,000", null),
            new VehicleOption("SmallTruck", "🚛 Small Truck", "Speed 1.0 · Cap 5 · Cargo",        "$12,000", GoodsType.IRON_ORE),
            new VehicleOption("LargeTruck", "🚛 Large Truck", "Speed 0.7 · Cap 15 · Cargo",       "$35,000", GoodsType.IRON_ORE)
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

            // Cargo type selector only for trucks
            ComboBox<GoodsType> goodsCombo = null;
            if (opt.goods() != null) {
                goodsCombo = new ComboBox<>();
                goodsCombo.getItems().addAll(GoodsType.IRON_ORE, GoodsType.WOOD, GoodsType.COAL, GoodsType.STEEL, GoodsType.PAPER, GoodsType.PASSENGERS);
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
                if (ok) { assigningRoute = null; setStatus("Vehicle assigned to route " + assigningIndex + "."); refresh(); }
                else      setStatus("Not enough capital.");
            });

            VBox card = goodsCombo != null
                ? new VBox(4, name, stats, cost, goodsCombo, buyBtn)
                : new VBox(4, name, stats, cost, buyBtn);
            card.setPadding(new Insets(8, 10, 8, 10));
            card.setStyle(cardStyle());
            list.getChildren().add(card);
        }

        Button back = smallBtn("← Back to Routes");
        back.setOnAction(e -> { assigningRoute = null; refresh(); });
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
            Stop s  = stops.get(i);
            String key = s.getTile().getX() + ":" + s.getTile().getY();
            CheckBox cb = new CheckBox("Stop " + (i+1) + "  (" + s.getTile().getX() + ", " + s.getTile().getY() + ")");
            cb.setStyle("-fx-text-fill: " + C_TEXT + "; -fx-font-size: 11;");
            cb.setSelected(selected.contains(key));
            cb.selectedProperty().addListener((obs, o, n) -> refresh());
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

            Label name  = new Label(v.getTypeName() + " #" + v.getId());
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
            card.setStyle(cardStyle());
            list.getChildren().add(card);
        }

        if (!any) list.getChildren().add(emptyHint("No vehicles in service.\nAssign vehicles to routes."));

        ScrollPane scroll = scroll(list);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        contentArea.getChildren().add(scroll);
    }

    // ── CITIES TAB ────────────────────────────────────────────────────────────

    private void buildCitiesTab() {
        VBox list = new VBox(6);
        list.setPadding(new Insets(10, 10, 10, 10));
        list.getChildren().add(sectionHeader("CITIES"));

        boolean any = false;
        for (City c : gameMap.getCities()) {
            any = true;

            Label name = new Label("🏙 " + c.getName());
            name.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");

            Label stats = new Label("Pop: " + c.getPopulation() + " | Size: " + c.getSize());
            stats.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");

            VBox demandsBox = new VBox(2);
            Label dHead = new Label("Demands:");
            dHead.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT + "; -fx-underline: true;");
            demandsBox.getChildren().add(dHead);

            for (GoodsType g : GoodsType.values()) {
                int d = c.getDemand(g);
                if (d > 0) {
                    Label dLbl = new Label(" • " + g.name() + ": " + d);
                    dLbl.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_GOLD + ";");
                    demandsBox.getChildren().add(dLbl);
                }
            }

            VBox card = new VBox(4, name, stats, demandsBox);
            card.setPadding(new Insets(8, 10, 8, 10));
            card.setStyle(cardStyle());
            list.getChildren().add(card);
        }

        if (!any) list.getChildren().add(emptyHint("No cities discovered."));

        ScrollPane scroll = scroll(list);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        contentArea.getChildren().add(scroll);
    }

    // ── FACILITIES TAB ────────────────────────────────────────────────────────

    private void buildFacilitiesTab() {
        VBox list = new VBox(6);
        list.setPadding(new Insets(10, 10, 10, 10));
        list.getChildren().add(sectionHeader("FACILITIES"));

        boolean any = false;
        for (IndustrialFacility f : gameMap.getFacilities()) {
            any = true;

            Label name = new Label("🏭 " + f.getName());
            name.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");

            Label produces = new Label("Produces: " + f.getProduces().name());
            produces.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_GREEN + ";");

            Label stock = new Label("Stock: " + f.getStock() + " / " + f.getMaxStock());
            stock.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");

            ProgressBar bar = new ProgressBar((double) f.getStock() / f.getMaxStock());
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.setStyle("-fx-accent: " + C_GREEN + ";");

            VBox card = new VBox(4, name, produces, stock, bar);

            List<GoodsType> consumes = f.getConsumes();
            if (consumes != null && !consumes.isEmpty()) {
                Label consumesLbl = new Label("Consumes: " + consumes.stream().map(Enum::name).collect(Collectors.joining(", ")));
                consumesLbl.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_GOLD + ";");
                card.getChildren().add(consumesLbl);
            }

            card.setPadding(new Insets(8, 10, 8, 10));
            card.setStyle(cardStyle());
            list.getChildren().add(card);
        }

        if (!any) list.getChildren().add(emptyHint("No industrial facilities."));

        ScrollPane scroll = scroll(list);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        contentArea.getChildren().add(scroll);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void setStatus(String msg) { setStatus(msg, false); }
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