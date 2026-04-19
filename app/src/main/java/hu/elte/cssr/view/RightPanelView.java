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
    private Button tabRoutes, tabMap;
    private Label  statusLabel;

    private enum Tab { ROUTES, MAP }
    private Tab activeTab = Tab.ROUTES;

    // Route building state
    private final Map<Stop, CheckBox> stopChecks  = new LinkedHashMap<>();
    private String                    stopListSig  = "";
    private Route                     assigningRoute = null;
    private int                       assigningIndex = 0;
    private Route                     editingRoute   = null;

    RightPanelView(GameMap gameMap, GameController controller) {
        this.gameMap    = gameMap;
        this.controller = controller;
    }

    VBox build() {
        tabRoutes = tabBtn("Routes",  Tab.ROUTES);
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
            case ROUTES -> buildRoutesTab();
            case MAP    -> buildMapTab();
        }
    }

    private void selectTab(Tab tab) {
        activeTab      = tab;
        assigningRoute = null;
        editingRoute   = null;
        refresh();
    }

    // ── ROUTES TAB ────────────────────────────────────────────────────────────

    private void buildRoutesTab() {
        if (assigningRoute != null) { buildAssignVehiclePanel(); return; }
        if (editingRoute   != null) { buildEditRoutePanel();     return; }

        VBox list = new VBox(8);
        list.setPadding(new Insets(10, 10, 10, 10));

        // ── Create Route section ───────────────────────────────────────────────
        list.getChildren().add(sectionHeader("CREATE ROUTE"));

        List<Stop> allStops = gameMap.getStops();
        String newSig = allStops.stream()
            .map(s -> s.getTile().getX() + ":" + s.getTile().getY())
            .collect(Collectors.joining(";"));
        if (!newSig.equals(stopListSig)) { rebuildStopChecks(allStops); stopListSig = newSig; }

        if (stopChecks.isEmpty()) {
            list.getChildren().add(emptyHint(
                "Place stops next to facilities or cities to create routes.\n\n" +
                "Tip: select the Place Stop tool, then click a road tile next to Iron Mine, Coal Mine, or Steel Works."
            ));
        } else {
            Label pickHint = new Label("Select 2+ stops for a circular route:");
            pickHint.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");
            list.getChildren().add(pickHint);

            VBox checksBox = new VBox(5);
            checksBox.setPadding(new Insets(6, 8, 6, 8));
            checksBox.setStyle("-fx-background-color: #0e1220; -fx-border-color: " + C_BORDER +
                               "; -fx-border-radius: 4; -fx-background-radius: 4;");
            checksBox.getChildren().addAll(stopChecks.values());
            list.getChildren().add(checksBox);

            long selectedCount = stopChecks.values().stream().filter(CheckBox::isSelected).count();
            Button createBtn = accentBtn("✓ Create Route (" + selectedCount + " stops)");
            createBtn.setDisable(selectedCount < 2);
            createBtn.setOnAction(e -> createRoute());
            list.getChildren().add(createBtn);
        }

        // ── Existing routes ────────────────────────────────────────────────────
        List<Route> routes = gameMap.getRoutes();
        if (!routes.isEmpty()) {
            list.getChildren().add(new Separator());
            list.getChildren().add(sectionHeader("ACTIVE ROUTES"));
            for (int i = 0; i < routes.size(); i++)
                list.getChildren().add(routeCard(i + 1, routes.get(i)));
        }

        ScrollPane scroll = scroll(list);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        contentArea.getChildren().add(scroll);
    }

    private void rebuildStopChecks(List<Stop> stops) {
        Set<String> selected = stopChecks.entrySet().stream()
            .filter(e -> e.getValue().isSelected())
            .map(e -> e.getKey().getTile().getX() + ":" + e.getKey().getTile().getY())
            .collect(Collectors.toSet());
        stopChecks.clear();
        for (Stop s : stops) {
            String key  = s.getTile().getX() + ":" + s.getTile().getY();
            String name = gameMap.getStopName(s.getTile().getX(), s.getTile().getY());
            String icon = stopIcon(s);
            CheckBox cb = new CheckBox(icon + "  " + name);
            cb.setStyle("-fx-text-fill: " + C_TEXT + "; -fx-font-size: 11;");
            cb.setSelected(selected.contains(key));
            cb.selectedProperty().addListener((obs, o, n) -> refresh());
            stopChecks.put(s, cb);
        }
    }

    private String stopIcon(Stop s) {
        int x = s.getTile().getX(), y = s.getTile().getY();
        int[][] dirs = {{0,1},{0,-1},{1,0},{-1,0}};
        for (int[] d : dirs) {
            if (!gameMap.inBounds(x+d[0], y+d[1])) continue;
            Tile nb = gameMap.getTile(x+d[0], y+d[1]);
            if (nb.getType() == TileType.FACILITY) {
                IndustrialFacility f = facilityForTile(nb);
                if (f != null) return goodsEmoji(f.getProduces());
            }
            if (nb.getType() == TileType.CITY) return "🏙";
        }
        return "🚏";
    }

    private void createRoute() {
        List<Stop> sel = stopChecks.entrySet().stream()
            .filter(e -> e.getValue().isSelected())
            .map(Map.Entry::getKey)
            .collect(Collectors.toList());
        Route r = controller.createRoute(sel);
        if (r == null) {
            setStatus("Cannot create route — stops not connected by road.", true);
        } else {
            stopChecks.values().forEach(cb -> cb.setSelected(false));
            setStatus("Route created.");
            refresh();
        }
    }

    private VBox routeCard(int index, Route r) {
        String stopNames = r.getStops().stream()
            .map(s -> gameMap.getStopName(s.getTile().getX(), s.getTile().getY()))
            .collect(Collectors.joining(" → "));

        Label title = new Label("Route " + index);
        title.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");
        Label path = new Label(stopNames);
        path.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");
        path.setWrapText(true);

        VBox card = new VBox(4, title, path);

        Vehicle v = r.getAssignedVehicle();
        if (v != null) {
            GoodsType g = v.getAcceptedGoods();
            double fill = v.getCapacity() > 0 ? (double) v.getCargo() / v.getCapacity() : 0;
            String goodsName = g == GoodsType.PASSENGERS ? "Passengers" : g != null ? g.name() : "Goods";
            Label vName = new Label(v.getTypeName() + " #" + v.getId() + "  —  " + goodsName);
            vName.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_GREEN + ";");
            ProgressBar bar = new ProgressBar(fill);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.setStyle("-fx-accent: " + (fill > 0.5 ? C_GREEN : fill > 0.1 ? C_GOLD : "#555") + ";");
            // Clear capacity breakdown: "carrying 3 / 5  (2 free)"
            String cargoText;
            if (v.getCargo() > 0) {
                int free = v.getCapacity() - v.getCargo();
                cargoText = "Carrying  " + v.getCargo() + " / " + v.getCapacity()
                          + (free > 0 ? "   (" + free + " free)" : "   (full)");
            } else {
                cargoText = "Empty  (capacity " + v.getCapacity() + ")";
            }
            Label cargo = new Label(cargoText);
            cargo.setStyle("-fx-font-size: 10; -fx-text-fill: " + (v.getCargo() > 0 ? C_GOLD : C_TEXT_DIM) + ";");

            Button removeBtn = warnBtn("Remove Vehicle");
            removeBtn.setOnAction(e -> { controller.removeVehicleFromRoute(r); refresh(); });
            Button changeBtn = accentBtn("Change Vehicle");
            changeBtn.setOnAction(e -> { controller.removeVehicleFromRoute(r); assigningRoute = r; assigningIndex = index; refresh(); });
            card.getChildren().addAll(vName, bar, cargo, removeBtn, changeBtn);
        } else {
            Button assignBtn = accentBtn("+ Assign Vehicle");
            assignBtn.setDisable(r.getStops().size() < 2);
            assignBtn.setOnAction(e -> { assigningRoute = r; assigningIndex = index; refresh(); });
            card.getChildren().add(assignBtn);
        }

        // Edit and delete row
        Button editBtn = neutralBtn("Edit Stops");
        editBtn.setOnAction(e -> { editingRoute = r; refresh(); });
        Button delBtn = dangerBtn("Delete Route");
        delBtn.setOnAction(e -> { controller.deleteRoute(r); refresh(); });
        HBox btnRow = new HBox(6, editBtn, delBtn);
        btnRow.setFillHeight(true);
        HBox.setHgrow(editBtn, Priority.ALWAYS);
        HBox.setHgrow(delBtn,  Priority.ALWAYS);
        card.getChildren().add(btnRow);

        card.setPadding(new Insets(8, 10, 8, 10));
        card.setStyle(cardStyle());
        return card;
    }

    private void buildEditRoutePanel() {
        VBox list = new VBox(8);
        list.setPadding(new Insets(10, 10, 10, 10));

        String currentPath = editingRoute.getStops().stream()
            .map(s -> gameMap.getStopName(s.getTile().getX(), s.getTile().getY()))
            .collect(Collectors.joining(" → "));
        list.getChildren().add(sectionHeader("EDIT ROUTE STOPS"));
        Label current = new Label(currentPath);
        current.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");
        current.setWrapText(true);
        list.getChildren().add(current);

        Label hint = new Label("Select the stops you want on this route:");
        hint.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");
        list.getChildren().add(hint);

        // Build checkboxes, pre-check stops already on route
        List<Stop> allStops = gameMap.getStops();
        Map<Stop, CheckBox> editChecks = new LinkedHashMap<>();
        for (Stop s : allStops) {
            String name = gameMap.getStopName(s.getTile().getX(), s.getTile().getY());
            CheckBox cb = new CheckBox(name);
            cb.setSelected(editingRoute.getStops().contains(s));
            cb.setStyle("-fx-text-fill: " + C_TEXT + "; -fx-font-size: 11;");
            editChecks.put(s, cb);
        }

        VBox checksBox = new VBox(5);
        checksBox.setPadding(new Insets(6, 8, 6, 8));
        checksBox.setStyle("-fx-background-color: #0e1220; -fx-border-color: " + C_BORDER +
                           "; -fx-border-radius: 4; -fx-background-radius: 4;");
        checksBox.getChildren().addAll(editChecks.values());
        list.getChildren().add(checksBox);

        Button saveBtn = accentBtn("Save Changes");
        saveBtn.setOnAction(e -> {
            List<Stop> newStops = editChecks.entrySet().stream()
                .filter(en -> en.getValue().isSelected())
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
            if (newStops.size() < 2) {
                setStatus("Select at least 2 stops.", true);
                return;
            }
            // Validate connectivity
            boolean connected = true;
            for (int i = 0; i < newStops.size(); i++) {
                hu.elte.cssr.model.Tile from = newStops.get(i).getTile();
                hu.elte.cssr.model.Tile to   = newStops.get((i+1) % newStops.size()).getTile();
                if (gameMap.findPath(from, to) == null) { connected = false; break; }
            }
            if (!connected) { setStatus("Some stops are not connected by road.", true); return; }

            // Clear old stops, add new ones
            new ArrayList<>(editingRoute.getStops()).forEach(editingRoute::removeStop);
            newStops.forEach(editingRoute::addStop);

            editingRoute = null;
            setStatus("Route updated.");
            refresh();
        });

        Button cancelBtn = neutralBtn("Cancel");
        cancelBtn.setOnAction(e -> { editingRoute = null; refresh(); });

        HBox btnRow = new HBox(6, saveBtn, cancelBtn);
        HBox.setHgrow(saveBtn,   Priority.ALWAYS);
        HBox.setHgrow(cancelBtn, Priority.ALWAYS);
        list.getChildren().add(btnRow);

        ScrollPane scroll = scroll(list);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        contentArea.getChildren().add(scroll);
    }

    private void buildAssignVehiclePanel() {
        VBox list = new VBox(8);
        list.setPadding(new Insets(10, 10, 10, 10));
        list.getChildren().add(sectionHeader("ASSIGN VEHICLE → Route " + assigningIndex));

        // Determine what goods this route needs based on its stops
        String routeStopNames = assigningRoute.getStops().stream()
            .map(s -> gameMap.getStopName(s.getTile().getX(), s.getTile().getY()))
            .collect(Collectors.joining(" → "));
        Label routeInfo = new Label(routeStopNames);
        routeInfo.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");
        routeInfo.setWrapText(true);
        list.getChildren().add(routeInfo);

        record Opt(String id, String label, String stats, String cost, GoodsType goods) {}
        List<Opt> options = List.of(
            new Opt("MiniBus",    "🚌 Mini Bus",    "Speed 1.2 · Cap 8 · Passengers",  "$15,000", null),
            new Opt("CoachBus",   "🚌 Coach Bus",   "Speed 0.9 · Cap 20 · Passengers", "$40,000", null),
            new Opt("SmallTruck", "🚛 Small Truck", "Speed 1.0 · Cap 5 · Cargo",       "$12,000", GoodsType.IRON_ORE),
            new Opt("LargeTruck", "🚛 Large Truck", "Speed 0.7 · Cap 15 · Cargo",      "$35,000", GoodsType.IRON_ORE)
        );

        for (Opt opt : options) {
            Label name  = new Label(opt.label());
            name.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");
            Label stats = new Label(opt.stats());
            stats.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");
            Label cost  = new Label(opt.cost());
            cost.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + C_GOLD + ";");

            ComboBox<GoodsType> goodsCombo = null;
            if (opt.goods() != null) {
                goodsCombo = new ComboBox<>();
                goodsCombo.getItems().addAll(GoodsType.IRON_ORE, GoodsType.COAL, GoodsType.WOOD, GoodsType.STEEL);
                goodsCombo.getSelectionModel().selectFirst();
                goodsCombo.setMaxWidth(Double.MAX_VALUE);
                goodsCombo.setStyle("-fx-background-color: #2a3550; -fx-text-fill: #dce4f5;" +
                    "-fx-border-color: " + C_BORDER + "; -fx-border-width: 1;" +
                    "-fx-background-radius: 4; -fx-border-radius: 4; -fx-font-size: 12;");
                goodsCombo.setButtonCell(styledListCell());
            }

            Button buyBtn = accentBtn("Buy & Assign  " + opt.cost());
            final ComboBox<GoodsType> fg = goodsCombo;
            buyBtn.setOnAction(e -> {
                boolean ok = controller.buyAndAssignVehicle(assigningRoute, opt.id(), fg != null ? fg.getValue() : null);
                if (ok) { assigningRoute = null; setStatus("Vehicle assigned to route " + assigningIndex + "."); refresh(); }
                else      setStatus("Not enough capital.", true);
            });

            VBox card = new VBox(4, name, stats, cost);
            if (goodsCombo != null) card.getChildren().add(goodsCombo);
            card.getChildren().add(buyBtn);
            card.setPadding(new Insets(8, 10, 8, 10));
            card.setStyle(cardStyle());
            list.getChildren().add(card);
        }

        Button back = smallBtn("← Back");
        back.setOnAction(e -> { assigningRoute = null; refresh(); });
        list.getChildren().add(back);

        ScrollPane scroll = scroll(list);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        contentArea.getChildren().add(scroll);
    }

    // ── MAP TAB ───────────────────────────────────────────────────────────────

    private void buildMapTab() {
        VBox list = new VBox(8);
        list.setPadding(new Insets(10, 10, 10, 10));

        // ── Production chain explanation ───────────────────────────────────────
        list.getChildren().add(sectionHeader("PRODUCTION CHAIN"));
        Label chain = new Label(
            "⛏ Iron Mine\n" +
            "    produces Iron Ore\n" +
            "    ↓  truck it to:\n\n" +
            "⚙ Steel Works\n" +
            "    consumes Iron Ore\n" +
            "    produces Steel\n" +
            "    ↓  truck it to city stop:\n\n" +
            "🏙 City  →  💰 income!"
        );
        chain.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM +
                       "; -fx-background-color: #0e1220; -fx-padding: 10;" +
                       "-fx-background-radius: 4;");
        chain.setWrapText(true);
        list.getChildren().add(chain);

        // ── Facilities ────────────────────────────────────────────────────────
        list.getChildren().add(sectionHeader("FACILITIES"));
        for (IndustrialFacility f : gameMap.getFacilities()) {
            double outRatio = f.getMaxStock() > 0 ? (double) f.getStock() / f.getMaxStock() : 0;
            Label name = new Label(goodsEmoji(f.getProduces()) + "  " + f.getName());
            name.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");

            ProgressBar bar = new ProgressBar(outRatio);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.setStyle("-fx-accent: " + (outRatio > 0.7 ? "#ff6060" : outRatio > 0.3 ? C_GOLD : C_GREEN) + ";");

            // Stock bar label: "12 / 100 in stock"
            Label stockLbl = new Label(f.getStock() + " / " + f.getMaxStock() + " in stock");
            stockLbl.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");

            String status;
            if (f.getConsumes().isEmpty()) {
                status = f.getStock() > 0
                    ? "Ready for pickup — assign a truck route"
                    : "Producing...";
            } else {
                boolean canProduce = f.getConsumes().stream().allMatch(g -> f.getInputStock(g) > 0);
                if (canProduce) {
                    status = "Producing  (" + f.getStock() + "/" + f.getMaxStock() + " output ready)";
                } else {
                    String missing = f.getConsumes().stream()
                        .filter(g -> f.getInputStock(g) == 0)
                        .map(this::displayName).collect(Collectors.joining(", "));
                    status = "Waiting for: " + missing;
                }
                // Show input buffers
                for (GoodsType g : f.getConsumes()) {
                    stockLbl.setText(stockLbl.getText()
                        + "   |   " + displayName(g) + " input: " + f.getInputStock(g));
                }
            }
            Label statusLbl = new Label(status);
            statusLbl.setStyle("-fx-font-size: 10; -fx-text-fill: "
                + (status.startsWith("Producing") ? C_GREEN : C_TEXT_DIM) + ";");
            statusLbl.setWrapText(true);

            VBox card = new VBox(4, name, bar, statusLbl);
            card.setPadding(new Insets(8, 10, 8, 10));
            card.setStyle(cardStyle());
            list.getChildren().add(card);
        }

// ── GARAGES ────────────────────────────────────────────────────────────
list.getChildren().add(sectionHeader("GARAGES"));

List<Garage> garages = gameMap.getGarages();

if (garages.isEmpty()) {
    list.getChildren().add(emptyHint("No garages built yet."));
} else {
    for (Garage g : garages) {

        Tile t = g.getTile();
        Label title = new Label("🏠 Garage (" + t.getX() + ", " + t.getY() + ")");
        title.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");

        VBox card = new VBox(4, title);

        List<Vehicle> vehicles = g.getVehicles();

        if (vehicles.isEmpty()) {
            Label empty = new Label("No vehicles");
            empty.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");
            card.getChildren().add(empty);
        } else {
            for (Vehicle v : vehicles) {

                Label vName = new Label(v.getTypeName() + " #" + v.getId());
                vName.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT + ";");

                // 🔥 NEW: show state
                String state;
                if (v.isReturningToGarage()) {
                    state = "Returning for maintenance";
                } else if (v.getCurrentRoute() != null) {
                    state = "Active on route";
                } else {
                    state = "Idle";
                }

                Label stateLbl = new Label(state);
                stateLbl.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");

                Label cargo = new Label(
                    v.getCargo() > 0
                        ? "Cargo: " + v.getCargo() + "/" + v.getCapacity()
                        : "Empty"
                );
                cargo.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");

                Button sellBtn = dangerBtn("Sell");

                sellBtn.setOnAction(e -> {
                    boolean ok = controller.sellVehicle(v);
                    if (ok) {
                        refresh();
                    }
                });

                VBox vBox = new VBox(2, vName, stateLbl, cargo, sellBtn);
                vBox.setStyle("-fx-background-color: #0e1220; -fx-padding: 6; -fx-border-color: " + C_BORDER + ";");

                card.getChildren().add(vBox);
            }
        }

        card.setPadding(new Insets(8, 10, 8, 10));
        card.setStyle(cardStyle());

        list.getChildren().add(card);
    }
}

        // ── Cities ────────────────────────────────────────────────────────────
        list.getChildren().add(sectionHeader("CITIES"));
        Label cityNote = new Label("Cities have internal roads — vehicles can travel through them without player-built roads.");
        cityNote.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");
        cityNote.setWrapText(true);
        list.getChildren().add(cityNote);

        for (City c : gameMap.getCities()) {
            Label name = new Label("🏙  " + c.getName());
            name.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");
            Label pop = new Label("Population: " + c.getPopulation());
            pop.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");
            VBox card = new VBox(3, name, pop);
            card.setPadding(new Insets(6, 10, 6, 10));
            card.setStyle(cardStyle());
            list.getChildren().add(card);
        }

        // ── Active vehicles ───────────────────────────────────────────────────
        List<Route> routes = gameMap.getRoutes();
        boolean anyVehicle = routes.stream().anyMatch(r -> r.getAssignedVehicle() != null);
        if (anyVehicle) {
            list.getChildren().add(sectionHeader("VEHICLES"));
            for (Route r : routes) {
                Vehicle v = r.getAssignedVehicle();
                if (v == null) continue;
                GoodsType g = v.getAcceptedGoods();
                double fill = v.getCapacity() > 0 ? (double) v.getCargo() / v.getCapacity() : 0;
                Label vName = new Label(goodsEmoji(g) + " " + v.getTypeName() + " #" + v.getId());
                vName.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");
                ProgressBar bar = new ProgressBar(fill);
                bar.setMaxWidth(Double.MAX_VALUE);
                bar.setStyle("-fx-accent: " + (fill > 0.1 ? C_GREEN : "#555") + ";");
                Label cargo = new Label(v.getCargo() > 0
                    ? goodsEmoji(g) + " " + v.getCargo() + "/" + v.getCapacity() + " loaded"
                    : "Empty");
                cargo.setStyle("-fx-font-size: 10; -fx-text-fill: " + (v.getCargo() > 0 ? C_GOLD : C_TEXT_DIM) + ";");
                VBox card = new VBox(3, vName, bar, cargo);
                card.setPadding(new Insets(6, 10, 6, 10));
                card.setStyle(cardStyle());
                list.getChildren().add(card);
            }
        }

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

    private IndustrialFacility facilityForTile(Tile t) {
        for (IndustrialFacility f : gameMap.getFacilities())
            if (f.getOccupiedTiles().contains(t)) return f;
        return null;
    }

    private String goodsEmoji(GoodsType g) {
        if (g == null) return "📦";
        return switch (g) {
            case IRON_ORE   -> "⛏";
            case COAL       -> "🪨";
            case WOOD       -> "🪵";
            case STEEL      -> "⚙";
            case PAPER      -> "📄";
            case PASSENGERS -> "🧑";
            default         -> "📦";
        };
    }

    private String displayName(GoodsType g) {
        if (g == null) return "?";
        return switch (g) {
            case IRON_ORE   -> "Iron Ore";
            case COAL       -> "Coal";
            case WOOD       -> "Wood";
            case STEEL      -> "Steel";
            case PAPER      -> "Paper";
            case PASSENGERS -> "Passengers";
            default         -> g.name();
        };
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
        l.setStyle("-fx-font-size: 10; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + "; -fx-padding: 4 0 2 0;");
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

    private Button warnBtn(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color: #3a2a10; -fx-text-fill: #ffcc66;" +
            "-fx-border-color: #aa7730; -fx-border-width: 1; -fx-border-radius: 4;" +
            "-fx-background-radius: 4; -fx-padding: 6 10; -fx-font-size: 11; -fx-cursor: hand;");
        return b;
    }

    private Button neutralBtn(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color: #1e2d4a; -fx-text-fill: #a0b8d8;" +
            "-fx-border-color: #3a4f6a; -fx-border-width: 1; -fx-border-radius: 4;" +
            "-fx-background-radius: 4; -fx-padding: 6 10; -fx-font-size: 11; -fx-cursor: hand;");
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

