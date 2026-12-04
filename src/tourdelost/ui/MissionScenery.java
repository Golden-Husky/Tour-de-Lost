package tourdelost.ui;

import java.awt.Color;
import java.awt.Graphics2D;

/** Small looping scenes beside the mission locations, drawn behind the graph. */
final class MissionScenery {
    private static final int INK = 0x485053, WOOD = 0x926742, SUN = 0xf2cb86;
    private static final int RED = 0xc6564c, TEAL = 0x518e93, METAL = 0x93a9a4;

    private MissionScenery() { }

    static void paint(Graphics2D g, String id, int frame) {
        double angle = frame * Math.PI / 12;
        int sway = (int)Math.round(2 * Math.sin(angle));
        if (id.equals("L01") || id.equals("L14")) {
            boolean rain = id.equals("L01");
            g.setColor(rain ? new Color(180,223,236,190) : new Color(245,251,247,220));
            for (int i = 0; i < 9; i++) {
                int x = -15 + (i*17 + frame/3)%30;
                int y = -18 + (i*11 + frame*(rain ? 2 : 1))%24;
                if (rain) g.drawLine(x,y,x-1,y+2);
                else g.fillRect(x+sway,y,1,1);
            }
        }
        switch (id) {
            case "L01" -> marketBoat(g,sway);
            case "L13" -> {
                g.translate(0,sway);
                // The port launch has a cabin, bow and stern wash.
                g.setColor(new Color(INK));
                g.fillPolygon(new int[]{-3,0,4,4,-3},new int[]{-7,-12,-7,9,9},5);
                box(g,0xeaad60,-2,-7,5,13);
                box(g,0xf0ead9,-2,-6,5,5);
                box(g,TEAL,-1,-5,3,2);
                box(g,0xc2e3dc,-3,10,2,2);
                box(g,0xc2e3dc,3,10,2,2);
            }
            case "L02", "L12" -> festival(g,sway,id.equals("L02"));
            case "L03" -> {
                for (int i = 0; i < 3; i++) {
                    int drift = (int)(3 * Math.sin(angle + i));
                    g.setColor(new Color(222,237,240,145-i*26));
                    g.fillRect(-15+drift+i*2,-12+i*5,28-i*4,2);
                    g.fillRect(-11+drift+i*2,-13+i*5,18,1);
                }
            }
            case "L04" -> {
                box(g,INK,-12,-4,23,6);
                box(g,METAL,-11,-5,21,3);
                for (int i = 0; i < 3; i++) {
                    int rise = (frame+i*5)%15;
                    g.setColor(new Color(240,247,239,205-rise*8));
                    g.fillRect(-7+i*5+sway,-6-rise,3+rise/3,2);
                }
            }
            case "L05" -> {
                box(g,WOOD,-12,-1,24,4);
                wheel(g,-3,-6,8,angle/5,WOOD);
                box(g,SUN,5,-3,8,2);
            }
            case "L06" -> {
                box(g,TEAL,-14,-3,29,8);
                box(g,WOOD,-11,-12,3,15);
                box(g,WOOD,6,-12,3,15);
                box(g,SUN,-13,-12,24,2);
                wheel(g,-1,-5,7,angle/2,0xb9946d);
                box(g,0xc8e9df,7+frame%5,2,4,1);
            }
            case "L07" -> {
                box(g,0x718a78,-15,-5,30,12);
                box(g,0xa48a59,-13,-4,26,9);
                box(g,INK,-11,-12,6,11);
                box(g,METAL,-10,-13,10,4);
                box(g,TEAL,-3,-9,3,9);
                for (int i=0;i<3;i++) {
                    int x = (frame+i*8)%24;
                    box(g,0xcdbb84,-12+x,i+1,3,1);
                }
            }
            case "L08" -> {
                box(g,0xb49967,-16,-11,32,17);
                box(g,0x926c47,-15,-10,30,15);
                for (int r=0;r<3;r++) {
                    box(g,TEAL,-15,-9+r*5,30,1);
                    box(g,0xbadcd5,-15+(frame+r*5)%24,-9+r*5,4,1);
                    for (int x=-12;x<15;x+=6) {
                        int y=-7+r*5;
                        int stalk=x+(r%2);
                        box(g,0x4b6437,stalk-1,y,4,1);
                        box(g,0x60834e,stalk,y-2,1,3);
                        box(g,0x719550,stalk+1,y-2,2,1);
                        box(g,(x+r)%3==0 ? 0xe0bd68 : 0xb2c76c,stalk-1,y-3,1,2);
                    }
                }
            }
            case "L09" -> {
                box(g,INK,-13,1,27,4);
                box(g,WOOD,-10,-17,4,19);
                box(g,SUN,-12,-18,25,3);
                int hook = 1+sway*3;
                box(g,INK,hook,-15,1,9);
                box(g,RED,hook-3,-7,8,5);
                box(g,SUN,hook,-7,2,5);
            }
            case "L10" -> {
                box(g,INK,-15,-3,30,5);
                box(g,METAL,-12,2,2,4);
                box(g,METAL,10,2,2,4);
                for (int i=0;i<2;i++) {
                    int x=-14+(frame+i*12)%24;
                    box(g,WOOD,x,-9,7,6);
                    box(g,SUN,x+2,-9,2,5);
                }
            }
            case "L11", "L15" -> {
                boolean radio=id.equals("L15");
                box(g,INK,-8,-13,16,18);
                box(g,METAL,-7,-12,14,15);
                for (int i=0;i<3;i++) {
                    box(g,INK,-5,-10+i*4,10,2);
                    box(g,(frame/3+i)%3==0 ? SUN : TEAL,2,-10+i*4,2,1);
                }
                if (radio) {
                    box(g,INK,2,-19,1,7);
                    box(g,RED,1,-19,3,2);
                    int d=2+(frame/2)%5;
                    box(g,TEAL,3+d,-18,1,3);
                    box(g,TEAL,1-d,-18,1,3);
                }
            }
            case "L14" -> {
                box(g,INK,-1,-17,2,21);
                box(g,METAL,-6,3,12,2);
                wheel(g,0,-13,6,angle,TEAL);
            }
            default -> throw new IllegalArgumentException("Unknown mission scenery " + id);
        }
    }

    private static void wheel(Graphics2D g,int x,int y,int radius,double angle,int rim) {
        g.setColor(new Color(rim));
        g.fillOval(x-radius,y-radius,2*radius+1,2*radius+1);
        g.setColor(new Color(INK));
        g.drawOval(x-radius,y-radius,2*radius,2*radius);
        for (int i=0;i<3;i++) {
            double a=angle+i*2*Math.PI/3;
            int tx=x+(int)Math.round((radius-1)*Math.cos(a));
            int ty=y+(int)Math.round((radius-1)*Math.sin(a));
            g.drawLine(x,y,tx,ty);
        }
        box(g,SUN,x-1,y-1,3,3);
    }

    private static void festival(Graphics2D g,int sway,boolean lanterns) {
        box(g,WOOD,-14,-17,2,21);
        box(g,WOOD,13,-17,2,21);
        g.setColor(new Color(INK));
        g.drawLine(-13,-16,0,-13);
        g.drawLine(0,-13,14,-16);
        int[] colors = lanterns ? new int[]{RED,SUN,RED} : new int[]{TEAL,SUN,RED};
        for (int i=0;i<3;i++) {
            int x=-9+9*i, y=i==1 ? -13 : -15;
            if (lanterns) {
                box(g,colors[i],x+sway/2,y+1,5,6);
                box(g,WOOD,x+1+sway/2,y+7,3,1);
            } else {
                g.setColor(new Color(colors[i]));
                g.fillPolygon(new int[]{x-2,x+4,x+sway},new int[]{y,y,y+7},3);
            }
        }
    }

    private static void marketBoat(Graphics2D g,int sway) {
        g.translate(0,sway);
        box(g,0xacdae0,-5,-12,2,6);
        box(g,0xacdae0,5,4,2,4);
        box(g,INK,-4,-10,9,17);
        box(g,WOOD,-3,-12,7,21);
        box(g,RED,-3,-5,7,9);
        box(g,SUN,-2,-4,5,3);
        box(g,INK,0,9,1,2);
    }

    private static void box(Graphics2D g,int rgb,int x,int y,int w,int h) {
        g.setColor(new Color(rgb));
        g.fillRect(x,y,w,h);
    }
}
