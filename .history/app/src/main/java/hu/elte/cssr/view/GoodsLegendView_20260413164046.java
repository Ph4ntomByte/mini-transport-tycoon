package hu.elte.cssr.view;

import hu.elte.cssr.model.GoodsType;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

class GoodsLegendView implements ViewConstants {

    VBox build() {
        Label header = new Label("GOODS TYPES");
        header.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");
        header.setPadding(new Insets(6, 6, 6, 6));

        VBox goodsBox = new VBox(6);
        goodsBox.setPadding(new Insets(0, 10, 0, 10));

        // Industrial Raw Materials
        Label rawHeader = new Label("RAW MATERIALS");
        rawHeader.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");
        goodsBox.getChildren().add(rawHeader);

        addGoodsEntry(goodsBox, GoodsType.IRON_ORE, "Produced by mines, consumed by steel mills");
        addGoodsEntry(goodsBox, GoodsType.COAL, "Produced by coal mines, used in steel production");
        addGoodsEntry(goodsBox, GoodsType.WOOD, "Produced by sawmills, used for construction");

        goodsBox.getChildren().add(new Separator());

        // Processed Goods
        Label processedHeader = new Label("PROCESSED GOODS");
        processedHeader.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");
        goodsBox.getChildren().add(processedHeader);

        addGoodsEntry(goodsBox, GoodsType.STEEL, "Produced by steel works from iron ore + coal");
        addGoodsEntry(goodsBox, GoodsType.PAPER, "Produced from wood, demanded by cities");

        goodsBox.getChildren().add(new Separator());

        // Services
        Label servicesHeader = new Label("SERVICES");
        servicesHeader.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");
        goodsBox.getChildren().add(servicesHeader);

        addGoodsEntry(goodsBox, GoodsType.PASSENGERS, "Transported by buses, demanded by all cities");

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox panel = new VBox(6, header, goodsBox, spacer);
        panel.setPadding(new Insets(12, 10, 12, 10));
        panel.setPrefWidth(220);
        panel.setStyle(
            "-fx-background-color: " + C_PANEL + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 0 0 0 1;"
        );

        return panel;
    }

    private void addGoodsEntry(VBox container, GoodsType type, String description) {
        Label goodsName = new Label("• " + type.name());
        goodsName.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT + ";");

        Label goodsDesc = new Label(description);
        goodsDesc.setStyle("-fx-font-size: 10; -fx-text-fill: " + C_TEXT_DIM + "; -fx-wrap-text: true;");
        goodsDesc.setWrapText(true);

        container.getChildren().addAll(goodsName, goodsDesc);
    }
}
