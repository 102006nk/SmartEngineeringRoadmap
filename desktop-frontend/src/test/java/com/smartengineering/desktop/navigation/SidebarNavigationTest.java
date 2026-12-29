package com.smartengineering.desktop.navigation;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SidebarNavigationTest {

    @BeforeAll
    static void startJavaFx() throws InterruptedException {
        CountDownLatch initialized = new CountDownLatch(1);
        try {
            Platform.startup(initialized::countDown);
        } catch (IllegalStateException alreadyInitialized) {
            initialized.countDown();
        }
        assertTrue(initialized.await(10, TimeUnit.SECONDS));
        Platform.setImplicitExit(false);
    }

    @Test
    void learningResourcesIsVisibleAndNavigatesFromTheStudentSidebar()
            throws Exception {
        AtomicReference<SidebarNavigation.Screen> destination =
                new AtomicReference<>();

        Button learningResources = onJavaFxThread(() -> {
            SidebarNavigation navigation = new SidebarNavigation(
                    destination::set,
                    "Student",
                    () -> {
                    }
            );
            VBox menu = (VBox) navigation.getChildren().get(1);
            return menu.getChildren().stream()
                    .filter(Button.class::isInstance)
                    .map(Button.class::cast)
                    .filter(button -> button.getText().contains("Learning Resources"))
                    .findFirst()
                    .orElseThrow();
        });

        assertTrue(learningResources.isVisible());
        assertTrue(learningResources.isManaged());
        onJavaFxThread(() -> {
            learningResources.fire();
            return null;
        });

        assertEquals(
                SidebarNavigation.Screen.LEARNING_RESOURCES,
                destination.get()
        );
    }

    private static <T> T onJavaFxThread(java.util.concurrent.Callable<T> callable)
            throws Exception {
        FutureTask<T> task = new FutureTask<>(callable);
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }
}
