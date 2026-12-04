package tourdelost.ui;

import java.util.LinkedHashMap;
import java.util.Map;

/** Landmark positions for the remaining country maps. */
final class CountryMapArt {
    private CountryMapArt() { }

    static CanalMapArt createBoard(String levelId) {
        int number = Integer.parseInt(levelId.substring(1));
        var atlas = new LandmarkAtlas("/images/maps/" + levelId.toLowerCase(java.util.Locale.ROOT) + "-landmarks.png");
        String ids = number >= 6 && number <= 8 ? "SABCDET" : number == 9 || number == 10 ? "ABCDEFG" : "ABCDEFGH";
        int[][] positions = switch (number) {
            case 6, 7, 8 -> new int[][] {{100,550},{130,310},{150,800},{500,310},{510,780},{930,800},{930,340}};
            case 9, 10 -> new int[][] {{100,330},{440,320},{790,330},{110,740},{440,740},{790,740},{1000,560}};
            case 12 -> new int[][] {{100,330},{450,310},{310,570},{670,570},{850,310},{990,610},{310,820},{670,820}};
            case 13 -> new int[][] {{85,340},{365,310},{650,350},{940,310},{85,820},{365,650},{650,650},{940,820}};
            case 14 -> new int[][] {{100,310},{470,310},{860,310},{100,570},{470,570},{860,570},{100,815},{860,815}};
            default -> new int[][] {{85,340},{365,310},{650,350},{940,310},{85,760},{365,800},{650,750},{940,800}};
        };
        Map<String, CanalMapArt.Landmark> landmarks = new LinkedHashMap<>();
        for (int index = 0; index < ids.length(); index++) {
            landmarks.put(String.valueOf(ids.charAt(index)), atlas.landmark(positions[index][0], positions[index][1], index));
        }
        return CanalMapArt.country(levelId, landmarks, number == 12 || number == 13);
    }
}
