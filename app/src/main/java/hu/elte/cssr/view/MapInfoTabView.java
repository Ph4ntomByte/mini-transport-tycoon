package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import hu.elte.cssr.model.*;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

class MapInfoTabView {

    private final GameMap        gameMap;
    private final GameController controller;
    private final PanelWidgets   w;

    MapInfoTabView(GameMap gameMap, GameController controller, PanelWidgets widgets) {
        this.gameMap    = gameMap;
        this.controller = controller;
        this.w          = widgets;
    }

    void buildContent(VBox contentArea) {
        VBox list = new VBox(8);
        list.setPadding(new Insets(10, 10, 10, 10));

        // Production chain
        list.getChildren().add(w.sectionHeader("PRODUCTION CHAIN"));
        Label chain = new Label(
            "⛏ Iron Mine\n    produces Iron Ore\n    ↓  truck it to:\n\n" +
            "⚙ Steel Works\n    consumes Iron Ore\n    produces Steel\n    ↓  truck it to city stop:\n\n" +
            "🏙 City  →  💰 income!"
        );
        chain.setStyle("-fx-font-size: 11; -fx-text-fill: " + ViewConstants.C_TEXT_DIM +
                       "; -fx-background-color: #0e1220; -fx-padding: 10; -fx-background-radius: 4;");
        chain.setWrapText(true);
        list.getChildren().add(chain);

        // Facilities
        list.getChildren().add(w.sectionHeader("FACILITIES"));
        for (IndustrialFacility f : gameMap.getFacilities()) {
            double outRatio = f.getMaxStock() > 0 ? (double) f.getStock() / f.getMaxStock() : 0;
            Label name = new Label(w.goodsEmoji(f.getProduces()) + "  " + f.getName());
            name.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + ViewConstants.C_ACCENT + ";");
            ProgressBar bar = new ProgressBar(outRatio);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.setStyle("-fx-accent: " + (outRatio > 0.7 ? "#ff6060" : outRatio > 0.3 ? ViewConstants.C_GOLD : ViewConstants.C_GREEN) + ";");
            Label stockLbl = new Label(f.getStock() + " / " + f.getMaxStock() + " in stock");
            stockLbl.setStyle("-fx-font-size: 10; -fx-text-fill: " + ViewConstants.C_TEXT_DIM + ";");
            String status;
            if (f.getConsumes().isEmpty()) {
                status = f.getStock() > 0 ? "Ready for pickup — assign a truck route" : "Producing...";
            } else {
                boolean canProduce = f.getConsumes().stream().allMatch(g -> f.getInputStock(g) > 0);
                if (canProduce) {
                    status = "Producing  (" + f.getStock() + "/" + f.getMaxStock() + " output ready)";
                } else {
                    String missing = f.getConsumes().stream()
                        .filter(g -> f.getInputStock(g) == 0)
                        .map(w::displayName).collect(java.util.stream.Collectors.joining(", "));
                    status = "Waiting for: " + missing;
                }
                for (GoodsType g : f.getConsumes())
                    stockLbl.setText(stockLbl.getText() + "   |   " + w.displayName(g) + " input: " + f.getInputStock(g));
            }
            Label statusLbl = new Label(status);
            statusLbl.setStyle("-fx-font-size: 10; -fx-text-fill: " + (status.startsWith("Producing") ? ViewConstants.C_GREEN : ViewConstants.C_TEXT_DIM) + ";");
            statusLbl.setWrapText(true);
            VBox card = new VBox(4, name, bar, statusLbl);
            card.setPadding(new Insets(8, 10, 8, 10));
            card.setStyle(w.cardStyle());
            list.getChildren().add(card);
        }

        // Garages
        list.getChildren().add(w.sectionHeader("GARAGES"));
        List<Garage> garages = gameMap.getGarages();
        if (garages.isEmpty()) {
            list.getChildren().add(w.emptyHint("No garages built yet."));
        } else {
            for (Garage g : garages) {
                Tile t = g.getTile();
                Label title = new Label("🏠 Garage (" + t.getX() + ", " + t.getY() + ")");
                title.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + ViewConstants.C_ACCENT + ";");
                VBox card = new VBox(4, title);
                List<Vehicle> vehicles = g.getVehicles();
                if (vehicles.isEmpty()) {
                    Label empty = new Label("No vehicles");
                    empty.setStyle("-fx-font-size: 10; -fx-text-fill: " + ViewConstants.C_TEXT_DIM + ";");
                    card.getChildren().add(empty);
                } else {
                    for (Vehicle v : vehicles) {
                        Label vName = new Label(v.getTypeName() + " #" + v.getId());
                        vName.setStyle("-fx-font-size: 11; -fx-text-fill: " + ViewConstants.C_TEXT + ";");
                        String state = v.isReturningToGarage() ? "Returning for maintenance"
                                     : v.getCurrentRoute() != null ? "Active on route" : "Idle";
                        Label stateLbl = new Label(state);
                        stateLbl.setStyle("-fx-font-size: 10; -fx-text-fill: " + ViewConstants.C_TEXT_DIM + ";");
                        Label cargo = new Label(v.getCargo() > 0 ? "Cargo: " + v.getCargo() + "/" + v.getCapacity() : "Empty");
                        cargo.setStyle("-fx-font-size: 10; -fx-text-fill: " + ViewConstants.C_TEXT_DIM + ";");
                        Button sellBtn = w.dangerBtn("Sell");
                        sellBtn.setOnAction(e -> controller.sellVehicle(v));
                        VBox vBox = new VBox(2, vName, stateLbl, cargo, sellBtn);
                        vBox.setStyle("-fx-background-color: #0e1220; -fx-padding: 6; -fx-border-color: " + ViewConstants.C_BORDER + ";");
                        card.getChildren().add(vBox);
                    }
                }
                card.setPadding(new Insets(8, 10, 8, 10));
                card.setStyle(w.cardStyle());
                list.getChildren().add(card);
            }
        }

        // Cities
        list.getChildren().add(w.sectionHeader("CITIES"));
        Label cityNote = new Label("Cities have internal roads — vehicles can travel through them without player-built roads.");
        cityNote.setStyle("-fx-font-size: 10; -fx-text-fill: " + ViewConstants.C_TEXT_DIM + ";");
        cityNote.setWrapText(true);
        list.getChildren().add(cityNote);
        for (City c : gameMap.getCities()) {
            Label name = new Label("🏙  " + c.getName());
            name.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + ViewConstants.C_ACCENT + ";");
            Label pop = new Label("Population: " + c.getPopulation());
            pop.setStyle("-fx-font-size: 10; -fx-text-fill: " + ViewConstants.C_TEXT_DIM + ";");
            VBox card = new VBox(3, name, pop);
            card.setPadding(new Insets(6, 10, 6, 10));
            card.setStyle(w.cardStyle());
            list.getChildren().add(card);
        }

        // Active vehicles
        List<Route> routes = gameMap.getRoutes();
        if (routes.stream().anyMatch(r -> r.getAssignedVehicle() != null)) {
            list.getChildren().add(w.sectionHeader("VEHICLES"));
            for (Route r : routes) {
                Vehicle v = r.getAssignedVehicle();
                if (v == null) continue;
                GoodsType g   = v.getAcceptedGoods();
                double    fill = v.getCapacity() > 0 ? (double) v.getCargo() / v.getCapacity() : 0;
                Label vName = new Label(w.goodsEmoji(g) + " " + v.getTypeName() + " #" + v.getId());
                vName.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: " + ViewConstants.C_TEXT + ";");
                ProgressBar bar = new ProgressBar(fill);
                bar.setMaxWidth(Double.MAX_VALUE);
                bar.setStyle("-fx-accent: " + (fill > 0.1 ? ViewConstants.C_GREEN : "#555") + ";");
                Label cargo = new Label(v.getCargo() > 0
                    ? w.goodsEmoji(g) + " " + v.getCargo() + "/" + v.getCapacity() + " loaded" : "Empty");
                cargo.setStyle("-fx-font-size: 10; -fx-text-fill: " + (v.getCargo() > 0 ? ViewConstants.C_GOLD : ViewConstants.C_TEXT_DIM) + ";");
                VBox card = new VBox(3, vName, bar, cargo);
                card.setPadding(new Insets(6, 10, 6, 10));
                card.setStyle(w.cardStyle());
                list.getChildren().add(card);
            }
        }

        ScrollPane scroll = w.scroll(list);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        contentArea.getChildren().add(scroll);
    }
}
