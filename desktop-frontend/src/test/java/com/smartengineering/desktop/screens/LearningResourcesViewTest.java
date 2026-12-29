package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.LearningResource;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class LearningResourcesViewTest {

    @Test
    void browserCompletionTracksTheResourceCapturedBeforeSelectionChanges() {
        LearningResource openedResource = resource(1, "Opened resource");
        LearningResource newlySelectedResource = resource(2, "New selection");
        AtomicReference<LearningResource> selectedResource =
                new AtomicReference<>(openedResource);
        AtomicReference<LearningResource> trackedResource =
                new AtomicReference<>();
        CompletableFuture<Void> browserOpening = new CompletableFuture<>();

        LearningResourcesView.afterSuccessfulBrowserOpen(
                browserOpening,
                selectedResource.get(),
                trackedResource::set,
                error -> {
                    throw new AssertionError("Browser opening should succeed.", error);
                }
        );

        selectedResource.set(newlySelectedResource);
        browserOpening.complete(null);

        assertSame(newlySelectedResource, selectedResource.get());
        assertSame(openedResource, trackedResource.get());
        assertEquals(1, trackedResource.get().resourceId());
    }

    @Test
    void failedBrowserOpeningDoesNotTrackSuccessfulAccess() {
        LearningResource openedResource = resource(1, "Opened resource");
        AtomicReference<LearningResource> trackedResource =
                new AtomicReference<>();
        AtomicReference<Throwable> reportedFailure = new AtomicReference<>();
        CompletableFuture<Void> browserOpening = new CompletableFuture<>();
        CompletionException failure =
                new CompletionException(new IllegalStateException("browser failed"));

        LearningResourcesView.afterSuccessfulBrowserOpen(
                browserOpening,
                openedResource,
                trackedResource::set,
                reportedFailure::set
        );

        browserOpening.completeExceptionally(failure);

        assertNull(trackedResource.get());
        assertSame(failure, reportedFailure.get());
    }

    private LearningResource resource(int id, String title) {
        return new LearningResource(
                id,
                title,
                "COURSE",
                "https://example.com/" + id,
                "Description",
                null,
                null,
                null,
                null,
                null,
                true,
                "IN_PROGRESS",
                null
        );
    }
}
