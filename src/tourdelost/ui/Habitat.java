package tourdelost.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Random;

/** Country-specific vegetation and streetside objects on the small terrain pixel grid. */
final class Habitat {
    private Habitat() { }

    static void paint(Graphics2D scene, int country, int x, int y, Random r) {
        var g = (Graphics2D)scene.create();
        try {
            g.translate(x,y);
            g.setColor(new Color(47,47,63,37));
            g.fillOval(-6,-1,16,4);
            double size = .63 + r.nextDouble()*.42;
            g.scale(r.nextBoolean() ? size : -size,size);
            switch (country) {
                case 1 -> fronds(g,r,0x579251,0xa9bd62,true);          // banana grove
                case 2 -> bamboo(g,r);                                 // shrine planting
                case 3 -> heath(g,r,0x77785c,0xad88a1);                // coastal heather
                case 4 -> basalt(g,r);                                 // volcanic outcrops
                case 5 -> crown(g,r,0x53734e,0x98a85f,9,14,false);    // oak
                case 6 -> crown(g,r,0x769357,0xb4bc71,7,13,true);     // pollarded willow
                case 7 -> crown(g,r,0x536f4a,0x92a45c,11,14,true);    // banyan
                case 8 -> blades(g,r,0x927a4c,0xccaf70);               // dry reed clumps
                case 9 -> cypress(g,r);                                // port promenade
                case 10 -> loadingBay(g,r);                            // concrete works yard
                case 11 -> birches(g,r);
                case 12 -> crown(g,r,0x976b9c,0xdd9bc6,9,15,false);   // flowering ipe
                case 13 -> fronds(g,r,0x497759,0x93b277,false);        // tree fern
                case 14 -> heath(g,r,0x667d65,0xdce6df);               // alpine meadow
                case 15 -> crown(g,r,0x447b66,0x88ac72,12,13,false);  // umbrella canopy
                default -> throw new IllegalArgumentException("Unknown habitat " + country);
            }
        } finally {
            g.dispose();
        }
    }

    private static void crown(Graphics2D g, Random r, int foliage, int light, int width, int height, boolean hanging) {
        line(g,0x705e4a,0,0,1,-height);
        for (int i=0;i<7;i++) {
            int x=r.nextInt(width*2)-width, y=-height-r.nextInt(6);
            line(g,0x785f4d,1,-5,x,y);
            oval(g,foliage,x-4,y-3,9,7);
            oval(g,light,x-4,y-4,6,4);
            if (hanging) line(g,foliage,x+2,y+1,x+1,y+5+r.nextInt(4));
        }
    }

    private static void fronds(Graphics2D g, Random r, int dark, int light, boolean banana) {
        int h=8+r.nextInt(7);
        rect(g,0x7d6745,-1,-h,3,h);
        for (int i=0;i<7;i++) {
            int x=(i-3)*3, y=-h-7+r.nextInt(8);
            g.setColor(new Color(dark));
            g.fillPolygon(new int[]{0,x/2,x,x/2},new int[]{-h,y-3,y+3,y+1},4);
            line(g,light,0,-h,x/2,y-2);
            if (!banana) {
                for (int k=1;k<5;k++) {
                    int tx=x*k/5;
                    int ty=-h+(y+h)*k/5;
                    line(g,light,tx,ty,tx+2,ty+3);
                }
            }
        }
    }

    private static void bamboo(Graphics2D g, Random r) {
        for (int i=0;i<5;i++) {
            int x=i*3-6, h=11+r.nextInt(12);
            line(g,0x648855,x,0,x+1,-h);
            for (int y=3;y<h;y+=4) {
                rect(g,0xc0c887,x,-y,2,1);
                line(g,0x6a965a,x,-y,x+(i%2==0 ? 4 : -4),-y-3);
            }
        }
    }

    private static void heath(Graphics2D g, Random r, int leaves, int flowers) {
        for (int i=0;i<23;i++) {
            int x=r.nextInt(18)-9, y=r.nextInt(5)-4, h=r.nextInt(5)+2;
            line(g,leaves,x,y,x-1,y-h);
            rect(g,flowers,x-1,y-h,2,1);
        }
    }

    private static void basalt(Graphics2D g, Random r) {
        for (int i=0;i<5;i++) {
            int x=i*3-7,h=3+r.nextInt(9);
            rect(g,0x595f63,x,-h,4,h);
            rect(g,0x828584,x,-h,2,h-1);
            rect(g,0xaab09c,x,-h,3,1);
        }
    }

    private static void blades(Graphics2D g, Random r, int shade, int light) {
        for (int i=0;i<12;i++) {
            int x=r.nextInt(15)-7,h=r.nextInt(8)+2;
            line(g,i%3==0 ? light : shade,x/3,0,x,-h);
        }
    }

    private static void cypress(Graphics2D g,Random r) {
        int h=17+r.nextInt(7);
        rect(g,0x74644b,0,-7,2,7);
        oval(g,0x476b5a,-4,-h,9,h-3);
        oval(g,0x719068,-3,-h+2,4,h-8);
        rect(g,0x92a478,-1,-h,2,4);
    }

    private static void birches(Graphics2D g,Random r) {
        for (int x : new int[]{-4,3}) {
            int h=14+r.nextInt(7);
            rect(g,0xe1d9bd,x,-h,2,h);
            for (int y=2;y<h;y+=4) rect(g,0x655e56,x,-y,1,1);
            oval(g,0x839951,x-4,-h-3,9,10);
            oval(g,0xbac36f,x-4,-h-4,6,7);
        }
    }

    private static void loadingBay(Graphics2D g, Random r) {
        if (r.nextBoolean()) {
            rect(g,0x717b78,-7,-4,14,5);
            for (int x=-6;x<7;x+=3) line(g,0xb1b39e,x,-4,x-2,0);
        } else {
            rect(g,0x77847d,-8,-2,16,3);
            for (int x : new int[]{-6,4}) {
                rect(g,0xd19a4e,x,-7,3,7);
                rect(g,0xe7d5aa,x,-5,3,2);
            }
        }
    }

    static void landmarkDetail(Graphics2D g,int country) {
        switch (country) {
            case 1 -> { // Temple landing with mooring posts and steps
                for (int y=0;y<4;y++) rect(g,0xb59063,-15+y,-y*3,30-y*2,2);
                for (int x : new int[]{-15,14}) rect(g,0x82694d,x,-13,2,15);
            }
            case 2 -> { // Stone lantern beside the sakura garden
                rect(g,0x7d8277,-6,-2,12,3);
                rect(g,0x979c89,-2,-11,4,10);
                rect(g,0x646e66,-5,-17,10,7);
                rect(g,0xf2d892,-3,-15,6,3);
                rect(g,0x777f72,-8,-18,16,2);
                rect(g,0x9da28d,-4,-21,8,3);
            }
            case 4 -> { // Fish drying rack
                for (int x : new int[]{-14,12}) rect(g,0x816e55,x,-17,2,18);
                rect(g,0x9e8869,-15,-17,30,2);
                for (int x=-10;x<13;x+=5) {
                    line(g,0x776b59,x,-15,x,-11);
                    oval(g,0xbac4ae,x-1,-12,3,7);
                }
            }
            case 5 -> { // Railway buffers
                for (int x : new int[]{-7,7}) {
                    rect(g,0x939086,x,-18,2,20);
                    rect(g,0x7b6654,x,-13,3,7);
                }
                for (int y=-17;y<0;y+=5) rect(g,0x83745d,-10,y,22,2);
                rect(g,0xa45647,-11,-13,24,3);
                rect(g,0xe4d8ac,-4,-13,8,2);
            }
            case 7 -> { // Settling basin with descending masonry steps
                rect(g,0xaa9476,-15,-13,31,15);
                for (int i=0;i<3;i++) rect(g,0xcebb96,-14+i*2,-12+i*2,28-i*4,1);
                rect(g,0x909c79,-8,-6,17,6);
                rect(g,0xc4c5a0,-4,-4,7,1);
            }
            case 10 -> { // Forklift parked at the warehouse
                rect(g,0xb38c46,-13,-10,16,8);
                rect(g,0x587578,-7,-18,7,8);
                rect(g,0x9ac0ba,-6,-16,4,4);
                rect(g,0x535f61,4,-16,2,17);
                rect(g,0x657076,4,-1,11,2);
                oval(g,0x4d5456,-12,-4,6,6);
                oval(g,0x4d5456,-1,-4,5,5);
            }
            case 11 -> { // Cycle stands outside the municipal school
                for (int x : new int[]{-10,2}) {
                    g.setColor(new Color(0x64716c));
                    g.drawOval(x-4,-7,7,7);
                    g.drawOval(x+4,-7,7,7);
                    line(g,0xc3795e,x,-4,x+4,-9);
                    line(g,0xc3795e,x+4,-9,x+7,-4);
                }
            }
            case 12 -> { // Festival percussion platform
                rect(g,0xa68458,-17,-2,34,4);
                for (int x : new int[]{-11,0,10}) {
                    rect(g,x==0 ? 0x5d9991 : 0xc36d64,x-3,-9,7,8);
                    oval(g,0xe7c78d,x-3,-11,7,4);
                    line(g,0xe8b568,x-2,-7,x+2,-2);
                }
            }
            case 15 -> { // Sheltered city plaza
                for (int x : new int[]{-13,12}) rect(g,0x687f75,x,-14,2,15);
                rect(g,0x547e75,-16,-17,33,4);
                for (int x=-13;x<15;x+=4) rect(g,0x98b9a1,x,-19,2,3);
                rect(g,0xaf9068,-10,-6,21,3);
            }
            default -> throw new IllegalArgumentException("Unknown landmark detail " + country);
        }
    }

    static void corner(Graphics2D g,int country,boolean right) {
        g.setColor(new Color(55,56,50,40));
        g.fillOval(-14,-1,30,5);
        if (country == 1 && right) {
            // A striped fruit awning overlooking the floating market.
            rect(g,0x705745,-12,-9,2,12);
            rect(g,0x705745,10,-9,2,12);
            for (int i=0;i<6;i++) {
                int x=-15+i*5;
                rect(g,i%2==0 ? 0xb6624c : 0xe6c990,x,-13,5,6);
                rect(g,i%2==0 ? 0x974c42 : 0xccad80,x,-7,5,2);
            }
            rect(g,0x996b46,-12,-2,25,3);
            for (int x=-10;x<=7;x+=4) oval(g,x<0 ? 0xe5b552 : 0xa6af55,x,-5,4,3);
        } else if (country == 7 && right) {
            // Stepped stone water garden with marigold planters.
            oval(g,0xa88766,-15,-9,31,12);
            oval(g,0xd0b58a,-13,-9,27,9);
            oval(g,0x679996,-10,-8,21,6);
            rect(g,0xbad1b4,-6,-6,8,1);
            for (int x : new int[]{-13,10}) {
                rect(g,0xa96c50,x,-6,5,5);
                oval(g,0x668453,x-1,-10,7,6);
                rect(g,0xe2a143,x,-11,3,3);
            }
        } else if (country == 9 && right) {
            // Harbour promenade with a life ring and a coil of mooring rope.
            rect(g,0xa88a68,-15,-3,31,6);
            for (int x=-13;x<=11;x+=6) rect(g,0xc4ab85,x,-3,1,6);
            rect(g,0x706359,-10,-13,2,14);
            oval(g,0xc46950,-14,-14,10,10);
            oval(g,0xe4d6ad,-12,-12,6,6);
            oval(g,0x8c9386,-11,-11,4,4);
            oval(g,0x97764e,3,-4,10,5);
            rect(g,0xd5bb85,5,-3,6,1);
        } else {
            Random r = new Random(country*131L+(right ? 27 : 58));
            for (int i=0;i<3;i++) {
                var sprig=(Graphics2D)g.create();
                try {
                    sprig.translate(-10+i*9, i%2==0 ? 0 : 2);
                    sprig.scale(.49+r.nextDouble()*.12,.48+r.nextDouble()*.11);
                    paint(sprig,country,0,0,r);
                } finally {
                    sprig.dispose();
                }
            }
        }
    }

    private static void rect(Graphics2D g,int rgb,int x,int y,int w,int h) {
        g.setColor(new Color(rgb));
        g.fillRect(x,y,w,h);
    }

    private static void oval(Graphics2D g,int rgb,int x,int y,int w,int h) {
        g.setColor(new Color(rgb));
        g.fillOval(x,y,w,h);
    }

    private static void line(Graphics2D g,int rgb,int x,int y,int x2,int y2) {
        g.setColor(new Color(rgb));
        g.drawLine(x,y,x2,y2);
    }
}
