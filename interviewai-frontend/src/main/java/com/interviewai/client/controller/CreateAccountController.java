package com.interviewai.client.controller;

import com.interviewai.client.util.AppDialog;
import com.interviewai.client.api.UserGateway;
import com.interviewai.client.util.Routes;
import com.interviewai.client.util.SceneNavigator;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/**
 * Handles user registration. Saves user to DB so they can log in.
 * TODO: Add stronger validation and password rules.
 */
public class CreateAccountController {

    @FXML
    private TextField usernameField;
    @FXML
    private TextField emailField;
    @FXML
    private PasswordField passwordField;

    private final UserGateway userGateway = new UserGateway();

    @FXML
    private void onCreate(ActionEvent event) {
        String username = usernameField.getText();
        String email = emailField.getText();
        String password = passwordField.getText();
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            AppDialog.message(usernameField, Alert.AlertType.WARNING, "Missing credentials",
                    "Enter your username and password to continue.").showAndWait();
            return;
        }

        try {
            boolean ok = userGateway.createUser(username, email, password, "CANDIDATE");
            if (ok) {
                AppDialog.message(usernameField, Alert.AlertType.INFORMATION, "Account created",
                        "You can now sign in.").showAndWait();
                Stage stage = (Stage) usernameField.getScene().getWindow();
                SceneNavigator.switchTo(stage, Routes.LOGIN, stage.getWidth()-15, stage.getHeight()-38);
            } else {
                AppDialog.message(usernameField, Alert.AlertType.ERROR, "Couldn’t create account",
                        "That username may already be taken. Try another username.").showAndWait();
            }
        } catch (Exception e) {
            AppDialog.message(usernameField, Alert.AlertType.ERROR, "Couldn’t create account",
                    e.getMessage()).showAndWait();
        }
    }

    @FXML
    private void onBack(ActionEvent event) {
        try {
            Stage stage = (Stage) usernameField.getScene().getWindow();
            SceneNavigator.switchTo(stage, Routes.LOGIN, stage.getWidth()-15, stage.getHeight()-38);
        } catch (Exception e) {
            AppDialog.message(usernameField, Alert.AlertType.ERROR, "Couldn’t return to sign-in",
                    e.getMessage()).showAndWait();
        }
    }
}
