package tourdelost.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import tourdelost.world.Edge;
import tourdelost.world.WorldLevelMaps;

/** Pixel terrain with a finer raster than its layout grid, preserving landmark and route positions. */
final class PixelMapBackdrop {
    private static final int SCALE = 3;
    private static final int WIDTH = 558;
    private static final int HEIGHT = 314;
    private static final int DETAIL_SCALE = 3;
    private static final Map<String, BufferedImage> CACHE = new ConcurrentHashMap<>();

    private record Palette(int ground, int shade, int light, int soil, int stone, int water,
                           int deepWater, int leaves, int leafLight) { }

    private PixelMapBackdrop() { }

    static void paint(Graphics2D scene, String levelId, Map<String, CanalMapArt.Landmark> landmarks) {
        var image = CACHE.computeIfAbsent(levelId, id -> render(id, landmarks));
        scene.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        scene.drawImage(image, 0, 0, WIDTH * SCALE, HEIGHT * SCALE, null);
        paintLegend(scene, levelId);
    }

    private static Palette palette(int country) {
        return switch (country) {
            case 1 -> new Palette(0x91b56f,0x85aa63,0x9dbf7c,0xd7be89,0x9c9981,0x68bfd0,0x4498b2,0x42744e,0x78a75d);
            case 2 -> new Palette(0xa4bc83,0x94ad73,0xb0c78d,0xd9c3a1,0x969c91,0x85c4cb,0x529ba9,0x55794f,0x91b16b);
            case 3 -> new Palette(0x8ca599,0x7e998c,0x9eb5a6,0xc5c3a8,0x707f88,0x6da5b7,0x457c99,0x425f59,0x6d8b74);
            case 4 -> new Palette(0xa1a594,0x929987,0xb2b8a4,0xc8c3a9,0x737c7c,0x8bd2d0,0x57aaa9,0x617960,0x8c9b76);
            case 5 -> new Palette(0x94b276,0x82a366,0xa2bd84,0xd0ba92,0x8d9787,0x7eb5c0,0x508c9f,0x42664b,0x7ba064);
            case 6 -> new Palette(0xa2bd7a,0x92ad69,0xafc987,0xd8c59b,0x959a87,0x7cc4cf,0x4c9daf,0x50794e,0x83aa63);
            case 7 -> new Palette(0xb1b67b,0xa1a56a,0xc1c28b,0xd7bc8b,0xa29a83,0x80b9bd,0x579699,0x5d7b4c,0x94a765);
            case 8 -> new Palette(0xdac38d,0xcdb37e,0xe6d09d,0xe6cda0,0xa99479,0x7ac2c7,0x4e9fa9,0x627d45,0x99b366);
            case 9 -> new Palette(0xbcc0a7,0xafb49c,0xced0b7,0xdac8a7,0x9c9e91,0x65bbc5,0x408eaa,0x54794d,0x86a365);
            case 10 -> new Palette(0xb4b9b0,0xa6aea5,0xc4c9bc,0xd2c7ad,0x929d99,0x89b8c5,0x5b97ac,0x527b62,0x82a47b);
            case 11 -> new Palette(0x9cb79c,0x8da98d,0xadc4ac,0xd0c9a9,0x879798,0x80b8c6,0x4d8fa8,0x426958,0x7b9b73);
            case 12 -> new Palette(0x89b56b,0x77a45b,0x9ac17a,0xd9bd8b,0x929c7d,0x6abfc1,0x3d99a8,0x3f774c,0x78a65c);
            case 13 -> new Palette(0x9db77d,0x8caa6d,0xb0c68e,0xd1c397,0x8b9991,0x74bdc6,0x4b98af,0x4a7354,0x82a66c);
            case 14 -> new Palette(0xa4b696,0x93a688,0xb7c6aa,0xccc7ac,0x879796,0x8bc6d3,0x5b9eb5,0x4c7160,0x88a48a);
            case 15 -> new Palette(0xa6bb9c,0x97ac8e,0xb9cbb0,0xd2c9ae,0x919e98,0x70bdc6,0x439aab,0x447b5a,0x7fa870);
            default -> throw new IllegalArgumentException("Missing terrain for country " + country);
        };
    }

    private static BufferedImage render(String id, Map<String, CanalMapArt.Landmark> landmarks) {
        int country = Integer.parseInt(id.substring(1));
        var colors = palette(country);
        var image = new BufferedImage(WIDTH * DETAIL_SCALE, HEIGHT * DETAIL_SCALE,
            BufferedImage.TYPE_INT_RGB);
        var scene = image.createGraphics();
        scene.scale(DETAIL_SCALE,DETAIL_SCALE);
        scene.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        var random = new Random(2719L * country);
        var clearings = country == 3 ? List.<Rectangle2D.Double>of() : clearings(landmarks);
        var corridors = country == 3 ? List.<Line2D.Double>of() : corridors(id, landmarks);
        try {
            paintGround(image, colors, random, country);
            paintBorders(scene, country, colors);
            paintCountryFeature(scene,country,colors,clearings,corridors);
            paintDetails(scene, country, colors, random, clearings, corridors);
        } finally {
            scene.dispose();
        }
        return image;
    }

    private static double[][] noiseGrid(int w, int h, int cell, Random random) {
        double[][] grid = new double[h / cell + 2][w / cell + 2];
        for (double[] row : grid) {
            for (int i = 0; i < row.length; i++) row[i] = random.nextDouble();
        }
        return grid;
    }

    private static double sample(double[][] grid, int x, int y, int cell) {
        int col = x / cell, row = y / cell;
        double u = (x % cell) / (double) cell, v = (y % cell) / (double) cell;
        u *= u * (3 - 2 * u);
        v *= v * (3 - 2 * v);
        double top = grid[row][col] * (1-u) + grid[row][col+1] * u;
        double bottom = grid[row+1][col] * (1-u) + grid[row+1][col+1] * u;
        return top + (bottom-top) * v;
    }

    private static Color mix(int from, int to, double fraction) {
        var a = new Color(from);
        var b = new Color(to);
        return new Color((int)(a.getRed() + (b.getRed()-a.getRed()) * fraction),
            (int)(a.getGreen() + (b.getGreen()-a.getGreen()) * fraction),
            (int)(a.getBlue() + (b.getBlue()-a.getBlue()) * fraction));
    }

    private static void paintGround(BufferedImage image, Palette colors, Random random, int country) {
        int width = image.getWidth(), height = image.getHeight();
        boolean paved = country == 9 || country == 10 || country == 15;
        boolean dry = country == 8 || country == 4;
        var broad = noiseGrid(width,height,118,random);
        var fine = noiseGrid(width,height,23,random);
        int shade = mix(colors.shade, paved ? 0x515d73 : 0x335b59, .30).getRGB();
        int sunlight = mix(colors.light, 0xffdd93, .32).getRGB();
        int[] tones = new int[16];
        for (int i = 0; i < tones.length; i++) tones[i] = mix(shade,sunlight,i / 15.0).getRGB();
        int[] row = new int[width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double tone = .65 * sample(broad,x,y,118) + .35 * sample(fine,x,y,23);
                int band = (int)(tone * 15);
                if (paved) {
                    int brickX = (x + (y / 17 % 2) * 19) % 38;
                    if (y % 17 == 0 || brickX == 0) band -= 3;
                    else if (y % 17 == 1 || brickX == 1) band += 2;
                }
                row[x] = tones[Math.clamp(band,0,15)];
            }
            image.setRGB(0,y,width,1,row,0,width);
        }

        var g = image.createGraphics();
        try {
            Color base = mix(colors.ground,shade,.65);
            Color tip = mix(colors.light,sunlight,.7);
            for (int patch = 0; patch < 4000; patch++) {
                int cx = random.nextInt(width), cy = random.nextInt(height);
                for (int blade = 0; blade < 7; blade++) {
                    int x = cx + random.nextInt(25)-12, y = cy + random.nextInt(13)-6;
                    int length = 2 + random.nextInt(4);
                    g.setColor(base);
                    if (paved || dry) {
                        g.fillRect(x,y,length,1);
                        g.setColor(tip);
                        g.fillRect(x,y-1,length-1,1);
                    } else {
                        g.drawLine(x,y,x+2,y-length);
                        g.setColor(tip);
                        g.drawLine(x+1,y-2,x+2,y-length);
                    }
                }
            }
        } finally {
            g.dispose();
        }
    }

    private static void paintBorders(Graphics2D scene, int country, Palette colors) {
        boolean leftWater = country == 1 || country == 2 || country == 3 || country == 6
            || country == 7 || country == 9 || country == 11 || country == 12 || country == 15;
        boolean rightWater = country == 3 || country == 6 || country == 8 || country == 9
            || country == 12 || country == 13 || country == 14 || country == 15;
        for (int y = 45; y < HEIGHT; y++) {
            int wave = (int) (Math.sin(y * .035 + country) * 3);
            if (leftWater) {
                int bank = 12 + wave + (country == 3 ? 5 : 0);
                scene.setColor(new Color(colors.stone));
                scene.fillRect(0,y,bank + 5,1);
                scene.setColor(new Color(colors.soil));
                scene.fillRect(0,y,bank + 2,1);
                scene.setColor(new Color(colors.water));
                scene.fillRect(0,y,bank,1);
                scene.setColor(new Color(colors.deepWater));
                scene.fillRect(0,y,Math.max(0,bank - 5),1);
            }
            if (rightWater) {
                int bank = 386 + wave;
                scene.setColor(new Color(colors.stone));
                scene.fillRect(bank - 4,y,18,1);
                scene.setColor(new Color(colors.soil));
                scene.fillRect(bank - 2,y,18,1);
                scene.setColor(new Color(colors.water));
                scene.fillRect(bank,y,25,1);
                scene.setColor(new Color(colors.deepWater));
                scene.fillRect(bank + 6,y,19,1);
            }
        }
        for (int y = 53; y < HEIGHT; y += 9) {
            scene.setColor(new Color(0xc4e4dd));
            if (leftWater) scene.fillRect(2 + y % 5,y,4,1);
            if (rightWater) scene.fillRect(391 + y % 5,y,5,1);
        }
        // Layered cliff faces frame the northern edge without creating traversable connections.
        if (country == 3 || country == 4 || country == 8 || country == 13 || country == 14) {
            for (int x = 0; x < 400; x += 7) {
                int depth = 47 + Math.floorMod(x * 13 + country * 7,9);
                scene.setColor(new Color(colors.stone).darker());
                scene.fillRect(x,39,7,depth - 35);
                scene.setColor(new Color(colors.stone));
                scene.fillRect(x,38,6,depth - 39);
                scene.setColor(new Color(country == 14 ? 0xe1e7dc : colors.light));
                scene.fillRect(x,37,7,3);
                scene.setColor(new Color(colors.shade));
                scene.fillRect(x + 2,depth - 2,2,3);
            }
        }
        if (country == 14) {
            // Snowmelt waterfall, above the stream beside the board.
            scene.setColor(new Color(0xd0eaf0));
            scene.fillRect(389,55,8,28);
            scene.setColor(new Color(0x8bbfcf));
            scene.fillRect(392,55,3,29);
            scene.setColor(new Color(0xe7f4eb));
            for (int y = 56; y < 85; y += 5) scene.fillRect(390,y,5,2);
        }
        if (country == 1 || country == 6 || country == 9 || country == 15) {
            for (int y : new int[] {132,225}) {
                scene.setColor(new Color(0x6b6250));
                scene.fillRect(4,y,18,9);
                scene.setColor(new Color(0xc6a67a));
                scene.fillRect(5,y,17,7);
                scene.setColor(new Color(0x9d815e));
                for (int x = 7; x < 22; x += 4) scene.drawLine(x,y,x,y+6);
            }
        }
    }

    private static List<Rectangle2D.Double> clearings(Map<String, CanalMapArt.Landmark> landmarks) {
        var areas = new ArrayList<Rectangle2D.Double>();
        for (var place : landmarks.values()) {
            double iconX = place.x() + 75 + place.offsetX() * place.scale();
            double iconY = place.y() - 25 + place.offsetY() * place.scale();
            double left = Math.min(place.x() - 34, iconX - 7);
            double top = iconY - 6;
            double right = Math.max(place.x() + 182,iconX + place.icon().getWidth() * place.scale() + 7);
            areas.add(new Rectangle2D.Double(left / SCALE,top / SCALE,(right-left) / SCALE,
                (place.y() + 32 - top) / SCALE));
        }
        return areas;
    }

    private static List<Line2D.Double> corridors(String id, Map<String, CanalMapArt.Landmark> landmarks) {
        var map = WorldLevelMaps.find(id).orElseThrow();
        var lines = new ArrayList<Line2D.Double>();
        var edges = new ArrayList<>(map.graph().edges());
        edges.addAll(map.candidateRoads());
        for (Edge edge : edges) {
            var from = landmarks.get(edge.fromNodeId());
            var to = landmarks.get(edge.toNodeId());
            lines.add(new Line2D.Double((from.x()+75.0)/SCALE,from.y()/(double)SCALE,
                (to.x()+75.0)/SCALE,to.y()/(double)SCALE));
        }
        return lines;
    }

    private static boolean clear(int x, int y, int width, int height,
                                 List<Rectangle2D.Double> lots, List<Line2D.Double> roads) {
        var bounds = new Rectangle2D.Double(x,y,width,height);
        return lots.stream().noneMatch(bounds::intersects)
            && roads.stream().noneMatch(line -> line.intersects(bounds.x-4,bounds.y-4,bounds.width+8,bounds.height+8));
    }

    private static void paintDetails(Graphics2D scene, int country, Palette colors, Random random,
                                     List<Rectangle2D.Double> lots, List<Line2D.Double> roads) {
        for (int y = 62; y < 286; y += 19) {
            for (int x = 27; x < 377; x += 21) {
                int px = x + random.nextInt(9) - 4;
                int py = y + random.nextInt(7) - 3;
                if (!clear(px-9,py-22,20,25,lots,roads)) continue;
                int choice = random.nextInt(10);
                if (country == 8) {
                    if (choice < 3) palm(scene,px,py,colors);
                    else if (choice < 6) garden(scene,px,py,colors,country);
                    else rock(scene,px,py,colors);
                } else if (country == 4) {
                    if (choice < 3) pool(scene,px,py,colors); else rock(scene,px,py,colors);
                } else if ((country == 9 || country == 10) && choice < 5) {
                    crates(scene,px,py,colors);
                } else if (choice < 7) {
                    if ((country == 1 || country == 12 || country == 15) && choice < 3) palm(scene,px,py,colors);
                    else if (country == 3 || country == 5 || country == 11 || country == 14) pine(scene,px,py,colors);
                    else broadTree(scene,px,py,colors,country == 2 && choice % 2 == 0);
                } else if ((country == 6 || country == 7 || country == 8) && choice == 8) {
                    garden(scene,px,py,colors,country);
                } else rock(scene,px,py,colors);
            }
        }
        if (country == 6) {
            boolean placed = false;
            for (int y = 135; y < 200 && !placed; y += 35) {
                for (int x = 210; x < 320; x += 35) {
                    if (clear(x-12,y-30,26,34,lots,roads)) {
                        windmill(scene,x,y,colors);
                        placed = true;
                        break;
                    }
                }
            }
        }
        paintSmallDetails(scene,country,colors,random,lots,roads);
    }

    private static void paintSmallDetails(Graphics2D scene, int country, Palette colors, Random random,
                                           List<Rectangle2D.Double> lots, List<Line2D.Double> roads) {
        // Small details are deliberately lower contrast than roads, arrows and mission labels.
        for (int index = 0; index < 950; index++) {
            int x = 25 + random.nextInt(350);
            int y = 57 + random.nextInt(229);
            if (!clear(x-2,y-3,5,5,lots,roads)) continue;
            if (index % 9 == 0 && country != 4 && country != 8 && country != 10) {
                scene.setColor(new Color(country == 2 ? 0xe7abc1 : index % 2 == 0 ? 0xf0d787 : 0xdde7b9));
                scene.fillRect(x,y,2,2);
                scene.setColor(new Color(colors.leaves));
                scene.fillRect(x,y+2,1,2);
            } else {
                scene.setColor(new Color(colors.shade));
                scene.drawLine(x-1,y,x-1,y-2);
                scene.drawLine(x+1,y,x+1,y-3);
                scene.setColor(new Color(colors.light));
                scene.fillRect(x,y-1,1,2);
            }
        }
        // A second row of perimeter planting makes each scene feel like part of a larger world.
        for (int y = 70; y < 286; y += 24) {
            if (!clear(361,y-29,27,31,lots,roads)) continue;
            if (country == 8 || country == 4) rock(scene,374,y,colors);
            else if (country == 1 || country == 12 || country == 15) palm(scene,374,y,colors);
            else pine(scene,374,y,colors);
        }
    }

    private static void pine(Graphics2D scene, int x, int y, Palette colors) {
        shadow(scene,x,y,17);
        scene.setColor(new Color(0x725f49));
        scene.fillRect(x-1,y-7,3,8);
        for (int tier = 0; tier < 3; tier++) {
            int top = y-23+tier*5;
            int half = 5+tier*2;
            scene.setColor(new Color(colors.leaves).darker());
            scene.fillPolygon(new int[] {x,x-half-1,x+half+1},new int[] {top,top+10,top+10},3);
            scene.setColor(new Color(colors.leaves));
            scene.fillPolygon(new int[] {x-1,x-half,x+half-2},new int[] {top,top+8,top+8},3);
            scene.setColor(new Color(colors.leafLight));
            scene.drawLine(x-1,top+2,x-half+2,top+7);
            scene.fillRect(x-1,top+6,2,1);
        }
    }

    private static void paintCountryFeature(Graphics2D scene, int country, Palette colors,
                                            List<Rectangle2D.Double> lots, List<Line2D.Double> roads) {
        if (country == 3) return;
        for (int y = 158; y < 220; y += 18) {
            for (int x = 180; x < 310; x += 24) {
                if (!clear(x-21,y-35,44,39,lots,roads)) continue;
                Graphics2D detail = (Graphics2D) scene.create();
                try {
                    detail.translate(x,y);
                    if (country == 13 || country == 14) {
                        cliff(detail,colors,country == 14);
                    } else if (country == 9) {
                        harbor(detail,colors);
                    } else if (country == 4 || country == 2) {
                        detail.scale(1.8,1.8);
                        pool(detail,0,-3,colors);
                    } else if (country == 10) {
                        crates(detail,-10,-3,colors);
                        crates(detail,9,-3,colors);
                        crates(detail,0,-17,colors);
                    } else if (country == 11 || country == 15) {
                        detail.setColor(new Color(colors.leaves));
                        detail.fillRect(-18,-26,36,26);
                        detail.setColor(new Color(colors.light));
                        detail.fillRect(-15,-23,30,20);
                        detail.setColor(new Color(0xa08560));
                        detail.fillRect(-10,-15,20,3);
                        detail.fillRect(-10,-9,20,3);
                        detail.setColor(new Color(0x665c49));
                        detail.fillRect(-8,-6,2,4);
                        detail.fillRect(6,-6,2,4);
                    } else {
                        detail.scale(2,2);
                        garden(detail,0,-1,colors,country);
                    }
                } finally {
                    detail.dispose();
                }
                lots.add(new Rectangle2D.Double(x-21,y-35,44,39));
                return;
            }
        }
    }

    private static void cliff(Graphics2D scene, Palette colors, boolean snow) {
        scene.setColor(new Color(colors.stone).darker());
        scene.fillRect(-19,-21,38,20);
        scene.fillRect(-15,-25,30,25);
        scene.setColor(new Color(colors.stone));
        scene.fillRect(-18,-20,36,16);
        scene.setColor(new Color(colors.soil));
        for (int x = -16; x < 18; x += 6) {
            scene.fillRect(x,-18,2,5);
            scene.fillRect(x+2,-9,3,2);
        }
        scene.setColor(new Color(snow ? 0xe7eddf : colors.leaves));
        scene.fillRect(-19,-26,38,6);
        scene.fillRect(-15,-29,30,5);
        scene.setColor(new Color(snow ? 0xc5d8d3 : colors.leafLight));
        scene.fillRect(-15,-27,21,2);
        scene.fillRect(8,-24,8,3);
    }

    private static void harbor(Graphics2D scene, Palette colors) {
        scene.setColor(new Color(colors.stone));
        scene.fillRect(-21,-30,42,30);
        scene.setColor(new Color(colors.water));
        scene.fillRect(-18,-27,36,25);
        scene.setColor(new Color(colors.deepWater));
        scene.fillRect(-14,-22,28,17);
        scene.setColor(new Color(0xd0a773));
        scene.fillRect(-21,-28,8,25);
        scene.fillRect(-21,-7,28,5);
        scene.setColor(new Color(0x897252));
        for (int y = -25; y < -2; y += 5) scene.drawLine(-20,y,-14,y);
        scene.setColor(new Color(0xe1d7b2));
        scene.fillRect(2,-22,6,12);
        scene.setColor(new Color(0xc17c68));
        scene.fillRect(3,-20,4,5);
        scene.setColor(new Color(0xb9e0db));
        scene.fillRect(-8,-25,7,1);
        scene.fillRect(9,-6,5,1);
    }

    private static void broadTree(Graphics2D scene, int x, int y, Palette colors, boolean blossom) {
        shadow(scene,x,y,20);
        scene.setColor(new Color(0x74634b));
        scene.fillRect(x-1,y-12,3,13);
        scene.fillRect(x-4,y-2,7,2);
        int dark = blossom ? 0xae7c9a : colors.leaves;
        int mid = blossom ? 0xd99bb6 : colors.leafLight;
        int light = blossom ? 0xf3c4ce : new Color(colors.leafLight).brighter().getRGB();
        var leaves = new Random(31L*x + 71L*y);
        for (int layer = 0; layer < 3; layer++) {
            for (int leaf = 0; leaf < 6; leaf++) {
                int lx = x - 10 + leaves.nextInt(13);
                int ly = y - 18 - layer*3 + leaves.nextInt(5);
                scene.setColor(new Color(dark));
                scene.fillOval(lx,ly,10,8);
                scene.setColor(mix(mid,dark,leaves.nextDouble()*.4));
                scene.fillOval(lx,ly,8,6);
                scene.setColor(mix(mid,light,.55));
                scene.fillRect(lx+2,ly+1,3,1);
            }
        }
    }

    private static void palm(Graphics2D scene, int x, int y, Palette colors) {
        shadow(scene,x,y,17);
        scene.setColor(new Color(0x776749));
        scene.fillRect(x-1,y-16,3,17);
        scene.setColor(new Color(0xbca574));
        for (int row = 0; row < 4; row++) scene.fillRect(x,y-3-row*4,2,1);
        for (int side : new int[] {-1,1}) {
            scene.setColor(new Color(colors.leaves));
            scene.fillPolygon(new int[] {x,x+side*5,x+side*12,x+side*13,x+side*8},
                new int[] {y-18,y-23,y-23,y-17,y-20},5);
            scene.fillPolygon(new int[] {x,x+side*3,x+side*8,x+side*9,x+side*5},
                new int[] {y-18,y-27,y-28,y-23,y-24},5);
            scene.fillPolygon(new int[] {x,x+side*7,x+side*11,x+side*10,x+side*7},
                new int[] {y-18,y-17,y-12,y-8,y-13},5);
            scene.setColor(new Color(colors.leafLight));
            scene.drawLine(x,y-19,x+side*8,y-21);
            scene.drawLine(x,y-19,x+side*6,y-24);
            scene.drawLine(x,y-17,x+side*7,y-14);
        }
        scene.setColor(new Color(colors.leaves));
        scene.fillRect(x-2,y-20,4,5);
    }

    private static void windmill(Graphics2D scene, int x, int y, Palette colors) {
        shadow(scene,x,y,22);
        scene.setColor(new Color(0x75654e));
        scene.fillRect(x-5,y-19,10,20);
        scene.setColor(new Color(0xdbcaa3));
        scene.fillRect(x-4,y-18,7,17);
        scene.setColor(new Color(0xa56b51));
        scene.fillPolygon(new int[] {x-7,x,x+7},new int[] {y-18,y-25,y-18},3);
        scene.setColor(new Color(0x596c65));
        scene.fillRect(x-1,y-8,3,7);
        scene.setColor(new Color(0x655c4c));
        scene.setStroke(new BasicStroke(3));
        scene.drawLine(x-10,y-27,x+10,y-7);
        scene.drawLine(x-10,y-7,x+10,y-27);
        scene.setStroke(new BasicStroke(1));
        scene.setColor(new Color(0xe5ddbc));
        scene.drawLine(x-10,y-27,x+10,y-7);
        scene.drawLine(x-10,y-7,x+10,y-27);
        scene.setColor(new Color(colors.stone));
        scene.fillRect(x-1,y-18,3,3);
    }

    private static void rock(Graphics2D scene, int x, int y, Palette colors) {
        shadow(scene,x,y,15);
        scene.setColor(new Color(colors.stone).darker());
        scene.fillRect(x-5,y-5,11,5);
        scene.fillRect(x-3,y-8,7,7);
        scene.setColor(new Color(colors.stone));
        scene.fillRect(x-4,y-5,8,3);
        scene.fillRect(x-2,y-7,5,3);
        scene.setColor(new Color(colors.light));
        scene.fillRect(x-2,y-7,3,1);
    }

    private static void pool(Graphics2D scene, int x, int y, Palette colors) {
        scene.setColor(new Color(colors.stone));
        scene.fillRect(x-9,y-7,18,8);
        scene.fillRect(x-6,y-9,12,12);
        scene.setColor(new Color(colors.water));
        scene.fillRect(x-7,y-6,14,6);
        scene.fillRect(x-4,y-8,8,10);
        scene.setColor(new Color(0xd4e6d9));
        scene.fillRect(x-4,y-4,7,1);
        scene.fillRect(x,y-7,4,1);
        scene.fillRect(x-2,y-14,2,4);
        scene.fillRect(x,y-19,2,4);
    }

    private static void garden(Graphics2D scene, int x, int y, Palette colors, int country) {
        scene.setColor(new Color(0x8c7951));
        scene.fillRect(x-9,y-14,18,14);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 5; col++) {
                scene.setColor(new Color(colors.leaves));
                scene.fillRect(x-7+col*3,y-11+row*4,2,3);
                scene.setColor(new Color(country == 6 ? row % 2 == 0 ? 0xe1a477 : 0xd07e8e : colors.leafLight));
                scene.fillRect(x-7+col*3,y-12+row*4,2,2);
            }
        }
    }

    private static void crates(Graphics2D scene, int x, int y, Palette colors) {
        shadow(scene,x,y,17);
        scene.setColor(new Color(0x7f8e88));
        scene.fillRect(x-7,y-12,14,12);
        scene.setColor(new Color(0xb3c2b0));
        scene.fillRect(x-6,y-11,12,8);
        scene.setColor(new Color(colors.stone));
        scene.drawRect(x-4,y-9,8,6);
        scene.setColor(new Color(0xded2a7));
        scene.fillRect(x-1,y-10,2,7);
    }

    private static void shadow(Graphics2D scene, int x, int y, int width) {
        scene.setColor(new Color(41,49,71,33));
        scene.fillOval(x-width/3,y-2,width+4,6);
        scene.setColor(new Color(35,42,56,49));
        scene.fillOval(x-width/4,y-2,width-4,4);
    }

    private static void paintLegend(Graphics2D scene, String id) {
        String legend = switch (id) {
            case "L01", "L02" -> "คลิกสถานที่ที่เชื่อมด้วยถนนเพื่อเดิน";
            case "L03" -> "สำรวจด้วยตัวเอง · พื้นที่ยังไม่พบซ่อนอยู่ในหมอก";
            case "L04", "L05" -> "ทางเดินฟรี · เส้นประสีน้ำตาล = สายไฟและงบติดตั้ง";
            case "L06", "L08" -> "ทางเดินฟรี · ลูกศรน้ำแสดงปริมาณ / ความจุท่อ";
            case "L07" -> "ทางเดินฟรี · ลูกศรสีน้ำเงิน = ท่อส่งน้ำ";
            case "L09", "L10", "L11" -> "ทางเดินฟรี · ลูกศรสีส้ม = เงื่อนไขงาน";
            case "L12" -> "ถนนทุกเส้นต้องมีจุดตรวจที่ปลายอย่างน้อยหนึ่งด้าน";
            case "L13" -> "เส้นประม่วง = แนวถนนที่อนุญาตให้สร้าง";
            default -> "ทางเดินฟรี · เส้นสีม่วง = ช่องข้อมูล";
        };
        scene.setColor(new Color(0xfff5df));
        scene.fillRect(28,127,650,25);
        scene.setColor(CanalMapArt.INK);
        scene.setFont(UiFonts.create(Font.BOLD,16));
        scene.drawString(legend,38,145);
    }
}
