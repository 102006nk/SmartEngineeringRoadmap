package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.AuthSession;
import com.smartengineering.desktop.service.AuthenticationApiService;
import com.smartengineering.desktop.service.GitHubOAuthFlow;
import com.smartengineering.desktop.service.GoogleOAuthFlow;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;

public class LoginView {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$",
            Pattern.CASE_INSENSITIVE
    );
    private static final int PASSWORD_RESET_LOGIN = 0;
    private static final int PASSWORD_RESET_EMAIL = 1;
    private static final int PASSWORD_RESET_CODE = 2;

    private final AuthenticationApiService authService;
    private final GoogleOAuthFlow googleOAuthFlow = new GoogleOAuthFlow();
    private final GitHubOAuthFlow gitHubOAuthFlow = new GitHubOAuthFlow();
    private final Consumer<AuthSession> onAuthenticated;
    private final Runnable onOAuthCallback;
    private final HBox root = new HBox();
    private final VBox brandPanel = new VBox(22);
    private final VBox loginCard = new VBox();
    private final ScrollPane scrollPane = new ScrollPane();
    private final TextField nameField = new TextField();
    private final TextField emailField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final TextField visiblePasswordField = new TextField();
    private final PasswordField confirmPasswordField = new PasswordField();
    private final TextField resetEmailField = new TextField();
    private final TextField resetCodeField = new TextField();
    private final PasswordField resetNewPasswordField = new PasswordField();
    private final PasswordField resetConfirmPasswordField =
            new PasswordField();
    private final VBox nameGroup = new VBox(7);
    private final VBox emailGroup = new VBox(7);
    private final VBox passwordGroup = new VBox(7);
    private final VBox confirmPasswordGroup = new VBox(7);
    private final VBox resetEmailGroup = new VBox(7);
    private final VBox resetCodeGroup = new VBox(7);
    private final VBox resetNewPasswordGroup = new VBox(7);
    private final VBox resetConfirmPasswordGroup = new VBox(7);
    private final VBox resetEmailStep = new VBox();
    private final VBox resetCodeStep = new VBox();
    private final VBox passwordResetPanel = new VBox();
    private final Button submitButton = new Button();
    private final Button modeButton = new Button();
    private final Button emailButton = new Button("Continue with Email");
    private final Button googleButton = new Button("Continue with Google");
    private final Button githubButton = new Button("Continue with GitHub");
    private final Button forgotPasswordButton =
            new Button("Forgot Password?");
    private final Button sendResetCodeButton = new Button("Send code");
    private final Button resetPasswordButton =
            new Button("Reset password");
    private final Button resetBackButton = new Button("Back to login");
    private final Button passwordVisibilityButton = new Button("◉");
    private final Label headingLabel = new Label();
    private final Label subtitleLabel = new Label();
    private final Label statusLabel = new Label();
    private final Button retryButton = new Button("Retry");
    private final VBox socialActions = new VBox();
    private final HBox socialDivider = new HBox();
    private final HBox forgotPasswordRow = new HBox();
    private HBox modeRow;
    private boolean registrationMode;
    private boolean requestInProgress;
    private int passwordResetStep = PASSWORD_RESET_LOGIN;

    public LoginView(
            AuthenticationApiService authService,
            Consumer<AuthSession> onAuthenticated,
            Runnable onOAuthCallback) {
        this.authService = authService;
        this.onAuthenticated = onAuthenticated;
        this.onOAuthCallback = onOAuthCallback;
        buildView();
        renderMode();
    }

    public Parent getView() {
        return root;
    }

    private void buildView() {
        root.getStyleClass().add("login-root");
        root.setFillHeight(true);

        buildBrandPanel();
        buildLoginPanel();
        root.getChildren().addAll(brandPanel, createRightPanel());
        HBox.setHgrow(root.getChildren().get(1), Priority.ALWAYS);

        root.widthProperty().addListener((observable, oldWidth, newWidth) -> {
            boolean showBranding = newWidth.doubleValue() >= 960;
            brandPanel.setVisible(showBranding);
            brandPanel.setManaged(showBranding);
        });
    }

    private void buildBrandPanel() {
        brandPanel.getStyleClass().add("login-brand-panel");
        brandPanel.setMinWidth(360);
        brandPanel.setPrefWidth(500);

        HBox brandMark = new HBox(14);
        brandMark.setAlignment(Pos.CENTER_LEFT);
        StackPane iconTile = new StackPane(createGraduationMark());
        iconTile.getStyleClass().add("login-brand-icon");
        Label brandName = new Label("SMART ENGINEERING");
        brandName.getStyleClass().add("login-brand-name");
        Label brandDescriptor = new Label("ROADMAP");
        brandDescriptor.getStyleClass().add("login-brand-descriptor");
        VBox brandCopy = new VBox(3, brandName, brandDescriptor);
        brandMark.getChildren().addAll(iconTile, brandCopy);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label titleLine = new Label("Smart Engineering");
        titleLine.getStyleClass().add("login-hero-title");
        Label roadmapLine = new Label("Roadmap");
        roadmapLine.getStyleClass().addAll(
                "login-hero-title",
                "login-hero-highlight"
        );
        VBox title = new VBox(0, titleLine, roadmapLine);

        Label tagline = new Label("Plan • Learn • Achieve");
        tagline.getStyleClass().add("login-tagline");

        Label description = new Label(
                "Build your future in engineering, one milestone at a time."
        );
        description.getStyleClass().add("login-brand-description");
        description.setWrapText(true);
        description.setMaxWidth(390);

        VBox introduction = new VBox(14, title, tagline, description);
        PaneWithArtwork artwork = new PaneWithArtwork();

        Label footer = new Label("YOUR JOURNEY. YOUR FUTURE.");
        footer.getStyleClass().add("login-brand-footer");

        brandPanel.getChildren().addAll(
                brandMark,
                spacer,
                introduction,
                artwork,
                footer
        );
        VBox.setVgrow(artwork, Priority.ALWAYS);
    }

    private Canvas createGraduationMark() {
        Canvas canvas = new Canvas(44, 44);
        GraphicsContext graphics = canvas.getGraphicsContext2D();
        graphics.setFill(Color.WHITE);
        graphics.fillPolygon(
                new double[]{4, 22, 40, 22},
                new double[]{15, 7, 15, 23},
                4
        );
        graphics.setStroke(Color.WHITE);
        graphics.setLineWidth(2.5);
        graphics.strokeLine(11, 20, 11, 29);
        graphics.strokeLine(11, 29, 22, 34);
        graphics.strokeLine(22, 34, 33, 29);
        graphics.strokeLine(33, 20, 33, 29);
        graphics.strokeLine(22, 15, 22, 25);
        graphics.strokeLine(9, 38, 35, 38);
        graphics.strokeLine(9, 38, 13, 35);
        graphics.strokeLine(35, 38, 31, 35);
        return canvas;
    }

    private StackPane createRightPanel() {
        VBox rightPanel = new VBox();
        rightPanel.getStyleClass().add("login-right-panel");
        rightPanel.setMinWidth(0);

        scrollPane.getStyleClass().add("login-scroll");
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setContent(loginCard);
        scrollPane.setMaxWidth(480);
        scrollPane.setMinWidth(0);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        rightPanel.getChildren().add(scrollPane);
        StackPane wrapper = new StackPane(rightPanel);
        wrapper.getStyleClass().add("login-right-wrapper");
        HBox.setHgrow(wrapper, Priority.ALWAYS);
        return wrapper;
    }

    private void buildLoginPanel() {
        loginCard.getStyleClass().add("login-card");

        Pane avatar = createUserAvatar();
        headingLabel.getStyleClass().add("login-heading");
        subtitleLabel.getStyleClass().add("login-subtitle");
        subtitleLabel.setWrapText(true);

        VBox header = new VBox(8, avatar, headingLabel, subtitleLabel);
        header.setAlignment(Pos.CENTER);

        emailButton.getStyleClass().add("login-social-button");
        emailButton.setGraphic(createSocialIcon(
                "email-envelope.png",
                "Email envelope"
        ));
        emailButton.setOnAction(event -> focusEmailAddressAfterLayout());

        googleButton.getStyleClass().add("login-social-button");
        googleButton.setGraphic(createSocialIcon(
                "google-g-logo.png",
                "Google"
        ));
        googleButton.setOnAction(event -> signInWithGoogle());

        githubButton.getStyleClass().add("login-social-button");
        githubButton.setGraphic(createSocialIcon(
                "github-mark.png",
                "GitHub Octocat"
        ));
        githubButton.setOnAction(event -> signInWithGitHub());

        socialActions.getChildren().addAll(
                emailButton,
                googleButton,
                githubButton
        );
        socialActions.getStyleClass().add("login-social-actions");
        socialActions.setFillWidth(true);
        createSocialDivider();

        nameField.setPromptText("Enter your full name");
        emailField.setPromptText("Enter your email address");
        passwordField.setPromptText("Enter your password");
        visiblePasswordField.setPromptText("Enter your password");
        confirmPasswordField.setPromptText("Re-enter your password");
        configureInput(nameField);
        configureInput(emailField);
        configureInput(passwordField);
        configureInput(visiblePasswordField);
        configureInput(confirmPasswordField);
        visiblePasswordField.textProperty().bindBidirectional(
                passwordField.textProperty()
        );

        nameGroup.getChildren().addAll(
                fieldLabel("Full Name"),
                createInputRow("♙", nameField, "login-person-icon")
        );
        nameGroup.setVisible(false);
        nameGroup.setManaged(false);

        emailGroup.getChildren().addAll(
                fieldLabel("Email Address"),
                createInputRow("✉", emailField, "login-email-icon")
        );

        StackPane passwordInput = createPasswordInput();
        passwordGroup.getChildren().addAll(
                fieldLabel("Password"),
                passwordInput
        );

        confirmPasswordGroup.getChildren().addAll(
                fieldLabel("Confirm Password"),
                createInputRow("▣", confirmPasswordField, "login-lock-icon")
        );
        confirmPasswordGroup.setVisible(false);
        confirmPasswordGroup.setManaged(false);

        forgotPasswordRow.setAlignment(Pos.CENTER_RIGHT);
        Region forgotSpacer = new Region();
        HBox.setHgrow(forgotSpacer, Priority.ALWAYS);
        forgotPasswordButton.getStyleClass().add("login-link-button");
        forgotPasswordButton.setOnAction(event -> beginPasswordReset());
        forgotPasswordRow.getChildren().addAll(forgotSpacer, forgotPasswordButton);

        resetEmailField.setPromptText("Enter your email address");
        resetCodeField.setPromptText("6-digit reset code");
        resetNewPasswordField.setPromptText("Enter a new password");
        resetConfirmPasswordField.setPromptText("Confirm your new password");
        configureInput(resetEmailField);
        configureInput(resetCodeField);
        configureInput(resetNewPasswordField);
        configureInput(resetConfirmPasswordField);
        resetEmailGroup.getChildren().addAll(
                fieldLabel("Email Address"),
                createInputRow("✉", resetEmailField, "login-email-icon")
        );
        resetCodeGroup.getChildren().addAll(
                fieldLabel("Reset Code"),
                createInputRow("⌗", resetCodeField, "login-lock-icon")
        );
        resetNewPasswordGroup.getChildren().addAll(
                fieldLabel("New Password"),
                createInputRow(
                        "▣",
                        resetNewPasswordField,
                        "login-lock-icon")
        );
        resetConfirmPasswordGroup.getChildren().addAll(
                fieldLabel("Confirm Password"),
                createInputRow(
                        "▣",
                        resetConfirmPasswordField,
                        "login-lock-icon")
        );

        Label sendCodeHint = new Label(
                "We'll email a reset code if the account is registered.");
        sendCodeHint.getStyleClass().add("login-reset-hint");
        sendResetCodeButton.getStyleClass().add("login-submit-button");
        sendResetCodeButton.setMaxWidth(Double.MAX_VALUE);
        sendResetCodeButton.setOnAction(event -> sendPasswordResetCode());
        resetEmailStep.getStyleClass().add("login-reset-step");
        resetEmailStep.getChildren().addAll(
                sendCodeHint,
                resetEmailGroup,
                sendResetCodeButton);

        Label resetCodeHint = new Label(
                "Enter the 6-digit code and choose a new password.");
        resetCodeHint.getStyleClass().add("login-reset-hint");
        resetPasswordButton.getStyleClass().add("login-submit-button");
        resetPasswordButton.setMaxWidth(Double.MAX_VALUE);
        resetPasswordButton.setOnAction(event -> submitPasswordReset());
        resetCodeStep.getStyleClass().add("login-reset-step");
        resetCodeStep.getChildren().addAll(
                resetCodeHint,
                resetCodeGroup,
                resetNewPasswordGroup,
                resetConfirmPasswordGroup,
                resetPasswordButton);

        resetBackButton.getStyleClass().add("login-link-button");
        resetBackButton.setOnAction(event -> returnToLogin());
        passwordResetPanel.getStyleClass().add("login-reset-panel");
        passwordResetPanel.getChildren().addAll(
                resetEmailStep,
                resetCodeStep,
                resetBackButton);

        submitButton.getStyleClass().add("login-submit-button");
        submitButton.setMaxWidth(Double.MAX_VALUE);
        submitButton.setOnAction(event -> submit());

        statusLabel.getStyleClass().add("login-status");
        statusLabel.setWrapText(true);
        statusLabel.setManaged(false);
        retryButton.getStyleClass().add("login-link-button");
        retryButton.setOnAction(event -> submit());
        retryButton.setVisible(false);
        retryButton.setManaged(false);

        Label modePrompt = new Label();
        modePrompt.getStyleClass().add("login-mode-prompt");
        modeButton.getStyleClass().add("login-link-button");
        modeButton.setOnAction(event -> toggleMode());
        modeRow = new HBox(4, modePrompt, modeButton);
        modeRow.setAlignment(Pos.CENTER);
        modeRow.setUserData(modePrompt);

        HBox statusRow = new HBox(8, statusLabel, retryButton);
        statusRow.setAlignment(Pos.CENTER);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        loginCard.getChildren().addAll(
                header,
                socialActions,
                socialDivider,
                nameGroup,
                emailGroup,
                passwordGroup,
                confirmPasswordGroup,
                forgotPasswordRow,
                submitButton,
                statusRow,
                modeRow,
                passwordResetPanel
        );
    }

    private void createSocialDivider() {
        socialDivider.getStyleClass().add("login-social-divider");
        Region leftLine = new Region();
        Region rightLine = new Region();
        leftLine.getStyleClass().add("login-divider-line");
        rightLine.getStyleClass().add("login-divider-line");
        HBox.setHgrow(leftLine, Priority.ALWAYS);
        HBox.setHgrow(rightLine, Priority.ALWAYS);

        Label dividerText = new Label("OR");
        dividerText.getStyleClass().add("login-divider-text");
        socialDivider.setAlignment(Pos.CENTER);
        socialDivider.getChildren().addAll(leftLine, dividerText, rightLine);
    }

    private Pane createUserAvatar() {
        Circle background = new Circle(34);
        background.setCenterX(34);
        background.setCenterY(34);
        background.getStyleClass().add("login-avatar-circle");
        Circle head = new Circle(7);
        head.setCenterX(34);
        head.setCenterY(26);
        head.getStyleClass().add("login-avatar-symbol");
        Arc shoulders = new Arc(34, 59, 18, 15, 0, 180);
        shoulders.setType(ArcType.ROUND);
        shoulders.getStyleClass().add("login-avatar-symbol");
        Pane avatar = new Pane(background, head, shoulders);
        avatar.getStyleClass().add("login-avatar");
        avatar.setMinSize(68, 68);
        avatar.setPrefSize(68, 68);
        avatar.setMaxSize(68, 68);
        return avatar;
    }

    private ImageView createSocialIcon(String fileName, String description) {
        var iconUrl = Objects.requireNonNull(
                getClass().getResource("/icons/" + fileName),
                "Login icon is missing: " + fileName
        );
        Image image = new Image(iconUrl.toExternalForm());
        if (image.isError()) {
            throw new IllegalStateException(
                    "Could not load login icon: " + fileName,
                    image.getException()
            );
        }
        ImageView icon = new ImageView(image);
        icon.setFitWidth(22);
        icon.setFitHeight(22);
        icon.setPreserveRatio(true);
        icon.setSmooth(true);
        icon.setAccessibleText(description);
        icon.getStyleClass().add("login-social-icon");
        return icon;
    }

    private Label fieldLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("login-field-label");
        return label;
    }

    private HBox createInputRow(
            String icon,
            TextField field,
            String iconStyleClass) {
        Label iconLabel = new Label(icon);
        iconLabel.getStyleClass().addAll("login-field-icon", iconStyleClass);
        HBox row = new HBox(12, iconLabel, field);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("login-input-row");
        HBox.setHgrow(field, Priority.ALWAYS);
        return row;
    }

    private StackPane createPasswordInput() {
        Pane lock = createLockIcon();

        HBox passwordRow = new HBox(12);
        passwordRow.setAlignment(Pos.CENTER_LEFT);
        passwordRow.getStyleClass().add("login-input-row");
        passwordRow.getChildren().addAll(
                lock,
                passwordField,
                visiblePasswordField,
                passwordVisibilityButton
        );
        HBox.setHgrow(passwordField, Priority.ALWAYS);
        HBox.setHgrow(visiblePasswordField, Priority.ALWAYS);

        passwordField.setVisible(true);
        passwordField.setManaged(true);
        visiblePasswordField.setVisible(false);
        visiblePasswordField.setManaged(false);
        passwordVisibilityButton.getStyleClass().add(
                "login-visibility-button"
        );
        passwordVisibilityButton.setAccessibleText("Show password");
        passwordVisibilityButton.setOnAction(event -> togglePasswordVisibility());

        StackPane wrapper = new StackPane(passwordRow);
        wrapper.getStyleClass().add("login-password-wrapper");
        return wrapper;
    }

    private Pane createLockIcon() {
        Arc shackle = new Arc(10, 7, 5, 6, 0, 180);
        shackle.setType(ArcType.OPEN);
        shackle.setFill(Color.TRANSPARENT);
        shackle.setStroke(Color.web("#7B8DA8"));
        shackle.setStrokeWidth(1.7);
        Rectangle body = new Rectangle(4, 8, 12, 10);
        body.setArcWidth(2);
        body.setArcHeight(2);
        body.setFill(Color.web("#7B8DA8"));
        Circle keyhole = new Circle(10, 12, 1.1, Color.WHITE);
        Pane lock = new Pane(shackle, body, keyhole);
        lock.setMinSize(20, 20);
        lock.setPrefSize(20, 20);
        lock.setMaxSize(20, 20);
        return lock;
    }

    private void configureInput(TextField field) {
        field.getStyleClass().add("login-input");
        field.setMaxWidth(Double.MAX_VALUE);
        field.setPrefHeight(44);
    }

    private void focusEmailAddress() {
        focusInput(emailField);
    }

    private void focusInput(TextField field) {
        Bounds emailBounds = loginCard.sceneToLocal(
                field.localToScene(field.getBoundsInLocal()));
        double viewportHeight = scrollPane.getViewportBounds().getHeight();
        double maximumScroll =
                loginCard.getBoundsInLocal().getHeight() - viewportHeight;
        if (maximumScroll > 0) {
            double currentScroll = scrollPane.getVvalue() * maximumScroll;
            if (emailBounds.getMinY() < currentScroll
                    || emailBounds.getMaxY() > currentScroll + viewportHeight) {
                double targetScroll = Math.max(0, emailBounds.getMinY() - 60);
                scrollPane.setVvalue(
                        Math.min(1, targetScroll / maximumScroll));
            }
        }
        field.requestFocus();
    }

    private void renderMode() {
        boolean passwordReset = passwordResetStep != PASSWORD_RESET_LOGIN;
        boolean loginForm = !passwordReset;
        boolean emailLogin = loginForm && !registrationMode;

        if (passwordReset) {
            headingLabel.setText("Reset your password");
            subtitleLabel.setText(passwordResetStep == PASSWORD_RESET_EMAIL
                    ? "We'll help you get back into your account."
                    : "Enter your reset code and new password.");
        } else {
            headingLabel.setText(
                    registrationMode ? "Create Your Account" : "Welcome Back!"
            );
            subtitleLabel.setText(registrationMode
                    ? "Start planning your engineering learning journey"
                    : "Sign in to continue your learning journey");
        }

        nameGroup.setVisible(loginForm && registrationMode);
        nameGroup.setManaged(loginForm && registrationMode);
        emailGroup.setVisible(loginForm);
        emailGroup.setManaged(loginForm);
        passwordGroup.setVisible(loginForm);
        passwordGroup.setManaged(loginForm);
        confirmPasswordGroup.setVisible(loginForm && registrationMode);
        confirmPasswordGroup.setManaged(loginForm && registrationMode);
        socialActions.setVisible(loginForm);
        socialActions.setManaged(loginForm);
        socialDivider.setVisible(loginForm);
        socialDivider.setManaged(loginForm);
        forgotPasswordRow.setVisible(emailLogin);
        forgotPasswordRow.setManaged(emailLogin);
        submitButton.setVisible(loginForm);
        submitButton.setManaged(loginForm);
        submitButton.setText(registrationMode ? "Create Account" : "Login");

        modeRow.setVisible(loginForm);
        modeRow.setManaged(loginForm);
        Label modePrompt = (Label) modeRow.getUserData();
        modePrompt.setText(registrationMode
                ? "Already have an account?"
                : "New student?");
        modeButton.setText(registrationMode ? "Sign in" : "Create an account");

        passwordResetPanel.setVisible(passwordReset);
        passwordResetPanel.setManaged(passwordReset);
        boolean enterEmail = passwordResetStep == PASSWORD_RESET_EMAIL;
        boolean enterCode = passwordResetStep == PASSWORD_RESET_CODE;
        resetEmailStep.setVisible(enterEmail);
        resetEmailStep.setManaged(enterEmail);
        resetCodeStep.setVisible(enterCode);
        resetCodeStep.setManaged(enterCode);
        clearStatus();
    }

    private void focusEmailAddressAfterLayout() {
        Platform.runLater(() -> {
            loginCard.applyCss();
            loginCard.layout();
            scrollPane.layout();
            focusEmailAddress();
        });
    }

    private void beginPasswordReset() {
        if (requestInProgress) {
            return;
        }
        passwordResetStep = PASSWORD_RESET_EMAIL;
        resetEmailField.setText(emailField.getText().trim());
        resetCodeField.clear();
        resetNewPasswordField.clear();
        resetConfirmPasswordField.clear();
        renderMode();
        Platform.runLater(() -> {
            loginCard.applyCss();
            loginCard.layout();
            scrollPane.layout();
            focusInput(resetEmailField);
        });
    }

    private void returnToLogin() {
        if (requestInProgress) {
            return;
        }
        passwordResetStep = PASSWORD_RESET_LOGIN;
        registrationMode = false;
        emailField.setText(resetEmailField.getText().trim());
        passwordField.clear();
        confirmPasswordField.clear();
        resetCodeField.clear();
        resetNewPasswordField.clear();
        resetConfirmPasswordField.clear();
        renderMode();
        scrollPane.setVvalue(0);
        focusEmailAddressAfterLayout();
    }

    private void sendPasswordResetCode() {
        if (requestInProgress) {
            return;
        }
        String email = resetEmailField.getText().trim();
        String validationMessage = validateEmailAddress(email);
        if (validationMessage != null) {
            showStatus(validationMessage, "login-status-error");
            return;
        }

        requestInProgress = true;
        setActionsDisabled(true);
        sendResetCodeButton.setText("Sending code...");
        showStatus("Sending a reset code...", "login-status-loading");
        authService.requestPasswordReset(email)
                .whenComplete((message, error) -> Platform.runLater(() -> {
                    requestInProgress = false;
                    setActionsDisabled(false);
                    sendResetCodeButton.setText("Send code");
                    if (error != null) {
                        showStatus(
                                userMessage(error),
                                "login-status-error");
                        return;
                    }
                    passwordResetStep = PASSWORD_RESET_CODE;
                    renderMode();
                    showStatus(message, "login-status-info");
                    Platform.runLater(() -> {
                        loginCard.applyCss();
                        loginCard.layout();
                        scrollPane.layout();
                        focusInput(resetCodeField);
                    });
                }));
    }

    private void submitPasswordReset() {
        if (requestInProgress) {
            return;
        }
        String code = resetCodeField.getText().trim();
        String newPassword = resetNewPasswordField.getText();
        String confirmPassword = resetConfirmPasswordField.getText();
        String validationMessage = validatePasswordReset(
                code,
                newPassword,
                confirmPassword);
        if (validationMessage != null) {
            showStatus(validationMessage, "login-status-error");
            return;
        }

        requestInProgress = true;
        setActionsDisabled(true);
        resetPasswordButton.setText("Resetting password...");
        showStatus("Updating your password...", "login-status-loading");
        authService.resetPassword(
                        resetEmailField.getText().trim(),
                        code,
                        newPassword)
                .whenComplete((message, error) -> Platform.runLater(() -> {
                    requestInProgress = false;
                    setActionsDisabled(false);
                    resetPasswordButton.setText("Reset password");
                    if (error != null) {
                        showStatus(
                                userMessage(error),
                                "login-status-error");
                        return;
                    }
                    passwordResetStep = PASSWORD_RESET_LOGIN;
                    registrationMode = false;
                    emailField.setText(resetEmailField.getText().trim());
                    passwordField.clear();
                    confirmPasswordField.clear();
                    resetCodeField.clear();
                    resetNewPasswordField.clear();
                    resetConfirmPasswordField.clear();
                    renderMode();
                    scrollPane.setVvalue(0);
                    showStatus(message, "login-status-info");
                    focusEmailAddressAfterLayout();
                }));
    }

    private static String validateEmailAddress(String email) {
        if (email == null || email.isBlank()) {
            return "Enter your email address.";
        }
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            return "Enter a valid email address.";
        }
        return null;
    }

    private static String validatePasswordReset(
            String code,
            String newPassword,
            String confirmPassword) {
        if (code == null || code.isBlank()) {
            return "Enter the 6-digit reset code.";
        }
        if (!code.matches("\\d{6}")) {
            return "Enter a valid 6-digit reset code.";
        }
        if (newPassword == null || newPassword.isBlank()) {
            return "Enter a new password.";
        }
        if (newPassword.length() < 8) {
            return "New password must be at least 8 characters.";
        }
        if (newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            return "New password must not exceed 72 UTF-8 bytes.";
        }
        if (confirmPassword == null || confirmPassword.isBlank()) {
            return "Confirm your new password.";
        }
        if (!newPassword.equals(confirmPassword)) {
            return "The new passwords do not match.";
        }
        return null;
    }

    private void toggleMode() {
        if (requestInProgress) {
            return;
        }
        registrationMode = !registrationMode;
        passwordField.clear();
        confirmPasswordField.clear();
        nameField.clear();
        togglePasswordVisibility(false);
        renderMode();
    }

    private void togglePasswordVisibility() {
        togglePasswordVisibility(!visiblePasswordField.isVisible());
    }

    private void togglePasswordVisibility(boolean showPassword) {
        passwordField.setVisible(!showPassword);
        passwordField.setManaged(!showPassword);
        visiblePasswordField.setVisible(showPassword);
        visiblePasswordField.setManaged(showPassword);
        passwordVisibilityButton.setAccessibleText(
                showPassword ? "Hide password" : "Show password"
        );
        passwordVisibilityButton.setText(showPassword ? "◌" : "◉");
        (showPassword ? visiblePasswordField : passwordField).requestFocus();
    }

    private void submit() {
        if (requestInProgress) {
            return;
        }

        String email = emailField.getText().trim();
        String password = passwordField.getText();
        String validationMessage = validateCredentials(email, password);
        if (validationMessage != null) {
            showStatus(validationMessage, "login-status-error");
            return;
        }

        if (registrationMode) {
            String name = nameField.getText().trim();
            if (name.isBlank()) {
                showStatus("Enter your full name.", "login-status-error");
                return;
            }
            if (!password.equals(confirmPasswordField.getText())) {
                showStatus("The passwords do not match.", "login-status-error");
                return;
            }
            if (password.length() < 8) {
                showStatus(
                        "Use a password with at least 8 characters.",
                        "login-status-error"
                );
                return;
            }
        }

        requestInProgress = true;
        setActionsDisabled(true);
        submitButton.setText(registrationMode ? "Creating account..." : "Signing in...");
        showStatus(
                registrationMode
                        ? "Creating your account..."
                        : "Signing in securely...",
                "login-status-loading"
        );

        CompletableFuture<AuthSession> request = registrationMode
                ? authService.register(nameField.getText().trim(), email, password)
                : authService.login(email, password);
        request.whenComplete((session, error) -> Platform.runLater(() -> {
            requestInProgress = false;
            setActionsDisabled(false);
            submitButton.setText(
                    registrationMode ? "Create Account" : "Login"
            );
            if (error != null) {
                showStatus(userMessage(error), "login-status-error");
                if (isBackendUnavailable(error)) {
                    retryButton.setVisible(true);
                    retryButton.setManaged(true);
                }
                return;
            }
            clearStatus();
            onAuthenticated.accept(session);
        }));
    }

    private void signInWithGoogle() {
        if (requestInProgress) {
            return;
        }
        requestInProgress = true;
        setActionsDisabled(true);
        showStatus("Opening Google sign-in...", "login-status-loading");
        googleOAuthFlow.authenticate(authService, onOAuthCallback)
                .whenComplete((session, error) -> Platform.runLater(() -> {
                    requestInProgress = false;
                    setActionsDisabled(false);
                    if (error != null) {
                        showStatus(
                                providerFailure("Google", error),
                                "login-status-error");
                        return;
                    }
                    clearStatus();
                    onAuthenticated.accept(session);
                }));
    }

    private void signInWithGitHub() {
        if (requestInProgress) {
            return;
        }
        requestInProgress = true;
        setActionsDisabled(true);
        showStatus("Opening GitHub sign-in...", "login-status-loading");
        gitHubOAuthFlow.authenticate(authService, onOAuthCallback)
                .whenComplete((session, error) -> Platform.runLater(() -> {
                    requestInProgress = false;
                    setActionsDisabled(false);
                    if (error != null) {
                        showStatus(
                                providerFailure("GitHub", error),
                                "login-status-error");
                        return;
                    }
                    clearStatus();
                    onAuthenticated.accept(session);
                }));
    }

    static String validateCredentials(String email, String password) {
        if (email == null || email.isBlank()) {
            return "Enter your email address.";
        }
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            return "Enter a valid email address.";
        }
        if (password == null || password.isBlank()) {
            return "Enter your password.";
        }
        return null;
    }

    private void setActionsDisabled(boolean disabled) {
        submitButton.setDisable(disabled);
        modeButton.setDisable(disabled);
        emailButton.setDisable(disabled);
        googleButton.setDisable(disabled);
        githubButton.setDisable(disabled);
        forgotPasswordButton.setDisable(disabled);
        sendResetCodeButton.setDisable(disabled);
        resetPasswordButton.setDisable(disabled);
        resetBackButton.setDisable(disabled);
        passwordVisibilityButton.setDisable(disabled);
    }

    static String userMessage(Throwable error) {
        Throwable cause = error;
        while (cause != null) {
            if (cause instanceof
                    AuthenticationApiService.BackendUnavailableException) {
                return cause.getMessage();
            }
            if (cause instanceof
                    GoogleOAuthFlow.GoogleSignInCancelledException) {
                return "Google sign-in was cancelled.";
            }
            if (cause instanceof
                    GitHubOAuthFlow.GitHubSignInCancelledException) {
                return "GitHub sign-in was cancelled.";
            }
            if (cause instanceof TimeoutException
                    || cause instanceof java.net.http.HttpTimeoutException) {
                return "Authentication timed out. Check the backend connection and try again.";
            }
            if (cause instanceof java.net.ConnectException
                    || cause instanceof java.net.UnknownHostException) {
                return "Could not connect to Pathfinder's authentication backend. Confirm it is running and try again.";
            }
            Throwable next = cause.getCause();
            if (next == null || next == cause) {
                break;
            }
            cause = next;
        }
        String message = cause == null ? null : cause.getMessage();
        if (message != null
                && (message.contains("Email or password is incorrect.")
                || message.contains("created with Google or GitHub")
                || message.contains("account with this email")
                || message.contains("email is already registered")
                || message.contains("Password must")
                || message.startsWith(
                        "Authentication could not be completed due to a server error.")
                || message.contains("Google sign-in")
                || message.contains("Google ")
                || message.contains("GitHub")
                || message.startsWith(
                        "The authentication response was invalid.")
                || message.startsWith("Authentication failed (HTTP "))) {
            return message;
        }
        return "Could not reach the authentication service. Check the backend connection and try again.";
    }

    static boolean isBackendUnavailable(Throwable error) {
        Throwable cause = error;
        while (cause != null) {
            if (cause instanceof
                    AuthenticationApiService.BackendUnavailableException
                    || cause instanceof TimeoutException
                    || cause instanceof java.net.http.HttpTimeoutException
                    || cause instanceof java.net.ConnectException
                    || cause instanceof java.net.UnknownHostException) {
                return true;
            }
            Throwable next = cause.getCause();
            if (next == null || next == cause) {
                break;
            }
            cause = next;
        }
        return false;
    }

    static String providerFailure(String provider, Throwable error) {
        String message = userMessage(error);
        String prefix = provider + " sign-in";
        return message.startsWith(prefix)
                ? message
                : prefix + " failed: " + message;
    }

    private void showStatus(String message, String styleClass) {
        retryButton.setVisible(false);
        retryButton.setManaged(false);
        statusLabel.setText(message);
        statusLabel.getStyleClass().setAll("login-status", styleClass);
        statusLabel.setManaged(true);
    }

    private void clearStatus() {
        retryButton.setVisible(false);
        retryButton.setManaged(false);
        statusLabel.setText("");
        statusLabel.getStyleClass().setAll("login-status");
        statusLabel.setManaged(false);
    }

    private static final class PaneWithArtwork extends Pane {

        private PaneWithArtwork() {
            getStyleClass().add("login-illustration");
            setMinSize(360, 230);
            setPrefSize(460, 280);
            setMaxSize(Double.MAX_VALUE, 310);
            buildArtwork();
        }

        private void buildArtwork() {
            Path backWave = new Path(
                    new MoveTo(0, 205),
                    new javafx.scene.shape.QuadCurveTo(95, 162, 193, 205),
                    new javafx.scene.shape.QuadCurveTo(315, 258, 460, 182),
                    new LineTo(460, 280),
                    new LineTo(0, 280),
                    new ClosePath()
            );
            backWave.setFill(Color.rgb(38, 137, 207, 0.18));
            getChildren().add(backWave);

            Path frontWave = new Path(
                    new MoveTo(0, 231),
                    new javafx.scene.shape.QuadCurveTo(116, 188, 236, 232),
                    new javafx.scene.shape.QuadCurveTo(350, 272, 460, 214),
                    new LineTo(460, 280),
                    new LineTo(0, 280),
                    new ClosePath()
            );
            frontWave.setFill(Color.rgb(32, 190, 225, 0.17));
            getChildren().add(frontWave);

            addBuilding(26, 82, 58, 126, Color.rgb(11, 31, 66, 0.82));
            addBuilding(375, 54, 57, 153, Color.rgb(11, 31, 66, 0.78));
            addBuilding(332, 105, 38, 100, Color.rgb(16, 54, 96, 0.92));
            addBooks(65, 182);
            addLaptop();
            addCodeBadge(111, 58, "</>");
            addCodeBadge(340, 49, "{ }");
            addSpark(102, 119);
            addSpark(370, 127);
        }

        private void addBuilding(
                double x,
                double y,
                double width,
                double height,
                Color color) {
            Rectangle building = new Rectangle(x, y, width, height);
            building.setArcWidth(5);
            building.setArcHeight(5);
            building.setFill(color);
            building.setStroke(Color.rgb(89, 190, 237, 0.48));
            building.setStrokeWidth(1);
            getChildren().add(building);

            for (int row = 0; row < 4; row++) {
                for (int column = 0; column < 2; column++) {
                    Rectangle window = new Rectangle(
                            x + 12 + column * 22,
                            y + 15 + row * 24,
                            8,
                            10
                    );
                    window.setArcWidth(2);
                    window.setArcHeight(2);
                    window.setFill(Color.rgb(102, 218, 247, 0.78));
                    getChildren().add(window);
                }
            }
        }

        private void addBooks(double x, double y) {
            Rectangle bottomBook = new Rectangle(x, y + 31, 76, 17);
            bottomBook.setArcWidth(4);
            bottomBook.setArcHeight(4);
            bottomBook.setFill(Color.rgb(47, 127, 194));
            Rectangle middleBook = new Rectangle(x + 7, y + 13, 66, 17);
            middleBook.setArcWidth(4);
            middleBook.setArcHeight(4);
            middleBook.setFill(Color.rgb(34, 185, 206));
            Rectangle topBook = new Rectangle(x + 2, y - 5, 65, 17);
            topBook.setArcWidth(4);
            topBook.setArcHeight(4);
            topBook.setFill(Color.rgb(115, 177, 235));
            Rectangle pageLine = new Rectangle(x + 12, y + 1, 2, 6);
            pageLine.setFill(Color.rgb(222, 242, 255));
            getChildren().addAll(bottomBook, middleBook, topBook, pageLine);
        }

        private void addLaptop() {
            Rectangle screen = new Rectangle(133, 87, 195, 122);
            screen.setArcWidth(13);
            screen.setArcHeight(13);
            screen.setFill(Color.rgb(8, 24, 49));
            screen.setStroke(Color.rgb(91, 211, 243));
            screen.setStrokeWidth(2);

            Rectangle screenInner = new Rectangle(142, 96, 177, 104);
            screenInner.setArcWidth(5);
            screenInner.setArcHeight(5);
            screenInner.setFill(Color.rgb(12, 35, 66));

            Label code = new Label("01  <code />\n02  build(roadmap)\n03  achieve();");
            code.getStyleClass().add("login-illustration-code");
            code.setLayoutX(157);
            code.setLayoutY(116);

            Polygon base = new Polygon(
                    119.0, 210.0,
                    342.0, 210.0,
                    326.0, 221.0,
                    137.0, 221.0
            );
            base.setFill(Color.rgb(139, 205, 235));
            base.setStroke(Color.rgb(221, 247, 255, 0.84));
            base.setStrokeWidth(1);

            Rectangle trackpad = new Rectangle(218, 211, 32, 3);
            trackpad.setArcWidth(3);
            trackpad.setArcHeight(3);
            trackpad.setFill(Color.rgb(50, 106, 157));
            getChildren().addAll(screen, screenInner, code, base, trackpad);
        }

        private void addCodeBadge(double x, double y, String text) {
            Rectangle badge = new Rectangle(x, y, 46, 27);
            badge.setArcWidth(9);
            badge.setArcHeight(9);
            badge.setFill(Color.rgb(13, 43, 82, 0.95));
            badge.setStroke(Color.rgb(83, 207, 239, 0.8));
            Label symbol = new Label(text);
            symbol.getStyleClass().add("login-illustration-symbol");
            symbol.setLayoutX(x + 8);
            symbol.setLayoutY(y + 3);
            getChildren().addAll(badge, symbol);
        }

        private void addSpark(double x, double y) {
            Circle spark = new Circle(x, y, 3);
            spark.setFill(Color.rgb(119, 238, 255));
            Circle halo = new Circle(x, y, 8);
            halo.setFill(Color.rgb(88, 216, 245, 0.12));
            getChildren().addAll(halo, spark);
        }
    }
}
