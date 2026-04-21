package hu.elte.cssr.view;

import hu.elte.cssr.model.GoodsType;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

class PanelWidgets implements ViewConstants {

    Button accentBtn(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color: " + C_GREEN_DIM + "; -fx-text-fill: #a0ffb0;" +
            "-fx-border-color: " + C_GREEN + "; -fx-border-width: 1; -fx-border-radius: 4;" +
            "-fx-background-radius: 4; -fx-padding: 7 10; -fx-font-size: 11; -fx-cursor: hand;");
        return b;
    }

    Button smallBtn(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color: " + C_PANEL_ITEM + "; -fx-text-fill: " + C_TEXT_DIM + ";" +
            "-fx-border-color: " + C_BORDER + "; -fx-border-width: 1; -fx-border-radius: 4;" +
            "-fx-background-radius: 4; -fx-padding: 5 8; -fx-font-size: 10; -fx-cursor: hand;");
        return b;
    }

    Button warnBtn(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color: #3a2a10; -fx-text-fill: #ffcc66;" +
            "-fx-border-color: #aa7730; -fx-border-width: 1; -fx-border-radius: 4;" +
            "-fx-background-radius: 4; -fx-padding: 6 10; -fx-font-size: 11; -fx-cursor: hand;");
        return b;
    }

    Button neutralBtn(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color: #1e2d4a; -fx-text-fill: #a0b8d8;" +
            "-fx-border-color: #3a4f6a; -fx-border-width: 1; -fx-border-radius: 4;" +
            "-fx-background-radius: 4; -fx-padding: 6 10; -fx-font-size: 11; -fx-cursor: hand;");
        return b;
    }

    Button dangerBtn(String text) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color: #4a2330; -fx-text-fill: #ffb6c1;" +
            "-fx-border-color: #b24563; -fx-border-width: 1; -fx-border-radius: 4;" +
            "-fx-background-radius: 4; -fx-padding: 6 10; -fx-font-size: 11; -fx-cursor: hand;");
        return b;
    }

    Label sectionHeader(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 10; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + "; -fx-padding: 4 0 2 0;");
        return l;
    }

    Label emptyHint(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 11; -fx-text-fill: " + C_TEXT_DIM + "; -fx-font-style: italic;");
        l.setWrapText(true);
        return l;
    }

    ScrollPane scroll(Region content) {
        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sp.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        return sp;
    }

    String cardStyle() {
        return "-fx-background-color: " + C_PANEL_ITEM + "; -fx-border-color: " + C_BORDER + ";" +
               "-fx-border-radius: 4; -fx-background-radius: 4;";
    }

    <T> ListCell<T> styledListCell() {
        return new ListCell<>() {
            @Override protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.toString());
                setStyle("-fx-text-fill: #dce4f5; -fx-background-color: #2a3550; -fx-font-size: 12;");
            }
        };
    }

    String goodsEmoji(GoodsType g) {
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

    String displayName(GoodsType g) {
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
}
