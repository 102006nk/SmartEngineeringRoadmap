
package com.roadmap.ui.profile;

import com.roadmap.api.ReferenceApiClient;
import com.roadmap.api.ReferenceOption;
import com.roadmap.api.SkillOption;
import com.roadmap.api.StudentProfileApiClient;
import com.roadmap.api.StudentProfileDto;
import com.roadmap.api.StudentSkillDto;
import com.roadmap.ui.MainApp;
import com.roadmap.ui.career.CareerView;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

public class ProfileView {

    private final ReferenceApiClient referenceApiClient =
            new ReferenceApiClient();
    private final StudentProfileApiClient profileApiClient =
            new StudentProfileApiClient();

    private final VBox root = new VBox(12);

    private final ComboBox<ReferenceOption> branchCombo =
            new ComboBox<>();

    private final ComboBox<ReferenceOption> semesterCombo =
            new ComboBox<>();

    private final TextField interestsField =
            new TextField();

    private final TextField existingSkillsField =
            new TextField();

    private final TextField careerGoalField =
            new TextField();

    private final TextField studyHoursField =
            new TextField();

    private final ComboBox<SkillOption> skillCombo = new ComboBox<>();
    private final ComboBox<String> proficiencyCombo = new ComboBox<>();
    private final ComboBox<String> learningStatusCombo = new ComboBox<>();
    private final ListView<StudentSkillDto> studentSkillsList = new ListView<>();
    private final Label message = new Label();

    private StudentProfileDto existingProfile;

    public ProfileView() {
        buildUI();
        loadReferenceData();
        loadExistingProfile();
        loadStudentSkills();
    }

    private void buildUI() {

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(30));
        root.setStyle(
                "-fx-background-color: "
                + MainApp.BG + ";");

        VBox card = new VBox(16);
        card.setMaxWidth(650);
        card.setPadding(new Insets(30));

        MainApp.styleRegion(card);

        Label title = new Label(
                "Complete Your Profile");

        MainApp.styleTitle(title);

        Label subtitle = new Label(
                "Tell us about your academic journey.");

        MainApp.styleLabel(subtitle);

        branchCombo.setPromptText("Select Branch");
        semesterCombo.setPromptText("Select Semester");

        styleCombo(branchCombo);
        styleCombo(semesterCombo);

        interestsField.setPromptText(
                "Your interests (e.g. AI, Web Development)");

        existingSkillsField.setPromptText(
                "Existing skills (e.g. Java, SQL)");

        careerGoalField.setPromptText(
                "Career goal (e.g. Software Engineer)");

        studyHoursField.setPromptText(
                "Daily study hours");

        MainApp.styleField(interestsField);
        MainApp.styleField(existingSkillsField);
        MainApp.styleField(careerGoalField);
        MainApp.styleField(studyHoursField);

        Button saveButton =
                new Button("Save Profile");

        MainApp.styleButton(saveButton, true);

        Button careerButton =
                new Button("Explore Careers");

        MainApp.styleButton(careerButton, false);

        Button dashboardButton = new Button("Continue to Dashboard");
        MainApp.styleButton(dashboardButton, false);

        skillCombo.setPromptText("Add a skill you already know");
        proficiencyCombo.getItems().setAll("BEGINNER", "INTERMEDIATE", "ADVANCED");
        proficiencyCombo.setValue("BEGINNER");
        learningStatusCombo.getItems().setAll("NOT_STARTED", "LEARNING", "COMPLETED");
        learningStatusCombo.setValue("NOT_STARTED");
        styleCombo(skillCombo);
        styleCombo(proficiencyCombo);
        styleCombo(learningStatusCombo);
        studentSkillsList.setPrefHeight(130);
        studentSkillsList.setStyle(
                "-fx-background-color: #111C30;"
                + "-fx-control-inner-background: #111C30;"
                + "-fx-border-color: #25334A;"
                + "-fx-border-radius: 10;");

        Button addSkillButton = new Button("Add / Update Skill");
        MainApp.styleButton(addSkillButton, false);
        Button removeSkillButton = new Button("Remove Selected Skill");
        MainApp.styleButton(removeSkillButton, false);

        MainApp.styleMessage(message);

        saveButton.setOnAction(event ->
                saveProfile());

        careerButton.setOnAction(event -> {

            MainApp.setScene(
                    MainApp.createScene(
                            new CareerView().getView(),
                            1000, 750));
        });
        dashboardButton.setOnAction(event -> MainApp.showDashboard());
        addSkillButton.setOnAction(event -> saveStudentSkill());
        removeSkillButton.setOnAction(event -> removeStudentSkill());

        card.getChildren().addAll(
                title,
                subtitle,
                branchCombo,
                semesterCombo,
                interestsField,
                existingSkillsField,
                careerGoalField,
                studyHoursField,
                new Label("Skills you already know"),
                studentSkillsList,
                skillCombo,
                proficiencyCombo,
                learningStatusCombo,
                addSkillButton,
                removeSkillButton,
                saveButton,
                careerButton,
                dashboardButton,
                message
        );

        root.getChildren().add(card);
    }

    private void styleCombo(ComboBox<?> combo) {

        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setMinHeight(45);

        combo.setStyle(
                "-fx-background-color: #1E293B;"
                + "-fx-background-radius: 10;"
                + "-fx-border-color: #334155;"
                + "-fx-border-radius: 10;"
                + "-fx-text-fill: white;"
                + "-fx-padding: 5;");
    }

    private void loadExistingProfile() {

        try {

            existingProfile =
                    profileApiClient.getProfile();

            if (existingProfile == null) {

                message.setText(
                        "Create your profile.");

                return;
            }

            selectReference(branchCombo, existingProfile.branchId());
            selectReference(semesterCombo, existingProfile.semesterId());

            interestsField.setText(
                    existingProfile.interests());

            existingSkillsField.setText(
                    existingProfile.existingSkills());

            careerGoalField.setText(
                    existingProfile.careerGoal());

            studyHoursField.setText(
                    existingProfile.dailyStudyHours().toPlainString());

            message.setText(
                    "Existing profile loaded.");

        } catch (Exception e) {

            message.setText(
                    "Profile loading error: "
                    + e.getMessage());
        }
    }

    private void saveProfile() {

        try {

            ReferenceOption branch =
                    branchCombo.getValue();

            ReferenceOption semester =
                    semesterCombo.getValue();

            if (branch == null || semester == null) {

                message.setText(
                        "Select branch and semester.");

                return;
            }

            double hours = Double.parseDouble(
                    studyHoursField.getText().trim());

            existingProfile = profileApiClient.saveProfile(
                    branch.id(),
                    semester.id(),
                    interestsField.getText(),
                    existingSkillsField.getText(),
                    careerGoalField.getText(),
                    java.math.BigDecimal.valueOf(hours));
            message.setText("Profile saved successfully.");

        } catch (NumberFormatException e) {

            message.setText(
                    "Enter valid daily study hours.");

        } catch (Exception e) {

            message.setText(
                    "Error: " + e.getMessage());
        }
    }

    private void loadReferenceData() {
        try {
            branchCombo.getItems().setAll(referenceApiClient.getBranches());
            semesterCombo.getItems().setAll(referenceApiClient.getSemesters());
            skillCombo.getItems().setAll(referenceApiClient.getSkills());
        } catch (Exception e) {
            message.setText("Reference data could not be loaded: " + e.getMessage());
        }
    }

    private void loadStudentSkills() {
        try {
            studentSkillsList.getItems().setAll(profileApiClient.getStudentSkills());
        } catch (Exception e) {
            message.setText("Existing skills could not be loaded: " + e.getMessage());
        }
    }

    private void saveStudentSkill() {
        SkillOption skill = skillCombo.getValue();
        if (skill == null) {
            message.setText("Select a skill to add.");
            return;
        }
        try {
            profileApiClient.addOrUpdateSkill(
                    skill.skillId(), proficiencyCombo.getValue(), learningStatusCombo.getValue());
            loadStudentSkills();
            message.setText("Skill saved.");
        } catch (Exception e) {
            message.setText("Skill update failed: " + e.getMessage());
        }
    }

    private void removeStudentSkill() {
        StudentSkillDto selected = studentSkillsList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            message.setText("Select a skill to remove.");
            return;
        }
        try {
            profileApiClient.removeSkill(selected.skillId());
            loadStudentSkills();
            message.setText("Skill removed.");
        } catch (Exception e) {
            message.setText("Skill removal failed: " + e.getMessage());
        }
    }

    private void selectReference(ComboBox<ReferenceOption> combo, int id) {
        combo.getItems().stream()
                .filter(option -> option.id() == id)
                .findFirst()
                .ifPresent(combo::setValue);
    }

    public Parent getView() {

    ScrollPane scrollPane = new ScrollPane(root);

    scrollPane.setFitToWidth(true);
    scrollPane.setFitToHeight(false);
    scrollPane.setPannable(true);

    scrollPane.setStyle(
            "-fx-background: #0B1120;"
            + "-fx-background-color: #0B1120;"
            + "-fx-border-color: transparent;");

    return scrollPane;
}
}
