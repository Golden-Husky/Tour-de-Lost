package tourdelost.ui;

import java.util.Map;

/** Nordic landmarks retain their original positions above country-specific pixel terrain. */
final class NordicMapArt {
    private NordicMapArt() { }

    static CanalMapArt norway() {
        var atlas = Norway.ATLAS;
        return CanalMapArt.country("L03", Map.of(
            "S", atlas.landmark(150, 523, 0),
            "A", atlas.landmark(510, 517, 1),
            "B", atlas.landmark(888, 537, 2),
            "C", atlas.landmark(465, 292, 3),
            "D", atlas.landmark(855, 303, 4),
            "E", atlas.landmark(448, 734, 5),
            "F", atlas.landmark(845, 786, 6)
        ), false);
    }

    static CanalMapArt iceland() {
        var atlas = Iceland.ATLAS;
        return CanalMapArt.country("L04", Map.of(
            "A", atlas.landmark(142, 358, 0),
            "B", atlas.landmark(470, 306, 1),
            "C", atlas.landmark(818, 343, 2),
            "D", atlas.landmark(177, 690, 3),
            "E", atlas.landmark(450, 623, 4),
            "F", atlas.landmark(718, 677, 5),
            "G", atlas.landmark(1000, 817, 6)
        ), false);
    }

    private static final class Norway {
        private static final LandmarkAtlas ATLAS = new LandmarkAtlas("/images/maps/l03-landmarks.png");
    }

    private static final class Iceland {
        private static final LandmarkAtlas ATLAS = new LandmarkAtlas("/images/maps/l04-landmarks.png");
    }
}
