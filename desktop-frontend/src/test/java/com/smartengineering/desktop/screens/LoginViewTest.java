package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.service.AuthenticationApiService;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.ConnectException;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginViewTest {

    @BeforeAll
    static void startJavaFx() throws InterruptedException {
        CountDownLatch initialized = new CountDownLatch(1);
        try {
            Platform.startup(initialized::countDown);
        } catch (IllegalStateException alreadyInitialized) {
            initialized.countDown();
        }
        assertTrue(initialized.await(10, TimeUnit.SECONDS));
    }

    @AfterAll
    static void stopJavaFx() {
        Platform.exit();
    }

    @Test
    void requiresAnEmailAddress() {
        assertEquals(
                "Enter your email address.",
                LoginView.validateCredentials("  ", "correct-horse")
        );
    }

    @Test
    void rejectsMalformedEmailAddresses() {
        assertEquals(
                "Enter a valid email address.",
                LoginView.validateCredentials("not-an-email", "correct-horse")
        );
    }

    @Test
    void requiresAPassword() {
        assertEquals(
                "Enter your password.",
                LoginView.validateCredentials("student@example.com", " ")
        );
    }

    @Test
    void acceptsValidEmailAndNonBlankPassword() {
        assertNull(LoginView.validateCredentials(
                "student@example.com",
                "correct-horse"
        ));
    }

    @Test
    void displaysGoogleAndBackendConnectionFailuresClearly() {
        assertEquals(
                "Google sign-in could not be verified.",
                LoginView.userMessage(
                        new IOException("Google sign-in could not be verified.")));
        assertEquals(
                "Could not connect to Pathfinder's authentication backend. Confirm it is running and try again.",
                LoginView.userMessage(new CompletionException(
                        new ConnectException("Connection refused"))));
        assertEquals(
                "Pathfinder's authentication service is unavailable. "
                        + "Check that the backend and database are running.",
                LoginView.userMessage(
                        new CompletionException(
                                new AuthenticationApiService.BackendUnavailableException(
                                        "Pathfinder's authentication service is unavailable. "
                                                + "Check that the backend and database are running."))));
        assertEquals(
                "Authentication timed out. Check the backend connection and try again.",
                LoginView.userMessage(new CompletionException(
                        new IOException("request failed",
                                new java.net.http.HttpTimeoutException("timed out")))));
    }

    @Test
    void keepsProviderErrorsDistinctFromEmailPasswordErrors() {
        IOException googleError = new IOException(
                "Google authorization-code exchange was rejected by Google (HTTP 400).");
        IOException emailError = new IOException(
                "Email or password is incorrect.");
        IOException githubError = new IOException(
                "GitHub token exchange failed.");

        assertEquals(
                "Google authorization-code exchange was rejected by Google (HTTP 400).",
                LoginView.userMessage(googleError));
        assertEquals(
                "Google sign-in failed: Google authorization-code exchange was rejected by Google (HTTP 400).",
                LoginView.providerFailure("Google", googleError));
        assertEquals(
                "Email or password is incorrect.",
                LoginView.userMessage(emailError));
        assertEquals(
                "GitHub sign-in failed: GitHub token exchange failed.",
                LoginView.providerFailure("GitHub", githubError));
    }

    @Test
    void showsGenericInvalidCredentialsAndPasswordlessProviderMessage() {
        assertEquals(
                "Email or password is incorrect.",
                LoginView.userMessage(
                        new IOException("Email or password is incorrect.")));
        assertEquals(
                "Email or password is incorrect.",
                LoginView.userMessage(
                        new IOException(
                                "Email or password is incorrect.")));
        assertEquals(
                "This account was created with Google or GitHub. Please use that button",
                LoginView.userMessage(new IOException(
                        "This account was created with Google or GitHub. Please use that button")));
        assertEquals(
                "An account with this email already exists.",
                LoginView.userMessage(new IOException(
                        "An account with this email already exists.")));
    }

    @Test
    void loginFormAndProviderButtonsStayVisibleAndEmailButtonFocusesEmail()
            throws Exception {
        LoginView view = onFx(() -> new LoginView(
                new AuthenticationApiService(),
                session -> { },
                () -> { }));
        Stage stage = onFx(() -> {
            Stage created = new Stage();
            Scene scene = new Scene(view.getView(), 700, 650);
            scene.getStylesheets().add(
                    LoginViewTest.class.getResource("/styles.css")
                            .toExternalForm());
            created.setScene(scene);
            created.show();
            view.getView().applyCss();
            view.getView().layout();
            return created;
        });

        Button emailButton = control(view, "emailButton", Button.class);
        Button googleButton = control(view, "googleButton", Button.class);
        Button githubButton = control(view, "githubButton", Button.class);
        Button submitButton = control(view, "submitButton", Button.class);
        Button modeButton = control(view, "modeButton", Button.class);
        TextField emailField = control(view, "emailField", TextField.class);
        VBox socialActions = control(view, "socialActions", VBox.class);
        VBox emailGroup = control(view, "emailGroup", VBox.class);
        VBox passwordGroup = control(view, "passwordGroup", VBox.class);
        HBox socialDivider = control(view, "socialDivider", HBox.class);
        HBox forgotPasswordRow =
                control(view, "forgotPasswordRow", HBox.class);
        HBox modeRow = control(view, "modeRow", HBox.class);

        try {
            onFx(() -> {
                assertTrue(emailButton.isVisible());
                assertTrue(googleButton.isVisible());
                assertTrue(githubButton.isVisible());
                assertEquals(3, socialActions.getChildren().size());
                assertTrue(socialActions.isManaged());
                assertTrue(socialDivider.isManaged());
                assertEquals(
                        "OR",
                        ((Label) socialDivider.getChildren().get(1)).getText());
                assertTrue(emailGroup.isManaged());
                assertTrue(passwordGroup.isManaged());
                assertTrue(forgotPasswordRow.isManaged());
                assertTrue(submitButton.isManaged());
                assertEquals("Login", submitButton.getText());
                assertTrue(modeRow.isManaged());
                assertEquals("Create an account", modeButton.getText());
                emailButton.fire();
                return null;
            });

            onFx(() -> {
                assertTrue(socialActions.isManaged());
                assertTrue(socialDivider.isManaged());
                assertTrue(emailGroup.isManaged());
                assertTrue(passwordGroup.isManaged());
                assertTrue(forgotPasswordRow.isManaged());
                assertTrue(submitButton.isManaged());
                assertTrue(modeRow.isManaged());
                assertSame(emailField, stage.getScene().getFocusOwner());
                return null;
            });
        } finally {
            onFx(() -> {
                stage.close();
                return null;
            });
        }
    }

    private static <T> T control(
            LoginView view,
            String fieldName,
            Class<T> controlType) throws ReflectiveOperationException {
        Field field = LoginView.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        return controlType.cast(field.get(view));
    }

    private static <T> T onFx(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }
}
