package hu.elte.cssr.view;

import hu.elte.cssr.model.Direction;
import hu.elte.cssr.model.TrafficLight;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.*;

import java.util.EnumMap;
import java.util.Map;

class TrafficLightConfigDialog implements ViewConstants {

    private final TrafficLight trafficLight;
    private StackPane overlay;
    private Runnable onRemove;

    TrafficLightConfigDialog(TrafficLight trafficLight) {
        this.trafficLight = trafficLight;
    }

    void setOnRemove(Runnable r) { this.onRemove = r; }

    StackPane build(Runnable onClose) {
        VBox content = new VBox(10);
        content.setPadding(new Insets(16));
        content.setMaxWidth(320);
        content.setMaxHeight(400);
        content.setStyle(
            "-fx-background-color: " + C_PANEL + ";" +
            "-fx-border-color: " + C_ACCENT + ";" +
            "-fx-border-radius: 8; -fx-background-radius: 8;" +
            "-fx-border-width: 2;"
        );

        Label title = new Label("🚦 Traffic Light Settings");
        title.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");

        Label hint = new Label("Set green signal duration (seconds) per direction");
        hint.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + ";");
        hint.setWrapText(true);

        content.getChildren().addAll(title, hint);

        Map<Direction, Slider> sliders = new EnumMap<>(Direction.class);
        for (Direction d : trafficLight.getActiveDirections()) {
            String dirLabel = d.name() + " / " + d.opposite().name();
            Label lbl = new Label(dirLabel);
            lbl.setStyle("-fx-font-size: 12; -fx-text-fill: " + C_TEXT + ";");

            float current = trafficLight.getGreenDuration(d);
            Slider slider = new Slider(1, 30, current);
            slider.setBlockIncrement(1);
            slider.setMajorTickUnit(5);
            slider.setMinorTickCount(4);
            slider.setShowTickLabels(true);
            slider.setShowTickMarks(true);
            slider.setStyle("-fx-control-inner-background: " + C_PANEL_ITEM + ";");

            Label valLbl = new Label(String.format("%.0fs", current));
            valLbl.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_GOLD + "; -fx-min-width: 30;");
            slider.valueProperty().addListener((obs, o, n) ->
                valLbl.setText(String.format("%.0fs", n.doubleValue()))
            );

            HBox row = new HBox(8, slider, valLbl);
            HBox.setHgrow(slider, Priority.ALWAYS);
            row.setAlignment(Pos.CENTER_LEFT);

            sliders.put(d, slider);
            content.getChildren().addAll(lbl, row);
        }

        Button applyBtn = new Button("Apply");
        applyBtn.setStyle(
            "-fx-background-color: " + C_GREEN_DIM + ";" +
            "-fx-text-fill: #a0ffb0;" +
            "-fx-border-color: " + C_GREEN + ";" +
            "-fx-border-radius: 4; -fx-background-radius: 4;" +
            "-fx-padding: 6 20; -fx-font-size: 12; -fx-cursor: hand;"
        );
        applyBtn.setOnAction(e -> {
            for (Map.Entry<Direction, Slider> entry : sliders.entrySet()) {
                trafficLight.setGreenDuration(entry.getKey(), (float) entry.getValue().getValue());
            }
            onClose.run();
        });

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle(
            "-fx-background-color: " + C_PANEL_ITEM + ";" +
            "-fx-text-fill: " + C_TEXT + ";" +
            "-fx-border-color: " + C_BORDER + ";" +
            "-fx-border-radius: 4; -fx-background-radius: 4;" +
            "-fx-padding: 6 20; -fx-font-size: 12; -fx-cursor: hand;"
        );
        cancelBtn.setOnAction(e -> onClose.run());

        Button removeBtn = new Button("Remove");
        removeBtn.setStyle(
            "-fx-background-color: #4a1a1a;" +
            "-fx-text-fill: #ff6060;" +
            "-fx-border-color: #e05050;" +
            "-fx-border-radius: 4; -fx-background-radius: 4;" +
            "-fx-padding: 6 20; -fx-font-size: 12; -fx-cursor: hand;"
        );
        removeBtn.setOnAction(e -> {
            onClose.run();
            if (onRemove != null) onRemove.run();
        });

        HBox buttons = new HBox(10, applyBtn, cancelBtn, removeBtn);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.setPadding(new Insets(8, 0, 0, 0));
        content.getChildren().add(buttons);

        overlay = new StackPane(content);
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.5);");
        overlay.setAlignment(Pos.CENTER);
        overlay.setOnMouseClicked(e -> {
            if (e.getTarget() == overlay) onClose.run();
        });
        return overlay;
    }

    StackPane getOverlay() { return overlay; }
}
