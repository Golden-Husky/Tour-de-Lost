package tourdelost.game;

import java.util.Map;
import java.util.function.Function;
import tourdelost.game.mission.Mission;
import tourdelost.world.WorldLevelMaps.LevelMap;

/** The published rules and map for one selectable level. */
public record Level(LevelMap map, String country, String name, String objective,
                    Map<String, String> places, Function<LevelMap, Mission> mission) {
    public Level {
        places = Map.copyOf(places);
    }

    public String id() {
        return map.levelId();
    }

    public String title() {
        return id() + " · " + country;
    }

    public String place(String nodeId) {
        return nodeId + " " + places.getOrDefault(nodeId, "");
    }
}
