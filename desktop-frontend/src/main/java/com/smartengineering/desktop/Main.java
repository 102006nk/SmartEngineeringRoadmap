package com.smartengineering.desktop;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.screens.LoginView;
import com.smartengineering.desktop.screens.ModernAdminDashboardView;
import com.smartengineering.desktop.screens.SettingsSupport;
import com.smartengineering.desktop.service.AuthenticationApiService;
import com.smartengineering.desktop.service.AuthSessionStore;
import com.smartengineering.desktop.service.AuthSessionStore.StoredSession;
import com.smartengineering.desktop.service.SettingsStore;
import com.smartengineering.desktop.service.ThemeSupport;

import javafx.application.Platform;
import javafx.application.Application;
import javafx.animation.PauseTransition;
import javafx.geometry.Rectangle2D;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.Optional;
import java.util.Objects;
import java.time.Instant;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Main extends Application {

    private static final Logger LOGGER =
            Logger.getLogger(Main.class.getName());

    private Stage stage;
    private AuthenticationApiService authService;
    private final AuthSessionStore sessionStore = new AuthSessionStore();
    private AuthSession activeSession;
    private boolean logoutInProgress;
    private PauseTransition sessionExpiryTimer;
    private StoredSession pendingStoredSession;
    private boolean restoreInProgress;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        authService = new AuthenticationApiService();
        stage.setTitle("Pathfinder | Smart Engineering Roadmap");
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
            pendingStoredSession = storedSession.get();
            showRestoringSession();
            restoreSavedSession(pendingStoredSession);
        } else {
            showLogin();
        }
        stage.show();
    }

    private void showLogin() {
        LoginView login = new LoginView(
                authService,
                this::showDashboard,
                this::focusMainStage
        );
        stage.setMinWidth(480);
        stage.setMinHeight(520);
        Scene scene = new Scene(login.getView(), 1240, 800);
        applyTheme(scene);
        stage.setScene(scene);
    }

    private void focusMainStage() {
        Platform.runLater(() -> {
            if (stage.isIconified()) {
                stage.setIconified(false);
            }
            stage.setAlwaysOnTop(true);
            try {
                stage.toFront();
                stage.requestFocus();
            } finally {
                stage.setAlwaysOnTop(false);
            }
        });
    }

    private void showRestoringSession() {
        Label message = new Label("Restoring your sign-in...");
        message.getStyleClass().add("body-muted");
        StackPane content = new StackPane(message);
        content.getStyleClass().add("login-root");
        Scene scene = new Scene(content, 560, 620);
        applyTheme(scene);
        stage.setScene(scene);
    }

    private void restoreSavedSession(StoredSession storedSession) {
        if (restoreInProgress) {
            return;
        }
        restoreInProgress = true;
        showRestoringSession();
        authService.restoreSession(storedSession)
                .whenComplete((session, error) ->
                        Platform.runLater(() -> {
                            restoreInProgress = false;
                            finishSessionRestore(session, error);
                        })
                );
    }

    private void showRestoreError(Throwable error) {
        Throwable cause = rootCause(error);
        Label title = new Label("Could not verify your saved session");
        title.getStyleClass().add("page-title");
        Label message = new Label(
                cause instanceof TimeoutException
                        ? "The backend did not respond before the restore timeout."
                        : cause.getMessage() == null
                                ? "The backend connection failed. Check your connection and retry."
                                : cause.getMessage()
        );
        message.setWrapText(true);
        message.getStyleClass().add("body-muted");
        Button retry = new Button("Retry");
        retry.getStyleClass().add("primary-button");
        retry.setOnAction(event -> {
            if (pendingStoredSession != null) {
                restoreSavedSession(pendingStoredSession);
            }
        });
        Button signIn = new Button("Sign in");
        signIn.getStyleClass().add("secondary-button");
        signIn.setOnAction(event -> showLogin());
        HBox actions = new HBox(10, retry, signIn);
        actions.setAlignment(Pos.CENTER);
        VBox content = new VBox(14, title, message, actions);
        content.setAlignment(Pos.CENTER);
        content.setMaxWidth(520);
        StackPane root = new StackPane(content);
        root.getStyleClass().add("login-root");
        Scene scene = new Scene(root, 560, 620);
        applyTheme(scene);
        stage.setScene(scene);
    }

    private void finishSessionRestore(AuthSession session, Throwable error) {
        if (error == null) {
            showDashboard(session);
            return;
        }

        Throwable cause = rootCause(error);
        if (cause instanceof AuthenticationApiService.InvalidSessionException) {
            showLogin();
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

        showRestoreError(error);
    }

    private void showDashboard(AuthSession session) {
        try {
            DashboardDestination destination = dashboardDestination(session);
            if (destination == DashboardDestination.UNSUPPORTED) {
                showSessionAlert(
                        Alert.AlertType.ERROR,
                        "Account role unavailable",
                        "This account cannot access a dashboard."
                );
                return;
            }

            activeSession = session;
            Parent dashboardView = destination == DashboardDestination.ADMIN
                    ? new ModernAdminDashboardView(
                            session,
                            () -> logout(session)
                    ).getView()
                    : new DashboardView(
                            session,
                            () -> logout(session)
                    ).getView();
            Rectangle2D visibleBounds =
                    Screen.getPrimary().getVisualBounds();
            double width = Math.min(1240, visibleBounds.getWidth());
            double height = Math.min(800, visibleBounds.getHeight());
            stage.setMinWidth(Math.min(950, visibleBounds.getWidth()));
            stage.setMinHeight(Math.min(650, visibleBounds.getHeight()));
            Scene scene = new Scene(dashboardView, width, height);
            applyDashboardTheme(scene, session.userId());
            stage.setScene(scene);
            stage.show();
            stage.setMaximized(true);
            stage.toFront();
            stage.requestFocus();
            scheduleSessionExpiry(session);
        } catch (RuntimeException exception) {
            LOGGER.log(
                    Level.SEVERE,
                    "Could not open the dashboard after authentication.",
                    exception
            );
            showLogin();
            showSessionAlert(
                    Alert.AlertType.ERROR,
                    "Dashboard could not open",
                    exception.getMessage() == null
                            ? "The dashboard failed during startup. "
                                    + "Check the application log and retry."
                            : exception.getMessage()
            );
            return;
        }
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

    static DashboardDestination dashboardDestination(AuthSession session) {
        Objects.requireNonNull(session, "session");
        if ("ADMIN".equalsIgnoreCase(session.role())) {
            return DashboardDestination.ADMIN;
        }
        if ("STUDENT".equalsIgnoreCase(session.role())) {
            return DashboardDestination.STUDENT;
        }
        return DashboardDestination.UNSUPPORTED;
    }

    enum DashboardDestination {
        ADMIN,
        STUDENT,
        UNSUPPORTED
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
                    cancelSessionExpiry();
                    showLogin();
                    try {
                        sessionStore.clear();
                    } catch (RuntimeException exception) {
                        showSessionStorageError(exception);
                    }
                })
        );
    }

    private void scheduleSessionExpiry(AuthSession session) {
        cancelSessionExpiry();
        long delayMillis = Math.max(
                0,
                session.expiresAt().toEpochMilli()
                        - Instant.now().toEpochMilli()
        );
        sessionExpiryTimer = new PauseTransition(
                javafx.util.Duration.millis(delayMillis)
        );
        sessionExpiryTimer.setOnFinished(event -> expireSession(session));
        sessionExpiryTimer.play();
    }

    private void cancelSessionExpiry() {
        if (sessionExpiryTimer != null) {
            sessionExpiryTimer.stop();
            sessionExpiryTimer = null;
        }
    }

    private void expireSession(AuthSession session) {
        if (activeSession != session) {
            return;
        }
        activeSession = null;
        cancelSessionExpiry();
        showLogin();
        try {
            sessionStore.clear();
        } catch (RuntimeException exception) {
            showSessionStorageError(exception);
        }
        showSessionAlert(
                Alert.AlertType.INFORMATION,
                "Sign in required",
                "Your session expired. Please sign in again to continue."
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

    private void applyTheme(Scene scene) {
        scene.getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/styles.css"),
                "Pathfinder stylesheet is missing"
        ).toExternalForm());
    }

    private void applyDashboardTheme(Scene scene, long userId) {
        applyTheme(scene);
        try {
            ThemeSupport.apply(
                    scene,
                    SettingsStore.forUser(userId).load()
            );
        } catch (IllegalStateException | SecurityException exception) {
            LOGGER.warning(
                    "Could not load saved application theme; using Light. " +
                            exception.getMessage()
            );
            ThemeSupport.apply(scene, SettingsSupport.defaults());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}