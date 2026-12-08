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
        content.getStyleClass().addAll("screen-root", "page-content");

        Label heading = new Label(title);
        heading.getStyleClass().add("page-title");

        Label intro = new Label(description);
        intro.setWrapText(true);
        intro.getStyleClass().add("page-subtitle");

        VBox placeholderCard = new VBox(12);
        placeholderCard.setPadding(new Insets(22));
        placeholderCard.getStyleClass().add("surface-card");

        Label placeholderHeading =
                new Label("UI PLACEHOLDER — NOT CONNECTED");
        placeholderHeading.getStyleClass().add("section-title");

        Label placeholderMessage = new Label(
                "This module is a UI placeholder. No module-specific " +
                "backend functionality has been added."
        );
        placeholderMessage.setWrapText(true);
        placeholderMessage.getStyleClass().add("body-muted");

        Label integrationNoteLabel = new Label(integrationNote);
        integrationNoteLabel.setWrapText(true);
        integrationNoteLabel.getStyleClass().add("body-muted");

        placeholderCard.getChildren().addAll(
                placeholderHeading,
                placeholderMessage,
                integrationNoteLabel
        );
        content.getChildren().addAll(heading, intro, placeholderCard);
        return content;
    }
}
