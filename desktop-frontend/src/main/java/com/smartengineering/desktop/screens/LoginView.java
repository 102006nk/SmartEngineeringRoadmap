package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.AuthenticationApiService;

import java.util.concurrent.CompletionException;
import java.util.function.Consumer;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class LoginView {

    private final AuthenticationApiService authService;
    private final Consumer<AuthSession> onAuthenticated;
    private final VBox root = new VBox(18);
    private final TextField nameField = new TextField();
    private final TextField emailField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final PasswordField confirmPasswordField = new PasswordField();
    private final Button submitButton = new Button();
    private final Button modeButton = new Button();
    private final Label statusLabel = new Label();
    private boolean registrationMode;

    public LoginView(
            AuthenticationApiService authService,
            Consumer<AuthSession> onAuthenticated) {
        this.authService = authService;
        this.onAuthenticated = onAuthenticated;
        buildView();
        renderMode();
    }

    public Parent getView() {
        return root;
    }

    private void buildView() {
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(36));
        root.setStyle("-fx-background-color: #F4F6FB;");

        Label title = new Label("SMART ROADMAP");
        title.setStyle(
                "-fx-text-fill: #172554;" +
                "-fx-font-size: 24px;" +
                "-fx-font-weight: bold;"
        );

        Label subtitle = new Label(
                "Sign in to manage your engineering learning journey."
        );
        subtitle.setWrapText(true);
        subtitle.setStyle(
                "-fx-text-fill: #64748B;" +
                "-fx-font-size: 14px;"
        );

        VBox card = new VBox(14);
        card.setMaxWidth(420);
        card.setPadding(new Insets(28));
        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 12;"
        );

        configureField(nameField, "Full name");
        configureField(emailField, "Email address");
        emailField.setPromptText("name@example.com");
        configureField(passwordField, "Password");
        configureField(confirmPasswordField, "Confirm password");

        submitButton.setMaxWidth(Double.MAX_VALUE);
        submitButton.setStyle(
                "-fx-background-color: #2563EB;" +
                "-fx-text-fill: white;" +
                "-fx-font-weight: bold;" +
                "-fx-padding: 11 16 11 16;" +
                "-fx-background-radius: 7;"
        );
        submitButton.setOnAction(event -> submit());

        modeButton.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-text-fill: #2563EB;" +
                "-fx-cursor: hand;"
        );
        modeButton.setOnAction(event -> toggleMode());

        statusLabel.setWrapText(true);
        statusLabel.setStyle("-fx-text-fill: #64748B;");

        HBox modeRow = new HBox(4, new Label("New here?"), modeButton);
        modeRow.setAlignment(Pos.CENTER);
        card.getChildren().addAll(
                nameField,
                emailField,
                passwordField,
                confirmPasswordField,
                submitButton,
                statusLabel,
                modeRow
        );

        root.getChildren().addAll(title, subtitle, card);
    }

    private void configureField(TextField field, String prompt) {
        field.setPromptText(prompt);
        field.setMaxWidth(Double.MAX_VALUE);
    }

    private void renderMode() {
        nameField.setManaged(registrationMode);
        nameField.setVisible(registrationMode);
        confirmPasswordField.setManaged(registrationMode);
        confirmPasswordField.setVisible(registrationMode);
        submitButton.setText(registrationMode ? "Create account" : "Sign in");
        modeButton.setText(
                registrationMode ? "Sign in instead" : "Create an account"
        );
        statusLabel.setText("");
    }

    private void toggleMode() {
        registrationMode = !registrationMode;
        passwordField.clear();
        confirmPasswordField.clear();
        renderMode();
    }

    private void submit() {
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        if (email.isBlank() || password.isBlank()) {
            showError("Enter your email address and password.");
            return;
        }
        if (registrationMode) {
            String name = nameField.getText().trim();
            if (name.isBlank()) {
                showError("Enter your name.");
                return;
            }
            if (!password.equals(confirmPasswordField.getText())) {
                showError("The passwords do not match.");
                return;
            }
            if (password.length() < 12) {
                showError("Use a password with at least 12 characters.");
                return;
            }
        }

        submitButton.setDisable(true);
        modeButton.setDisable(true);
        statusLabel.setStyle("-fx-text-fill: #64748B;");
        statusLabel.setText(
                registrationMode ? "Creating your account..." : "Signing in..."
        );

        var result = registrationMode
                ? authService.register(
                        nameField.getText().trim(),
                        email,
                        password
                )
                : authService.login(email, password);
        result.whenComplete((session, error) -> Platform.runLater(() -> {
            submitButton.setDisable(false);
            modeButton.setDisable(false);
            if (error != null) {
                showError(userMessage(error));
                return;
            }
            onAuthenticated.accept(session);
        }));
    }

    private String userMessage(Throwable error) {
        Throwable cause = error;
        while (cause instanceof CompletionException
                && cause.getCause() != null) {
            cause = cause.getCause();
        }
        String message = cause.getMessage();
        if (message != null
                && (message.contains("Email or password is incorrect.")
                || message.contains("account with this email")
                || message.contains("Password must"))) {
            return message;
        }
        return "Could not reach the authentication service. Check the backend and try again.";
    }

    private void showError(String message) {
        statusLabel.setStyle("-fx-text-fill: #DC2626;");
        statusLabel.setText(message);
    }
}
