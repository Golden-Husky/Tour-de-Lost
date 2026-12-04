package tourdelost.ui;

import java.awt.Color;
import java.util.Map;

import static java.util.Map.entry;

/** Colors and local features shared by each level's game and lesson screens. */
record CityTheme(Color sky, Color light, Color ridge, Color ground, Color map, Motif motif) {
    static final CityTheme MENU = palette(0xff809d, 0xffca56, 0x486a6c, 0x12433d, 0xfffaed, Motif.NONE);

    private static final Map<String, CityTheme> LEVELS = Map.ofEntries(
        entry("L01", palette(0xf1b88c, 0xf9dfaa, 0x627f64, 0x276768, 0xf8f4e3, Motif.CANAL)),
        entry("L02", palette(0xf3b1cf, 0xf9e3d6, 0x886d9e, 0x604465, 0xfcf0f5, Motif.GATE)),
        entry("L03", palette(0xaabdc9, 0xe8eff1, 0x6d8495, 0x324d63, 0xeaf2f4, Motif.LIGHTHOUSE)),
        entry("L04", palette(0xafc0ec, 0xdfedea, 0x6a7199, 0x38576f, 0xeff2fb, Motif.GEOTHERMAL)),
        entry("L05", palette(0xf6cea0, 0xf7e9c7, 0x987c62, 0x604b40, 0xf7f1e6, Motif.ROOFS)),
        entry("L06", palette(0x9dd3e5, 0xe9efd0, 0x7d9e71, 0x397d7e, 0xeaf6f2, Motif.WINDMILL)),
        entry("L07", palette(0xf2b48b, 0xf9e4a0, 0xb76b58, 0x875047, 0xfcf1e7, Motif.WELL)),
        entry("L08", palette(0xf5cd8b, 0xffead0, 0xc79967, 0x62794c, 0xfcf4e7, Motif.FIELDS)),
        entry("L09", palette(0xadcdee, 0xf1ccab, 0x8d839e, 0x315b7c, 0xf3f0f8, Motif.HARBOR)),
        entry("L10", palette(0xa8c2d4, 0xe4e0e9, 0x7b819b, 0x43536f, 0xeef3f9, Motif.FACTORY)),
        entry("L11", palette(0xb7dbdf, 0xeff1d6, 0x698c86, 0x4c696b, 0xeef5ec, Motif.ROOFS)),
        entry("L12", palette(0xbbd78b, 0xfde1a2, 0x73a27a, 0x346c50, 0xf2f7e6, Motif.FESTIVAL)),
        entry("L13", palette(0x96d9d5, 0xdce8c5, 0x57917c, 0x2e6a66, 0xe9f6ee, Motif.BRIDGE)),
        entry("L14", palette(0xc0d0f1, 0xe7ebf4, 0x657ca6, 0x465772, 0xf0f3fb, Motif.OBSERVATORY)),
        entry("L15", palette(0xa5d7eb, 0xe6efda, 0x65969e, 0x3c6876, 0xe9f5f8, Motif.SKYLINE))
    );

    static CityTheme forLevel(String levelId) {
        return LEVELS.getOrDefault(levelId, MENU);
    }

    private static CityTheme palette(int sky, int light, int ridge, int ground, int map, Motif motif) {
        return new CityTheme(new Color(sky), new Color(light), new Color(ridge),
            new Color(ground), new Color(map), motif);
    }

    enum Motif {
        NONE, CANAL, GATE, LIGHTHOUSE, GEOTHERMAL, ROOFS, WINDMILL, WELL,
        FIELDS, HARBOR, FACTORY, FESTIVAL, BRIDGE, OBSERVATORY, SKYLINE
    }
}
