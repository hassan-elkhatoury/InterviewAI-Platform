package com.interviewai.client.main;

import com.interviewai.client.util.AppDialog;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

public class MainApp extends Application {
    @Override
    public void start(Stage primaryStage) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/fxml/LoginView.fxml"));
            primaryStage.setTitle("InterviewAI");
            primaryStage.setScene(new Scene(root));
            primaryStage.show();
            WindowsTitleBar.apply(primaryStage.getTitle());
        } catch (Exception e) {
            e.printStackTrace();
            AppDialog.message(null, Alert.AlertType.ERROR, "Couldn’t start InterviewAI",
                    e.getMessage()).showAndWait();
        }
    }

    public static void main(String[] args) { launch(args); }
}
