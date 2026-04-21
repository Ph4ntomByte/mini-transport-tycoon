package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.*;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

class RoutesTabView {

    private final GameMap                    gameMap;
    private final GameController             controller;
    private final PanelWidgets               w;
    private final Runnable                   refresh;
    private final BiConsumer<String, Boolean> setStatus;

    // Route building state
    final Map<Stop, CheckBox> stopChecks   = new LinkedHashMap<>();
    String                    stopListSig  = "";
    Route                     assigningRoute = null;
    int                       assigningIndex = 0;
    Route                     editingRoute   = null;

    RoutesTabView(GameMap gameMap, GameController controller, PanelWidgets widgets,
                  Runnable refresh, BiConsumer<String, Boolean> setStatus) {
        this.gameMap   = gameMap;
        this.controller = controller;
        this.w         = widgets;
        this.refresh   = refresh;
        this.setStatus = setStatus;
    }

    void resetState() {
        assigningRoute = null;
        editingRoute   = null;
    }

    void buildContent(VBox contentArea) {
        if (assigningRoute != null) { buildAssignVehiclePanel(contentArea); return; }
        if (editingRoute   != null) { buildEditRoutePanel(contentArea);     return; }

        VBox list = new VBox(8);
        list.setPadding(new Insets(10, 10, 10, 10));
        list.getChildren().add(w.sectionHeader("CREATE ROUTE"));

        List<Stop> allStops = gameMap.getStops();
        String newSig = allStops.stream()
            .map(s -> s.getTile().getX() + ":" + s.getTile().getY())
            .collect(Collectors.joining(";"));
        if (!newSig.equals(stopListSig)) { rebuildStopChecks(allStops); stopListSig = newSig; }

        if (stopChecks.isEmpty()) {
            list.getChildren().add(w.emptyHint(
                "Place stops next to facilities or cities to create routes.\n\n" +
                "Tip: select the Place Stop tool, then click a road tile next to Iron Mine, Coal Mine, or Steel Works."
            ));
        } else {
            Label pickHint = new Label("Select 2+ stops for a circular route:");
            pickHint.setStyle("-fx-font-size: 10; -fx-text-fill: " + ViewConstants.C_TEXT_DIM + ";");
            list.getChildren().add(pickHint);

            VBox checksBox = new VBox(5);
            checksBox.setPadding(new Insets(6, 8, 6, 8));
            checksBox.setStyle("-fx-background-color: #0e1220; -fx-border-color: " + ViewConstants.C_BORDER +
                               "; -fx-border-radius: 4; -fx-background-radius: 4;");
            checksBox.getChildren().addAll(stopChecks.values());
            list.getChildren().add(checksBox);

            long selectedCount = stopChecks.values().stream().filter(CheckBox::isSelected).count();
            Button createBtn = w.accentBtn("✓ Create Route (" + selectedCount + " stops)");
            createBtn.setDisable(selectedCount < 2);
            createBtn.setOnAction(e -> createRoute());
            list.getChildren().add(createBtn);
        }

        List<Route> routes = gameMap.getRoutes();
        if (!routes.isEmpty()) {
            list.getChildren().add(new Separator());
            list.getChildren().add(w.sectionHeader("ACTIVE ROUTES"));
            for (int i = 0; i < routes.size(); i++)
                list.getChildren().add(routeCard(i + 1, routes.get(i)));
        }

        ScrollPane scroll = w.scroll(list);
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
            CheckBox cb = new CheckBox(stopIcon(s) + "  " + name);
            cb.setStyle("-fx-text-fill: " + ViewConstants.C_TEXT + "; -fx-font-size: 11;");
            cb.setSelected(selected.contains(key));
            cb.selectedProperty().addListener((obs, o, n) -> refresh.run());
            stopChecks.put(s, cb);
        }
    }

    private String stopIcon(Stop s) {
        int x = s.getTile().getX(), y = s.getTile().getY();
        for (int[] d : new int[][]{{0,1},{0,-1},{1,0},{-1,0}}) {
            if (!gameMap.inBounds(x+d[0], y+d[1])) continue;
            Tile nb = gameMap.getTile(x+d[0], y+d[1]);
            if (nb.getType() == TileType.FACILITY) {
                for (IndustrialFacility f : gameMap.getFacilities())
                    if (f.getOccupiedTiles().contains(nb)) return w.goodsEmoji(f.getProduces());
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
            setStatus.accept("Cannot create route — stops not connected by road.", true);
        } else {
            stopChecks.values().forEach(cb -> cb.setSelected(false));
            setStatus.accept("Route created.", false);
            refresh.run();
        }
    }

    private VBox routeCard(int index, Route r) {
        String stopNames = r.getStops().stream()
            .map(s -> gameMap.getStopName(s.getTile().getX(), s.getTile().getY()))
            .collect(Collectors.joining(" → "));
        Label title = new Label("Route " + index);
        title.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + ViewConstants.C_ACCENT + ";");
        Label path = new Label(stopNames);
        path.setStyle("-fx-font-size: 10; -fx-text-fill: " + ViewConstants.C_TEXT_DIM + ";");
        path.setWrapText(true);
        VBox card = new VBox(4, title, path);

        Vehicle v = r.getAssignedVehicle();
        if (v != null) {
            GoodsType g  = v.getAcceptedGoods();
            double   fill = v.getCapacity() > 0 ? (double) v.getCargo() / v.getCapacity() : 0;
            String goodsName = g == GoodsType.PASSENGERS ? "Passengers" : g != null ? g.name() : "Goods";
            Label vName = new Label(v.getTypeName() + " #" + v.getId() + "  —  " + goodsName);
            vName.setStyle("-fx-font-size: 11; -fx-text-fill: " + ViewConstants.C_GREEN + ";");
            ProgressBar bar = new ProgressBar(fill);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.setStyle("-fx-accent: " + (fill > 0.5 ? ViewConstants.C_GREEN : fill > 0.1 ? ViewConstants.C_GOLD : "#555") + ";");
            String cargoText = v.getCargo() > 0
                ? "Carrying  " + v.getCargo() + " / " + v.getCapacity() + (v.getCapacity()-v.getCargo() > 0 ? "   (" + (v.getCapacity()-v.getCargo()) + " free)" : "   (full)")
                : "Empty  (capacity " + v.getCapacity() + ")";
            Label cargo = new Label(cargoText);
            cargo.setStyle("-fx-font-size: 10; -fx-text-fill: " + (v.getCargo() > 0 ? ViewConstants.C_GOLD : ViewConstants.C_TEXT_DIM) + ";");
            Button removeBtn = w.warnBtn("Remove Vehicle");
            removeBtn.setOnAction(e -> { controller.removeVehicleFromRoute(r); refresh.run(); });
            Button changeBtn = w.accentBtn("Change Vehicle");
            changeBtn.setOnAction(e -> { controller.removeVehicleFromRoute(r); assigningRoute = r; assigningIndex = index; refresh.run(); });
            card.getChildren().addAll(vName, bar, cargo, removeBtn, changeBtn);
        } else {
            Button assignBtn = w.accentBtn("+ Assign Vehicle");
            assignBtn.setDisable(r.getStops().size() < 2);
            assignBtn.setOnAction(e -> { assigningRoute = r; assigningIndex = index; refresh.run(); });
            card.getChildren().add(assignBtn);
        }

        Button editBtn = w.neutralBtn("Edit Stops");
        editBtn.setOnAction(e -> { editingRoute = r; refresh.run(); });
        Button delBtn = w.dangerBtn("Delete Route");
        delBtn.setOnAction(e -> { controller.deleteRoute(r); refresh.run(); });
        HBox btnRow = new HBox(6, editBtn, delBtn);
        HBox.setHgrow(editBtn, Priority.ALWAYS);
        HBox.setHgrow(delBtn,  Priority.ALWAYS);
        card.getChildren().add(btnRow);
        card.setPadding(new Insets(8, 10, 8, 10));
        card.setStyle(w.cardStyle());
        return card;
    }

    private void buildEditRoutePanel(VBox contentArea) {
        VBox list = new VBox(8);
        list.setPadding(new Insets(10, 10, 10, 10));
        String currentPath = editingRoute.getStops().stream()
            .map(s -> gameMap.getStopName(s.getTile().getX(), s.getTile().getY()))
            .collect(Collectors.joining(" → "));
        list.getChildren().add(w.sectionHeader("EDIT ROUTE STOPS"));
        Label current = new Label(currentPath);
        current.setStyle("-fx-font-size: 10; -fx-text-fill: " + ViewConstants.C_TEXT_DIM + ";");
        current.setWrapText(true);
        list.getChildren().add(current);
        Label hint = new Label("Select the stops you want on this route:");
        hint.setStyle("-fx-font-size: 10; -fx-text-fill: " + ViewConstants.C_TEXT_DIM + ";");
        list.getChildren().add(hint);

        Map<Stop, CheckBox> editChecks = new LinkedHashMap<>();
        for (Stop s : gameMap.getStops()) {
            String name = gameMap.getStopName(s.getTile().getX(), s.getTile().getY());
            CheckBox cb = new CheckBox(name);
            cb.setSelected(editingRoute.getStops().contains(s));
            cb.setStyle("-fx-text-fill: " + ViewConstants.C_TEXT + "; -fx-font-size: 11;");
            editChecks.put(s, cb);
        }
        VBox checksBox = new VBox(5);
        checksBox.setPadding(new Insets(6, 8, 6, 8));
        checksBox.setStyle("-fx-background-color: #0e1220; -fx-border-color: " + ViewConstants.C_BORDER +
                           "; -fx-border-radius: 4; -fx-background-radius: 4;");
        checksBox.getChildren().addAll(editChecks.values());
        list.getChildren().add(checksBox);

        Button saveBtn = w.accentBtn("Save Changes");
        saveBtn.setOnAction(e -> {
            List<Stop> newStops = editChecks.entrySet().stream()
                .filter(en -> en.getValue().isSelected())
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
            if (newStops.size() < 2) { setStatus.accept("Select at least 2 stops.", true); return; }
            boolean connected = true;
            for (int i = 0; i < newStops.size(); i++) {
                Tile from = newStops.get(i).getTile();
                Tile to   = newStops.get((i+1) % newStops.size()).getTile();
                if (gameMap.findPath(from, to) == null) { connected = false; break; }
            }
            if (!connected) { setStatus.accept("Some stops are not connected by road.", true); return; }
            new ArrayList<>(editingRoute.getStops()).forEach(editingRoute::removeStop);
            newStops.forEach(editingRoute::addStop);
            editingRoute = null;
            setStatus.accept("Route updated.", false);
            refresh.run();
        });
        Button cancelBtn = w.neutralBtn("Cancel");
        cancelBtn.setOnAction(e -> { editingRoute = null; refresh.run(); });
        HBox btnRow = new HBox(6, saveBtn, cancelBtn);
        HBox.setHgrow(saveBtn, Priority.ALWAYS); HBox.setHgrow(cancelBtn, Priority.ALWAYS);
        list.getChildren().add(btnRow);

        ScrollPane scroll = w.scroll(list);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        contentArea.getChildren().add(scroll);
    }

    private void buildAssignVehiclePanel(VBox contentArea) {
        VBox list = new VBox(8);
        list.setPadding(new Insets(10, 10, 10, 10));
        list.getChildren().add(w.sectionHeader("ASSIGN VEHICLE → Route " + assigningIndex));
        Label routeInfo = new Label(assigningRoute.getStops().stream()
            .map(s -> gameMap.getStopName(s.getTile().getX(), s.getTile().getY()))
            .collect(Collectors.joining(" → ")));
        routeInfo.setStyle("-fx-font-size: 10; -fx-text-fill: " + ViewConstants.C_TEXT_DIM + ";");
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
            name.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + ViewConstants.C_TEXT + ";");
            Label stats = new Label(opt.stats());
            stats.setStyle("-fx-font-size: 10; -fx-text-fill: " + ViewConstants.C_TEXT_DIM + ";");
            Label cost  = new Label(opt.cost());
            cost.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + ViewConstants.C_GOLD + ";");

            ComboBox<GoodsType> goodsCombo = null;
            if (opt.goods() != null) {
                goodsCombo = new ComboBox<>();
                goodsCombo.getItems().addAll(GoodsType.IRON_ORE, GoodsType.COAL, GoodsType.WOOD, GoodsType.STEEL);
                goodsCombo.getSelectionModel().selectFirst();
                goodsCombo.setMaxWidth(Double.MAX_VALUE);
                goodsCombo.setStyle("-fx-background-color: #2a3550; -fx-text-fill: #dce4f5;" +
                    "-fx-border-color: " + ViewConstants.C_BORDER + "; -fx-border-width: 1;" +
                    "-fx-background-radius: 4; -fx-border-radius: 4; -fx-font-size: 12;");
                goodsCombo.setButtonCell(w.styledListCell());
            }

            Button buyBtn = w.accentBtn("Buy & Assign  " + opt.cost());
            final ComboBox<GoodsType> fg = goodsCombo;
            buyBtn.setOnAction(e -> {
                if (!controller.hasGarage()) {
                    Alert alert = new Alert(Alert.AlertType.WARNING);
                    alert.setTitle("No Garage");
                    alert.setHeaderText(null);
                    alert.setContentText("You need to build a garage before you can purchase vehicles.");
                    alert.showAndWait();
                    return;
                }
                boolean ok = controller.buyAndAssignVehicle(assigningRoute, opt.id(), fg != null ? fg.getValue() : null);
                if (ok) { assigningRoute = null; setStatus.accept("Vehicle assigned to route " + assigningIndex + ".", false); refresh.run(); }
            });

            VBox card = new VBox(4, name, stats, cost);
            if (goodsCombo != null) card.getChildren().add(goodsCombo);
            card.getChildren().add(buyBtn);
            card.setPadding(new Insets(8, 10, 8, 10));
            card.setStyle(w.cardStyle());
            list.getChildren().add(card);
        }

        Button back = w.smallBtn("← Back");
        back.setOnAction(e -> { assigningRoute = null; refresh.run(); });
        list.getChildren().add(back);

        ScrollPane scroll = w.scroll(list);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        contentArea.getChildren().add(scroll);
    }
}
