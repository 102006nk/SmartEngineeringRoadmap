package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.service.DashboardApiService;
import com.smartengineering.desktop.service.DashboardApiService.ProgressSummary;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public class MyProgressView {

    private final DashboardApiService apiClient;

    public MyProgressView(DashboardApiService apiClient) {
        this.apiClient = Objects.requireNonNull(apiClient, "apiClient");
    }

    public Parent getView() {
        VBox content = new VBox(20);
        content.setPadding(new Insets(35));
        content.setStyle("-fx-background-color: #F4F6FB;");

        Label heading = new Label("My Progress");
        heading.setStyle(
                "-fx-font-size: 27px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        Label description = new Label(
                "Track your roadmap, study task, and learning resource progress."
        );
        description.setWrapText(true);
        description.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-text-fill: #64748B;"
        );

        GridPane progressCards = new GridPane();
        progressCards.setHgap(15);
        progressCards.setVgap(15);

        ProgressCard roadmap = createProgressCard(
                "Roadmap progress",
                apiClient::getRoadmapProgress
        );
        ProgressCard tasks = createProgressCard(
                "Study task progress",
                apiClient::getTaskProgress
        );
        ProgressCard resources = createProgressCard(
                "Resource progress",
                apiClient::getResourceProgress
        );

        progressCards.add(roadmap.container, 0, 0);
        progressCards.add(tasks.container, 1, 0);
        progressCards.add(resources.container, 2, 0);

        for (int columnIndex = 0; columnIndex < 3; columnIndex++) {
            javafx.scene.layout.ColumnConstraints column =
                    new javafx.scene.layout.ColumnConstraints();
            column.setPercentWidth(100.0 / 3);
            column.setHgrow(Priority.ALWAYS);
            progressCards.getColumnConstraints().add(column);
        }

        Label source = new Label(
                "Live data from the existing dashboard progress endpoints."
        );
        source.setWrapText(true);
        source.setStyle(
                "-fx-font-size: 12px;" +
                "-fx-text-fill: #64748B;"
        );

        content.getChildren().addAll(
                heading, description, progressCards, source
        );

        loadProgress(roadmap);
        loadProgress(tasks);
        loadProgress(resources);

        return content;
    }

    private ProgressCard createProgressCard(
            String title,
            Supplier<CompletableFuture<ProgressSummary>> request) {
        VBox container = new VBox(12);
        container.setPadding(new Insets(20));
        container.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 12;"
        );

        Label titleLabel = new Label(title);
        titleLabel.setWrapText(true);
        titleLabel.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-text-fill: #64748B;"
        );

        Label percentage = new Label("Loading...");
        percentage.setStyle(
                "-fx-font-size: 25px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        Label counts = new Label("Connecting to backend...");
        counts.setWrapText(true);
        counts.setStyle(
                "-fx-font-size: 12px;" +
                "-fx-text-fill: #64748B;"
        );

        ProgressIndicator loadingIndicator = new ProgressIndicator();
        loadingIndicator.setMaxSize(22, 22);

        Button retryButton = new Button("Retry");
        retryButton.setVisible(false);
        retryButton.setManaged(false);

        ProgressCard card = new ProgressCard(
                container,
                percentage,
                counts,
                loadingIndicator,
                retryButton,
                request
        );
        retryButton.setOnAction(event -> loadProgress(card));
        container.getChildren().addAll(
                titleLabel,
                percentage,
                counts,
                loadingIndicator,
                retryButton
        );
        return card;
    }

    private void loadProgress(ProgressCard card) {
        if (card.requestInProgress) {
            return;
        }

        card.requestInProgress = true;
        card.loadingIndicator.setVisible(true);
        card.loadingIndicator.setManaged(true);
        card.retryButton.setVisible(false);
        card.retryButton.setManaged(false);
        card.counts.setText("Loading progress...");

        CompletableFuture<ProgressSummary> request;
        try {
            request = Objects.requireNonNull(
                    card.request.get(),
                    "The progress request was not created."
            );
        } catch (RuntimeException error) {
            showProgressError(card, DashboardApiService.userMessage(error));
            return;
        }

        request.whenComplete((summary, error) -> Platform.runLater(() -> {
            card.requestInProgress = false;
            card.loadingIndicator.setVisible(false);
            card.loadingIndicator.setManaged(false);

            if (error != null) {
                showProgressError(
                        card,
                        DashboardApiService.userMessage(error)
                );
            } else if (summary == null) {
                showProgressError(
                        card,
                        "The server returned an invalid progress response."
                );
            } else {
                card.percentage.setText(
                        String.format(
                                "%.1f%%",
                                summary.completionPercentage()
                        )
                );
                card.counts.setText(summary.totalItems() == 0
                        ? "No progress data available yet."
                        : summary.completedItems() + " completed · " +
                                summary.pendingItems() + " pending · " +
                                summary.totalItems() + " total");
            }
        }));
    }

    private void showProgressError(ProgressCard card, String message) {
        card.requestInProgress = false;
        card.loadingIndicator.setVisible(false);
        card.loadingIndicator.setManaged(false);
        card.percentage.setText("Unavailable");
        card.counts.setText(message);
        card.retryButton.setDisable(false);
        card.retryButton.setVisible(true);
        card.retryButton.setManaged(true);
    }

    private static final class ProgressCard {
        private final VBox container;
        private final Label percentage;
        private final Label counts;
        private final ProgressIndicator loadingIndicator;
        private final Button retryButton;
        private final Supplier<CompletableFuture<ProgressSummary>> request;
        private boolean requestInProgress;

        private ProgressCard(
                VBox container,
                Label percentage,
                Label counts,
                ProgressIndicator loadingIndicator,
                Button retryButton,
                Supplier<CompletableFuture<ProgressSummary>> request) {
            this.container = container;
            this.percentage = percentage;
            this.counts = counts;
            this.loadingIndicator = loadingIndicator;
            this.retryButton = retryButton;
            this.request = request;
        }
    }
}
