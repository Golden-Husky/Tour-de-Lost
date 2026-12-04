# ข้อตกลงที่ต้องกำหนดก่อนแยกเขียนระบบ

เอกสารนี้รวบรวมข้อตกลงเชื่อมระบบและ API ที่พร้อมให้ทีมใช้

## Pai: world

- Node: รหัสที่ไม่ซ้ำ พิกัดที่ทีมใช้ร่วมกัน และข้อมูลจุดกิจกรรม
- Edge: รหัส จุดต้น/ปลาย ทิศทาง ต้นทุน ประเภทเส้น และข้อมูลเฉพาะที่จำเป็น
- Graph: การอ่านโหนด เส้น เพื่อนบ้าน และการตรวจเส้นที่เดินได้
- Player/MoveRecord: ตำแหน่งและประวัติการเดินจริง

| คลาส | ข้อมูลเข้าและผลลัพธ์ |
| --- | --- |
| `Node` | `id()`, `x()`, `y()` และ `activityIds()` พิกัดในกราฟตัวอย่างนับตามช่อง Grid และกิจกรรมอ้างอิงด้วยรหัส เช่น `refuel` |
| `Edge` | `id()`, `fromNodeId()`, `toNodeId()`, `direction()`, `type()`, `cost()`, `capacity()` และ `allowsTraversal(from, to)` ต้นทุนเป็นจำนวนเต็มไม่ติดลบ และ `capacity()` เป็น `OptionalInt` |
| `Graph` | `findNode(id)` และ `findEdge(id)` คืน `Optional` ส่วน `nodes()`, `edges()` และ `outgoingEdges(nodeId)` ใช้อ่านกราฟทุกประเภทเส้น |
| `Graph` | `roadEdgesBetween(from, to)` คืนถนนตรงที่เดินได้ตามทิศทางทั้งหมด และ `canMove(from, to)` คืน `true` เมื่อมีถนนดังกล่าว |
| `Player` | `new Player(graph, startNodeId)`, `startNodeId()`, `currentNodeId()`, `history()`, `confirmMove(from, to, edgeId)` และ `reset()` ประวัติเป็นสำเนาอ่านอย่างเดียว |
| `MoveRecord` | `fromNodeId()`, `toNodeId()`, `edgeId()` และ `cost()` ของการเดินที่สำเร็จหนึ่งครั้ง |

กราฟอ่านอย่างเดียวจึงแชร์ให้ Book, Dream และ Korn ได้ ใช้ `outgoingEdges(nodeId)` เมื่อต้องอ่านเส้นทุกชนิดและใช้ `roadEdgesBetween(from, to)` เมื่อต้องเลือกถนนสำหรับผู้เล่น `confirmMove` คืน `Optional.empty()` ถ้าต้นทางไม่ตรงกับตำแหน่งปัจจุบันหรือถนนที่เลือกใช้เดินไม่ได้

```java
Graph graph = WorldDemo.createGraph();
Player player = new Player(graph, "A");
Edge road = graph.roadEdgesBetween("A", "B").getFirst();
// GameSession checks resources before confirming the chosen road.
MoveRecord move = player.confirmMove("A", "B", road.id()).orElseThrow();
// MoveRecord[fromNodeId=A, toNodeId=B, edgeId=road-ab, cost=3]
player.reset();
```

`WorldDemo.createGraph()` เป็นกราฟตัวอย่างสำหรับเชื่อมและตรวจระบบร่วมกัน รัน Console จากโฟลเดอร์โปรเจกต์ได้ด้วย

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\build.ps1
. .\scripts\java-tools.ps1
& (Get-TourJavaTools).Java -cp (Get-TourBuildDirectory) tourdelost.world.WorldDemo
```

`GameSession` จะตรวจทรัพยากรและติดตามคำสั่งเดินที่รอผล รวมถึงตัดผลจากแอนิเมชันรอบเก่าหลังรีเซ็ต ส่วน `Player` รับผิดชอบตำแหน่งและประวัติเมื่อได้รับคำสั่งยืนยัน ด่านจริงอ่านพิกัดจาก `WorldLevelMaps` และกิจกรรมจาก `Mission`

### กราฟด่านจริง

`WorldLevelMaps.find("L01")` คืน `Optional<WorldLevelMaps.LevelMap>` และ `all()` คืนรายการด่านที่พร้อมใช้ กราฟชุดนี้มีครบ 15 ด่านจากคู่มือออกแบบ

```java
var map = WorldLevelMaps.find("L01").orElseThrow();
Graph graph = map.graph();
Player player = new Player(graph, map.startNodeId());
```

- พิกัดเริ่มที่ `(0, 0)` โดย `x` เพิ่มไปทางขวาและ `y` เพิ่มลงด้านล่าง แสดงตำแหน่งโหนดตามผัง PDF จุดหักมุมของเส้นวาดอยู่ในส่วนการแสดงผล
- ถนนเดินที่ใช้แนวร่วมกับสายไฟ ท่อ เงื่อนไขงาน หรือสายข้อมูล ใช้ `ROAD` สองทางและต้นทุนเดิน 0 ส่วนเส้นภารกิจใช้ `POWER_LINE`, `PIPE`, `DEPENDENCY` หรือ `DATA_LINK` ตามประเภทของข้อมูล ความจุท่ออ่านจาก `capacity()`
- แนวถนนที่สร้างได้ของ L13 อ่านจาก `candidateRoads()` และอยู่นอกกราฟเริ่มต้น สถานะการสร้างและกติกาภารกิจเป็นของ `GameSession`
- หลัง Build รัน `tourdelost.world.WorldLevelMapsDemo` ด้วย classpath `work/cli` เพื่อตรวจการเดินของทั้ง 15 ด่าน

### ตรวจการเดินและวงจรเกม

รัน `./scripts/test-world.ps1` เพื่อ build และตรวจ WorldDemo, DeliveryMapDemo, WorldLevelMapsDemo และ Swing Preview แบบ headless ครบ 15 ด่าน รวมการเลือกด่าน คลิกเดิน ต้นทุน ประวัติ และเริ่มใหม่

- L06 เดิน A → S ผ่านถนนได้ฟรี แม้ท่อส่งได้เฉพาะ S → A
- L13 เพิ่มถนนเมื่อสร้างจริงผ่านกราฟใหม่ใน `Mission.walkingGraph()` และ `Player.updateGraph()` รักษาประวัติและคืนกราฟเริ่มต้นเมื่อเริ่มใหม่
- รัน `./scripts/test-game.ps1` เพื่อตรวจวงจรหน้าหลักผ่าน Swing ตั้งแต่เลือกด่านจนถึงผลภารกิจและบทเรียน

## Book: game

- Level: ข้อมูลด่าน L01–L15, กราฟ, จุดเริ่ม, เป้าหมาย, ทรัพยากร, กิจกรรม, กติกา และรหัสบทเรียน
- GameSession: ช่องทางรับคำสั่งเริ่ม เดิน ทำกิจกรรม ส่งภารกิจ เริ่มใหม่ และเปลี่ยนด่าน
- MissionResult: ผลตรวจพร้อมเหตุผลที่ UI แสดงได้
- ข้อมูลสถานะสำหรับ UI: ตำแหน่ง ทรัพยากร ความคืบหน้า ปุ่มที่กดได้ และข้อความล่าสุด
- `requestMove(nodeId)` ตรวจถนน ทรัพยากร และกติกาด่าน แล้วคืนคำสั่งเดินที่ UI ส่งกลับผ่าน `completeMove(move)` เมื่อแอนิเมชันจบ `GameSession` บันทึกต้นทุนครั้งเดียวและยกเลิกคำสั่งค้างเมื่อเริ่มใหม่
- `perform(actionId)` ประมวลผลกิจกรรมตามสถานะและตำแหน่งปัจจุบัน `lesson()` คืนบทเรียนเมื่อผ่านด่าน

## Dream: ui

- รับข้อมูลจากระบบเกมและแสดงผล โดยไม่เก็บกติกาผ่านหรือทรัพยากรอีกชุดใน UI
- ส่งรหัสโหนด/เส้นและคำสั่งกิจกรรมให้ GameSession
- แจ้งเมื่อแอนิเมชันเดินจบ และหยุดแอนิเมชันรอบเก่าเมื่อเริ่มใหม่
- ตกลงวิธีรับขั้นตอนบทเรียนและเรียกขั้นถัดไป/เริ่มสาธิตใหม่

## Korn: algorithm และ lesson

- อัลกอริทึมแต่ละประเภทรับข้อมูลตามโจทย์ที่รองรับ ไม่จำเป็นต้องรับพารามิเตอร์เหมือนกันทั้งหมด
- ผลอ้างอิงสำหรับตรวจภารกิจแยกจากข้อมูลแสดงการสาธิต
- `Lesson.Step` เก็บลำดับตามรายการขั้น ข้อความ โหนดและเส้นที่ไฮไลต์ และค่าคำนวณที่ต้องแสดง ขั้นที่ผังเปลี่ยนระบุกราฟของขั้นนั้นได้ ส่วนขั้นทั่วไปใช้กราฟของ `Lesson`
- แต่ละขั้นเก็บสถานะของตัวเอง ไม่แชร์ข้อมูล mutable ที่ทำให้ทุกขั้นเปลี่ยนตามขั้นสุดท้าย
- อ่านกราฟเพื่อคำนวณโดยไม่เปลี่ยนตำแหน่ง ทรัพยากร หรือประวัติการเล่น

## การส่งงาน

ส่งชื่อคลาส ชื่อเมธอด ข้อมูลเข้า ผลลัพธ์ และตัวอย่างเรียกใช้ตั้งแต่เริ่ม เปลี่ยนข้อตกลงที่ผู้อื่นใช้อยู่ให้แจ้งก่อน ส่งข้อมูลและรวมงานทีละ 1–3 ด่าน
