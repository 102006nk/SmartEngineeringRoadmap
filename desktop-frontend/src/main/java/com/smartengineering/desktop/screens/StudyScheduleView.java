package com.smartengineering.desktop.screens;

import javafx.scene.Parent;

public class StudyScheduleView {

    public Parent getView() {
        return ModulePlaceholderView.create(
                "Study Schedule",
                "Organize study sessions and review your schedule.",
                "No study-schedule endpoint or schedule-specific model was " +
                        "found in the inspected backend."
        );
    }
}
