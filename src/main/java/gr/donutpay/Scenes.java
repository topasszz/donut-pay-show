package gr.donutpay;

import java.util.Random;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Ta 50 animations. Ena gia kathe 100M. */
final class Scenes {

    static final String[] NAMES = {
        "COIN RAIN", "CONFETTI", "BALLOONS", "LOVE", "BUBBLES", "SNOWFALL", "CASH RAIN", "STAR SHOWER",
        "PAPER PLANES", "FIREFLIES", "ROCKET", "FIREWORKS", "THUNDER", "DISCO", "SLIME PARTY",
        "DIAMOND RAIN", "GHOST PARADE", "TREASURE", "LASER SHOW", "TORNADO", "UFO", "VOLCANO", "TSUNAMI",
        "METEOR SHOWER", "PHOENIX", "THE KING", "GOLDEN CASTLE", "ROCKET ARMY", "THE MATRIX", "PORTAL",
        "DRAGON", "DRAGON FIRE", "MOONRISE", "MOON KING", "MOON CRASH", "GIANT METEOR", "SOLAR SYSTEM",
        "COMET STORM", "ALIEN INVASION", "DEATH LASER", "BLACK HOLE", "SUPERNOVA", "GALAXY", "NUKE",
        "PLANET BOOM", "TWIN DRAGONS", "VOID DRAGON", "NUKE RAIN", "BIG BANG", "MONEY GOD"
    };

    // Poia skini paizei se kathe 100M. 100M=fireworks, 500M=jackpot, 1B=nuke.
    private static final int[] ORDER = {
        11, 17, 15, 12, 50, 10, 13, 18, 20, 43,
        21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36, 37, 38, 39, 40, 41, 42, 44, 45, 46, 47, 48, 49,
        // ULTRA ekdoseis
        30, 31, 35, 36, 40, 41, 44, 45, 46, 47, 48, 49
    };

    static int tier(double amount) {
        return (int) Math.max(0, Math.min(49, amount / 100e6 - 1));
    }

    static String title(int tier) {
        int scene = ORDER[tier];
        String name = scene == 50 ? "JACKPOT" : NAMES[scene];
        return tier >= 38 ? "ULTRA " + name : name;
    }

    void show(int tier) {
        int scene = ORDER[tier];
        // Apalo xromatisto fonto pou skotinia pros ta kato
        int base = hue(tier * 0.13f);
        for (int y = 0; y < h; y += 15) g.fill(-10, y, w + 10, y + 15, argb((int) ((20 + y / 3) * fade), darker(base)));
        glow(cx, 110, 150, base);
        if (scene == 50) jackpot();
        else draw(scene);
        if (tier >= 38) { fireworks(6); fall(COIN, 45, 120, 3); }
        sparkles(40);
    }

    /** 50M - 100M */
    void party() {
        float s = age / 1000f;
        tint(hue(s * 0.12f), 70);
        glow(cx, 130, 170, hue(s * 0.12f + 0.5f));
        rays(cx, 130, 0xFFDD55, 18);
        fireworks(7);
        burst(cx, 130, 200, 220, -1);
        fall(CASH, 45, 110, 3);
        fall(COIN, 35, 90, 3);
        for (int i = 0; i < 8; i++) sprite(STAR, w * (i + 0.5f) / 8, h - 30 - (float) Math.abs(Math.sin(s * 4 + i)) * 45, 4);
        sparkles(60);
    }

    /** Lampakia giro giro pou anavosvinoun (arga, oxi strobo). */
    void lights() {
        int step = (int) (age / 350);
        for (int x = 8, i = 0; x < w; x += 22, i++) {
            bulb(x, 6, i + step);
            bulb(x, h - 6, i + step + 1);
        }
        for (int y = 28, i = 0; y < h - 12; y += 22, i++) {
            bulb(6, y, i + step);
            bulb(w - 6, y, i + step + 1);
        }
    }

    private void bulb(int x, int y, int i) {
        boolean on = i % 2 == 0;
        int c = hue(i * 0.09f);
        if (on) disc(x, y, 8, argb((int) (90 * fade), c), true);
        disc(x, y, 4, on ? c : darker(c));
    }

    private static int darker(int rgb) {
        return (rgb >> 2) & 0x3F3F3F;
    }

    private void glow(float x, float y, float r, int rgb) {
        for (int i = 4; i >= 1; i--) disc(x, y, r * i / 4, argb((int) (16 * fade), rgb), true);
    }

    private void sparkles(int n) {
        for (int i = 0; i < n; i++) {
            float clock = age / 700f + i * 0.137f;
            Random r = rnd(i * 31 + (int) clock);
            int size = (int) (Math.sin(mod(clock, 1) * Math.PI) * 4);
            int x = r.nextInt(w), y = r.nextInt(h);
            g.fill(x - size, y, x + size + 1, y + 1, col(0xFFFFFF));
            g.fill(x, y - size, x + 1, y + size + 1, col(0xFFFFFF));
        }
    }

    private void jackpot() {
        float s = age / 1000f;
        rays(cx, 110, 0xFFDD55, 20);
        g.fill(cx - 100, 62, cx + 100, 158, col(0xAA1122));
        g.fill(cx - 94, 68, cx + 94, 152, col(0xFFD700));
        String[][] icons = {CROWN, DIAMOND, COIN, HEART, STAR};
        for (int i = 0; i < 3; i++) {
            int x = cx - 60 + i * 60;
            g.fill(x - 27, 74, x + 27, 146, col(0xFFFFFF));
            boolean stopped = s > 1.4f + i * 0.8f;
            String[] icon = stopped ? CROWN : icons[(int) (age / 110 + i * 2) % icons.length];
            sprite(icon, x, 110, 5);
        }
        if (s > 3.1f) {
            fountain(cx - 90, 260, 90, 0xFFDD22);
            fountain(cx + 90, 260, 90, 0xFFBB00);
            fall(COIN, 50, 140, 3);
        }
    }

    // Pixel art. Kathe gramma einai ena xroma (des color()).
    private static final String[] COIN = {".yyy.", "yoooy", "yoyoy", "yoooy", ".yyy."};
    private static final String[] HEART = {".rr.rr.", "rwrrrrr", "rrrrrrr", ".rrrrr.", "..rrr..", "...r..."};
    private static final String[] BALLOON = {".rrr.", "rwrrr", "rrrrr", ".rrr.", "..r..", "..a..", ".a...", "..a.."};
    private static final String[] CASH = {"ggggggggg", "gwggwggwg", "ggggggggg"};
    private static final String[] STAR = {"...y...", "..yyy..", "yyywyyy", ".yyyyy.", ".yy.yy.", ".y...y."};
    private static final String[] PLANE = {"ww.......", "wwwww....", "wwwwwwwww", ".aaaa....", ".aa......"};
    private static final String[] ROCKET = {"..r..", ".rrr.", ".www.", ".wcw.", ".www.", ".www.", "rwwwr", "r.a.r"};
    private static final String[] SLIME = {"gggggg", "gkggkg", "gggggg", "ggkkgg", "gggggg"};
    private static final String[] DIAMOND = {".ccccc.", "cwcccbc", ".cwccc.", "..ccc..", "...c..."};
    private static final String[] GHOST = {"..www..", ".wwwww.", "wkwwkww", "wwwwwww", "wwwwwww", "w.w.w.w"};
    private static final String[] CHEST = {".nnnnnnnn.", "nnnnnnnnnn", "yyyyyyyyyy", "nnnnyynnnn", "nnnnnnnnnn", "nnnnnnnnnn"};
    private static final String[] UFO = {"....ccc....", "...cwccc...", ".aaaaaaaaa.", "ayaayaayaay", ".aaaaaaaaa."};
    private static final String[] BIRD = {"r.........r", "rr.......rr", "oorr.y.rroo", ".yoooyoooy.", "...yyyyy...", "....oyo....", "...o.o.o..."};
    private static final String[] CROWN = {"y...y...y", "yy.yyy.yy", "yyyyyyyyy", "yryycyyry", "yyyyyyyyy"};
    private static final String[] CASTLE = {"y.y.....y.y", "yyy.....yyy", "yyyy.y.yyyy", "yoyyyyyyyoy", "yyyyyyyyyyy", "yyyynnnyyyy", "yyyynnnyyyy"};
    private static final String[] DRAGON = {
        ".......pp.............", "......pppp............", ".....pppppp...........", "....pp.pp.pp..........",
        ".......pp....kkk......", "......pppp..kkmkk.....", "k....kkkkkkkkkkkk.....", "kk..kkkkkkkkk.........",
        ".kkkkkkkkkkk..........", "..kkk..k...k.........."};
    private static final String[] ALIEN = {"..g.....g..", "...g...g...", "..ggggggg..", ".gg.ggg.gg.", "ggggggggggg", "g.g.....g.g", "...gg.gg..."};
    private static final String[] BOMB = {"a.a.a", ".aaa.", ".kkk.", "kkkkk", "kykyk", "kkkkk", ".kkk."};

    private final GuiGraphicsExtractor g;
    private final Font font;
    private final int w, h, cx;
    private final long age, seed;
    private final float t, fade;

    Scenes(GuiGraphicsExtractor g, Font font, int w, int h, long age, float t, float fade, long seed) {
        this.g = g;
        this.font = font;
        this.w = w;
        this.h = h;
        this.cx = w / 2;
        this.age = age;
        this.t = t;
        this.fade = fade;
        this.seed = seed;
    }

    void draw(int level) {
        float s = age / 1000f;
        switch (level) {
            case 0 -> fall(COIN, 45, 70, 3);
            case 1 -> { burst(cx, 110, 160, 130, -1); fall(null, 60, 50, 3); }
            case 2 -> rise(BALLOON, 30, 45, 4);
            case 3 -> { rise(HEART, 35, 55, 3); sprite(HEART, cx, 80, 9 + (int) (2 * Math.sin(s * 7))); }
            case 4 -> { for (int i = 0; i < 40; i++) { Random r = rnd(i); ring(r.nextInt(w), h - mod(r.nextInt(h) + s * 50, h), 4 + r.nextInt(10), 0x99DDFF); } }
            case 5 -> { tint(0x99CCFF, 45); dots(250, 35, 0xFFFFFF, false); sprite(STAR, cx, 70, 6); }
            case 6 -> fall(CASH, 70, 90, 3);
            case 7 -> { tint(0x000033, 100); fall(STAR, 40, 130, 3); }
            case 8 -> { across(PLANE, 40, 90, 4); across(PLANE, 90, 140, 3); across(PLANE, 140, 115, 2); }
            case 9 -> { tint(0x001100, 140); for (int i = 0; i < 80; i++) { Random r = rnd(i); disc(r.nextInt(w) + (float) Math.sin(s + i) * 20, r.nextInt(h) + (float) Math.cos(s * 1.3f + i) * 20, 2, 0xDDFF55); } }
            case 10 -> { tint(0x000022, 120); dots(80, 0, 0xFFFFFF, false); float y = h - t * (h + 100); sprite(ROCKET, cx, y, 8); flame(cx, y + 34, 14); }
            case 11 -> { tint(0x000022, 140); fireworks(6); }
            case 12 -> { tint(0x111122, 150); dots(200, 300, 0x6688FF, false); for (int i = 0; i < 3; i++) bolt(w * (i + 1) / 4, i); }
            case 13 -> { for (int i = 0; i < 12; i++) ray(cx, 0, i * 0.26f + (float) Math.sin(s + i) * 0.2f, 320, 5, hue(i / 12f + s * 0.1f)); disc(cx, 25, 20, 0xCCCCCC); for (int x = 0; x < w; x += 30) g.fill(x, h - 24, x + 28, h, col(hue(x * 0.003f + s * 0.2f))); }
            case 14 -> { for (int i = 0; i < 14; i++) { Random r = rnd(i); float y = h - 20 - (float) Math.abs(Math.sin(s * 3 + i)) * (40 + r.nextInt(90)); sprite(SLIME, r.nextInt(w), y, 3 + r.nextInt(4)); } }
            case 15 -> { tint(0x003344, 100); fall(DIAMOND, 55, 100, 4); }
            case 16 -> { tint(0x110022, 130); for (int i = 0; i < 9; i++) sprite(GHOST, mod(i * 80 + s * 90, w + 80) - 40, 70 + (float) Math.sin(s * 3 + i) * 30, 6); }
            case 17 -> { rays(cx, 100, 0xFFDD55, 16); sprite(CHEST, cx, 110, 10); burst(cx, 90, 120, 140, 0xFFDD00); fall(COIN, 30, 110, 3); }
            case 18 -> { tint(0x000000, 160); for (int i = 0; i < 10; i++) ray(i % 2 == 0 ? 0 : w, h, (i % 2 == 0 ? -0.8f : -2.34f) + (float) Math.sin(s * 2 + i) * 0.6f, w, 2, hue(i / 10f)); }
            case 19 -> { tint(0x555555, 110); for (int i = 0; i < 260; i++) { float y = mod(i + s * 40, 260) ; float rad = 8 + (260 - y) * 0.45f; float a = s * 7 + i; disc(cx + (float) (Math.cos(a) * rad + Math.sin(s * 2) * 60), y + (float) Math.sin(a) * 6, 3, 0xBBBBBB); } }
            case 20 -> { tint(0x000022, 160); dots(120, 0, 0xFFFFFF, false); float x = cx + (float) Math.sin(s * 1.5f) * 100; for (int y = 70; y < h; y += 4) g.fill((int) x - (y - 70) / 3 - 8, y, (int) x + (y - 70) / 3 + 8, y + 3, argb((int) (70 * fade), 0x88FF88)); sprite(UFO, x, 60, 7); rise(COIN, 15, 60, 2); }
            case 21 -> { tint(0x440800, 110); for (int y = 0; y < 110; y++) g.fill(cx - 30 - y, h - 110 + y, cx + 30 + y, h - 109 + y, col(0x553322)); fountain(cx, h - 110, 220, 0xFF5500); fountain(cx, h - 110, 80, 0xFFCC00); }
            case 22 -> { float level2 = h - (float) Math.sin(Math.min(1, t * 1.2f) * Math.PI) * 190; for (int x = 0; x < w; x += 3) { int y = (int) (level2 + Math.sin(x * 0.04 + s * 5) * 14); g.fill(x, y, x + 3, h, argb((int) (190 * fade), 0x1166DD)); g.fill(x, y, x + 3, y + 5, col(0xEEFFFF)); } }
            case 23 -> { tint(0x220000, 120); meteors(22, 7); }
            case 24 -> { tint(0x331100, 130); rays(cx, 80, 0xFF6600, 14); sprite(BIRD, cx, 85 + (float) Math.sin(s * 5) * 10, 11); rise(null, 120, 90, 4); }
            case 25 -> { tint(0x330044, 120); rays(cx, 75, 0xFFD700, 20); sprite(CROWN, cx, Math.min(75, -40 + age * 0.15f), 11); fall(COIN, 50, 90, 3); }
            case 26 -> { tint(0x664400, 110); sprite(CASTLE, cx, h - Math.min(1, t * 3) * 130, 22); fireworks(4); }
            case 27 -> { tint(0x000033, 150); for (int i = 0; i < 9; i++) { float x = w * (i + 0.5f) / 9; float y = h + 60 - mod(age * 0.22f + i * 57, h + 160); sprite(ROCKET, x, y, 4); flame(x, y + 18, 6); } }
            case 28 -> { tint(0x000000, 210); for (int x = 4; x < w; x += 12) { Random r = rnd(x); int head = (int) mod(r.nextInt(h) + s * (80 + r.nextInt(120)), h + 100); for (int k = 0; k < 10; k++) g.text(font, String.valueOf((char) ('0' + (x + k + (int) (s * 6)) % 10)), x, head - k * 10, argb((int) ((255 - k * 24) * fade), 0x33FF33)); } }
            case 29 -> { tint(0x110022, 170); for (int i = 0; i < 10; i++) ring(cx, 100, mod(i * 22 + s * 60, 220), hue(0.75f + i * 0.02f)); spiral(cx, 100, 160, 4, 0xCC66FF, -3); }
            case 30 -> { tint(0x1A0033, 130); dragon(mod(s * 130, w + 300) - 150, 75 + (float) Math.sin(s * 3) * 20, 7, false); dots(100, 20, 0xCC55FF, false); }
            case 31 -> { tint(0x330000, 130); float y = 70 + (float) Math.sin(s * 3) * 12; dragon(cx - 110, y, 7, false); for (int i = 0; i < 220; i++) { Random r = rnd(i); float d = mod(r.nextInt(300) + s * 300, 300); disc(cx - 40 + d, y + 10 + (r.nextFloat() - 0.5f) * d * 0.8f, 2 + d / 40, d < 90 ? 0xFFEE55 : d < 200 ? 0xFF7700 : 0xAA2200); } }
            case 32 -> { tint(0x000022, 170); dots(150, 0, 0xFFFFFF, false); moon(cx, h + 60 - Math.min(1, t * 1.8f) * 200, 55); }
            case 33 -> { tint(0x000022, 170); dots(150, 0, 0xFFFFFF, false); rays(cx, 90, 0xCCCCFF, 18); moon(cx, 95, 55); sprite(CROWN, cx, 34 + (float) Math.sin(s * 4) * 4, 8); }
            case 34 -> { tint(0x000022, 140); float k = Math.min(1, t / 0.55f); if (t < 0.55f) moon(w * 0.85f - k * (w * 0.35f), -60 + k * k * 290, 30 + k * 50); else boom(cx, 230, (t - 0.55f) / 0.45f, 0xDDDDDD, 0x888888); }
            case 35 -> { tint(0x220000, 130); float k = Math.min(1, t / 0.5f); if (t < 0.5f) { float x = w * (1 - 0.5f * k), y = -50 + k * 270; for (int i = 14; i > 0; i--) disc(x + i * 14, y - i * 15, 45 - i * 2, i > 7 ? 0xAA2200 : 0xFF8800); disc(x, y, 45, 0x553322); disc(x - 12, y - 8, 9, 0x332211); } else boom(cx, 220, (t - 0.5f) * 2, 0xFFCC00, 0xFF3300); }
            case 36 -> { tint(0x000011, 200); dots(150, 0, 0xFFFFFF, false); disc(cx, 105, 26, 0xFFDD22); int[] c = {0xAAAAAA, 0xFFAA55, 0x3377FF, 0xFF4422, 0xDDBB88, 0x66CCCC}; for (int i = 0; i < c.length; i++) { float r = 45 + i * 24, a = s * (3f / (i + 1)) + i; for (int k = 0; k < 60; k++) g.fill((int) (cx + Math.cos(k / 9.55) * r), (int) (105 + Math.sin(k / 9.55) * r * 0.45), (int) (cx + Math.cos(k / 9.55) * r) + 1, (int) (105 + Math.sin(k / 9.55) * r * 0.45) + 1, col(0x777777)); disc(cx + (float) Math.cos(a) * r, 105 + (float) Math.sin(a) * r * 0.45f, 5 + i % 3 * 3, c[i]); } }
            case 37 -> { tint(0x000033, 180); for (int i = 0; i < 26; i++) { Random r = rnd(i); float d = mod(r.nextInt(900) + s * 320, 900); float x = r.nextInt(w + 300) - d * 0.7f + 200, y = d * 0.6f - 100; for (int k = 0; k < 14; k++) disc(x + k * 7, y - k * 6, 6 - k * 0.4f, k == 0 ? 0xFFFFFF : hue(0.5f + i * 0.01f)); } }
            case 38 -> { tint(0x001a00, 150); for (int row = 0; row < 3; row++) for (int i = 0; i < 8; i++) sprite(ALIEN, w * (i + 0.5f) / 8 + (float) Math.sin(s * 2 + row) * 20, 25 + row * 32 + s * 9, 3); for (int i = 0; i < 14; i++) { Random r = rnd(i); float y = mod(r.nextInt(h) + s * 260, h); int x = r.nextInt(w); g.fill(x, (int) y, x + 3, (int) y + 18, col(0x55FF55)); } }
            case 39 -> { tint(0x000000, 170); float charge = Math.min(1, t / 0.35f); disc(cx, 30, 15 + charge * 25, 0xFF2222); disc(cx, 30, 6 + charge * 14, 0xFFFFFF); if (t > 0.35f) { int beam = (int) (30 + Math.sin(s * 30) * 8); g.fill(cx - beam * 2, 30, cx + beam * 2, h, argb((int) (110 * fade), 0xFF2222)); g.fill(cx - beam, 30, cx + beam, h, col(0xFFDDDD)); for (int i = 0; i < 6; i++) ring(cx, 250, mod(i * 50 + s * 250, 300), 0xFF5533); } }
            case 40 -> { tint(0x000000, 220); spiral(cx, 105, 420, 3, 0xFF8800, 4); spiral(cx, 105, 260, 5, 0x8844FF, 6); disc(cx, 105, 30 + t * 30, 0xFFAA33); disc(cx, 105, 26 + t * 30, 0x000000); }
            case 41 -> { tint(0x000022, 180); if (t < 0.4f) { disc(cx, 105, 30 - t * 60 + (float) Math.sin(s * 25) * 3, 0xFFFFCC); } else { float k = (t - 0.4f) / 0.6f; boom(cx, 105, k, 0x66CCFF, 0xFF55FF); for (int i = 0; i < 24; i++) ray(cx, 105, i * 0.262f, k * 600, 2, 0xFFFFFF); } }
            case 42 -> { tint(0x05001A, 220); dots(200, 0, 0xFFFFFF, false); for (int arm = 0; arm < 4; arm++) for (int i = 0; i < 90; i++) { float a = arm * 1.571f + i * 0.07f + s * 0.9f, r = i * 2.6f; disc(cx + (float) Math.cos(a) * r, 105 + (float) Math.sin(a) * r * 0.55f, 1.5f + (i % 4), hue(0.6f + i * 0.004f)); } disc(cx, 105, 18, 0xFFFFEE); }
            case 43 -> nuke(cx, t, 1);
            case 44 -> { tint(0x000011, 210); dots(150, 0, 0xFFFFFF, false); if (t < 0.45f) { disc(cx, 105, 60, 0x2266DD); disc(cx - 20, 90, 18, 0x33AA44); disc(cx + 22, 118, 22, 0x33AA44); for (int i = 0; i < (int) (t * 20); i++) bolt(cx - 40 + i * 9, i); } else { float k = (t - 0.45f) / 0.55f; boom(cx, 105, k, 0xFF8800, 0x33AA44); for (int i = 0; i < 30; i++) { Random r = rnd(i); float a = r.nextFloat() * 6.28f, d = k * (100 + r.nextInt(300)); disc(cx + (float) Math.cos(a) * d, 105 + (float) Math.sin(a) * d, 4 + r.nextInt(10), i % 2 == 0 ? 0x2266DD : 0x775533); } } }
            case 45 -> { tint(0x220022, 150); float x = mod(s * 140, w + 300) - 150; dragon(x, 50 + (float) Math.sin(s * 3) * 20, 7, false); dragon(w - x, 120 - (float) Math.sin(s * 3) * 20, 7, true); dots(200, 40, 0xFF66FF, false); }
            case 46 -> { tint(0x000000, 220); spiral(cx, 100, 400, 4, 0x8822FF, 5); disc(cx, 100, 45, 0x220044); disc(cx, 100, 36, 0x000000); float a = s * 2.2f; dragon(cx + (float) Math.cos(a) * 150, 90 + (float) Math.sin(a) * 60, 7, Math.sin(a) > 0); }
            case 47 -> { tint(0x331100, 120); for (int i = 0; i < 6; i++) { float k = mod(t * 2.5f + i / 6f, 1); Random r = rnd(i); float x = w * (i + 0.5f) / 6; if (k < 0.5f) sprite(BOMB, x, -40 + k * 2 * 250, 6); else boom(x, 215, (k - 0.5f) * 2, 0xFFCC00, r.nextBoolean() ? 0xFF4400 : 0xFF8800); } }
            case 48 -> { tint(0x000000, 230); if (t < 0.3f) { disc(cx, 105, 3 + (float) Math.sin(s * 40) * 2, 0xFFFFFF); spiral(cx, 105, 120, 2, 0xAAAAFF, 12); } else { float k = (t - 0.3f) / 0.7f; for (int i = 0; i < 600; i++) { Random r = rnd(i); float a = r.nextFloat() * 6.28f, d = k * (40 + r.nextInt(600)); disc(cx + (float) Math.cos(a) * d, 105 + (float) Math.sin(a) * d, 1 + r.nextInt(4), hue(r.nextFloat())); } for (int i = 0; i < 4; i++) ring(cx, 105, k * (200 + i * 90), 0xFFFFFF); } }
            default -> { tint(hue(s * 0.08f), 110); rays(cx, 80, 0xFFD700, 24); fireworks(8); fall(COIN, 80, 140, 4); fall(CASH, 40, 90, 3); dragon(mod(s * 150, w + 300) - 150, 40, 6, false); moon(w - 60, 55, 30); sprite(ROCKET, 50, h - mod(age * 0.2f, h + 80), 6); sprite(CROWN, cx, 70 + (float) Math.sin(s * 4) * 6, 14); }
        }
    }

    // ---------- voithitikes methodoi ----------

    private Random rnd(int i) {
        Random r = new Random(seed + i * 7919L);
        r.nextInt();
        return r;
    }

    private static float mod(float a, float m) {
        return ((a % m) + m) % m;
    }

    private static int argb(int a, int rgb) {
        return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF);
    }

    private int col(int rgb) {
        return argb((int) (255 * fade), rgb);
    }

    private static int hue(float x) {
        return java.awt.Color.HSBtoRGB(x, 0.75f, 1f) & 0xFFFFFF;
    }

    private static int color(char c) {
        return switch (c) {
            case 'r' -> 0xEE3333; case 'o' -> 0xFF9900; case 'y' -> 0xFFDD22; case 'g' -> 0x44CC44;
            case 'c' -> 0x55EEEE; case 'b' -> 0x3377FF; case 'p' -> 0x553377; case 'w' -> 0xFFFFFF;
            case 'a' -> 0x999999; case 'n' -> 0x8B5A2B; case 'm' -> 0xDD55FF; default -> 0x1C1C24;
        };
    }

    private void tint(int rgb, int alpha) {
        g.fill(-10, -10, w + 10, h + 10, argb((int) (alpha * fade), rgb));
    }

    private void sprite(String[] art, float x, float y, int px) {
        sprite(art, x, y, px, false);
    }

    private void sprite(String[] art, float x, float y, int px, boolean flip) {
        int left = (int) x - art[0].length() * px / 2;
        int top = (int) y - art.length * px / 2;
        for (int row = 0; row < art.length; row++) {
            for (int i = 0; i < art[row].length(); i++) {
                char c = art[row].charAt(flip ? art[row].length() - 1 - i : i);
                if (c != '.') g.fill(left + i * px, top + row * px, left + (i + 1) * px, top + (row + 1) * px, col(color(c)));
            }
        }
    }

    private void dragon(float x, float y, int px, boolean flip) {
        sprite(DRAGON, x, y, px, flip);
    }

    private void disc(float x, float y, float r, int rgb) {
        disc(x, y, r, col(rgb), true);
    }

    private void disc(float x, float y, float r, int color, boolean raw) {
        int ir = Math.max(1, (int) r);
        if (x + ir < 0 || x - ir > w || y + ir < 0 || y - ir > h) return;
        int step = ir > 20 ? 2 : 1;
        for (int dy = -ir; dy < ir; dy += step) {
            int half = (int) Math.sqrt(Math.max(0, ir * ir - dy * dy));
            g.fill((int) x - half, (int) y + dy, (int) x + half + 1, (int) y + dy + step, color);
        }
    }

    private void ring(float x, float y, float r, int rgb) {
        int n = Math.min(120, (int) (r * 1.5f) + 8);
        for (int i = 0; i < n; i++) {
            double a = i * 6.2832 / n;
            int px = (int) (x + Math.cos(a) * r), py = (int) (y + Math.sin(a) * r);
            g.fill(px, py, px + 3, py + 3, col(rgb));
        }
    }

    private void ray(float x, float y, float angle, float len, int size, int rgb) {
        for (float d = 0; d < len; d += size) {
            int px = (int) (x + Math.cos(angle) * d), py = (int) (y - Math.abs(0) + Math.sin(angle) * d);
            g.fill(px, py, px + size, py + size, argb((int) (180 * fade), rgb));
        }
    }

    private void rays(float x, float y, int rgb, int n) {
        for (int i = 0; i < n; i++) ray(x, y, i * 6.2832f / n + age / 1500f, 180, 4, rgb);
    }

    private void fall(String[] art, int n, float speed, int px) {
        for (int i = 0; i < n; i++) {
            Random r = rnd(i);
            float x = r.nextInt(w);
            float y = mod(r.nextInt(h + 40) + age / 1000f * speed * (0.6f + r.nextFloat()), h + 40) - 20;
            if (art == null) g.fill((int) x, (int) y, (int) x + 4, (int) y + 4, col(hue(r.nextFloat())));
            else sprite(art, x, y, px);
        }
    }

    private void rise(String[] art, int n, float speed, int px) {
        for (int i = 0; i < n; i++) {
            Random r = rnd(i + 500);
            float x = r.nextInt(w) + (float) Math.sin(age / 400f + i) * 8;
            float y = h + 20 - mod(r.nextInt(h + 40) + age / 1000f * speed * (0.6f + r.nextFloat()), h + 40);
            if (art == null) disc(x, y, 2, r.nextBoolean() ? 0xFF7700 : 0xFFDD22);
            else sprite(art, x, y, px);
        }
    }

    private void dots(int n, float speed, int rgb, boolean big) {
        for (int i = 0; i < n; i++) {
            Random r = rnd(i + 900);
            int x = r.nextInt(w);
            int y = (int) mod(r.nextInt(h) + age / 1000f * speed * (0.5f + r.nextFloat()), h);
            g.fill(x, y, x + (big ? 4 : 2), y + (big ? 4 : 2), col(rgb));
        }
    }

    private void across(String[] art, float y, float speed, int px) {
        float x = mod(age / 1000f * speed * 2 + y, w + 80) - 40;
        sprite(art, x, y + (float) Math.sin(age / 300f + y) * 10, px * 2);
        for (int i = 1; i < 10; i++) g.fill((int) x - 30 - i * 12, (int) y, (int) x - 24 - i * 12, (int) y + 2, col(0xFFFFFF));
    }

    private void burst(float x, float y, int n, float speed, int rgb) {
        float k = mod(age / 1400f, 1);
        for (int i = 0; i < n; i++) {
            Random r = rnd(i + 1300);
            float a = r.nextFloat() * 6.28f, d = k * speed * (0.4f + r.nextFloat());
            int px = (int) (x + Math.cos(a) * d), py = (int) (y + Math.sin(a) * d + k * k * 60);
            g.fill(px, py, px + 4, py + 4, argb((int) (255 * fade * (1 - k)), rgb < 0 ? hue(r.nextFloat()) : rgb));
        }
    }

    private void fireworks(int n) {
        for (int i = 0; i < n; i++) {
            float clock = age / 1200f + i / (float) n;
            float k = mod(clock, 1);
            Random r = rnd(i * 100 + (int) clock);
            float x = 30 + r.nextInt(Math.max(1, w - 60)), y = 30 + r.nextInt(110);
            int c = hue(r.nextFloat());
            for (int j = 0; j < 48; j++) {
                float a = j * 0.131f, d = (float) Math.sqrt(k) * (j % 2 == 0 ? 55 : 35);
                int px = (int) (x + Math.cos(a) * d), py = (int) (y + Math.sin(a) * d + k * k * 30);
                g.fill(px, py, px + 3, py + 3, argb((int) (255 * fade * (1 - k)), c));
            }
        }
    }

    private void bolt(int x, int i) {
        Random r = rnd(i + (int) (age / 250));
        for (int y = 0; y < h; y += 14) {
            int next = x + r.nextInt(31) - 15;
            for (int k = 0; k < 14; k += 2) {
                int px = x + (next - x) * k / 14;
                g.fill(px - 2, y + k, px + 3, y + k + 3, col(0xFFFF99));
            }
            x = next;
        }
    }

    private void flame(float x, float y, int size) {
        for (int i = 0; i < 40; i++) {
            Random r = rnd(i + 1700);
            float d = mod(r.nextInt(80) + age * 0.15f, 80);
            disc(x + (r.nextFloat() - 0.5f) * (size + d / 3), y + d, size / 2f * (1 - d / 90), d < 30 ? 0xFFEE55 : 0xFF6600);
        }
    }

    private void meteors(int n, int size) {
        for (int i = 0; i < n; i++) {
            Random r = rnd(i + 2100);
            float d = mod(r.nextInt(500) + age * 0.3f, 500);
            float x = r.nextInt(w + 200) - d * 0.5f, y = d - 60;
            for (int k = 6; k > 0; k--) disc(x + k * size * 0.6f, y - k * size * 1.1f, size - k * 0.7f, k > 3 ? 0xCC3300 : 0xFF9900);
            disc(x, y, size, 0x664433);
        }
    }

    private void fountain(float x, float y, int n, int rgb) {
        for (int i = 0; i < n; i++) {
            Random r = rnd(i + rgb);
            float k = mod(age / 1300f + r.nextFloat(), 1);
            float px = x + (r.nextFloat() - 0.5f) * 420 * k;
            float py = y - k * (200 + r.nextInt(200)) + k * k * 380;
            disc(px, py, 2 + r.nextInt(3), rgb);
        }
    }

    private void spiral(float x, float y, int n, int arms, int rgb, float spin) {
        for (int i = 0; i < n; i++) {
            Random r = rnd(i + arms * 3000);
            float d = mod(r.nextInt(280) - age * 0.09f, 280);
            float a = (i % arms) * 6.28f / arms + d * 0.025f + age / 1000f * spin + r.nextFloat() * 0.3f;
            int px = (int) (x + Math.cos(a) * d), py = (int) (y + Math.sin(a) * d * 0.65f);
            g.fill(px, py, px + 3, py + 3, col(rgb));
        }
    }

    private void moon(float x, float y, float r) {
        disc(x, y, r, 0xDDDDD0);
        disc(x - r * 0.35f, y - r * 0.25f, r * 0.22f, 0xAAAAA0);
        disc(x + r * 0.3f, y + r * 0.35f, r * 0.18f, 0xAAAAA0);
        disc(x + r * 0.4f, y - r * 0.4f, r * 0.11f, 0xAAAAA0);
    }

    private void boom(float x, float y, float k, int outer, int inner) {
        k = Math.max(0, Math.min(1, k));
        for (int i = 0; i < 70; i++) {
            Random r = rnd(i + 4000);
            float a = r.nextFloat() * 6.28f, d = (float) Math.sqrt(k) * (20 + r.nextInt(160));
            disc(x + (float) Math.cos(a) * d, y + (float) Math.sin(a) * d * 0.7f, 18 * (1 - k) + r.nextInt(5), i % 2 == 0 ? outer : inner);
        }
        ring(x, y, k * 260, 0xFFFFFF);
    }

    private void nuke(float x, float time, int size) {
        tint(0x553300, 130);
        g.fill(-10, h - 30, w + 10, h + 10, col(0x221100));
        if (time < 0.25f) {
            sprite(BOMB, x, -30 + time * 4 * 260, 9);
            return;
        }
        float k = Math.min(1, (time - 0.25f) * 2.2f);
        // Ena mono apalo flash, oxi strobo
        tint(0xFFFFDD, (int) (200 * Math.max(0, 1 - (time - 0.25f) * 6)));
        float top = 230 - k * 165;
        for (float y = top; y < 240; y += 12) disc(x + (float) Math.sin(y + age / 150f) * 4, y, 20 * size, 0xCC5500);
        for (int i = 0; i < 26; i++) {
            Random r = rnd(i + 5000);
            float a = r.nextFloat() * 6.28f, d = r.nextFloat() * 75 * k;
            disc(x + (float) Math.cos(a) * d * 1.4f, top + (float) Math.sin(a) * d * 0.45f, 15 + 16 * k, i % 3 == 0 ? 0xFFCC22 : i % 3 == 1 ? 0xFF6600 : 0xAA3300);
        }
        ring(x, 240, k * 300, 0xFFDDAA);
    }
}
