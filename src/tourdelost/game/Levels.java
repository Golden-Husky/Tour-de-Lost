package tourdelost.game;

import java.util.List;
import java.util.Optional;

public final class Levels {
    private static final List<Level> PLAYABLE = List.of();

    private Levels() {
    }

    public static Optional<Level> find(String id) {
        return PLAYABLE.stream().filter(level -> level.id().equals(id)).findFirst();
    }

    public static Optional<Level> first() {
        return PLAYABLE.stream().findFirst();
    }
}
