package tourdelost.ui;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import tourdelost.world.Graph;

/** ข้อมูลอ่านอย่างเดียวสำหรับแสดงบทเรียนโดยไม่คำนวณอัลกอริทึมใน UI */
record LessonViewState(
    String levelTitle,
    String algorithmName,
    String overview,
    List<LessonStep> steps,
    String statusMessage
) {
    LessonViewState {
        levelTitle = requireText(levelTitle, "levelTitle");
        algorithmName = requireText(algorithmName, "algorithmName");
        overview = requireText(overview, "overview");
        Objects.requireNonNull(steps, "steps");
        steps = List.copyOf(steps);
        if (steps.isEmpty()) {
            throw new IllegalArgumentException("steps must not be empty.");
        }
        statusMessage = requireText(statusMessage, "statusMessage");
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value;
    }

    record LessonStep(
        String title,
        String explanation,
        String calculation,
        Set<String> highlightedNodeIds,
        Set<String> highlightedEdgeIds,
        Optional<Graph> diagram
    ) {
        LessonStep {
            title = requireText(title, "step title");
            explanation = requireText(explanation, "step explanation");
            calculation = requireText(calculation, "step calculation");
            Objects.requireNonNull(highlightedNodeIds, "highlightedNodeIds");
            Objects.requireNonNull(highlightedEdgeIds, "highlightedEdgeIds");
            Objects.requireNonNull(diagram, "diagram");
            highlightedNodeIds = Set.copyOf(highlightedNodeIds);
            highlightedEdgeIds = Set.copyOf(highlightedEdgeIds);
        }
    }
}
