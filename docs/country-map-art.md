# Illustrated country maps

Levels 5–15 extend the landmark-board approach used by KornFlex’s maps 1–4.
The new artwork uses country-specific buildings, with locations taken from
`Levels.java` and connections taken directly from `WorldLevelMaps.java`.
This change does not alter graph topology, resource budgets or mission rules.

`CountryMapArt` defines scenery, atlas order and landmark positions. Each PNG
under `resources/images/maps/l05-landmarks.png` through `l15-landmarks.png` is a
transparent four-column, two-row atlas. Cells run left to right, then top to
bottom. Levels 6–8 use node order `S A B C D E T`; levels 9–10 use `A B C D E F G`;
the other new atlases use `A B C D E F G H`.

The landmark art was generated using the built-in image tool. Reproduction
prompts and the transparency cleanup prompt are saved beside the PNGs in
`landmark-generation-prompts.txt`. The first four levels retain their artwork
and placement.

`CanalMapArt` renders pipe direction, live flow/capacity labels, closed valves,
task dependencies, data links and candidate roads alongside walking roads.
Dynamic mission controls use the shared illustrated HUD.

Run `scripts/test-game.ps1` for mission flows, artwork/hit targets and small-window
layout checks. `scripts/test-desktop.ps1` checks all levels in a real Swing window.
To export the new boards after compiling the tests:

```powershell
java -Djava.awt.headless=true -cp work/cli tourdelost.ui.CountryMapArtTest work/map-previews
```
