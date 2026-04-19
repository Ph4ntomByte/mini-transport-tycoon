package hu.elte.cssr.view;

import hu.elte.cssr.controller.GameController;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.util.List;

public class SaveLoadView implements ViewConstants {
    private final Stage stage;
    private final GameController controller;
    private final List<String> saves;
    private final boolean isSaving;

    public SaveLoadView(Stage stage, GameController controller, List<String> saves, boolean isSaving) {
        this.stage = stage;
        this.controller = controller;
        this.saves = saves;
        this.isSaving = isSaving;
    }

    public Scene createScene() {
        Label title = new Label(isSaving ? "SAVE GAME" : "LOAD GAME");
        title.setStyle("-fx-font-size: 24; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");

        ListView<String> listView = new ListView<>();
        listView.getItems().addAll(saves);
        listView.setStyle("-fx-background-color: " + C_PANEL_ITEM + "; -fx-text-fill: " + C_TEXT + "; -fx-font-size: 14;");

        TextField nameInput = new TextField();
        nameInput.setPromptText("Enter new save name...");
        nameInput.setStyle("-fx-background-color: " + C_PANEL + "; -fx-text-fill: " + C_TEXT + "; -fx-font-size: 14;");

        Button actionBtn = new Button(isSaving ? "Save" : "Load");
        actionBtn.setStyle(
            "-fx-background-color: " + C_GREEN_DIM + "; -fx-text-fill: #a0ffb0;" +
            "-fx-border-color: " + C_GREEN + "; -fx-border-width: 1; -fx-border-radius: 4;" +
            "-fx-background-radius: 4; -fx-padding: 10 20; -fx-font-size: 16; -fx-cursor: hand;"
        );
        actionBtn.setDisable(!isSaving); // If loading, need to select first

        listView.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                if (isSaving) nameInput.setText(newV);
                actionBtn.setDisable(false);
            }
        });

        nameInput.textProperty().addListener((obs, oldV, newV) -> {
            actionBtn.setDisable(newV.trim().isEmpty());
        });

        actionBtn.setOnAction(e -> {
            String targetName = isSaving ? nameInput.getText().trim() : listView.getSelectionModel().getSelectedItem();
            if (targetName != null && !targetName.isEmpty()) {
                if (isSaving) {
                    controller.performSave(targetName);
                    controller.resumeGame(stage);
                } else {
                    controller.performLoad(targetName, stage);
                }
            }
        });

        Button deleteBtn = new Button("Delete");
        deleteBtn.setStyle("-fx-background-color: #4a2330; -fx-text-fill: #ffb6c1;-fx-border-color: #b24563; -fx-padding: 10 20; -fx-font-size: 14; -fx-cursor: hand;");
        deleteBtn.setDisable(true);
        listView.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> deleteBtn.setDisable(n == null));
        deleteBtn.setOnAction(e -> {
            String sel = listView.getSelectionModel().getSelectedItem();
            if(sel!=null) {
                controller.deleteSave(sel);
                listView.getItems().remove(sel);
            }
        });

        Button cancelBtn = new Button("Cancel");
        cancelBtn.setStyle("-fx-background-color: " + C_PANEL_ITEM + "; -fx-text-fill: " + C_TEXT + "; -fx-padding: 10 20; -fx-font-size: 16; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> {
            if (controller.hasActiveGame()) controller.resumeGame(stage);
            else controller.showMainMenu(stage);
        });

        HBox bBox = new HBox(20, actionBtn, deleteBtn, cancelBtn);
        bBox.setAlignment(Pos.CENTER);

        VBox content = new VBox(20, title, listView);
        if (isSaving) {
            content.getChildren().add(nameInput);
        }
        content.getChildren().add(bBox);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(40));
        content.setMaxWidth(500);
        content.setMaxHeight(600);

        StackPane root = new StackPane(content);
        root.setStyle("-fx-background-color: " + C_MAP_BG + ";");
        return new Scene(root, 1024, 640);
    }
}