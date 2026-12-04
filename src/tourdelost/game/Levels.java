package tourdelost.game;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import tourdelost.game.mission.Mission;
import tourdelost.world.WorldLevelMaps;
import tourdelost.world.WorldLevelMaps.LevelMap;
import java.util.Optional;
import tourdelost.game.mission.FoodDeliveryMission;
import tourdelost.game.mission.DeliveryMission;

public final class Levels {
    private static final List<Level> PLAYABLE = List.of(
        level("L01", "Thailand", "ยาด่วนข้ามย่านริมคลอง",
            "ตรวจอุณหภูมิยาที่ H แล้วส่งยาที่โรงพยาบาล T ภายในพลังงาน 11 หน่วย",
            Map.of("S", "คลังยา", "A", "ตลาดน้ำ", "B", "วัดริมคลอง", "C", "ศาลาชุมชน", "D", "ลานรถพยาบาล", "H", "ศูนย์ตรวจยา", "T", "โรงพยาบาล"), DeliveryMission::new),
        level("L02", "Japan", "มื้อกลางวันก่อนเปิดเทศกาล",
            "ส่งอาหารที่ศูนย์เทศกาล T โดยเดินได้ไม่เกิน 3 ช่วงถนน",
            Map.of("S", "ครัวชุมชน", "A", "ประตูศาลเจ้า", "B", "ลานตลาด", "C", "สวนซากุระ", "D", "ลานรถรับส่ง", "T", "ศูนย์เทศกาล", "E", "ศูนย์แยกขยะ"), FoodDeliveryMission::new)
    );

    private static Level level(String id, String country, String name, String objective,
                               Map<String, String> places, Function<LevelMap, Mission> mission) {
        return new Level(WorldLevelMaps.find(id).orElseThrow(), country, name, objective, places, mission);
    }

    private Levels() {
    }

    public static Optional<Level> find(String id) {
        return PLAYABLE.stream().filter(level -> level.id().equals(id)).findFirst();
    }

    public static Optional<Level> first() {
        return PLAYABLE.stream().findFirst();
    }
}
