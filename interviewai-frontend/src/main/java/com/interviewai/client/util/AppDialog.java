package com.interviewai.client.util;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.stage.StageStyle;

public final class AppDialog {
    private AppDialog() {}

    public static Dialog<ButtonType> create(Node owner, String title, double width, ButtonType... buttons) {
        Dialog<ButtonType> dialog = new Dialog<>();
        // Startup and FXML initialization can fail before a window is attached.
        if (owner != null && owner.getScene() != null && owner.getScene().getWindow() != null) {
            dialog.initOwner(owner.getScene().getWindow());
            width = Math.min(width, owner.getScene().getWidth());
        }
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.setTitle(title);
        DialogPane pane = dialog.getDialogPane();
        pane.getScene().setFill(Color.TRANSPARENT);
        pane.getStylesheets().add(AppDialog.class.getResource("/css/dialogs.css").toExternalForm());
        pane.getStyleClass().add("app-dialog");
        pane.setPrefWidth(width);
        Label heading = new Label(title);
        heading.setWrapText(true);
        heading.setMinWidth(0);
        heading.getStyleClass().add("dialog-title");
        pane.setHeader(heading);
        pane.getButtonTypes().setAll(buttons);
        for (ButtonType button : buttons) {
            if (!button.getButtonData().isCancelButton()) {
                pane.lookupButton(button).getStyleClass().add("dialog-primary");
            }
        }
        return dialog;
    }

    public static Dialog<ButtonType> message(Node owner, AlertType type, String title, String text) {
        Dialog<ButtonType> dialog = create(owner, title, 440, ButtonType.OK);
        setMessage(dialog, type, text);
        return dialog;
    }

    public static boolean confirm(Node owner, String title, String text, String action) {
        ButtonType accept = new ButtonType(action, ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = create(owner, title, 460, ButtonType.CANCEL, accept);
        ((Button) dialog.getDialogPane().lookupButton(accept)).setDefaultButton(false);
        setMessage(dialog, AlertType.CONFIRMATION, text);
        dialog.setOnShown(event -> dialog.getDialogPane().lookupButton(ButtonType.CANCEL).requestFocus());
        return dialog.showAndWait().orElse(ButtonType.CANCEL) == accept;
    }

    private static void setMessage(Dialog<ButtonType> dialog, AlertType type, String text) {
        DialogPane pane = dialog.getDialogPane();
        Label icon = new Label(switch (type) {
            case WARNING, ERROR -> "!";
            case CONFIRMATION -> "?";
            default -> "i";
        });
        icon.getStyleClass().addAll("dialog-icon", type.name().toLowerCase(java.util.Locale.ROOT));
        icon.setMinWidth(Region.USE_PREF_SIZE);
        HBox header = new HBox(12, icon, pane.getHeader());
        header.setAlignment(Pos.CENTER_LEFT);
        pane.setHeader(header);

        Label body = new Label(text == null || text.isBlank() ? "Please try again." : text);
        body.setWrapText(true);
        body.setMinWidth(0);
        body.getStyleClass().add("dialog-message");
        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setFocusTraversable(false);
        pane.setContent(scroll);
        pane.applyCss();
        double contentWidth = pane.getPrefWidth() - pane.getInsets().getLeft() - pane.getInsets().getRight();
        scroll.setPrefViewportHeight(Math.min(240, body.prefHeight(contentWidth)));
    }
}
