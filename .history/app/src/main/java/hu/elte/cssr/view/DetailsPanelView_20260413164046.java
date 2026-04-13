package hu.elte.cssr.view;

import hu.elte.cssr.model.City;
import hu.elte.cssr.model.GameMap;
import hu.elte.cssr.model.GoodsType;
import hu.elte.cssr.model.IndustrialFacility;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

class DetailsPanelView implements ViewConstants {

    private final GameMap gameMap;
    private VBox detailsBox;
    private City selectedCity;
    private IndustrialFacility selectedFacility;

    DetailsPanelView(GameMap gameMap) {
        this.gameMap = gameMap;
        this.selectedCity = null;
        this.selectedFacility = null;
    }

    VBox build() {
        detailsBox = new VBox(6);
        detailsBox.setPadding(new Insets(12, 10, 12, 10));
        detailsBox.setPrefWidth(220);
        detailsBox.setStyle(
            "-fx-background-color: " + C_PANEL + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 0 0 0 1;"
        );

        refreshEmpty();
        return detailsBox;
    }

    private void refreshEmpty() {
        detailsBox.getChildren().clear();
        Label header = panelHeader("DETAILS");
        Label hint = emptyHint("Click on a city or facility to view details");
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        detailsBox.getChildren().addAll(header, hint, spacer);
    }

    void selectCity(City city) {
        selectedCity = city;
        selectedFacility = null;
        refreshCityDetails();
    }

    void selectFacility(IndustrialFacility facility) {
        selectedFacility = facility;
        selectedCity = null;
        refreshFacilityDetails();
    }

    void clearSelection() {
        selectedCity = null;
        selectedFacility = null;
        refreshEmpty();
    }

    private void refreshCityDetails() {
        if (selectedCity == null) {
            refreshEmpty();
            return;
        }

        detailsBox.getChildren().clear();

        Label header = panelHeader("CITY: " + selectedCity.getName());
        Label population = new Label("Population: " + selectedCity.getPopulation());
        population.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");
        Label size = new Label("Size: " + selectedCity.getSize() + " blocks");
        size.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");

        Label demandHeader = new Label("DEMAND");
        demandHeader.setStyle("-fx-font-size: 12; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");

        VBox demandBox = new VBox(4);
        for (GoodsType type : GoodsType.values()) {
            int demand = selectedCity.getDemand(type);
            Label demandLine = new Label(type.name() + ": " + demand);
            demandLine.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT + ";");
            demandBox.getChildren().add(demandLine);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        detailsBox.getChildren().addAll(
            header,
            population,
            size,
            new Separator(),
            demandHeader,
            demandBox,
            spacer
        );
    }

    private void refreshFacilityDetails() {
        if (selectedFacility == null) {
            refreshEmpty();
            return;
        }

        detailsBox.getChildren().clear();

        Label header = panelHeader("FACILITY: " + selectedFacility.getName());
        Label stock = new Label("Stock: " + selectedFacility.getStock() + "/" + selectedFacility.getMaxStock());
        stock.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");

        Label produces = new Label("PRODUCES: " + selectedFacility.getProduces().name());
        produces.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");

        Label consumesHeader = new Label("CONSUMES:");
        consumesHeader.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");

        VBox consumesBox = new VBox(2);
        if (selectedFacility.getConsumes().isEmpty()) {
            Label none = new Label("(none)");
            none.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + ";");
            consumesBox.getChildren().add(none);
        } else {
            for (GoodsType type : selectedFacility.getConsumes()) {
                Label consumeLine = new Label("• " + type.name());
                consumeLine.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT + ";");
                consumesBox.getChildren().add(consumeLine);
            }
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        detailsBox.getChildren().addAll(
            header,
            stock,
            new Separator(),
            produces,
            new Separator(),
            consumesHeader,
            consumesBox,
            spacer
        );
    }

    void update() {
        if (selectedCity != null) {
            refreshCityDetails();
        } else if (selectedFacility != null) {
            refreshFacilityDetails();
        }
    }
}
