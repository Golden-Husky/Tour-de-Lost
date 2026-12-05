package tourdelost.ui;

import java.util.List;
import java.util.Objects;
import tourdelost.game.mission.Mission.Control;

/** ข้อมูลอ่านอย่างเดียวที่หน้า Gameplay ใช้แสดงผลโดยไม่เก็บกติกาเกม */
record GameplayViewState(
    String levelTitle,
    String story,
    String objective,
    String currentNodeId,
    List<ResourceItem> resources,
    List<MissionItem> missions,
    List<String> progress,
    List<ActionItem> actions,
    String statusMessage,
    boolean actionRejected,
    MissionOutcome outcome,
    boolean nextLevelAvailable
) {
    GameplayViewState {
        levelTitle = requireText(levelTitle, "levelTitle");
        Objects.requireNonNull(story, "story");
        objective = requireText(objective, "objective");
        currentNodeId = requireText(currentNodeId, "currentNodeId");
        resources = copyItems(resources, "resources");
        missions = copyItems(missions, "missions");
        progress = copyItems(progress, "progress");
        actions = copyItems(actions, "actions");
        statusMessage = requireText(statusMessage, "statusMessage");
        Objects.requireNonNull(outcome, "outcome");
    }

    boolean lessonAvailable() {
        return outcome == MissionOutcome.SUCCESS;
    }

    String hudStatusMessage() {
        return actionRejected ? "" : statusMessage;
    }

    String objectiveInstructions() {
        int headingEnd = objective.indexOf('\n');
        return headingEnd < 0 ? objective : objective.substring(headingEnd + 1);
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value;
    }

    private static <T> List<T> copyItems(List<T> items, String fieldName) {
        Objects.requireNonNull(items, fieldName);
        List<T> copy = List.copyOf(items);
        if (copy.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(fieldName + " must not contain null items.");
        }
        return copy;
    }

    record ResourceItem(String label, String displayValue) {
        ResourceItem {
            label = requireText(label, "resource label");
            displayValue = requireText(displayValue, "resource displayValue");
        }
    }

    record MissionItem(String description, MissionStatus status) {
        MissionItem {
            description = requireText(description, "mission description");
            Objects.requireNonNull(status, "status");
        }
    }

    record ActionItem(String id, String label, ActionAvailability availability, Control control) {
        ActionItem(String id, String label, ActionAvailability availability) {
            this(id, label, availability, null);
        }

        ActionItem {
            id = requireText(id, "action id");
            label = requireText(label, "action label");
            Objects.requireNonNull(availability, "availability");
        }
    }

    enum MissionStatus {
        PENDING,
        LOCKED,
        ACTIVE,
        COMPLETED,
        FAILED
    }

    enum MissionOutcome {
        IN_PROGRESS,
        SUCCESS,
        FAILURE
    }

    enum ActionAvailability {
        AVAILABLE,
        DISABLED
    }
}
