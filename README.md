# Tour de Lost

เกม Java 2D สำหรับเรียนรู้ Graph Algorithms ผ่านภารกิจ 15 ด่าน ผู้เล่นเลือกเส้นทางและกิจกรรมเอง หลังผ่านด่านจึงเปิดบทเรียนพร้อมการสาธิตบนกราฟของด่าน

## สถานะปัจจุบัน

เปิดด้วย `.\run` แล้วกด **เลือกด่าน** เพื่อเล่น L01–L15 หรือกด **เริ่มเกม** เพื่อเปิด L01 อ่านเรื่องราวและโจทย์พร้อมดูแผนที่ก่อนกด **เริ่มภารกิจ** จากนั้นคลิกโหนดติดกันทีละจุดและใช้ปุ่มกิจกรรมในแถบด้านข้าง กด **เริ่มใหม่** เพื่อคืนตำแหน่ง ทรัพยากร และสถานะรอบนั้น แล้วกลับมาอ่านเรื่องราวก่อนเริ่มอีกครั้ง

| ด่าน | ประเทศ | ภารกิจ | บทเรียนหลังผ่าน |
| --- | --- | --- | --- |
| L01 | Thailand | ตรวจอุณหภูมิและส่งยาในงบพลังงาน | Dijkstra |
| L02 | Japan | ส่งอาหารภายใน 3 ช่วงถนน | BFS |
| L03 | Norway | สำรวจในหมอกแล้วม้วนสายกลับฐาน | DFS |
| L04 | Iceland | ขยายไฟจากโรงไฟฟ้าในงบ 19 หน่วย | Prim |
| L05 | Germany | เริ่มต่อไฟคนละเขตแล้วรวมเครือข่ายในงบ 22 หน่วย | Kruskal |
| L06 | Netherlands | จัดน้ำให้ถึงถังกลาง 8 หน่วยต่อรอบ | Maximum Flow |
| L07 | India | ปิดวาล์วตัดทางน้ำด้วยความจุรวมไม่เกิน 4 | Minimum Cut |
| L08 | Egypt | ปรับแผนน้ำเดิมจาก 5 เป็น 7 หน่วยต่อรอบ | Maximum Flow |
| L09 | Italy | ทำงานตามเงื่อนไขและเปิดท่าเรือ | Topological Sort |
| L10 | South Korea | บันทึกวงตามลูกศรแล้วส่งหลักฐาน | Acyclic Checker |
| L11 | Sweden | ปลดฟิวส์หนึ่งเส้นเพื่อตัดทุกวง | Acyclic Checker |
| L12 | Brazil | ตั้งจุดตรวจไม่เกิน 6 จุดให้ครอบคลุมทุกถนน | Approximated Vertex Cover |
| L13 | New Zealand | สร้างถนนสำรองแล้วทดสอบปิดอาคารทีละแห่ง | Biconnected Components |
| L14 | Switzerland | ประมวลผลทุกเครื่องด้วยคู่ข้อมูลใหม่สะสมไม่เกิน 2 | Cholesky (symbolic) |
| L15 | Singapore | มอบหมายสถานีโดยรักษาช่องสื่อสารทุกเส้น | Endomorphism Animator |

หน้าเล่นและบทเรียนใช้สีและสัญลักษณ์ของเมืองประจำด่าน ดูสถานที่ได้ด้วยการชี้ที่โหนดบนแผนที่

ตั้งระดับเพลงและเอฟเฟกต์ได้ที่ **ตั้งค่าเสียง** ใช้ 0% เพื่อปิดช่องนั้น ค่าจะกลับมาเมื่อเปิดเกมใหม่ บน Windows เก็บที่ `%LOCALAPPDATA%\Tour de Lost\audio.properties` เพลงประกอบและเสียงเอฟเฟกต์อยู่ใน `resources/sounds/` แต่ละด่านมีเพลงของตัวเองและเล่นต่อในบทเรียน ดู [รายชื่อเพลงและแหล่งอ้างอิง](docs/level-soundtracks.md)

กติกาอ้างอิงคู่มือออกแบบ 15 ด่านของทีม ฉบับวันที่ 29 พฤศจิกายน 2569 รวมผังและกติกาของ L03, L05 และ L15 อ่านรายละเอียดและตัวอย่างผ่านได้ใน [สเปก L01–L15](docs/level-specs.md)

## เครื่องมือ

- JDK 21 หรือใหม่กว่า สคริปต์คอมไพล์ด้วย `--release 21` จึงได้ไฟล์ที่รันบน Java 21 ขึ้นไป
- VS Code และ Extension Pack for Java หากต้องการ Run/Debug ใน editor
- PowerShell สำหรับสคริปต์ Build/Run บน Windows
- ใช้ Swing + Java2D ใน JDK ไม่มีไลบรารีภายนอกที่ต้องดาวน์โหลด

ควรตกลง JDK รุ่นเดียวกันในทีม เครื่องที่ใช้เตรียมโครงนี้มี JDK 26 และคอมไพล์เป็นเป้าหมาย Java 21

## Build และ Run

เปิด Terminal ในโฟลเดอร์โปรเจกต์:

```powershell
# คอมไพล์แล้วเปิดเกมแบบสั้น
.\run

# คอมไพล์
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\build.ps1

# คอมไพล์แล้วเปิดเกมด้วยคำสั่งเต็ม
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\run.ps1
```

คำสั่ง `.\run` เรียก `run.cmd` ซึ่งส่งต่อไปยัง `scripts\run.ps1` พร้อมตั้งค่า Execution Policy เฉพาะ process ที่ใช้เปิดเกม จึงไม่เปลี่ยนการตั้งค่า PowerShell ของเครื่องแบบถาวร สคริปต์ใช้คลาสจาก `work/cli` แยกจากไฟล์ที่ VS Code คอมไพล์อัตโนมัติลง `bin`

ใน VS Code:

1. เปิดโฟลเดอร์โปรเจกต์นี้ทั้งโฟลเดอร์
2. กด `Ctrl+Shift+B` เพื่อ Build
3. เลือก `Terminal > Run Task > Tour de Lost: Run` เพื่อรัน
4. หรือกด `F5` แล้วเลือก `Tour de Lost` เพื่อ Debug

สคริปต์หา JDK จาก `JAVA_HOME`, PATH ที่ชี้ไปยัง JDK จริง และโฟลเดอร์ติดตั้งทั่วไป โดยข้าม Oracle `javapath` launcher shims หากหาไม่พบ ให้ตั้ง `JAVA_HOME` ไปยังโฟลเดอร์ JDK เช่น `C:\Program Files\Java\jdk-26` โดยไม่ต่อท้าย `bin`

หาก Run Task ใช้งานได้ แต่ F5 หา JDK ไม่พบ ให้เลือก JDK ในคำสั่ง `Java: Configure Java Runtime` ของ VS Code อย่า commit path เครื่องส่วนตัวลงไฟล์ตั้งค่าส่วนกลาง

## ทดสอบ

GitHub Actions รันชุด world, game และตรวจ layout แบบ headless บน Windows ด้วย JDK 21 เมื่ออัปเดต PR เข้า `main` และเมื่อมี push เข้า `main`

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\test-world.ps1
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\test-game.ps1
```

ชุด world ตรวจกราฟ การเดิน ต้นทุน ประวัติ และ Swing Preview ส่วนชุด game ใช้หน้าหลักของเกมแบบ headless เพื่อตรวจเมนูเลือกด่าน เรื่องราวก่อนเริ่มภารกิจ การเดิน กิจกรรม ผลภารกิจ การเริ่มใหม่ และบทเรียนครบ 15 ด่าน พร้อมตรวจค่าคำนวณและภาพผังที่ไฮไลต์ของบทเรียนทุกขั้นใน L01–L15 เมื่อรันครบชุด ระบบจะตรวจเรื่องราว เป้าหมาย และปุ่มเริ่มของทั้ง 15 ด่านที่ขนาดเล็กสุดและขนาดปกติ ระบุรหัสด่านท้ายคำสั่งเพื่อทดสอบแยกด่าน เช่น `-File .\scripts\test-game.ps1 L01`

ตรวจหน้าต่าง Swing จริงบน Windows และบันทึกภาพก่อนและหลังเริ่มภารกิจทั้ง 15 ด่าน รวมถึงหน้าตั้งค่าที่ขนาดหน้าต่างขั้นต่ำและขนาดปกติได้ด้วยคำสั่งนี้

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\test-desktop.ps1 -Snapshots work\desktop-qa
```

## โครงสร้างและเจ้าของงาน

```text
src/tourdelost/
  Main.java       จุดเริ่มโปรแกรมและการเชื่อมระบบ
  world/          Pai: กราฟ ผู้เล่น และการเดิน
  ui/             Dream: หน้าจอ เมาส์ แอนิเมชัน และธีมเมือง
  game/           Book: ด่าน ทรัพยากร กิจกรรม และสถานะเกม
    mission/      Book: กติกาและผลภารกิจ
  algorithm/      Korn: อัลกอริทึม ผลอ้างอิง และขั้นตอนสาธิต
  lesson/         Korn: เนื้อหาและการควบคุมบทเรียน
resources/        ภาพ เสียง ข้อมูลด่าน และบทเรียน
run.cmd           คำสั่งสั้นสำหรับคอมไพล์และเปิดเกมบน Windows
scripts/          Build/Run บน Windows
docs/             กติกาเกมและข้อตกลงของทีม
bin/              ผลคอมไพล์จาก VS Code
work/cli/         ผลคอมไพล์จากสคริปต์ Build, Run และ Test
```

เมื่อเพิ่มไฟล์ข้อมูล ให้ใช้ UTF-8 และอ่าน resource ผ่าน classpath เช่น `Main.class.getResource("/images/player/hero.png")` สคริปต์และ launch configuration ใส่ `resources/` ใน classpath แล้ว หากอ่าน `.properties` ที่มีภาษาไทย ให้ใช้ Reader ที่กำหนด UTF-8

## พัฒนาร่วมกัน

อ่าน `docs/game-design.md` สำหรับกติกากลาง และ `docs/interfaces.md` สำหรับการเชื่อมกราฟ หน้าจอ ภารกิจ และบทเรียน ติดตามงานใน GitHub Issues ของ `Golden-Husky/Tour-de-Lost`
