package tourdelost.game;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import tourdelost.game.mission.Mission;
import tourdelost.world.WorldLevelMaps;
import tourdelost.world.WorldLevelMaps.LevelMap;
import java.util.Optional;
import tourdelost.game.mission.ValveCutMission;
import tourdelost.game.mission.WaterFlowMission;
import tourdelost.game.mission.PowerExpansionMission;
import tourdelost.game.mission.FoodDeliveryMission;
import tourdelost.game.mission.DeliveryMission;

public final class Levels {
    private static final List<Level> PLAYABLE = List.of(
        level("L01", "Thailand", "ยาด่วนข้ามย่านริมคลอง",
            "ตรวจอุณหภูมิยาที่ H แล้วส่งยาที่โรงพยาบาล T ภายในพลังงาน 11 หน่วย",
            Map.of("S", "คลังยา", "A", "ตลาดน้ำ", "B", "วัดริมคลอง", "C", "ศาลาชุมชน", "D", "ลานรถพยาบาล", "H", "ศูนย์ตรวจยา", "T", "โรงพยาบาล"), DeliveryMission::new),
        level("L02", "Japan", "มื้อกลางวันก่อนเปิดเทศกาล",
            "ส่งอาหารที่ศูนย์เทศกาล T โดยเดินได้ไม่เกิน 3 ช่วงถนน",
            Map.of("S", "ครัวชุมชน", "A", "ประตูศาลเจ้า", "B", "ลานตลาด", "C", "สวนซากุระ", "D", "ลานรถรับส่ง", "T", "ศูนย์เทศกาล", "E", "ศูนย์แยกขยะ"), FoodDeliveryMission::new),
        level("L04", "Iceland", "คืนไฟจากเขตที่ยังสว่าง",
            "ต่อสายจากปลายที่มีไฟไปยังอาคารที่ยังไม่มีไฟ ให้ครบทุกอาคารภายในงบ 19 หน่วย เดินฟรี",
            Map.of("A", "โรงไฟฟ้าใต้พิภพ", "B", "โรงเรียน", "C", "คลินิก", "D", "ตลาดปลา", "E", "ถังน้ำอุ่น", "F", "ศูนย์พักพิง", "G", "สถานีอากาศ"), PowerExpansionMission::new),
        level("L06", "Netherlands", "แบ่งน้ำให้ถังกลางเมือง",
            "ตั้งน้ำให้ถึง T จำนวน 8 หน่วยต่อรอบ ภายในความจุท่อและสมดุลทุกสถานีกลาง ยืนที่ปลายท่อเพื่อปรับ",
            Map.of("S", "โรงผลิตน้ำ", "A", "ปั๊มเหนือ", "B", "ปั๊มใต้", "C", "สถานีกรองเหนือ", "D", "สถานีแยกน้ำ", "E", "บ่อพักใต้", "T", "ถังน้ำกลางเมือง"), map -> new WaterFlowMission(map, 8)),
        level("L07", "India", "แยกน้ำขุ่นออกจากย่านพักอาศัย",
            "ปิดวาล์วจนไม่มีลูกศรท่อที่เปิดพาน้ำจาก S ไปถึง T ระงับความจุรวมไม่เกิน 4 หน่วย",
            Map.of("S", "โรงผลิตน้ำ", "A", "ปั๊มเหนือ", "B", "ปั๊มใต้", "C", "สถานีกรองเหนือ", "D", "สถานีแยกน้ำ", "E", "บ่อพักใต้", "T", "ถังน้ำเขตที่พัก"), ValveCutMission::new)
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
