package tourdelost.game.mission;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import tourdelost.algorithm.RoadSearch;
import tourdelost.lesson.Lesson;
import tourdelost.lesson.Lesson.RouteComparison;
import tourdelost.lesson.Lesson.Step;
import tourdelost.world.Graph;

/** ตัวอย่างอ่านแผนที่และคิดค่าเดินสำหรับด่านส่งยา */
final class DeliveryLesson {
    private DeliveryLesson() {
    }

    static Lesson create(Graph graph) {
        Lesson answer = RoadSearch.deliveryThrough(graph, "S", "H", "T");
        int sa = cost(graph, "SA");
        int sb = cost(graph, "SB");
        int bc = cost(graph, "BC");
        int ac = cost(graph, "AC");
        int ah = cost(graph, "AH");
        int ht = cost(graph, "HT");
        int viaB = sb + bc;
        int viaA = sa + ac;
        int check = sa + ah;

        return new Lesson(graph, answer.algorithm(),
            "Dijkstra คือวิธีหาทางที่ใช้พลังงานน้อยที่สุด โดยดูจุดที่มียอดน้อยที่สุดก่อน",
            List.of(
                step("ต้องแวะที่ไหนก่อน", "ตรวจยาที่ H แล้วค่อยส่งที่ T",
                    "เริ่ม S  →  ตรวจยา H  →  ส่งยา T", Set.of("H", "T")),
                step("เลขบนถนนคือพลังงาน", "จาก S ไป A ใช้พลังงาน " + sa + " หน่วย",
                    "S → A = " + sa, Set.of("S", "A"), "SA"),
                compare("เริ่มจากยอดที่น้อยกว่า", sb + " น้อยกว่า " + sa + " เลยดู B ก่อน",
                    "ถึง B ใช้ " + sb, Set.of("B"), Set.of("SB"),
                    "ถึง A ใช้ " + sa, "SA"),
                step("ลองต่อจาก B ไป C", "เอาค่าที่เดินถึง B มาบวกกับค่าถนนจาก B ไป C",
                    sum(sb, bc), Set.of("C"), "SB", "BC"),
                compare("กลับมาดูยอดที่จดไว้", sa + " น้อยกว่า " + viaB + " เลยดู A ก่อน",
                    "ถึง A ใช้ " + sa, Set.of("A"), Set.of("SA"),
                    "ถึง C ใช้ " + viaB, "SB", "BC"),
                step("ลองต่อจาก A ไป H", "ถึง A ใช้ " + sa + " แล้วเดินไป H อีก " + ah + " หน่วย",
                    sum(sa, ah), Set.of("H"), "SA", "AH"),
                compare("ไป C ทางไหนประหยัดกว่า",
                    "บวกเลขบนถนนทั้งสองทาง แล้วจดไว้ว่าไป C ใช้ " + viaB + " หน่วย",
                    "ผ่าน B  ·  " + sum(sb, bc), Set.of("C"), Set.of("SB", "BC"),
                    "ผ่าน A  ·  " + sum(sa, ac), "SA", "AC"),
                compare("เจอทางไป T แล้ว", "เดินผ่าน C ไปถึง T ได้ แต่ยังส่งยาไม่ได้ ต้องตรวจยาที่ H ก่อน",
                    "แวะตรวจยาที่ H ก่อน", Set.of("H"), Set.of(),
                    "ทางที่เจอไป T · " + (viaB + cost(graph, "CT")) + " หน่วย", "SB", "BC", "CT"),
                step("ถึง H ใช้น้อยสุด " + check + " หน่วย", "ไปทาง S → A → H แล้วกดตรวจยา",
                    sum(sa, ah), Set.of("H"), "SA", "AH"),
                step("เริ่มคิดช่วงใหม่จาก H", "จดยอดเดิมไว้ แล้วเริ่มนับช่วงใหม่ที่ 0",
                    "ช่วงแรก " + check + " หน่วย  ·  ช่วงใหม่ 0 หน่วย", Set.of("H")),
                step("จาก H ไปส่งยาที่ T", "เดินต่ออีก " + ht + " หน่วย แล้วส่งยาที่โรงพยาบาล",
                    "H → T = " + ht, Set.of("T"), "HT"),
                step("ส่งยาครบ ใช้ " + (check + ht) + " หน่วย", "คิดสองช่วงแยกกัน แล้วเอามาบวกกัน",
                    answer.steps().getLast().calculation(), Set.of("S", "A", "H", "T"), "SA", "AH", "HT")
            ));
    }

    private static Step step(String title, String explanation, String calculation, Set<String> nodes,
        String... active) {
        return new Step(title, explanation, calculation, nodes, roadIds(active));
    }

    private static Step compare(String title, String explanation, String calculation, Set<String> nodes,
        Set<String> active, String alternative, String... alternateRoads) {
        return new Step(title, explanation, calculation, nodes, roadIds(active.toArray(String[]::new)),
            Optional.empty(), Optional.of(new RouteComparison(alternative, roadIds(alternateRoads))));
    }

    private static int cost(Graph graph, String road) {
        return graph.findEdge(roadId(road)).orElseThrow().cost();
    }

    private static Set<String> roadIds(String... roads) {
        return Stream.of(roads).map(DeliveryLesson::roadId).collect(Collectors.toUnmodifiableSet());
    }

    private static String roadId(String road) {
        return "road-" + road.toLowerCase(Locale.ROOT);
    }

    private static String sum(int first, int second) {
        return first + " + " + second + " = " + (first + second);
    }
}
