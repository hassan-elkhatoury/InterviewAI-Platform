package com.interviewai.client.controller;

import com.interviewai.client.util.AppDialog;
import com.interviewai.client.api.CourseGateway;
import com.interviewai.client.api.ApiException;
import com.interviewai.client.api.UserGateway;
import com.interviewai.client.model.User;
import com.interviewai.client.service.AuthService;
import com.interviewai.client.util.Routes;
import com.interviewai.client.util.SceneNavigator;
import com.interviewai.client.util.SessionContext;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class LoginController {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Button loginButton;

    private final AuthService authService = new AuthService();

    @FXML
    private void onLogin(ActionEvent event) {
        if (loginButton.isDisabled()) return;
        String username = usernameField.getText();
        String password = passwordField.getText();
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            AppDialog.message(usernameField, Alert.AlertType.WARNING, "Missing credentials",
                    "Enter your username and password to continue.").showAndWait();
            return;
        }
        SessionContext.clear();
        loginButton.setDisable(true);
        record LoginSession(User user, Integer[] lastUsed, boolean hasCourses) {}
        javafx.concurrent.Task<LoginSession> task = new javafx.concurrent.Task<>() {
            @Override protected LoginSession call() {
                UserGateway users = new UserGateway();
                User user = users.login(username, password);
                return new LoginSession(user, users.getLastUsedIds(user.getId()),
                    !user.hasRole("ROLE_ADMIN") && new CourseGateway().checkUserCourse(user.getId()));
            }
        };
        task.setOnSucceeded(e -> {
            loginButton.setDisable(false);
            LoginSession result = task.getValue();
            SessionContext.setCurrentUser(result.user());
            SessionContext.setActiveCourseId(result.lastUsed()[0]);
            SessionContext.setActiveChapterId(result.lastUsed()[1]);
            passwordField.clear();
            try {
                Stage stage = (Stage) usernameField.getScene().getWindow();
                String route = result.user().hasRole("ROLE_ADMIN") ? Routes.ADMIN : result.hasCourses() ? Routes.DASHBOARD : Routes.ONBOARDING;
                SceneNavigator.switchTo(stage, route, stage.getWidth() - 15, stage.getHeight() - 38);
            } catch (Exception failure) {
                AppDialog.message(loginButton, Alert.AlertType.ERROR, "Couldn’t open the next screen",
                        failure.getMessage()).showAndWait();
            }
        });
        task.setOnFailed(e -> {
            loginButton.setDisable(false);
            SessionContext.clear();
            Throwable failure = task.getException();
            boolean invalidCredentials = failure instanceof ApiException api && api.getStatus() == 401;
            String message = invalidCredentials
                    ? "Check your username and password, then try again."
                    : failure.getMessage();
            AppDialog.message(loginButton, Alert.AlertType.ERROR, "Sign-in failed", message).showAndWait();
            if (invalidCredentials) {
                passwordField.requestFocus();
                passwordField.selectAll();
            }
        });
        Thread worker = new Thread(task, "sign-in"); worker.setDaemon(true); worker.start();
    }
    
    @FXML
    private void onOpenCreateAccount(ActionEvent event) {
        try {
            Stage stage = (Stage) usernameField.getScene().getWindow();
            SceneNavigator.switchTo(stage, Routes.CREATE_ACCOUNT, stage.getWidth()-15, stage.getHeight()-38);
        } catch (Exception ex) {
            AppDialog.message(usernameField, Alert.AlertType.ERROR, "Couldn’t open registration",
                    ex.getMessage()).showAndWait();
        }
    }

    @FXML
    private void onForgotPassword(ActionEvent event) {
        AppDialog.message(usernameField, Alert.AlertType.INFORMATION, "Forgot your password?",
                "Contact your administrator to reset your password.").showAndWait();
    }
}
