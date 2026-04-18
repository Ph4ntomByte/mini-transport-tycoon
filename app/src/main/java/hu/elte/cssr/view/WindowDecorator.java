package hu.elte.cssr.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class WindowDecorator {

    public static Scene decorate(Stage stage, Node root, String titleText, double width, double height) {
        HBox titleBar = new HBox();
        titleBar.setAlignment(Pos.CENTER_LEFT);
        titleBar.setPadding(new Insets(5, 10, 5, 10));
        // Use a color consistent with GameView TopBar (C_TOPBAR = #12172b, C_BORDER = #2e3a55)
        titleBar.setStyle("-fx-background-color: #12172b; -fx-border-color: #2e3a55; -fx-border-width: 0 0 1 0;");
        titleBar.setPrefHeight(30);

        Label title = new Label(titleText);
        title.setStyle("-fx-text-fill: #dce4f5; -fx-font-weight: bold; -fx-font-size: 14;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button minBtn = createControlButton("—");
        minBtn.setOnAction(e -> stage.setIconified(true));

        Button maxBtn = createControlButton("☐");
        maxBtn.setOnAction(e -> stage.setMaximized(!stage.isMaximized()));

        Button closeBtn = createControlButton("X");
        closeBtn.setOnMouseEntered(e -> closeBtn.setStyle("-fx-background-color: #e81123; -fx-text-fill: white; -fx-font-weight: bold;"));
        closeBtn.setOnMouseExited(e -> closeBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #dce4f5; -fx-font-weight: bold;"));
        closeBtn.setOnAction(e -> javafx.application.Platform.exit());

        titleBar.getChildren().addAll(title, spacer, minBtn, maxBtn, closeBtn);

        final double[] xOffset = {0};
        final double[] yOffset = {0};
        titleBar.setOnMousePressed(event -> {
            xOffset[0] = event.getSceneX();
            yOffset[0] = event.getSceneY();
        });
        titleBar.setOnMouseDragged(event -> {
            if (!stage.isMaximized()) {
                stage.setX(event.getScreenX() - xOffset[0]);
                stage.setY(event.getScreenY() - yOffset[0]);
            }
        });

        VBox mainBox = new VBox(titleBar, root);
        VBox.setVgrow(root, Priority.ALWAYS);
        
        if (width > 0 && height > 0) {
            return new Scene(mainBox, width, height);
        } else {
            return new Scene(mainBox);
        }
    }

    public static Scene decorate(Stage stage, Node root, String titleText) {
        return decorate(stage, root, titleText, -1, -1);
    }

    private static Button createControlButton(String text) {
        Button btn = new Button(text);
        btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #dce4f5; -fx-font-weight: bold;");
        return btn;
    }
}
