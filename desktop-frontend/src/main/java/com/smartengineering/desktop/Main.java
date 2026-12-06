package com.smartengineering.desktop;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.screens.LoginView;
import com.smartengineering.desktop.service.AuthenticationApiService;
import com.smartengineering.desktop.service.AuthSessionStore;
import com.smartengineering.desktop.service.AuthSessionStore.StoredSession;

import javafx.application.Platform;
import javafx.application.Application;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.util.Optional;

public class Main extends Application {

    private Stage stage;
    private AuthenticationApiService authService;
    private final AuthSessionStore sessionStore = new AuthSessionStore();
    private AuthSession activeSession;
    private boolean logoutInProgress;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        authService = new AuthenticationApiService();
        stage.setTitle(
                "Smart Engineering Roadmap and Resource Scheduler"
        );
        stage.setOnCloseRequest(event -> {
            if (logoutInProgress) {
                event.consume();
            }
        });

        Optional<StoredSession> storedSession;
        try {
            storedSession = sessionStore.load();
        } catch (RuntimeException exception) {
            showLogin();
            stage.show();
            showSessionStorageError(exception);
            return;
        }

        if (storedSession.isPresent()) {
            showRestoringSession();
            authService.restoreSession(storedSession.get())
                    .whenComplete((session, error) ->
                            Platform.runLater(() ->
                                    finishSessionRestore(session, error)
                            )
                    );
        } else {
            showLogin();
        }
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

    private void showRestoringSession() {
        Label message = new Label("Restoring your sign-in...");
        message.setStyle(
                "-fx-font-size: 15px;" +
                "-fx-text-fill: #64748B;"
        );
        StackPane content = new StackPane(message);
        content.setStyle("-fx-background-color: #F4F6FB;");
        stage.setScene(new Scene(content, 560, 600));
    }

    private void finishSessionRestore(AuthSession session, Throwable error) {
        if (error == null) {
            showDashboard(session);
            return;
        }

        Throwable cause = rootCause(error);
        showLogin();
        if (cause instanceof AuthenticationApiService.InvalidSessionException) {
            try {
                sessionStore.clear();
            } catch (RuntimeException storageError) {
                showSessionStorageError(storageError);
            }
            showSessionAlert(
                    Alert.AlertType.INFORMATION,
                    "Sign in required",
                    "Your saved session expired or was signed out. Please sign in again."
            );
            return;
        }

        showSessionAlert(
                Alert.AlertType.WARNING,
                "Could not verify saved session",
                "The saved session was kept. Check the backend connection and restart the app to retry."
        );
    }

    private void showDashboard(AuthSession session) {
        activeSession = session;
        DashboardView dashboard = new DashboardView(
                session,
                () -> logout(session)
        );
        stage.setMinWidth(950);
        stage.setMinHeight(650);
        stage.setScene(new Scene(dashboard.getView(), 1200, 750));
        try {
            sessionStore.save(session);
        } catch (RuntimeException exception) {
            showSessionAlert(
                    Alert.AlertType.WARNING,
                    "Session could not be saved",
                    "You are signed in, but will need to sign in again after closing the app."
            );
        }
    }

    private void logout(AuthSession session) {
        if (logoutInProgress) {
            return;
        }
        logoutInProgress = true;
        authService.logout(session).whenComplete((ignored, error) ->
                Platform.runLater(() -> {
                    logoutInProgress = false;
                    if (error != null) {
                        showLogoutError(error);
                        return;
                    }
                    if (activeSession == session) {
                        activeSession = null;
                    }
                    showLogin();
                    try {
                        sessionStore.clear();
                    } catch (RuntimeException exception) {
                        showSessionStorageError(exception);
                    }
                })
        );
    }

    private Throwable rootCause(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && cause != cause.getCause()) {
            cause = cause.getCause();
        }
        return cause;
    }

    private void showSessionStorageError(Throwable error) {
        showSessionAlert(
                Alert.AlertType.ERROR,
                "Session storage error",
                error.getMessage() == null
                        ? "The saved session could not be updated."
                        : error.getMessage()
        );
    }

    private void showSessionAlert(
            Alert.AlertType alertType,
            String title,
            String message) {
        Alert alert = new Alert(alertType);
        alert.initOwner(stage);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showLogoutError(Throwable error) {
        Throwable cause = rootCause(error);
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(stage);
        alert.setTitle("Sign out failed");
        alert.setHeaderText("Your session could not be invalidated.");
        alert.setContentText(cause.getMessage() == null
                ? "Check the backend connection and try again."
                : cause.getMessage());
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}