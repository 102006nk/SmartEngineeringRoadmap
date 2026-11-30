package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.service.DashboardApiService;
import com.smartengineering.desktop.service.DashboardApiService.ProgressSummary;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class MyProgressView {

    private final DashboardApiService apiClient;
    private final long userId;

    public MyProgressView(DashboardApiService apiClient, long userId) {
        this.apiClient = apiClient;
        this.userId = userId;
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

        ProgressCard roadmap = createProgressCard("Roadmap progress");
        ProgressCard tasks = createProgressCard("Study task progress");
        ProgressCard resources = createProgressCard("Resource progress");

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

        loadProgress(
                apiClient.getRoadmapProgress(userId),
                roadmap
        );
        loadProgress(
                apiClient.getTaskProgress(userId),
                tasks
        );
        loadProgress(
                apiClient.getResourceProgress(userId),
                resources
        );

        return content;
    }

    private ProgressCard createProgressCard(String title) {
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

        container.getChildren().addAll(titleLabel, percentage, counts);
        return new ProgressCard(container, percentage, counts);
    }

    private void loadProgress(
            java.util.concurrent.CompletableFuture<ProgressSummary> request,
            ProgressCard card) {

        request.thenAccept(summary -> Platform.runLater(() -> {
            card.percentage.setText(
                    String.format("%.1f%%", summary.completionPercentage())
            );
            card.counts.setText(
                    summary.completedItems() + " completed · " +
                            summary.pendingItems() + " pending · " +
                            summary.totalItems() + " total"
            );
        })).exceptionally(error -> {
            Platform.runLater(() -> {
                card.percentage.setText("Unavailable");
                card.counts.setText(
                        "Progress data could not be loaded. Check the backend."
                );
            });
            error.printStackTrace();
            return null;
        });
    }

    private static final class ProgressCard {
        private final VBox container;
        private final Label percentage;
        private final Label counts;

        private ProgressCard(
                VBox container,
                Label percentage,
                Label counts) {
            this.container = container;
            this.percentage = percentage;
            this.counts = counts;
        }
    }
}
