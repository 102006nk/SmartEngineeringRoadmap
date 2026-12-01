package com.smartengineering.desktop;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.screens.LoginView;
import com.smartengineering.desktop.service.AuthenticationApiService;

import javafx.application.Platform;
import javafx.application.Application;
import javafx.scene.control.Alert;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {

    private Stage stage;
    private AuthenticationApiService authService;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        authService = new AuthenticationApiService();
        stage.setTitle(
                "Smart Engineering Roadmap and Resource Scheduler"
        );
        showLogin();
        stage.show();
    }

    private void showLogin() {
        LoginView login = new LoginView(
                authService,
                this::showDashboard
        );
        stage.setMinWidth(480);
        stage.setMinHeight(520);
        stage.setScene(new Scene(login.getView(), 560, 600));
    }

    private void showDashboard(AuthSession session) {
        DashboardView dashboard = new DashboardView(
                session,
                () -> logout(session)
        );
        stage.setMinWidth(950);
        stage.setMinHeight(650);
        stage.setScene(new Scene(dashboard.getView(), 1200, 750));
    }

    private void logout(AuthSession session) {
        authService.logout(session).whenComplete((ignored, error) ->
                Platform.runLater(() -> {
                    if (error != null) {
                        Throwable cause = error.getCause() == null
                                ? error
                                : error.getCause();
                        Alert alert = new Alert(Alert.AlertType.ERROR);
                        alert.initOwner(stage);
                        alert.setTitle("Sign out failed");
                        alert.setHeaderText(
                                "Your session could not be invalidated."
                        );
                        alert.setContentText(cause.getMessage() == null
                                ? "Check the backend connection and try again."
                                : cause.getMessage());
                        alert.showAndWait();
                        return;
                    }
                    showLogin();
                })
        );
    }

    public static void main(String[] args) {
        launch(args);
    }
}