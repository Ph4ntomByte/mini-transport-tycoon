package hu.elte.cssr.view;

import hu.elte.cssr.model.BridgeType;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.*;

class ToolbarView implements ViewConstants {

    enum Tool {
        NONE("None", ""),
        BUILD_ROAD("Build Road", "$5,000"),
        DEMOLISH_ROAD("Demolish Road", "+$2,500"),
        PLACE_STOP("Place Stop", "$10,000"),
        REMOVE_STOP("Remove Stop", "+$5,000"),
        BUILD_BRIDGE("Build Bridge", "varies"),
        BUILD_GARAGE("Build Garage", "$25,000"),
        PLACE_TRAFFIC_LIGHT("Traffic Light", "$8,000"),
        REMOVE_TRAFFIC_LIGHT("Remove Light", "+$4,000");

        final String label, cost;
        Tool(String label, String cost) { this.label = label; this.cost = cost; }
    }

    private Tool       selectedTool       = Tool.NONE;
    private BridgeType selectedBridgeType = BridgeType.WOODEN;

    private Button buildRoadBtn, demolishRoadBtn, placeStopBtn, removeStopBtn, bridgeBtn, garageBtn, trafficLightBtn, removeTrafficLightBtn;
    private VBox   bridgePanel;

    private Runnable onToolChanged;

    void setOnToolChanged(Runnable r) { this.onToolChanged = r; }

    Tool       getSelectedTool()       { return selectedTool; }
    BridgeType getSelectedBridgeType() { return selectedBridgeType; }

    String getStatusPrefix() {
        return selectedTool == Tool.NONE ? "No tool selected" : selectedTool.label + "  (" + selectedTool.cost + ")";
    }

    VBox build() {
        Label header = panelHeader("TOOLS");

        buildRoadBtn    = toolButton("🔨 Build Road",    "$5,000",   Tool.BUILD_ROAD);
        demolishRoadBtn = toolButton("💥 Demolish Road", "+$2,500",  Tool.DEMOLISH_ROAD);
        placeStopBtn    = toolButton("🚏 Place Stop",    "$10,000",  Tool.PLACE_STOP);
        removeStopBtn   = toolButton("✕ Remove Stop",    "+$5,000",  Tool.REMOVE_STOP);
        bridgeBtn       = toolButton("🌉 Build Bridge",   "varies",   Tool.BUILD_BRIDGE);
        garageBtn       = toolButton("🏠 Build Garage",  "$25,000",  Tool.BUILD_GARAGE);
        trafficLightBtn = toolButton("🚦 Traffic Light", "$8,000",   Tool.PLACE_TRAFFIC_LIGHT);
        removeTrafficLightBtn = toolButton("✕ Remove Light", "+$4,000", Tool.REMOVE_TRAFFIC_LIGHT);

        for (Button b : new Button[]{buildRoadBtn, demolishRoadBtn, placeStopBtn, removeStopBtn, bridgeBtn, garageBtn, trafficLightBtn, removeTrafficLightBtn}) {
            b.setMaxWidth(Double.MAX_VALUE);
        }

        bridgePanel = buildBridgePanel();

        Label costHeader = new Label("COST REFERENCE");
        costHeader.setStyle("-fx-font-size: 11; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT_DIM + "; -fx-padding: 8 0 4 0;");

        VBox costs = new VBox(3,
            costLine("Build Road",    "$5,000"),
            costLine("Clear Forest",  "$8,000"),
            costLine("Demolish Road", "+$2,500"),
            costLine("Place Stop",    "$10,000"),
            costLine("Remove Stop",   "+$5,000"),
            costLine("Wooden Bridge", "$2,000/tile"),
            costLine("Stone Bridge",  "$6,000/tile"),
            costLine("Steel Bridge",  "$15,000/tile"),
            costLine("Build Garage",  "$25,000"),
            costLine("Traffic Light", "$8,000"),
            costLine("Remove Light",  "+$4,000")
        );

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox panel = new VBox(6,
            header, styledSeparator(),
            buildRoadBtn, demolishRoadBtn, placeStopBtn, removeStopBtn,
            bridgeBtn, bridgePanel, garageBtn,
            trafficLightBtn, removeTrafficLightBtn,
            spacer, costHeader, costs
        );
        panel.setPadding(new Insets(12, 10, 12, 10));
        panel.setPrefWidth(200);
        panel.setStyle(
            "-fx-background-color: " + C_PANEL + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-width: 0 1 0 0;"
        );
        return panel;
    }

    private void selectTool(Tool tool) {
        selectedTool = tool;
        buildRoadBtn.setStyle(toolBtnStyle(tool == Tool.BUILD_ROAD));
        demolishRoadBtn.setStyle(toolBtnStyle(tool == Tool.DEMOLISH_ROAD));
        placeStopBtn.setStyle(toolBtnStyle(tool == Tool.PLACE_STOP));
        removeStopBtn.setStyle(toolBtnStyle(tool == Tool.REMOVE_STOP));
        bridgeBtn.setStyle(toolBtnStyle(tool == Tool.BUILD_BRIDGE));
        garageBtn.setStyle(toolBtnStyle(tool == Tool.BUILD_GARAGE));
        trafficLightBtn.setStyle(toolBtnStyle(tool == Tool.PLACE_TRAFFIC_LIGHT));
        removeTrafficLightBtn.setStyle(toolBtnStyle(tool == Tool.REMOVE_TRAFFIC_LIGHT));

        if (bridgePanel != null) {
            bridgePanel.setVisible(tool == Tool.BUILD_BRIDGE);
        }

        if (onToolChanged != null) {
            onToolChanged.run();
        }
    }

    private VBox buildBridgePanel() {
        VBox panel = new VBox(4);
        panel.setVisible(false);
        panel.setStyle("-fx-padding: 4 0 0 0;");

        for (BridgeType bt : BridgeType.values()) {
            Button b = new Button(bt.displayName + "\n$" + String.format("%,d", bt.cost) + " / tile");
            b.setMaxWidth(Double.MAX_VALUE);
            b.setStyle(toolBtnStyle(bt == selectedBridgeType));
            b.setOnAction(e -> {
                selectedBridgeType = bt;
                panel.getChildren().forEach(n -> {
                    if (n instanceof Button btn) {
                        int idx = panel.getChildren().indexOf(btn);
                        if (idx >= 0 && idx < BridgeType.values().length) {
                            btn.setStyle(toolBtnStyle(BridgeType.values()[idx] == selectedBridgeType));
                        }
                    }
                });
            });
            panel.getChildren().add(b);
        }

        return panel;
    }

    private Button toolButton(String text, String cost, Tool tool) {
        Button btn = new Button(text + "\n" + cost);
        btn.setStyle(toolBtnStyle(false));
        btn.setOnAction(e -> selectTool(tool));
        return btn;
    }

    private String toolBtnStyle(boolean active) {
        if (active) return
            "-fx-background-color: " + C_GREEN_DIM + ";" +
            "-fx-text-fill: #a0ffb0;" +
            "-fx-border-color: " + C_GREEN + ";" +
            "-fx-border-radius: 4; -fx-background-radius: 4;" +
            "-fx-border-width: 1; -fx-padding: 9 10;" +
            "-fx-font-size: 12; -fx-cursor: hand; -fx-alignment: center-left;";

        return
            "-fx-background-color: " + C_PANEL_ITEM + ";" +
            "-fx-text-fill: " + C_TEXT + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-radius: 4; -fx-background-radius: 4;" +
            "-fx-border-width: 1; -fx-padding: 9 10;" +
            "-fx-font-size: 12; -fx-cursor: hand; -fx-alignment: center-left;";
    }

    private HBox costLine(String name, String cost) {
        Label n = new Label(name);
        n.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");

        Label c = new Label(cost);
        c.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_GOLD + ";");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        HBox row = new HBox(n, sp, c);
        row.setPadding(new Insets(1, 2, 1, 2));
        return row;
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