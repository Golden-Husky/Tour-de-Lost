# Tour de Lost

Tour de Lost is a mission-based 2D Java game for learning graph algorithms, developed as an Object-Oriented Programming course project.

The game takes players through 15 city-themed levels. Each level turns a graph problem into a practical task, such as delivering medicine within an energy budget, building a power network, or keeping a road network connected when a building closes. After completing a mission, the player can open a step-by-step lesson that illustrates the underlying algorithm on the same map.

## Requirements and setup

- Windows with PowerShell for the included build and launch scripts.
- Java Development Kit (JDK) 21 or later. The build targets Java 21 and uses Swing and Java 2D from the JDK.
- Optional for editor-based development: VS Code with the Extension Pack for Java.

Extract the project ZIP and open PowerShell in the folder that contains `run.cmd`. Build and launch the game with the following command.

```powershell
.\run.cmd
```

To compile the source without launching the game, run this command from the same folder.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\build.ps1
```

The build writes compiled classes and copies game resources to `work/cli/`. If the launcher cannot find the JDK, set `JAVA_HOME` to the JDK installation folder. For example, use `C:\Program Files\Java\jdk-21` without adding `\bin`. In VS Code, use **Ctrl+Shift+B** to build or **F5** to debug with the **Tour de Lost** configuration.

## How to play

The game interface is in Thai. The English names below identify the corresponding buttons.

1. Left-click the opening screen or press **Space** to skip the opening animation. Select **Start Game** (**เริ่มเกม**) to open the lowest-numbered level you have yet to complete. When you have completed all 15 levels, it opens the level selector. Use **Select Level** (**เลือกด่าน**) to replay or choose any level.
2. Read the story and objective, inspect the illustrated country map, and select **Start Mission** (**เริ่มเกม**). Location names appear on the landmark plates in all 15 levels.
3. Click a neighboring node connected by a road to move. Use the action buttons in the side panel to perform tasks at your current location. If you get stuck, select the lightbulb (**คำใบ้**) in the top-right corner of the mission panel. Every mission offers a starting prompt and an optional follow-up. The side panel shows mission progress, feedback, and the resources the level tracks.
4. Select **Open Lesson** (**เปิดบทเรียน**) after completing the objective. The first step introduces the algorithm. Use the previous and next buttons to follow its decisions, calculations, and graph highlights. Scroll the lesson panel to read longer steps. On the last step, select **Go to Next Level** (**ไปยังด่านถัดไป**) to open the next mission briefing. You can also return to the mission result (**กลับไปดูผล**) or continue directly from the result. The last step of L15 takes you back to the menu you started from.
5. To retry, select **Restart** (**เริ่มใหม่**). This resets the player position, resources, travel history, and mission progress so you can play again immediately. The story and objective briefing appears when you enter a level from the menu.
6. Select **Undo** (**ย้อนขั้นก่อนหน้า**) beside Restart to restore the last completed step, including its resources and mission state. Undo is also available in the result dialog. Each top-right icon represents one unit of the level's main budget or progress counter. Faded icons mark spent units or progress still needed.

The **Audio Settings** menu (**ตั้งค่าเสียง**) controls music and sound effects independently. Set either slider to 0% to mute it. The game remembers the settings between launches.

## Missions and lessons

| Level | Country | Mission | Lesson topic |
| --- | --- | --- | --- |
| L01 | Thailand | Check the medicine’s temperature and deliver it within the energy budget. | Dijkstra’s shortest-path algorithm |
| L02 | Japan | Deliver food in at most three road segments. | Breadth-first search (BFS) |
| L03 | Norway | Survey buildings in the fog and rewind the signal cable back to base. | Depth-first search (DFS) |
| L04 | Iceland | Extend power from a single plant within the construction budget. | Prim’s minimum spanning tree algorithm |
| L05 | Germany | Build in two districts, then merge them within the construction budget. | Kruskal’s minimum spanning tree algorithm |
| L06 | Netherlands | Send eight units of water per round to the central tank. | Maximum flow |
| L07 | India | Isolate the water supply by closing valves with a total capacity of at most four. | Minimum cut |
| L08 | Egypt | Increase the existing water flow from five to seven units per round. | Maximum flow |
| L09 | Italy | Complete prerequisite tasks and open the harbor. | Topological sorting |
| L10 | South Korea | Record a directed cycle and submit it as evidence. | Directed cycle detection |
| L11 | Sweden | Remove one fuse to break every directed cycle. | Directed cycle detection |
| L12 | Brazil | Cover every road with at most six checkpoints. | Vertex cover approximation |
| L13 | New Zealand | Build a backup road and test what happens when each building closes. | Biconnected components |
| L14 | Switzerland | Choose a processing order that adds at most two new data links. | Symbolic Cholesky factorization |
| L15 | Singapore | Reassign services while preserving communication links. | Graph endomorphisms |

See the [level specifications](docs/level-specs.md) for the full rules and example solutions.

## How the program works

`tourdelost.Main` launches the Swing interface. Each level combines a graph, a starting node, a story, and a mission. Nodes represent locations or equipment. Edges represent roads, cables, pipes, or dependencies, depending on the level. The graph records the direction, cost, or capacity that applies to each connection.

`GameSession` tracks one attempt. It checks movement and travel costs, records the player’s moves, and hands mission-specific actions to the current `Mission`. Individual mission classes define their own actions, objectives, and completion rules through the same abstract class. For example, the medicine delivery mission checks the delivery location and temperature inspection, while a water mission checks the flow through pipes.

On success, the mission makes a `Lesson` available. A lesson contains an ordered sequence of explanations, calculations, and graph highlights that the interface displays as the player steps through it.

| Path | Contents |
| --- | --- |
| `src/tourdelost/world/` | Graph, node, edge, and player models, movement records, and level maps |
| `src/tourdelost/game/` | Level definitions, game session, and mission-specific rules |
| `src/tourdelost/algorithm/` | Graph algorithm implementations and demonstration logic |
| `src/tourdelost/lesson/` | Lesson and step data models |
| `src/tourdelost/ui/` | Swing screens, map rendering, animation, input, and audio |
| `resources/images/` and `resources/sounds/` | Bundled graphics, music, and sound effects |
| `scripts/` and `tests/` | Build and launch scripts and automated Java tests |

The game’s input data consists of authored level graphs and mission definitions. [WorldLevelMaps.java](src/tourdelost/world/WorldLevelMaps.java) defines the map layouts, starting nodes, and connections. [Levels.java](src/tourdelost/game/Levels.java) defines the stories, objectives, location names, and mission bindings. The project uses deterministic game rules and graph algorithms, so an external dataset and a trained model are unnecessary to run it.

See the [game design notes](docs/game-design.md), [module interfaces](docs/interfaces.md), and [soundtrack credits](docs/level-soundtracks.md) for supporting documentation.

## Tests

Run the world and gameplay tests from PowerShell in the project folder.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\test-world.ps1
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\test-game.ps1
```

The world tests cover graph traversal, movement costs and history, and the map preview. The gameplay tests cover mission flows and lesson steps across all 15 levels. They also check that lesson text fits its layout at both the minimum and normal window sizes. To run a single level’s gameplay tests, append its ID to the second command, for example `L01`.

To open real Swing windows and capture screenshots on a Windows desktop, run the desktop smoke test.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\test-desktop.ps1 -Snapshots work\desktop-qa
```
