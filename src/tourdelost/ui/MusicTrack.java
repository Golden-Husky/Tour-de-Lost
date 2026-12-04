package tourdelost.ui;

import java.util.Locale;

/** Background music associated with a menu or a playable level. */
enum MusicTrack {
    MENU,
    L01, L02, L03, L04, L05, L06, L07, L08,
    L09, L10, L11, L12, L13, L14, L15;

    static MusicTrack forLevel(String levelId) {
        return valueOf(levelId);
    }

    String file() {
        return this == MENU ? "canal-morning" : "levels/" + name().toLowerCase(Locale.ROOT);
    }
}
