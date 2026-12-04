package tourdelost.game;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import tourdelost.game.mission.Mission;
import tourdelost.world.WorldLevelMaps;
import tourdelost.world.WorldLevelMaps.LevelMap;
import java.util.Optional;
import tourdelost.game.mission.ServiceAssignmentMission;
import tourdelost.game.mission.DistrictPowerMission;
import tourdelost.game.mission.FogSurveyMission;
import tourdelost.game.mission.ForecastMission;
import tourdelost.game.mission.BackupRoadMission;
import tourdelost.game.mission.CheckpointMission;
import tourdelost.game.mission.RepairCycleMission;
import tourdelost.game.mission.RecordCycleMission;
import tourdelost.game.mission.HarborTasksMission;
import tourdelost.game.mission.ValveCutMission;
import tourdelost.game.mission.WaterFlowMission;
import tourdelost.game.mission.PowerExpansionMission;
import tourdelost.game.mission.FoodDeliveryMission;
import tourdelost.game.mission.DeliveryMission;

public final class Levels {
    private static final List<Level> PLAYABLE = List.of(
        level("L01", "Thailand", "ยาด่วนข้ามย่านริมคลอง",
            "ฝนหนักทำให้ชุมชนริมคลองขาดยา รถส่งยามีพลังงานจำกัด โรงพยาบาลจะรับยาเมื่อศูนย์ตรวจยาใกล้ตลาดน้ำยืนยันอุณหภูมิแล้ว",
            "ตรวจอุณหภูมิยาที่ H แล้วส่งยาที่โรงพยาบาล T ภายในพลังงาน 11 หน่วย",
            Map.of("S", "คลังยา", "A", "ตลาดน้ำ", "B", "วัดริมคลอง", "C", "ศาลาชุมชน", "D", "ลานรถพยาบาล", "H", "ศูนย์ตรวจยา", "T", "โรงพยาบาล"), DeliveryMission::new),
        level("L02", "Japan", "มื้อกลางวันก่อนเปิดเทศกาล",
            "เทศกาลใกล้เปิดแล้ว ครัวชุมชนต้องส่งอาหารให้ทัน ทุกช่วงถนนมีจุดตรวจ รถส่งอาหารจึงเสียเวลาเพิ่มตามจำนวนช่วงที่ผ่าน",
            "ส่งอาหารที่ศูนย์เทศกาล T โดยเดินได้ไม่เกิน 3 ช่วงถนน",
            Map.of("S", "ครัวชุมชน", "A", "ประตูศาลเจ้า", "B", "ลานตลาด", "C", "สวนซากุระ", "D", "ลานรถรับส่ง", "T", "ศูนย์เทศกาล", "E", "ศูนย์แยกขยะ"), FoodDeliveryMission::new),
        level("L04", "Iceland", "คืนไฟจากเขตที่ยังสว่าง",
            "หลังพายุมีไฟเหลือเพียงที่โรงไฟฟ้าใต้พิภพ ช่างจึงต้องทดสอบสายจากจุดที่มีไฟอยู่แล้วเพื่อจ่ายต่อไปยังอาคารอื่น",
            "ต่อสายจากปลายที่มีไฟไปยังอาคารที่ยังไม่มีไฟ ให้ครบทุกอาคารภายในงบ 19 หน่วย เดินฟรี",
            Map.of("A", "โรงไฟฟ้าใต้พิภพ", "B", "โรงเรียน", "C", "คลินิก", "D", "ตลาดปลา", "E", "ถังน้ำอุ่น", "F", "ศูนย์พักพิง", "G", "สถานีอากาศ"), PowerExpansionMission::new),
        level("L06", "Netherlands", "แบ่งน้ำให้ถังกลางเมือง",
            "อากาศร้อนจัด ถังน้ำกลางเมืองต้องรับน้ำจากปั๊มสองฝั่ง แต่แนวใต้ส่งน้ำได้มากกว่าที่บ่อพักใต้รับไหว",
            "ตั้งน้ำให้ถึง T จำนวน 8 หน่วยต่อรอบ ภายในความจุท่อและสมดุลทุกสถานีกลาง ยืนที่ปลายท่อเพื่อปรับ",
            Map.of("S", "โรงผลิตน้ำ", "A", "ปั๊มเหนือ", "B", "ปั๊มใต้", "C", "สถานีกรองเหนือ", "D", "สถานีแยกน้ำ", "E", "บ่อพักใต้", "T", "ถังน้ำกลางเมือง"), map -> new WaterFlowMission(map, 8, Map.of())),
        level("L07", "India", "แยกน้ำขุ่นออกจากย่านพักอาศัย",
            "หลังฝนตก น้ำต้นทางขุ่น เทศบาลต้องกันน้ำไว้ก่อนถึงถังน้ำเขตที่พัก และรักษาท่อที่ไม่จำเป็นต้องปิดให้พร้อมใช้งาน",
            "ปิดวาล์วจนไม่มีลูกศรท่อที่เปิดพาน้ำจาก S ไปถึง T ระงับความจุรวมไม่เกิน 4 หน่วย",
            Map.of("S", "โรงผลิตน้ำ", "A", "ปั๊มเหนือ", "B", "ปั๊มใต้", "C", "สถานีกรองเหนือ", "D", "สถานีแยกน้ำ", "E", "บ่อพักใต้", "T", "ถังน้ำเขตที่พัก"), ValveCutMission::new),
        level("L08", "Egypt", "ปรับแผนน้ำก่อนรอบเพาะปลูก",
            "แผนเดิมส่งน้ำถึงแปลงเกษตรรวมได้เพียง 5 หน่วยต่อรอบ เพราะน้ำจากแนวเหนือไหลลงมารวมจนท่อแนวใต้เต็ม",
            "ปรับแผนเดิมจาก 5 เป็น 7 หน่วยต่อรอบ ให้ถึง T และให้น้ำเข้าออกทุกสถานีกลางสมดุล",
            Map.of("S", "อ่างเก็บน้ำ", "A", "ปั๊มเหนือ", "B", "ปั๊มใต้", "C", "สถานีแบ่งน้ำเหนือ", "D", "สถานีแบ่งน้ำใต้", "E", "บ่อพักชุมชน", "T", "แปลงเกษตรรวม"), map -> new WaterFlowMission(map, 7,
                Map.of("pipe-sa", 4, "pipe-ac", 4, "pipe-sb", 1, "pipe-bd", 1,
                    "pipe-ct", 2, "pipe-cd", 2, "pipe-de", 3, "pipe-et", 3))),
        level("L09", "Italy", "เปิดท่าเรือให้ทันวันงาน",
            "",
            "เดินไปทำงานให้ครบทุกสถานที่แล้วเปิดประตู G งานที่มีลูกศรเข้าหลายเส้นต้องรองานต้นทางครบ",
            Map.of("A", "สำนักงานอนุญาต", "B", "จุดตรวจท่าเรือ", "C", "สถานีวิทยุ", "D", "สถานีระบบน้ำ", "E", "ลานขนถ่าย", "F", "ศูนย์ตรวจความปลอดภัย", "G", "ประตูท่าเรือ"), HarborTasksMission::new),
        level("L10", "South Korea", "หาวงรอในย่านโรงงาน",
            "",
            "เดินไปเลือกจุดเริ่มบันทึก ตามลูกศรจริงโดยไม่ซ้ำจุดระหว่างทาง ปิดวงที่จุดเดิมแล้วส่งหลักฐาน",
            Map.of("A", "สำนักงานใบสั่งงาน", "B", "ฝ่ายต้นแบบ", "C", "แผนกบรรจุ", "D", "ห้องตรวจคุณภาพ", "E", "ฝ่ายรับรอง", "F", "คลังสินค้า", "G", "ลานจัดส่ง"), RecordCycleMission::new),
        level("L11", "Sweden", "ซ่อมวงรอด้วยฟิวส์ตัวเดียว",
            "",
            "เลือกปลด A→B, B→F หรือ F→G ได้ครั้งละหนึ่งเส้น ยืนที่ปลายเส้นแล้วส่งแผนเมื่อไม่มีวงรอ",
            Map.of("A", "สำนักงานใบอนุญาต", "B", "ฝ่ายประปา", "C", "คลังส่งของ", "D", "โรงเรียนเทศบาล", "E", "ฝ่ายไฟฟ้า", "F", "ศูนย์ทดสอบ", "G", "ศูนย์ชุมชน", "H", "สถานีรถโดยสาร"), RepairCycleMission::new),
        level("L12", "Brazil", "ตั้งจุดตรวจถนนก่อนขบวนเทศกาล",
            "",
            "ตั้งจุดตรวจที่ปลายถนนอย่างน้อยหนึ่งด้านให้ครบทุกเส้น ใช้ไม่เกิน 6 ชุด วางและถอนได้ที่จุดที่ยืนอยู่",
            Map.of("A", "ท่าเรือ", "B", "โรงเรียน", "C", "ตลาดชุมชน", "D", "สถานีรถโดยสาร", "E", "คลินิก", "F", "ลานเทศกาล", "G", "สวนชุมชน", "H", "ศูนย์อาสาสมัคร"), CheckpointMission::new),
        level("L13", "New Zealand", "สร้างทางสำรองให้สองย่าน",
            "",
            "สร้างถนนใหม่หนึ่งแนวที่ปลายเส้นประ แล้วจำลองปิดอาคารทีละแห่งให้ครบ จุดที่เหลือต้องเชื่อมถึงกันทุกกรณี",
            Map.of("A", "ตลาด", "B", "ศาลากลาง", "C", "สถานีกลาง", "D", "โรงพยาบาล", "E", "โรงเรียน", "F", "ศูนย์กู้ภัย", "G", "ท่าเรือ", "H", "สวนสาธารณะ"), BackupRoadMission::new),
        level("L14", "Switzerland", "จัดคิวเครื่องพยากรณ์บนภูเขา",
            "",
            "ประมวลผลเครื่องที่ยืนอยู่ ระบบจะเชื่อมเพื่อนบ้านที่ยังเหลือก่อนปิดเครื่อง เพิ่มคู่ข้อมูลใหม่สะสมไม่เกิน 2 คู่",
            Map.of("A", "เครื่องอากาศตะวันตก", "B", "เครื่องรวมข้อมูลเหนือ", "C", "เครื่องอากาศตะวันออก", "D", "เครื่องรวมข้อมูลตะวันตก", "E", "ศูนย์คำนวณ", "F", "เครื่องรวมข้อมูลใต้", "G", "เครื่องรับเซนเซอร์หุบเขา", "H", "เครื่องรับเซนเซอร์ยอดเขา"), ForecastMission::new),
        level("L03", "Norway", "สำรวจหมู่บ้านในหมอก",
            "หมอกหนาทำให้วิทยุใช้ไม่ได้ ทีมกู้ภัยจึงต้องลากสายสัญญาณจากฐานกู้ภัยไปตรวจอาคาร แล้วม้วนสายกลับตามทางเดิม",
            "ลากสายไปตรวจทุกอาคาร เมื่อปลายสายไม่มีเพื่อนบ้านที่ยังไม่ตรวจ ให้ม้วนกลับตามทางเดิมจนถึงฐาน",
            Map.of("S", "ฐานกู้ภัย", "A", "ตลาดปลา", "B", "สถานีเรือ", "C", "โรงเรียน", "D", "ประภาคาร", "E", "สถานีอากาศ", "F", "กระท่อมเวร"), FogSurveyMission::new),
        level("L05", "Germany", "สองทีมต่อไฟคนละย่าน",
            "ช่างสองเขตได้รับใบงานแยกกัน แต่ละทีมต้องเริ่มวางสายไฟในเขตของตนก่อนเปิดแนวเชื่อมข้ามเขต",
            "สองสายแรกอยู่ภายในคนละเขต ตะวันตก A B E F และตะวันออก C D G H จากนั้นรวมคนละกลุ่มให้ครบภายใน 22 หน่วย",
            Map.of("A", "สถานีจ่ายไฟ", "B", "ศาลากลาง", "C", "โรงเรียนอาชีพ", "D", "คลินิก", "E", "พิพิธภัณฑ์", "F", "ตลาดกลาง", "G", "ศูนย์กีฬา", "H", "สถานีรถไฟ"), DistrictPowerMission::new),
        level("L15", "Singapore", "รวมผู้ดูแลโดยคงช่องสื่อสาร",
            "",
            "คงศูนย์ A–D ไว้ มอบหน้าที่สถานี E–H ให้ศูนย์หลัก ช่องเดิมทุกเส้นต้องมีช่องจริงระหว่างผู้รับหน้าที่",
            Map.of("A", "ศูนย์เหนือ", "B", "ศูนย์การค้า", "C", "ศูนย์กลาง", "D", "ศูนย์ใต้", "E", "ท่าเรือ", "F", "ตลาด", "G", "โรงเรียน", "H", "โรงพยาบาล"), ServiceAssignmentMission::new)
    );

    private static Level level(String id, String country, String name, String story, String objective,
                               Map<String, String> places, Function<LevelMap, Mission> mission) {
        return new Level(WorldLevelMaps.find(id).orElseThrow(), country, name, story, objective, places, mission);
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
