package tourdelost.ui;

import java.util.Map;

/** Japanese festival landmarks above the shared pixel terrain. */
final class JapanMapArt {
    private JapanMapArt() { }

    static CanalMapArt createBoard() {
        return CanalMapArt.country("L02", Map.of(
            "S", Sprites.ATLAS.landmark(157, 365, 0),
            "A", Sprites.ATLAS.landmark(485, 312, 1),
            "B", Sprites.ATLAS.landmark(881, 351, 2),
            "C", Sprites.ATLAS.landmark(218, 674, 3),
            "D", Sprites.ATLAS.landmark(541, 604, 4),
            "T", Sprites.ATLAS.landmark(894, 649, 5),
            "E", Sprites.ATLAS.landmark(600, 825, 6)
        ), true);
    }

    private static final class Sprites {
        private static final LandmarkAtlas ATLAS = new LandmarkAtlas("/images/maps/l02-landmarks.png");
    }
}
