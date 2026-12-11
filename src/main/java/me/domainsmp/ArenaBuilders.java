package me.domainsmp;

import org.bukkit.Material;

import static org.bukkit.Material.*;

/** Her domain için kendine özgü arena yapıları. */
public final class ArenaBuilders {
    private ArenaBuilders() {}
    private static final AbilityType EX = AbilityType.EXECUTION, RA = AbilityType.RAGNAROK, RI = AbilityType.RIFT, VO = AbilityType.VOID;
    private static final Material[] RAINBOW = {RED_CONCRETE, ORANGE_CONCRETE, YELLOW_CONCRETE, LIME_CONCRETE, CYAN_CONCRETE, BLUE_CONCRETE, PURPLE_CONCRETE};

    private static int x(double r, double ang) { return (int) Math.round(Math.cos(ang) * r); }
    private static int z(double r, double ang) { return (int) Math.round(Math.sin(ang) * r); }

    public static void build(Arena a, Domain d) {
        switch (d.key) {
            case "EXECUTION" -> execution(a, 0, 0, 0, 3.0);
            case "RAGNAROK" -> ragnarok(a, 0, 0, 0, 3.0);
            case "RIFT" -> rift(a, 0, 0, 0, 2.4, false);
            case "VOID" -> voidArena(a, 0, 0, 0, 2.0);
            case "EXECUTION+RAGNAROK" -> bloodApocalypse(a);
            case "EXECUTION+RIFT" -> fracturedFuneral(a);
            case "EXECUTION+VOID" -> bloodVoid(a);
            case "RAGNAROK+RIFT" -> worldFracture(a);
            case "RAGNAROK+VOID" -> singularity(a);
            case "RIFT+VOID" -> infiniteNothing(a);
            case "EXECUTION+RAGNAROK+RIFT" -> chaosParadise(a);
            case "EXECUTION+RAGNAROK+VOID" -> endOfBlood(a);
            case "EXECUTION+RIFT+VOID" -> eternalNightmare(a);
            case "RAGNAROK+RIFT+VOID" -> collapseOfReality(a);
            default -> zero(a);
        }
        if (a.enemySpots.isEmpty())
            for (int i = 0; i < 8; i++) a.enemy(x(14, i * Math.PI / 4), 0, z(14, i * Math.PI / 4));
        if (a.ownerSpots.isEmpty()) a.owner(null, 0, 0, 0);
        if (a.throne == null) a.throne = a.ownerSpots.get(0);
    }

    // ================================================================ TEMEL ADALAR
    /** Kızıl mezarlık + infaz sunağı */
    static void execution(Arena a, int ox, int oy, int oz, double s) {
        int R = (int) (16 * s);
        a.disc(ox, oy, oz, R, 2, RED_NETHER_BRICKS, CRACKED_NETHER_BRICKS, NETHER_BRICKS, BLACKSTONE, NETHER_WART_BLOCK);
        for (int i = 0; i < 6; i++) {
            double ang = a.rnd.nextDouble() * 6.283, r = R * (0.3 + 0.5 * a.rnd.nextDouble());
            a.disc(ox + x(r, ang), oy, oz + z(r, ang), 2 + a.rnd.nextInt(2), 1, i % 3 == 0 ? MAGMA_BLOCK : RED_CONCRETE);
        }
        for (int ring = 0; ring < 2; ring++) {
            int n = ring == 0 ? 16 : 9;
            double rr = R * (ring == 0 ? 0.72 : 0.45);
            for (int i = 0; i < n; i++) { double ang = i * 2 * Math.PI / n + ring * 0.2; a.tomb(ox + x(rr, ang), oy, oz + z(rr, ang)); }
        }
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI / 3 + 0.3;
            a.deadTree(ox + x(R * 0.88, ang), oy, oz + z(R * 0.88, ang), 7 + a.rnd.nextInt(4), CRIMSON_STEM, SHROOMLIGHT);
        }
        int p = (int) (2 * s);
        a.disc(ox, oy + 1, oz, p + 2, 1, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE);
        a.disc(ox, oy + 2, oz, p + 1, 1, POLISHED_BLACKSTONE_BRICKS, RED_NETHER_BRICKS);
        a.disc(ox, oy + 3, oz, p, 1, POLISHED_BLACKSTONE, CRACKED_POLISHED_BLACKSTONE_BRICKS);
        a.column(ox, oy + 4, oz, 3, POLISHED_BLACKSTONE);
        a.line(ox - 3, oy + 7, oz, ox + 3, oy + 7, oz, 1, GOLD_BLOCK);
        a.column(ox, oy + 8, oz, 10, WHITE_CONCRETE);
        a.block(ox, oy + 18, oz, QUARTZ_BLOCK);
        for (int k = 0; k < 4; k++) {
            double ang = Math.PI / 4 + k * Math.PI / 2;
            int tx = ox + x(R * 0.86, ang), tz = oz + z(R * 0.86, ang);
            a.cyl(tx, oy + 1, tz, 2, 9, BLACKSTONE, POLISHED_BLACKSTONE_BRICKS);
            a.disc(tx, oy + 10, tz, 3.2, 1, RED_NETHER_BRICKS);
            a.block(tx + 3, oy + 11, tz, SHROOMLIGHT); a.block(tx - 3, oy + 11, tz, SHROOMLIGHT);
            a.block(tx, oy + 11, tz + 3, SHROOMLIGHT); a.block(tx, oy + 11, tz - 3, SHROOMLIGHT);
            a.anchor(tx, oy + 10, tz);
            a.pad(ox + x(R * 0.5, k * Math.PI / 2), oy, oz + z(R * 0.5, k * Math.PI / 2));
        }
        for (int i = 0; i < 8; i++) a.enemy(ox + x(R * 0.78, i * Math.PI / 4 + 0.2), oy, oz + z(R * 0.78, i * Math.PI / 4 + 0.2));
        for (int i = 0; i < 10; i++) a.lamp(ox + x(R * 0.6, i * Math.PI / 5), oy, oz + z(R * 0.6, i * Math.PI / 5), 3, POLISHED_BLACKSTONE_BRICKS, SOUL_LANTERN);
        for (int i = 0; i < 4; i++) a.brazier(ox + x(p + 3, i * Math.PI / 2 + 0.8), oy, oz + z(p + 3, i * Math.PI / 2 + 0.8), SOUL_CAMPFIRE);
        a.owner(EX, ox + 1, oy + 3, oz);
        a.anchor(ox, oy + 18, oz);
    }

    /** Yıkık kolezyum + altın taht + yüzen kayalar */
    static void ragnarok(Arena a, int ox, int oy, int oz, double s) {
        int R = (int) (16 * s);
        a.disc(ox, oy, oz, R, 3, BLACKSTONE, POLISHED_BLACKSTONE, GILDED_BLACKSTONE, BASALT, SMOOTH_BASALT);
        for (int k = 0; k < 8; k++) {
            double ang = k * Math.PI / 4;
            a.line(ox, oy, oz, ox + x(R * 0.95, ang), oy, oz + z(R * 0.95, ang), 1, GOLD_BLOCK);
        }
        for (int i = 0; i < 10; i++) {
            double ang = i * 2 * Math.PI / 10;
            int px = ox + x(R * 0.82, ang), pz = oz + z(R * 0.82, ang), h = 7 + a.rnd.nextInt(8);
            a.cyl(px, oy + 1, pz, 1.6, h, POLISHED_BASALT, BASALT);
            a.cyl(px, oy + h + 1, pz, 2.3, 1, GOLD_BLOCK);
            a.anchor(px, oy + h + 1, pz);
        }
        for (int i = 0; i < 4; i++) {
            double ang = i * Math.PI / 2 + 0.7;
            a.line(ox + x(R * 0.3, ang), oy + 1, oz + z(R * 0.3, ang), ox + x(R * 0.6, ang + 0.3), oy + 1, oz + z(R * 0.6, ang + 0.3), 2, BASALT);
        }
        int p = (int) (2.2 * s);
        a.disc(ox, oy + 1, oz, p + 3, 1, GILDED_BLACKSTONE, POLISHED_BLACKSTONE_BRICKS);
        a.disc(ox, oy + 2, oz, p + 1, 1, GILDED_BLACKSTONE, BLACKSTONE);
        a.disc(ox, oy + 3, oz, p, 1, POLISHED_BLACKSTONE_BRICKS, GOLD_BLOCK);
        a.disc(ox, oy + 4, oz, Math.max(2, p - 1), 1, GILDED_BLACKSTONE);
        a.column(ox - 1, oy + 5, oz, 3, GOLD_BLOCK);
        a.block(ox, oy + 5, oz - 1, GOLD_BLOCK); a.block(ox, oy + 5, oz + 1, GOLD_BLOCK);
        for (int k = 0; k < 6; k++) {
            double ang = k * Math.PI / 3 + 0.4;
            int rx = ox + x(R * 0.55, ang), rz = oz + z(R * 0.55, ang), ry = oy + 14 + a.rnd.nextInt(9), rr = 3 + a.rnd.nextInt(3);
            a.ball(rx, ry, rz, rr, BLACKSTONE, GILDED_BLACKSTONE, BASALT);
            a.icone(rx, ry - rr, rz, rr - 1, 6, BLACKSTONE, RAW_GOLD_BLOCK);
            a.anchor(rx, ry + rr, rz);
            a.pad(ox + x(R * 0.4, ang), oy, oz + z(R * 0.4, ang));
        }
        for (int i = 0; i < 3; i++) a.disc(ox + x(R * 0.7, i * 2.1), oy, oz + z(R * 0.7, i * 2.1), 2, 1, MAGMA_BLOCK);
        for (int i = 0; i < 8; i++) a.enemy(ox + x(R * 0.68, i * Math.PI / 4 + 0.4), oy, oz + z(R * 0.68, i * Math.PI / 4 + 0.4));
        for (int i = 0; i < 8; i++) a.brazier(ox + x(p + 5, i * Math.PI / 4), oy, oz + z(p + 5, i * Math.PI / 4), CAMPFIRE);
        for (int i = 0; i < 8; i++) a.lamp(ox + x(R * 0.5, i * Math.PI / 4 + 0.4), oy, oz + z(R * 0.5, i * Math.PI / 4 + 0.4), 3, GILDED_BLACKSTONE, LANTERN);
        a.owner(RA, ox + 1, oy + 4, oz);
    }

    private static void island(Arena a, int x0, int y0, int z0, int r, boolean grave) {
        a.disc(x0, y0, z0, r, 2, PURPUR_BLOCK, AMETHYST_BLOCK, END_STONE_BRICKS);
        a.icone(x0, y0 - 2, z0, r, r * 2 + 3, AMETHYST_BLOCK, OBSIDIAN, CRYING_OBSIDIAN);
        a.cone(x0 + r / 2, y0 + 1, z0, 1.4, 5, AMETHYST_BLOCK);
        a.block(x0 - r / 2, y0 + 1, z0, SEA_LANTERN);
        a.block(x0, y0 + 1, z0 + r / 2, SEA_LANTERN);
        if (grave && r >= 3) { a.tomb(x0 - 1, y0, z0 - 1); a.deadTree(x0 + 1, y0, z0 + 1, 5, CRIMSON_STEM, SHROOMLIGHT); }
    }

    /** Yüzen kristal adalar + cam kırıkları */
    static void rift(Arena a, int ox, int oy, int oz, double s, boolean grave) {
        int R0 = (int) (6 * s);
        island(a, ox, oy, oz, R0, grave);
        a.owner(RI, ox, oy, oz);
        int hub = a.portal(ox + 2, oy, oz + 2);
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4 + 0.3, rr = (14 + a.rnd.nextInt(6)) * s;
            int ix = ox + x(rr, ang), iz = oz + z(rr, ang), iy = oy + a.rnd.nextInt(18) - 6, r = (int) (2.5 * s) + a.rnd.nextInt(2);
            island(a, ix, iy, iz, r, grave);
            a.enemy(ix, iy, iz);
            a.anchor(ix, iy, iz);
            int pi = a.portal(ix - 1, iy, iz - 1);
            a.dest(pi, hub);
            a.dest(hub, pi);
            a.pad(ix + x(r - 1.5, ang + Math.PI), iy, iz + z(r - 1.5, ang + Math.PI));
        }
        for (int i = 0; i < 10; i++) {
            double ang = a.rnd.nextDouble() * 6.283, rr = (6 + a.rnd.nextInt(14)) * s;
            a.pane(ox + x(rr, ang), oy + a.rnd.nextInt(14), oz + z(rr, ang), 8, 10, a.rnd.nextInt(180), i % 2 == 0 ? PURPLE_STAINED_GLASS : BLACK_STAINED_GLASS);
        }
    }

    /** Sonsuz boşluk: küçük merkez platform, ince sütunlar, spiral basamak taşları */
    static void voidArena(Arena a, int ox, int oy, int oz, double s) {
        a.disc(ox, oy, oz, (int) (5 * s), 1, OBSIDIAN, CRYING_OBSIDIAN, BLACK_CONCRETE);
        a.ring(ox, oy, oz, (int) (5 * s) + 1, 1, 1, SEA_LANTERN, OBSIDIAN);
        a.owner(VO, ox, oy, oz);
        for (int k = 0; k < 6; k++) a.lift(ox + x((int) (5 * s) - 1.5, k * Math.PI / 3), oy, oz + z((int) (5 * s) - 1.5, k * Math.PI / 3), 26);
        for (int i = 0; i < 10; i++) {
            double ang = i * 2 * Math.PI / 10 + a.rnd.nextDouble() * 0.4, rr = (14 + a.rnd.nextInt(12)) * s;
            int px = ox + x(rr, ang), pz = oz + z(rr, ang), top = oy + a.rnd.nextInt(18) - 8;
            a.cyl(px, top - 16, pz, 1.2, 16, OBSIDIAN, DEEPSLATE);
            a.disc(px, top, pz, 2.5, 1, SCULK, OBSIDIAN);
            a.icone(px, top - 17, pz, 1.5, 8, OBSIDIAN);
            a.enemy(px, top, pz);
            a.anchor(px, top, pz);
            a.lift(px + 1, top, pz, 18);
        }
        for (int i = 0; i < 24; i++) {
            double ang = i * 0.55, rr = 7 * s + i * 0.7 * s;
            a.disc(ox + x(rr, ang), oy + i / 2, oz + z(rr, ang), 1.3, 1, SCULK, DEEPSLATE_TILES);
            if (i % 4 == 0) a.anchor(ox + x(rr, ang), oy + i / 2, oz + z(rr, ang));
        }
        a.shell(ox, oy + 30, oz, 4, BLACK_CONCRETE);
        a.ring(ox, oy + 30, oz, 8, 1, 1, PURPLE_STAINED_GLASS);
    }

    // ================================================================ BİRLEŞİK ARENALAR
    private static void obelisks(Arena a, int n, double rad, int h, Material body, Material light) {
        for (int i = 0; i < n; i++) {
            double ang = i * 2 * Math.PI / n;
            int px = x(rad, ang), pz = z(rad, ang);
            a.cyl(px, 1, pz, 1.4, h, body);
            a.cyl(px, h + 1, pz, 1.9, 1, GOLD_BLOCK);
            a.block(px, h + 2, pz, light);
            a.anchor(px, h + 1, pz);
        }
    }

    static void bloodApocalypse(Arena a) {
        execution(a, -22, 0, 0, 2.0);
        ragnarok(a, 22, 0, 0, 2.0);
        a.cone(0, 1, 0, 4, 12, RED_CONCRETE, RED_NETHER_BRICKS);
        a.disc(0, 0, 0, 7, 1, GILDED_BLACKSTONE, RED_CONCRETE);
        obelisks(a, 14, 58, 14, BLACKSTONE, SHROOMLIGHT);
        for (int i = 0; i < 6; i++) a.pad(x(20, i * Math.PI / 3 + 0.5), 0, z(20, i * Math.PI / 3 + 0.5));
    }

    static void fracturedFuneral(Arena a) {
        rift(a, 0, 0, 0, 2.3, true);
        for (int i = 0; i < 8; i++) a.pane(x(20, i * 0.8), 2 + i, z(20, i * 0.8), 9, 11, i * 25, RED_STAINED_GLASS);
        for (int i = 0; i < 6; i++) a.icone(x(30, i), 25 + i * 2, z(30, i), 3, 9, CRIMSON_STEM, SHROOMLIGHT);
    }

    static void bloodVoid(Arena a) {
        a.ring(0, 0, 0, 36, 18, 2, RED_NETHER_BRICKS, CRACKED_NETHER_BRICKS, BLACKSTONE);
        for (int i = 0; i < 18; i++) a.tomb(x(29, i * Math.PI / 9), 0, z(29, i * Math.PI / 9));
        for (int i = 0; i < 6; i++) a.deadTree(x(33, i * Math.PI / 3 + 0.4), 0, z(33, i * Math.PI / 3 + 0.4), 8, CRIMSON_STEM, SHROOMLIGHT);
        a.line(-20, 0, 0, 20, 0, 0, 3, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE);
        a.line(0, 0, -20, 0, 0, 20, 3, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE);
        a.disc(0, 0, 0, 5, 1, RED_CONCRETE, OBSIDIAN);
        a.icone(0, 34, 0, 6, 16, RED_CONCRETE, OBSIDIAN, CRIMSON_STEM);
        a.owner(EX, 0, 0, 0);
        a.owner(VO, 2, 0, 2);
        for (int i = 0; i < 8; i++) { a.enemy(x(28, i * Math.PI / 4), 0, z(28, i * Math.PI / 4)); }
        for (int i = 0; i < 4; i++) { a.anchor(x(28, i * Math.PI / 2), 0, z(28, i * Math.PI / 2)); a.pad(x(24, i * Math.PI / 2 + 0.8), 0, z(24, i * Math.PI / 2 + 0.8)); }
    }

    private static void chunk(Arena a, int cx, int cy, int cz, int r) {
        a.disc(cx, cy, cz, r, 4, STONE, GILDED_BLACKSTONE, DEEPSLATE, RAW_GOLD_BLOCK, BLACKSTONE);
        a.icone(cx, cy - 4, cz, r, r * 2, DEEPSLATE, COBBLED_DEEPSLATE, BLACKSTONE);
        for (int i = 0; i < 3; i++) {
            double ang = a.rnd.nextDouble() * 6.283, rr = a.rnd.nextDouble() * (r - 2);
            a.cyl(cx + x(rr, ang), cy + 1, cz + z(rr, ang), 1.2, 3 + a.rnd.nextInt(4), BASALT, POLISHED_BASALT);
        }
        a.anchor(cx, cy, cz);
    }

    static void worldFracture(Arena a) {
        chunk(a, 0, 0, 0, 11);
        a.owner(RA, 2, 0, 0);
        a.owner(RI, -2, 0, 0);
        int hub = a.portal(4, 0, 3);
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4 + 0.2, rr = 24 + a.rnd.nextInt(10);
            int px = x(rr, ang), pz = z(rr, ang), py = a.rnd.nextInt(16) - 5;
            chunk(a, px, py, pz, 5 + a.rnd.nextInt(3));
            a.enemy(px, py, pz);
            int pi = a.portal(px, py, pz);
            a.dest(pi, hub);
            a.dest(hub, pi);
            a.pad(x(rr * 0.4, ang), 0, z(rr * 0.4, ang));
        }
        for (int i = 0; i < 12; i++) a.pane(x(18 + a.rnd.nextInt(24), i), a.rnd.nextInt(16), z(18 + a.rnd.nextInt(24), i), 8, 10, a.rnd.nextInt(180), PURPLE_STAINED_GLASS);
    }

    static void singularity(Arena a) {
        for (int i = 0; i < 4; i++) {
            int r = 12 + i * 8;
            a.ring(0, 0, 0, r, 3, 1, i % 2 == 0 ? BLACK_CONCRETE : GOLD_BLOCK, OBSIDIAN);
            for (int k = 0; k < 4; k++) a.anchor(x(r - 1, k * Math.PI / 2 + i), 0, z(r - 1, k * Math.PI / 2 + i));
            for (int k = 0; k < 3; k++) a.enemy(x(r - 1, k * 2.09 + i), 0, z(r - 1, k * 2.09 + i));
        }
        for (int k = 0; k < 4; k++) a.line(x(6, k * Math.PI / 2), 0, z(6, k * Math.PI / 2), x(36, k * Math.PI / 2), 0, z(36, k * Math.PI / 2), 3, POLISHED_BLACKSTONE, GILDED_BLACKSTONE);
        a.disc(0, 0, 0, 9, 2, OBSIDIAN, GILDED_BLACKSTONE);
        a.owner(RA, 2, 0, 0);
        a.owner(VO, -2, 0, 0);
        a.shell(0, 22, 0, 8, OBSIDIAN, BLACK_CONCRETE);
        a.ring(0, 22, 0, 14, 2, 1, GOLD_BLOCK, RAW_GOLD_BLOCK);
        a.ring(0, 22, 0, 18, 1, 1, ORANGE_CONCRETE);
    }

    static void infiniteNothing(Arena a) {
        for (int layer = 0; layer < 3; layer++) {
            int y = layer * 10 - 6;
            int n = 5 + layer;
            for (int i = 0; i < n; i++) {
                double ang = i * 2 * Math.PI / n + layer * 0.5, rr = 14 + layer * 8;
                int px = x(rr, ang), pz = z(rr, ang);
                a.disc(px, y, pz, 3.5, 1, OBSIDIAN, CRYING_OBSIDIAN);
                a.icone(px, y - 1, pz, 2.5, 7, OBSIDIAN);
                a.arch(px, y + 1, pz, Math.toDegrees(ang) + 90, 5, 7, CRYING_OBSIDIAN);
                a.anchor(px, y, pz);
                a.portal(px, y, pz);
                if (layer == 0) a.enemy(px, y, pz);
                if (layer == 1 && i % 2 == 0) a.pad(px, y, pz);
            }
        }
        a.disc(0, 0, 0, 6, 1, OBSIDIAN, PURPLE_STAINED_GLASS);
        a.owner(RI, 1, 0, 0);
        a.owner(VO, -1, 0, 0);
        a.shell(0, 34, 0, 5, PURPLE_STAINED_GLASS);
        for (int i = 0; i < 10; i++) a.pane(x(30, i), 3 + i, z(30, i), 8, 9, i * 36, PURPLE_STAINED_GLASS);
        a.portal(3, 0, 3);
        a.chaotic();
    }

    static void chaosParadise(Arena a) {
        for (int ring = 0; ring < 5; ring++) a.ring(0, 0, 0, 24 - ring * 4, 4, 2, RAINBOW[ring % 7], RAINBOW[(ring + 3) % 7]);
        for (int i = 0; i < 28; i++) {
            double ang = i * 0.5;
            int px = x(14, ang), pz = z(14, ang), py = 1 + i;
            a.disc(px, py, pz, 3, 1, RAINBOW[i % 7]);
            if (i % 3 == 0) a.anchor(px, py, pz);
        }
        a.disc(0, 30, 0, 9, 2, GOLD_BLOCK, WHITE_CONCRETE, PURPLE_CONCRETE);
        a.owner(EX, 4, 30, 0);
        a.owner(RA, -4, 30, 0);
        a.owner(RI, 0, 30, 4);
        a.cone(0, 31, 0, 3, 9, RED_CONCRETE, GOLD_BLOCK);
        for (int i = 0; i < 8; i++) { a.tomb(x(20, i * Math.PI / 4 + 0.3), 0, z(20, i * Math.PI / 4 + 0.3)); a.enemy(x(19, i * Math.PI / 4), 0, z(19, i * Math.PI / 4)); }
        for (int i = 0; i < 6; i++) a.pad(x(10, i * Math.PI / 3), 0, z(10, i * Math.PI / 3));
        for (int i = 0; i < 8; i++) a.pane(x(30, i), 6 + i * 2, z(30, i), 9, 12, i * 22, i % 2 == 0 ? PURPLE_STAINED_GLASS : RED_STAINED_GLASS);
    }

    static void endOfBlood(Arena a) {
        a.disc(0, 0, 0, 16, 2, BLACKSTONE, POLISHED_BLACKSTONE_BRICKS, RED_NETHER_BRICKS);
        a.ring(0, 0, 0, 36, 13, 2, RED_NETHER_BRICKS, CRACKED_NETHER_BRICKS, BLACKSTONE);
        for (int k = 0; k < 4; k++) a.line(x(15, k * Math.PI / 2), 0, z(15, k * Math.PI / 2), x(24, k * Math.PI / 2), 0, z(24, k * Math.PI / 2), 3, POLISHED_BLACKSTONE_BRICKS);
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4;
            a.cyl(x(11, ang), 1, z(11, ang), 1.5, 12, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE);
            a.cyl(x(11, ang), 13, z(11, ang), 2.2, 1, RED_CONCRETE);
            a.anchor(x(11, ang), 13, z(11, ang));
        }
        a.shell(0, 16, 0, 6, BLACK_CONCRETE, OBSIDIAN);
        a.ring(0, 16, 0, 10, 2, 1, RED_CONCRETE);
        for (int i = 0; i < 20; i++) a.tomb(x(30, i * Math.PI / 10), 0, z(30, i * Math.PI / 10));
        for (int i = 0; i < 6; i++) a.deadTree(x(34, i * Math.PI / 3), 0, z(34, i * Math.PI / 3), 9, CRIMSON_STEM, SHROOMLIGHT);
        a.owner(EX, 3, 0, 0);
        a.owner(RA, -3, 0, 0);
        a.owner(VO, 0, 0, 3);
        for (int i = 0; i < 10; i++) a.enemy(x(30, i * Math.PI / 5 + 0.15), 0, z(30, i * Math.PI / 5 + 0.15));
        for (int i = 0; i < 4; i++) a.pad(x(27, i * Math.PI / 2 + 0.7), 0, z(27, i * Math.PI / 2 + 0.7));
    }

    static void eternalNightmare(Arena a) {
        a.disc(0, 0, 0, 34, 2, BLACKSTONE, DEEPSLATE_TILES, COBBLED_DEEPSLATE);
        double[] radii = {10, 18, 26};
        for (int i = 0; i < 3; i++) {
            a.wallRing(0, 1, 0, radii[i], 5, 14, 3, i * 40, POLISHED_BLACKSTONE_BRICKS, CRACKED_POLISHED_BLACKSTONE_BRICKS);
            for (int k = 0; k < 12; k++) a.block(x(radii[i], k * Math.PI / 6), 4, z(radii[i], k * Math.PI / 6), SHROOMLIGHT);
            for (int g = 0; g < 3; g++) {
                double ang = Math.toRadians(i * 40 + g * 120 + 7);
                a.arch(x(radii[i], ang), 1, z(radii[i], ang), Math.toDegrees(ang) + 90, 5, 6, CRYING_OBSIDIAN);
                a.portal(x(radii[i] - 1, ang), 0, z(radii[i] - 1, ang));
            }
        }
        a.cyl(0, 1, 0, 3, 12, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE);
        a.disc(0, 12, 0, 4, 1, OBSIDIAN, CRYING_OBSIDIAN);
        a.owner(EX, 1, 12, 0);
        a.owner(RI, -1, 12, 0);
        a.owner(VO, 0, 12, 1);
        for (int i = 0; i < 10; i++) { a.enemy(x(30, i * Math.PI / 5), 0, z(30, i * Math.PI / 5)); }
        for (int i = 0; i < 4; i++) { a.pad(x(14, i * Math.PI / 2 + 0.7), 0, z(14, i * Math.PI / 2 + 0.7)); a.anchor(x(22, i * Math.PI / 2), 5, z(22, i * Math.PI / 2)); }
        for (int i = 0; i < 8; i++) a.pane(x(37, i), 4 + i, z(37, i), 7, 10, i * 30, BLACK_STAINED_GLASS);
        a.chaotic();
    }

    static void collapseOfReality(Arena a) {
        a.disc(0, 0, 0, 36, 3, STONE, GILDED_BLACKSTONE, AMETHYST_BLOCK, DEEPSLATE, BASALT);
        a.shell(0, 20, 0, 6, BLACK_CONCRETE, OBSIDIAN);
        a.ring(0, 20, 0, 10, 2, 1, GOLD_BLOCK);
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI / 3 + 0.3, rr = 28 + a.rnd.nextInt(8);
            chunk(a, x(rr, ang), a.rnd.nextInt(12) + 3, z(rr, ang), 4 + a.rnd.nextInt(2));
        }
        a.owner(RA, 2, 0, 0);
        a.owner(RI, -2, 0, 0);
        a.owner(VO, 0, 0, 2);
        for (int k = 0; k < 4; k++) a.lift(x(22, k * Math.PI / 2 + 0.4), 0, z(22, k * Math.PI / 2 + 0.4), 24);
        for (int i = 0; i < 10; i++) a.enemy(x(26, i * Math.PI / 5), 0, z(26, i * Math.PI / 5));
        for (int i = 0; i < 4; i++) { a.pad(x(14, i * Math.PI / 2 + 0.7), 0, z(14, i * Math.PI / 2 + 0.7)); }
        for (int i = 0; i < 8; i++) a.pane(x(20, i), 2 + i, z(20, i), 8, 10, i * 25, PURPLE_STAINED_GLASS);
    }

    static void zero(Arena a) {
        int R = 52;
        a.discSector(0, 0, 0, R, 2, 0, 90, false, RED_NETHER_BRICKS, CRACKED_NETHER_BRICKS, BLACKSTONE);
        a.discSector(0, 0, 0, R, 2, 90, 180, false, BLACKSTONE, GILDED_BLACKSTONE, POLISHED_BLACKSTONE);
        a.discSector(0, 0, 0, R, 2, 180, 270, false, PURPUR_BLOCK, AMETHYST_BLOCK, END_STONE_BRICKS);
        a.discSector(0, 0, 0, R, 2, 270, 360, true, OBSIDIAN, CRYING_OBSIDIAN, BLACK_CONCRETE);
        for (int i = 0; i < 8; i++) a.tomb(x(32, Math.toRadians(8 + i * 10)), 0, z(32, Math.toRadians(8 + i * 10)));
        for (int i = 0; i < 5; i++) {
            double ang = Math.toRadians(100 + i * 16);
            int px = x(32, ang), pz = z(32, ang), h = 8 + a.rnd.nextInt(6);
            a.cyl(px, 1, pz, 1.6, h, POLISHED_BASALT); a.cyl(px, h + 1, pz, 2.2, 1, GOLD_BLOCK); a.anchor(px, h + 1, pz);
        }
        for (int i = 0; i < 5; i++) a.cone(x(32, Math.toRadians(190 + i * 16)), 1, z(32, Math.toRadians(190 + i * 16)), 2.2, 9 + a.rnd.nextInt(5), AMETHYST_BLOCK);
        for (int i = 0; i < 5; i++) {
            double ang = Math.toRadians(280 + i * 16);
            a.cyl(x(32, ang), -10, z(32, ang), 1.3, 12, OBSIDIAN); a.disc(x(32, ang), 2, z(32, ang), 2, 1, SCULK);
            a.anchor(x(32, ang), 2, z(32, ang));
        }
        for (int k = 0; k < 4; k++) a.line(0, 0, 0, x(R, k * Math.PI / 2), 0, z(R, k * Math.PI / 2), 3, POLISHED_BLACKSTONE_BRICKS);
        a.disc(0, 1, 0, 8, 1, BLACK_CONCRETE, OBSIDIAN);
        a.disc(0, 2, 0, 5, 1, BLACK_CONCRETE, GOLD_BLOCK);
        a.shell(0, 26, 0, 12, BLACK_CONCRETE, OBSIDIAN);
        a.ring(0, 26, 0, 16, 2, 1, RED_CONCRETE);
        a.ring(0, 26, 0, 20, 2, 1, GOLD_BLOCK);
        a.ring(0, 26, 0, 24, 2, 1, PURPLE_CONCRETE);
        obelisks(a, 18, 60, 16, BLACKSTONE, SEA_LANTERN);
        a.owner(EX, x(34, Math.toRadians(45)), 0, z(34, Math.toRadians(45)));
        a.owner(RA, x(34, Math.toRadians(135)), 0, z(34, Math.toRadians(135)));
        a.owner(RI, x(34, Math.toRadians(225)), 0, z(34, Math.toRadians(225)));
        a.owner(VO, x(34, Math.toRadians(315)), 0, z(34, Math.toRadians(315)));
        for (int i = 0; i < 12; i++) a.enemy(x(24, i * Math.PI / 6 + 0.2), i % 3 == 0 ? 0 : 0, z(24, i * Math.PI / 6 + 0.2));
        for (int i = 0; i < 4; i++) a.pad(x(12, i * Math.PI / 2 + 0.7), 0, z(12, i * Math.PI / 2 + 0.7));
        int hubp = a.portal(6, 0, 0);
        for (int i = 0; i < 4; i++) { int pp = a.portal(x(32, Math.toRadians(190 + i * 25)), 0, z(32, Math.toRadians(190 + i * 25))); a.link(hubp, pp); }
        for (int i = 0; i < 4; i++) a.lift(x(30, Math.toRadians(285 + i * 20)), 2, z(30, Math.toRadians(285 + i * 20)), 24);
        a.throne = a.stand(0, 2, 0);
    }
}
