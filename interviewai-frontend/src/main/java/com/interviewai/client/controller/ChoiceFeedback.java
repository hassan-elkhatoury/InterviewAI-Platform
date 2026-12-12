package com.interviewai.client.controller;

import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public final class ChoiceFeedback {
    private ChoiceFeedback() {}

    public static void show(VBox choices, String correctAnswer) {
        for (var node : choices.getChildren()) {
            HBox row = (HBox) node;
            RadioButton control = (RadioButton) row.getChildren().get(0);
            Label icon = (Label) row.getChildren().get(2);
            String choice = (String) control.getUserData();
            // Match the full answer using the server's multiple-choice grading rule.
            boolean correct = correctAnswer != null && !correctAnswer.isBlank()
                    && choice != null && correctAnswer.trim().equalsIgnoreCase(choice.trim());
            row.getStyleClass().remove("choice-box-selected");
            if (correct || control.isSelected()) {
                String state = correct ? "correct" : "incorrect";
                row.getStyleClass().add("choice-box-" + state);
                icon.setText(correct ? "✓" : "✗");
                icon.getStyleClass().add("choice-icon-" + state);
                icon.setVisible(true);
            }
            control.setDisable(true);
            row.setOnMouseClicked(null);
        }
    }
}
