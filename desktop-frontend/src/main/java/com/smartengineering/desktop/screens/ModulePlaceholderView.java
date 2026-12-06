package com.smartengineering.desktop.screens;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

final class ModulePlaceholderView {

    private ModulePlaceholderView() {
    }

    static Parent create(
            String title,
            String description,
            String integrationNote) {

        VBox content = new VBox(20);
        content.setPadding(new Insets(35));
        content.setStyle("-fx-background-color: #F4F6FB;");

        Label heading = new Label(title);
        heading.setStyle(
                "-fx-font-size: 27px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        Label intro = new Label(description);
        intro.setWrapText(true);
        intro.setStyle(
                "-fx-font-size: 15px;" +
                "-fx-text-fill: #64748B;"
        );

        VBox placeholderCard = new VBox(12);
        placeholderCard.setPadding(new Insets(22));
        placeholderCard.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 12;"
        );

        Label placeholderHeading =
                new Label("UI PLACEHOLDER — NOT CONNECTED");
        placeholderHeading.setStyle(
                "-fx-font-size: 14px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #172554;"
        );

        Label placeholderMessage = new Label(
                "This module is a UI placeholder. No module-specific " +
                "backend functionality has been added."
        );
        placeholderMessage.setWrapText(true);
        placeholderMessage.setStyle(
                "-fx-font-size: 13px;" +
                "-fx-text-fill: #64748B;"
        );

        Label integrationNoteLabel = new Label(integrationNote);
        integrationNoteLabel.setWrapText(true);
        integrationNoteLabel.setStyle(
                "-fx-font-size: 12px;" +
                "-fx-text-fill: #94A3B8;"
        );

        placeholderCard.getChildren().addAll(
                placeholderHeading,
                placeholderMessage,
                integrationNoteLabel
        );
        content.getChildren().addAll(heading, intro, placeholderCard);
        return content;
    }
}
