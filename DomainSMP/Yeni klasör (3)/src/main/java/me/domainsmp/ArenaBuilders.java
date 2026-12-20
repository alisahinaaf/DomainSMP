package me.domainsmp;

import org.bukkit.Material;

import static org.bukkit.Material.*;

/** 15 domainin her biri için özgün arazi/yapı tasarımı. */
public final class ArenaBuilders {
    private ArenaBuilders() {}
    static final AbilityType EX = AbilityType.EXECUTION, RA = AbilityType.RAGNAROK, RI = AbilityType.RIFT, VO = AbilityType.VOID;
    static final Material CHAIN_M = chainMat();
    static Material chainMat() {
        for (String n : new String[]{"IRON_CHAIN", "CHAIN"}) { Material m = Material.matchMaterial(n); if (m != null) return m; }
        return Material.IRON_BARS;
    }
    static final Material[] RAINBOW = {RED_CONCRETE, ORANGE_CONCRETE, YELLOW_CONCRETE, LIME_CONCRETE, CYAN_CONCRETE, BLUE_CONCRETE, PURPLE_CONCRETE};

    static int x(double r, double ang) { return (int) Math.round(Math.cos(ang) * r); }
    static int z(double r, double ang) { return (int) Math.round(Math.sin(ang) * r); }
    static int yh(Arena.Hf f, int i, int j) { return (int) Math.round(f.h(i, j)); }
    static Arena.Mf checker(Material p, Material q) { return (i, j) -> ((i + j) & 1) == 0 ? p : q; }
    static boolean onRamp(int i, int j, double margin) {
        double d = Math.hypot(i, j), ang = Math.atan2(j, i), k = Math.round(ang / (Math.PI / 4)) * (Math.PI / 4);
        return Math.abs(d * Math.sin(ang - k)) < margin;
    }

    public static void build(Arena a, Domain d) {
        switch (d.key) {
            case "EXECUTION" -> execution(a);
            case "RAGNAROK" -> ragnarok(a);
            case "RIFT" -> ArenaBuilders2.riftNexus(a);
            case "VOID" -> voidArena(a);
            case "EXECUTION+RAGNAROK" -> { bloodApocalypse(a); ArenaBuilders2.volcanoExtras(a); }
            case "EXECUTION+RIFT" -> ArenaBuilders2.fracturedFuneral(a);
            case "EXECUTION+VOID" -> bloodVoid(a);
            case "RAGNAROK+RIFT" -> ArenaBuilders2.crackedEarth(a);
            case "RAGNAROK+VOID" -> singularity(a);
            case "RIFT+VOID" -> ArenaBuilders2.infiniteCorridor(a);
            case "EXECUTION+RAGNAROK+RIFT" -> ArenaBuilders2.chaosParkour(a);
            case "EXECUTION+RAGNAROK+VOID" -> { endOfBlood(a); ArenaBuilders2.bloodExtras(a); }
            case "EXECUTION+RIFT+VOID" -> ArenaBuilders2.nightmareForest(a);
            case "RAGNAROK+RIFT+VOID" -> collapseOfReality(a);
            default -> ArenaBuilders2.zeroBabel(a);
        }
        if (a.enemySpots.isEmpty())
            for (int i = 0; i < 8; i++) a.enemy(x(14, i * Math.PI / 4), 0, z(14, i * Math.PI / 4));
        if (a.ownerSpots.isEmpty()) a.owner(null, 0, 0, 0);
        if (a.throne == null) a.throne = a.ownerSpots.get(0);
    }

    // ================================================================ 1) İNFAZ: giyotinli idam alanı (kase + teraslar)
    static void execution(Arena a) {
        final int R = 50;
        Arena.Hf th = (i, j) -> {
            double d = Math.hypot(i, j);
            if (d < 12) return -8;
            if (onRamp(i, j, 2.2)) return Math.min(11, -8 + (d - 12) * 0.4);
            return -8 + 2 * Math.min(9, Math.floor((d - 12) / 5));
        };
        a.terrain(0, 0, R, 0, 2, th, checker(RED_NETHER_BRICKS, NETHER_BRICKS), BLACKSTONE);
        a.hang(0, -9, 0, R * 0.8, 20, BLACKSTONE, BASALT);
        a.discF(0, -8, 0, 11, 1, (i, j) -> Math.hypot(i, j) > 8 ? RED_CONCRETE : checker(POLISHED_BLACKSTONE_BRICKS, BLACKSTONE).m(i, j));
        a.disc(0, -7, 0, 7, 1, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE);
        a.disc(0, -6, 0, 6, 1, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE);
        a.disc(0, -5, 0, 5, 1, POLISHED_BLACKSTONE_BRICKS);
        // giyotin
        a.cyl(-4, -4, 0, 1.5, 18, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE);
        a.cyl(4, -4, 0, 1.5, 18, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE);
        a.line(-5, 14, 0, 5, 14, 0, 3, BLACKSTONE);
        a.line(-5, 15, 0, 5, 15, 0, 1, POLISHED_BLACKSTONE_BRICKS);
        for (int bx = -3; bx <= 3; bx++) for (int by = 8; by <= 10; by++) a.block(bx, by, 0, by == 8 ? QUARTZ_BLOCK : IRON_BLOCK);
        a.column(0, 11, 0, 3, CHAIN_M);
        a.block(-4, 16, 0, SOUL_LANTERN);
        a.block(4, 16, 0, SOUL_LANTERN);
        a.block(0, -4, 0, POLISHED_BLACKSTONE);
        for (int i = 0; i < 8; i++) { double ang = i * Math.PI / 4 + 0.4; a.column(x(10, ang), -7, z(10, ang), 5, IRON_BARS); a.block(x(10, ang), -2, z(10, ang), SOUL_LANTERN); }
        for (int i = 0; i < 4; i++) a.brazier(x(8.5, i * Math.PI / 2 + 0.8), -8, z(8.5, i * Math.PI / 2 + 0.8), SOUL_CAMPFIRE);
        // kuleler
        for (int k = 0; k < 8; k++) {
            double ang = (k + 0.5) * Math.PI / 4;
            int tx = x(44, ang), tz = z(44, ang), by = yh(th, tx, tz);
            a.wallRing(tx, by + 1, tz, 3, 13, 0, 0, 0, BLACKSTONE, POLISHED_BLACKSTONE_BRICKS);
            a.disc(tx, by + 14, tz, 4.5, 1, POLISHED_BLACKSTONE_BRICKS);
            a.wallRing(tx, by + 15, tz, 4, 1, 0, 0, 0, BLACKSTONE_WALL);
            a.spiral(tx, tz, 5.5, by + 1, by + 14, 3, BLACKSTONE_WALL, POLISHED_BLACKSTONE_BRICKS);
            a.block(tx, by + 15, tz, SOUL_LANTERN);
            a.anchor(tx, by + 14, tz);
        }
        // mezarlık
        for (int ring = 0; ring < 2; ring++) {
            int n = ring == 0 ? 14 : 18;
            double rr = ring == 0 ? 31 : 40;
            for (int i = 0; i < n; i++) {
                double ang = i * 2 * Math.PI / n + 0.2 + ring * 0.1;
                int tx = x(rr, ang), tz = z(rr, ang);
                if (onRamp(tx, tz, 3.4)) continue;
                a.tomb(tx, yh(th, tx, tz), tz);
            }
        }
        for (int i = 0; i < 6; i++) { double ang = i * Math.PI / 3 + 0.5; int tx = x(47, ang), tz = z(47, ang); a.deadTree(tx, yh(th, tx, tz), tz, 8, CRIMSON_STEM, SHROOMLIGHT); }
        for (int k = 0; k < 8; k++) for (int d : new int[]{22, 32, 42}) for (int sg = -1; sg <= 1; sg += 2) {
            double ang = k * Math.PI / 4;
            int px = (int) Math.round(Math.cos(ang) * d - Math.sin(ang) * 3.4 * sg), pz = (int) Math.round(Math.sin(ang) * d + Math.cos(ang) * 3.4 * sg);
            a.lamp(px, yh(th, px, pz), pz, 3, POLISHED_BLACKSTONE_BRICKS, SOUL_LANTERN);
        }
        for (int i = 0; i < 10; i++) { int ex = x(36, i * Math.PI / 5 + 0.3), ez = z(36, i * Math.PI / 5 + 0.3); a.enemy(ex, yh(th, ex, ez), ez); }
        a.owner(EX, 3, -5, 3);
        a.anchor(0, 16, 0);
    }

    // ================================================================ 2) YIKIM: yanan dünya ağacı + yıkık kolezyum
    static void ragnarok(Arena a) {
        final int R = 48;
        Arena.Hf th = (i, j) -> { double d = Math.hypot(i, j); return d < 10 ? (10 - d) * 0.4 : (a.noise(i * 0.1, j * 0.1) - 0.5) * 3.0; };
        a.terrain(0, 0, R, 0, 2, th, checker(BLACKSTONE, POLISHED_BLACKSTONE), BASALT);
        a.hang(0, -2, 0, R * 0.8, 24, BLACKSTONE, BASALT, DEEPSLATE);
        for (int k = 0; k < 8; k++) { double ang = k * Math.PI / 4; for (int s = 6; s < R - 2; s++) { int i = x(s, ang), j = z(s, ang); a.block(i, yh(th, i, j), j, GOLD_BLOCK); } }
        a.taper(0, 1, 0, 6, 3.5, 50, 2.0, BASALT, SMOOTH_BASALT, BLACKSTONE);
        for (int k = 0; k < 8; k++) { double ang = k * Math.PI / 4 + 0.2; a.line(x(5, ang), 3, z(5, ang), x(20, ang), 0, z(20, ang), 3, BASALT, BLACKSTONE); }
        a.spiral(0, 0, 7, 1, 50, 3, BLACKSTONE_WALL, POLISHED_BLACKSTONE, BASALT);
        a.disc(0, 50, 0, 9, 1, GILDED_BLACKSTONE, BLACKSTONE);
        a.block(0, 51, -4, GOLD_BLOCK); a.block(-1, 51, -4, GOLD_BLOCK); a.block(1, 51, -4, GOLD_BLOCK);
        a.column(0, 52, -5, 3, GOLD_BLOCK);
        for (int k = 0; k < 7; k++) {
            double ang = k * 2 * Math.PI / 7 + 0.3, an = ((ang % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI) / (2 * Math.PI);
            int by = (int) Math.round(1 + 17.6 * (an + (k % 3)));
            if (by > 44) by -= 18;
            int len = 24 + (k % 3) * 4, ex = x(len, ang), ez = z(len, ang);
            a.line(x(3, ang), by, z(3, ang), ex, by + 3, ez, 3, BASALT, BLACKSTONE);
            a.line(x(3, ang), by - 1, z(3, ang), ex, by + 2, ez, 3, BASALT);
            a.disc(ex, by + 3, ez, 3.5, 1, BASALT, SMOOTH_BASALT);
            a.rock(ex, by + 8, ez, 4.5, SHROOMLIGHT, RAW_GOLD_BLOCK);
            a.anchor(ex, by + 3, ez);
        }
        for (int i = 0; i < 12; i++) { double ang = i * Math.PI / 6 + 0.15; int px = x(40, ang), pz = z(40, ang), hh = 6 + a.rnd.nextInt(7); a.cyl(px, yh(th, px, pz) + 1, pz, 1.2, hh, BASALT, POLISHED_BASALT); if (i % 2 == 0) a.cyl(px, yh(th, px, pz) + 1 + hh, pz, 2, 1, GOLD_BLOCK); }
        for (int i = 0; i < 4; i++) { double ang = i * Math.PI / 2 + 0.8; int px = x(24, ang), pz = z(24, ang); a.disc(px, yh(th, px, pz), pz, 3, 1, MAGMA_BLOCK); }
        for (int i = 0; i < 8; i++) { double ang = i * Math.PI / 4 + 0.4; int px = x(14, ang), pz = z(14, ang); a.brazier(px, yh(th, px, pz), pz, CAMPFIRE); }
        for (int i = 0; i < 10; i++) { double ang = i * Math.PI / 5 + 0.1; int ex = x(30, ang), ez = z(30, ang); a.enemy(ex, yh(th, ex, ez), ez); }
        a.owner(RA, 2, 50, 2);
    }

    // ================================================================ 3) RIFT: aynalı kırık adalar + portallar
    static Arena.Mf riftTop(int r) {
        return (i, j) -> { double d = Math.hypot(i, j) / r; if (d < 0.3) return PURPUR_BLOCK; if (d < 0.8) return ((i + j) & 1) == 0 ? OBSIDIAN : CRYING_OBSIDIAN; return AMETHYST_BLOCK; };
    }
    static Arena.Mf gothTop(int r) {
        return (i, j) -> { double d = Math.hypot(i, j) / r; if (d < 0.3) return RED_NETHER_BRICKS; if (d < 0.8) return ((i + j) & 1) == 0 ? BLACKSTONE : POLISHED_BLACKSTONE; return NETHER_BRICKS; };
    }

    static void shard(Arena a, int x0, int y0, int z0, int r, boolean goth) {
        a.island(x0, y0, z0, r, r * 2, goth ? gothTop(r) : riftTop(r),
                goth ? new Material[]{BLACKSTONE, DEEPSLATE, BASALT} : new Material[]{AMETHYST_BLOCK, OBSIDIAN, CRYING_OBSIDIAN});
        Material crys = goth ? POLISHED_BLACKSTONE_BRICKS : AMETHYST_BLOCK;
        a.cone(x0 + r / 2, y0 + 1, z0 - r / 3, 1.6, 6, crys);
        a.cone(x0 - r / 3, y0 + 1, z0 + r / 2, 1.2, 4, crys);
        a.lamp(x0 - r / 2, y0, z0, 2, crys, goth ? SOUL_LANTERN : SEA_LANTERN);
        if (goth && r >= 6) { a.tomb(x0 + 2, y0, z0 + 2); a.deadTree(x0 - 2, y0, z0 + 3, 6, CRIMSON_STEM, SHROOMLIGHT); }
    }

    static void rift(Arena a, boolean goth) {
        int hubR = 13;
        shard(a, 0, 0, 0, hubR, goth);
        a.owner(RI, 0, 0, 3);
        int hub = a.portal(-2, 0, -(hubR - 4), 0, 0, 4, 6);
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI / 3 + 0.3;
            a.cyl(x(hubR - 1.5, ang), 1, z(hubR - 1.5, ang), 1, 8, goth ? POLISHED_BLACKSTONE_BRICKS : OBSIDIAN);
            a.block(x(hubR - 1.5, ang), 9, z(hubR - 1.5, ang), goth ? SOUL_LANTERN : SEA_LANTERN);
        }
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4 + 0.2;
            int dist = 32 + (i % 3) * 4, iy = (i % 4) * 5 - 4, r = 6 + (i % 2) * 2;
            int ix = x(dist, ang), iz = z(dist, ang);
            shard(a, ix, iy, iz, r, goth);
            int px = ix + x(r * 0.45, ang), pz = iz + z(r * 0.45, ang);
            int pi = a.portal(px, iy, pz, ix, iz, 3, 4);
            a.dest(pi, hub);
            a.dest(hub, pi);
            a.enemy(ix, iy, iz);
            a.anchor(ix, iy, iz);
            if (i % 4 == 0) a.stepping(x(hubR - 1, ang), 0, z(hubR - 1, ang), x(dist - r + 1, ang), iy, z(dist - r + 1, ang), CRYING_OBSIDIAN);
        }
        for (int i = 0; i < 8; i++) {
            double ang = a.rnd.nextDouble() * 6.283, rr = 20 + a.rnd.nextInt(24);
            a.pane(x(rr, ang), a.rnd.nextInt(14) - 6, z(rr, ang), 8, 14, a.rnd.nextInt(180), i % 2 == 0 ? PURPLE_STAINED_GLASS : BLACK_STAINED_GLASS);
        }
    }

    static void cathedral(Arena a) {
        for (int s = -1; s <= 1; s += 2) {
            for (int zz = -8; zz <= 8; zz += 4) { a.cyl(s * 6, 1, zz, 1, 9, POLISHED_BLACKSTONE_BRICKS); a.block(s * 6, 10, zz, SOUL_LANTERN); }
            a.line(s * 6, 10, -8, s * 6, 10, 8, 1, POLISHED_BLACKSTONE_BRICKS);
        }
        for (int xx = -7; xx <= 7; xx++) for (int yy = 1; yy <= 14; yy++) {
            double dd = Math.hypot(xx, yy - 8);
            a.block(xx, yy, -11, dd <= 3.2 ? RED_STAINED_GLASS : (dd <= 4.2 ? POLISHED_BLACKSTONE_BRICKS : BLACKSTONE));
        }
        a.cone(0, 1, 6, 3, 18, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE);
    }

    // ================================================================ 4) HİÇLİK: kozmik takımada + kara delik
    static void voidArena(Arena a) {
        a.island(0, 0, 0, 11, 8, (i, j) -> { double d = Math.hypot(i, j); if (d < 2.5) return SEA_LANTERN; if ((d >= 4 && d < 5) || (d >= 8 && d < 9)) return CRYING_OBSIDIAN; return OBSIDIAN; }, OBSIDIAN, DEEPSLATE);
        a.owner(VO, 0, 0, 0);
        a.shell(0, 16, 0, 6, BLACK_CONCRETE, OBSIDIAN);
        a.ring(0, 16, 0, 12, 3, 1, CRYING_OBSIDIAN, PURPLE_STAINED_GLASS);
        a.column(0, 23, 0, 14, PURPLE_STAINED_GLASS);
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4;
            int dist = 34 + (i % 2) * 8, iy = (i % 4) * 3 - 3, r = 6 + (i % 3);
            int ix = x(dist, ang), iz = z(dist, ang);
            a.island(ix, iy, iz, r, r * 2, checker(POLISHED_BLACKSTONE, OBSIDIAN), DEEPSLATE, COBBLED_DEEPSLATE, OBSIDIAN);
            a.lamp(ix + x(r * 0.5, ang + 1), iy, iz + z(r * 0.5, ang + 1), 3, OBSIDIAN, SEA_LANTERN);
            a.enemy(ix, iy, iz);
            a.anchor(ix, iy, iz);
            a.bridge(x(9, ang), 0, z(9, ang), x(dist - r * 0.6, ang), iy, z(dist - r * 0.6, ang), 3, BLACKSTONE_WALL, SEA_LANTERN, OBSIDIAN, POLISHED_BLACKSTONE);
            if (i % 2 == 1) {
                int my = 22;
                a.island(x(30, ang), my, z(30, ang), 5, 8, checker(OBSIDIAN, CRYING_OBSIDIAN), OBSIDIAN, DEEPSLATE);
                a.anchor(x(30, ang), my, z(30, ang));
                a.lift(x(dist - r * 0.9, ang), iy, z(dist - r * 0.9, ang), my - iy + 3);
            }
        }
    }

    // ================================================================ 5) KANLI KIYAMET: patlayan yanardağ
    static void bloodApocalypse(Arena a) {
        final int R = 56;
        Arena.Hf th = (i, j) -> {
            double d = Math.hypot(i, j), n = (a.noise(i * 0.08, j * 0.08) - 0.5) * 3;
            if (d < 7) return 33;
            return Math.max(0, 40 * (1 - (d - 7) / (R - 7)) + n);
        };
        a.terrain(0, 0, R, 0, 2, th, (i, j) -> Math.hypot(i, j) < 28 ? checker(BLACKSTONE, BASALT).m(i, j) : checker(BLACKSTONE, POLISHED_BLACKSTONE).m(i, j), BASALT);
        a.hang(0, -1, 0, R * 0.8, 22, BLACKSTONE, BASALT, DEEPSLATE);
        a.discF(0, 33, 0, 6, 1, (i, j) -> Math.hypot(i, j) < 3.5 ? MAGMA_BLOCK : checker(RED_NETHER_BRICKS, NETHER_BRICKS).m(i, j));
        for (int k = 0; k < 6; k++) {
            double ang = k * Math.PI / 3 + 0.5;
            for (int s = 10; s < R - 2; s++) { int i = x(s, ang), j = z(s, ang); a.block(i, yh(th, i, j), j, RED_CONCRETE); a.block(i + 1, yh(th, i + 1, j), j, RED_CONCRETE); }
        }
        // spiral yol
        int steps = 1400;
        for (int s = 0; s <= steps; s++) {
            double t = s / (double) steps, rr = 54 - 44 * t, ang = t * 3.2 * 2 * Math.PI;
            int cxr = x(rr, ang), czr = z(rr, ang), y = yh(th, cxr, czr);
            for (int q = -1; q <= 1; q++) {
                int i = x(rr + q, ang), j = z(rr + q, ang);
                a.set(i, y, j, POLISHED_BLACKSTONE_BRICKS, 1);
                a.set(i, y - 1, j, BLACKSTONE, 1);
            }
            if (s % 45 == 0) a.lamp(x(rr + 3, ang), y, z(rr + 3, ang), 2, BLACKSTONE_WALL, SOUL_LANTERN);
        }
        for (int i = 0; i < 14; i++) { double ang = i * Math.PI / 7 + 0.1; int px = x(53, ang), pz = z(53, ang); a.cyl(px, yh(th, px, pz) + 1, pz, 1.3, 6 + a.rnd.nextInt(5), BASALT, POLISHED_BASALT); }
        for (int i = 0; i < 8; i++) { double ang = a.rnd.nextDouble() * 6.283, rr = 30 + a.rnd.nextInt(36); a.rock(x(rr, ang), 18 + a.rnd.nextInt(30), z(rr, ang), 2 + a.rnd.nextInt(3), BASALT, BLACKSTONE); }
        for (int i = 0; i < 4; i++) { double ang = i * Math.PI / 2; int rx = x(9, ang), rz = z(9, ang); a.anchor(rx, yh(th, rx, rz), rz); }
        for (int i = 0; i < 10; i++) { double ang = i * Math.PI / 5; int ex = x(50, ang), ez = z(50, ang); a.enemy(ex, yh(th, ex, ez), ez); }
        int ty = yh(th, -9, 0);
        a.block(-12, ty + 1, 0, GOLD_BLOCK); a.block(-12, ty + 1, 1, GOLD_BLOCK); a.block(-12, ty + 1, -1, GOLD_BLOCK);
        a.column(-13, ty + 1, 0, 4, GOLD_BLOCK);
        a.owner(EX, -9, ty, 0);
        a.owner(RA, -9, ty, 3);
    }

    // ================================================================ 7) KAN ÇUKURU: arena tribünleri + dipsiz çukur
    static void bloodVoid(Arena a) {
        for (int t = 0; t < 8; t++) a.ring(0, t, 0, 29 + t * 3, 3.4, 2, t % 2 == 0 ? RED_NETHER_BRICKS : NETHER_BRICKS, BLACKSTONE);
        a.hang(0, -2, 0, 40, 22, BLACKSTONE, BASALT);
        a.taper(0, -44, 0, 5, 3, 48, 0, BLACKSTONE, POLISHED_BLACKSTONE);
        a.disc(0, 3, 0, 7, 1, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE);
        a.block(0, 4, 0, POLISHED_BLACKSTONE);
        a.cyl(-5, 4, 0, 1, 9, BLACKSTONE); a.cyl(5, 4, 0, 1, 9, BLACKSTONE);
        a.line(-5, 13, 0, 5, 13, 0, 1, POLISHED_BLACKSTONE_BRICKS);
        for (int i = 0; i < 4; i++) {
            double ang = i * Math.PI / 2 + Math.PI / 4;
            a.bridge(x(26, ang), 0, z(26, ang), x(6, ang), 3, z(6, ang), 3, BLACKSTONE_WALL, SOUL_LANTERN, BONE_BLOCK);
            double a2 = ang + Math.PI / 4;
            a.island(x(21, a2), 22, z(21, a2), 5, 8, checker(POLISHED_BLACKSTONE, BLACKSTONE), BLACKSTONE, BASALT);
            a.anchor(x(21, a2), 22, z(21, a2));
            a.lift(x(26, a2), 0, z(26, a2), 26);
        }
        for (int i = 0; i < 28; i++) { double ang = i * Math.PI / 14; a.column(x(26, ang), 1, z(26, ang), 2, IRON_BARS); }
        for (int i = 0; i < 14; i++) { double ang = i * 2 * Math.PI / 14 + 0.2; a.tomb(x(38, ang), 3, z(38, ang)); }
        for (int i = 0; i < 6; i++) a.deadTree(x(47, i * Math.PI / 3), 7, z(47, i * Math.PI / 3), 8, CRIMSON_STEM, SHROOMLIGHT);
        for (int i = 0; i < 10; i++) { double ang = i * Math.PI / 5 + 0.15; a.enemy(x(40, ang), 3, z(40, ang)); }
        a.owner(EX, 2, 3, 0);
        a.owner(VO, -2, 3, 0);
    }

    // ================================================================ 8) DÜNYA PARÇALANMASI: katmanlı gezegen parçaları
    static void planetChunk(Arena a, int x0, int y0, int z0, int r) {
        a.islandL(x0, y0, z0, r, r * 2,
                (i, j) -> (Math.floorMod(i, 6) == 0 && Math.floorMod(j, 6) == 0) ? GILDED_BLACKSTONE : (((i + j) & 1) == 0 ? BLACKSTONE : POLISHED_BLACKSTONE),
                p -> p < 20 ? DEEPSLATE : (p < 45 ? COBBLED_DEEPSLATE : (p < 72 ? MAGMA_BLOCK : OBSIDIAN)));
        for (int i = 0; i < 3; i++) {
            double ang = a.rnd.nextDouble() * 6.283, rr = a.rnd.nextDouble() * (r - 3);
            a.cyl(x0 + x(rr, ang), y0 + 1, z0 + z(rr, ang), 1.2, 3 + a.rnd.nextInt(5), BASALT, POLISHED_BASALT);
        }
    }

    static void worldFracture(Arena a) {
        planetChunk(a, 0, 0, 0, 17);
        a.taper(0, 1, 0, 5, 3.5, 18, 1.5, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE);
        a.spiral(0, 0, 7, 1, 19, 3, BLACKSTONE_WALL, POLISHED_BLACKSTONE_BRICKS);
        a.disc(0, 19, 0, 4.5, 1, GILDED_BLACKSTONE, POLISHED_BLACKSTONE_BRICKS);
        a.owner(RA, 1, 19, 0);
        a.owner(RI, -1, 19, 1);
        int hub = a.portal(-2, 0, -12, 0, 0, 4, 6);
        for (int i = 0; i < 7; i++) {
            double ang = i * 2 * Math.PI / 7 + 0.3;
            int dist = 42 + (i % 3) * 4, iy = (i % 4) * 6 - 6, r = 8 + (i % 3) * 2;
            int px = x(dist, ang), pz = z(dist, ang);
            planetChunk(a, px, iy, pz, r);
            int pp = a.portal(px + x(r * 0.45, ang), iy, pz + z(r * 0.45, ang), px, pz, 3, 4);
            a.dest(pp, hub);
            a.dest(hub, pp);
            a.enemy(px, iy, pz);
            a.anchor(px, iy, pz);
        }
        for (int i = 0; i < 24; i++) { double ang = a.rnd.nextDouble() * 6.283, rr = 22 + a.rnd.nextInt(50); a.rock(x(rr, ang), a.rnd.nextInt(40) - 12, z(rr, ang), 1 + a.rnd.nextInt(3), BASALT, DEEPSLATE, BLACKSTONE); }
        for (int i = 0; i < 8; i++) a.pane(x(30 + i * 3, i), 2 + i, z(30 + i * 3, i), 8, 12, i * 23, PURPLE_STAINED_GLASS);
    }

    // ================================================================ 9) TEKİLLİK: kara deliğe akan huni
    static void arcRing(Arena a, int y, int r, int wd, double st, double en, Material... ms) {
        if (en > 360) { a.ringSector(0, y, 0, r, wd, 2, st, 360, ms); a.ringSector(0, y, 0, r, wd, 2, 0, en - 360, ms); }
        else a.ringSector(0, y, 0, r, wd, 2, st, en, ms);
    }

    static void singularity(Arena a) {
        int[] rad = {46, 37, 28, 19, 10}, hts = {8, 6, 4, 2, 0};
        for (int i = 0; i < 5; i++) {
            int off = i * 17;
            for (int s = 0; s < 3; s++) arcRing(a, hts[i], rad[i], 5, off + s * 120 + 15, off + s * 120 + 105, POLISHED_BLACKSTONE, BLACKSTONE);
            for (int s = 0; s < 3; s++) {
                double mid = Math.toRadians(off + s * 120 + 60);
                a.lamp(x(rad[i], mid), hts[i], z(rad[i], mid), 2, BLACKSTONE_WALL, i % 2 == 0 ? SOUL_LANTERN : LANTERN);
                if (i < 4 && s != 1) a.ramp(x(rad[i] - 3, mid), hts[i], z(rad[i] - 3, mid), x(rad[i + 1] - 2, mid), hts[i + 1], z(rad[i + 1] - 2, mid), 3, BLACKSTONE_WALL, POLISHED_BLACKSTONE);
                a.enemy(x(rad[i] - 2, mid + 0.2), hts[i], z(rad[i] - 2, mid + 0.2));
                a.anchor(x(rad[i] - 2, mid), hts[i], z(rad[i] - 2, mid));
            }
            a.ringSector(0, hts[i], 0, rad[i], 1, 1, 0, 360, GOLD_BLOCK);
        }
        a.island(0, 0, 0, 7, 10, checker(GILDED_BLACKSTONE, OBSIDIAN), OBSIDIAN, BASALT);
        a.owner(RA, 2, 0, 0);
        a.owner(VO, -2, 0, 0);
        a.shell(0, 22, 0, 6, BLACK_CONCRETE, OBSIDIAN);
        a.ring(0, 22, 0, 14, 3, 1, GOLD_BLOCK, ORANGE_CONCRETE);
        a.ring(0, 22, 0, 18, 1, 1, ORANGE_CONCRETE);
        a.column(0, 29, 0, 16, PURPLE_STAINED_GLASS);
        a.hang(0, -2, 0, 30, 24, OBSIDIAN, BASALT, DEEPSLATE);
    }

    // ================================================================ 10) SONSUZ HİÇLİK: portal salonu
    static void infiniteNothing(Arena a) {
        a.island(0, 0, 0, 9, 14, (i, j) -> Math.hypot(i, j) < 3 ? SEA_LANTERN : ((Math.floorMod(i, 3) == 0 || Math.floorMod(j, 3) == 0) ? CRYING_OBSIDIAN : OBSIDIAN), OBSIDIAN, DEEPSLATE);
        a.owner(RI, 1, 0, 0);
        a.owner(VO, -1, 0, 0);
        a.portal(-3, 0, 5, 0, 0, 3, 4);
        a.portal(3, 0, -6, 0, 0, 3, 4);
        for (int layer = 0; layer < 3; layer++) {
            int n = 6, y = layer * 10 - 4, rad = 22 + layer * 9;
            for (int i = 0; i < n; i++) {
                double ang = i * 2 * Math.PI / n + layer * 0.52;
                int ix = x(rad, ang), iz = z(rad, ang);
                a.island(ix, y, iz, 5, 10, (u, v) -> Math.hypot(u, v) < 2 ? SEA_LANTERN : ((u + v) & 1) == 0 ? OBSIDIAN : CRYING_OBSIDIAN, OBSIDIAN, DEEPSLATE);
                a.portal(ix + x(2, ang), y, iz + z(2, ang), ix, iz, 3, 4);
                a.anchor(ix, y, iz);
                if (layer == 0) a.enemy(ix, y, iz);
                if (layer == 0 && i % 3 == 0) a.stepping(x(8, ang), 0, z(8, ang), x(rad - 5, ang), y, z(rad - 5, ang), CRYING_OBSIDIAN);
            }
        }
        for (int k = 0; k < 3; k++) a.lift(x(7, k * 2.09), 0, z(7, k * 2.09), 16);
        for (int i = 0; i < 10; i++) a.pane(x(30, i), 3 + i, z(30, i), 8, 12, i * 36, PURPLE_STAINED_GLASS);
        a.chaotic();
    }

    // ================================================================ 11) KAOS CENNETİ: gökkuşağı kulesi
    static void chaosParadise(Arena a) {
        for (int k = 0; k < 7; k++) a.ring(0, 0, 0, 32 - 4 * k, 4, 2, RAINBOW[k]);
        a.disc(0, 0, 0, 3, 2, GOLD_BLOCK);
        a.hang(0, -2, 0, 24, 20, WHITE_CONCRETE, LIGHT_GRAY_CONCRETE);
        a.taper(0, 1, 0, 5, 3.5, 44, 1.5, WHITE_CONCRETE, QUARTZ_BLOCK);
        Arena.Mu pal = p -> RAINBOW[Math.min(6, p * 7 / 100)];
        a.spiral(0, 0, 7, 1, 44, 3, 0, QUARTZ_SLAB, pal);
        a.spiral(0, 0, 7, 1, 44, 3, Math.PI, QUARTZ_SLAB, pal);
        for (int k = 0; k < 5; k++) a.ring(0, 44, 0, 13 - 2.4 * k, 2.4, 1, RAINBOW[k]);
        a.disc(0, 44, 0, 2.5, 1, GOLD_BLOCK);
        a.owner(EX, 6, 44, 0);
        a.owner(RA, -6, 44, 0);
        a.owner(RI, 0, 44, 6);
        a.shell(0, 56, 0, 5, WHITE_STAINED_GLASS);
        a.ring(0, 56, 0, 9, 1, 1, GOLD_BLOCK);
        int hub = a.portal(10, 0, -4, 0, 0, 3, 4);
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI / 3 + 0.4;
            double an = ((ang % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI) / (2 * Math.PI);
            int want = 12 + 4 * i, n = (int) Math.max(0, Math.min(2, Math.round((want - 1) / 17.6 - an)));
            int by = (int) Math.round(1 + 17.6 * (an + n));
            int ix = x(40, ang), iz = z(40, ang);
            a.island(ix, by, iz, 6, 10, (u, v) -> RAINBOW[((int) (Math.hypot(u, v) / 1.1)) % 7], WHITE_CONCRETE);
            a.bridge(x(9.5, ang), by, z(9.5, ang), x(34, ang), by, z(34, ang), 3, QUARTZ_SLAB, SEA_LANTERN, RAINBOW[i % 7]);
            int pp = a.portal(ix + x(2.5, ang), by, iz + z(2.5, ang), ix, iz, 3, 4);
            a.dest(pp, hub);
            a.dest(hub, pp);
            a.anchor(ix, by, iz);
            a.enemy(ix, by, iz);
        }
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4 + 0.2;
            int bx = x(22, ang), bz = z(22, ang), by = 16 + (i % 4) * 5;
            a.shell(bx, by, bz, 2.5, RAINBOW[i % 7]);
            a.column(bx, 1, bz, by - 3, CHAIN_M);
        }
        for (int i = 0; i < 6; i++) a.pad(x(16, i * Math.PI / 3), 0, z(16, i * Math.PI / 3));
        for (int i = 0; i < 8; i++) a.tomb(x(26, i * Math.PI / 4 + 0.3), 0, z(26, i * Math.PI / 4 + 0.3));
        for (int i = 0; i < 8; i++) a.enemy(x(29, i * Math.PI / 4), 0, z(29, i * Math.PI / 4));
    }

    // ================================================================ 12) KANIN SONU: dev canavarın kaburga kafesi
    static void endOfBlood(Arena a) {
        final int L = 38, W = 17;
        for (int xx = -W; xx <= W; xx++) for (int zz = -L; zz <= L; zz++) {
            double n = a.noise(xx * 0.2, zz * 0.2);
            a.set(xx, 0, zz, n < 0.35 ? NETHER_WART_BLOCK : (n < 0.7 ? RED_NETHER_BRICKS : NETHER_BRICKS), 1);
            a.set(xx, -1, zz, NETHER_WART_BLOCK, 1);
        }
        a.hang(0, -2, 0, 30, 16, NETHER_WART_BLOCK, RED_NETHER_BRICKS);
        for (int i = 0; i < 6; i++) a.disc(a.rnd.nextInt(24) - 12, 0, a.rnd.nextInt(60) - 30, 2.5, 1, i % 3 == 0 ? MAGMA_BLOCK : RED_CONCRETE);
        for (int zc = -30; zc <= 30; zc += 6) for (int s = 0; s <= 80; s++) {
            double t = Math.PI * s / 80;
            int rx = (int) Math.round(W * Math.cos(t)), ry = (int) Math.round(21 * Math.sin(t));
            for (int q = 0; q < 2; q++) { a.block(rx, ry + 1, zc + q, BONE_BLOCK); a.block(rx, ry + 2, zc + q, BONE_BLOCK); }
        }
        a.line(0, 22, -L, 0, 22, L, 3, BONE_BLOCK);
        a.fillBox(-2, 3, -24, 2, 3, 24, BONE_BLOCK);
        a.ramp(0, 0, -34, 0, 3, -25, 5, null, BONE_BLOCK);
        a.ramp(0, 3, 25, 0, 0, 34, 5, null, BONE_BLOCK);
        for (int zz = -22; zz <= 22; zz += 8) for (int xx = -2; xx <= 2; xx += 4) a.column(xx, 0, zz, 3, BONE_BLOCK);
        a.shell(0, 13, 0, 5, RED_CONCRETE, NETHER_WART_BLOCK);
        a.block(0, 13, 0, SHROOMLIGHT);
        for (int k = 0; k < 6; k++) a.line(0, 13, 0, (k % 2 == 0 ? -1 : 1) * 15, 9 + (k / 2) * 4, (k / 2 - 1) * 12, 1, NETHER_WART_BLOCK);
        for (int xx = -12; xx <= 12; xx += 4) { a.cone(xx, 1, L - 1, 1.3, 6, BONE_BLOCK); a.cone(xx, 1, -L + 1, 1.3, 6, BONE_BLOCK); }
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) a.lift(sx * 11, 0, sz * 14, 25);
        for (int i = 0; i < 8; i++) a.soulSpots.add(a.stand(a.rnd.nextInt(24) - 12, 0, a.rnd.nextInt(60) - 30));
        for (int i = -2; i <= 2; i++) a.anchor(0, 22, i * 9);
        for (int i = 0; i < 10; i++) a.enemy(i % 2 == 0 ? -11 : 11, 0, -28 + i * 6);
        a.owner(EX, 0, 22, -6);
        a.owner(RA, 0, 22, 0);
        a.owner(VO, 0, 22, 6);
    }

    // ================================================================ 13) ABADİ KABUS: perili konak
    static void eternalNightmare(Arena a) {
        final int H = 21;
        for (int xx = -H; xx <= H; xx++) for (int zz = -H; zz <= H; zz++) a.set(xx, 0, zz, ((Math.floorDiv(xx, 7) + Math.floorDiv(zz, 7)) & 1) == 0 ? DEEPSLATE_TILES : POLISHED_BLACKSTONE, 1);
        a.hang(0, -1, 0, 26, 16, BLACKSTONE, DEEPSLATE);
        for (int y = 1; y <= 20; y++) for (int t = -H; t <= H; t++) for (int side = 0; side < 4; side++) {
            int bx = side < 2 ? t : (side == 2 ? -H : H), bz = side < 2 ? (side == 0 ? -H : H) : t;
            boolean win = ((y >= 3 && y <= 5) || (y >= 10 && y <= 12) || (y >= 17 && y <= 19)) && Math.floorMod(t, 6) == 3;
            if (side == 1 && y <= 4 && Math.abs(t) <= 1) continue;
            a.set(bx, y, bz, win ? PURPLE_STAINED_GLASS : POLISHED_BLACKSTONE_BRICKS, 0);
        }
        for (int fl = 7; fl <= 14; fl += 7) {
            for (int xx = -H + 1; xx <= H - 1; xx++) for (int zz = -H + 1; zz <= H - 1; zz++) {
                if (Math.max(Math.abs(xx), Math.abs(zz)) < 15) continue;
                boolean hole = fl == 7 ? (xx >= -20 && xx <= -18 && zz >= -12 && zz <= 12) : (xx >= 18 && xx <= 20 && zz >= -12 && zz <= 12);
                if (hole) continue;
                a.set(xx, fl, zz, DEEPSLATE_TILES, 1);
                if (Math.max(Math.abs(xx), Math.abs(zz)) == 15) a.set(xx, fl + 1, zz, POLISHED_BLACKSTONE_WALL, 0);
            }
        }
        a.ramp(-19, 0, -12, -19, 7, 12, 3, POLISHED_BLACKSTONE_WALL, DEEPSLATE_TILES);
        a.ramp(19, 7, 12, 19, 14, -12, 3, POLISHED_BLACKSTONE_WALL, DEEPSLATE_TILES);
        int[] lines = {-14, -7, 0, 7, 14};
        for (int ln : lines) for (int seg = -3; seg < 3; seg++) {
            int s0 = seg * 7 + 1;
            if (a.rnd.nextInt(5) != 0) { for (int q = s0; q < s0 + 6; q++) { if (Math.abs(q - (s0 + 3)) <= 1) continue; for (int y = 1; y <= 4; y++) { a.set(ln, y, q, POLISHED_BLACKSTONE_BRICKS, 0); } } }
            if (a.rnd.nextInt(5) != 0) { for (int q = s0; q < s0 + 6; q++) { if (Math.abs(q - (s0 + 3)) <= 1) continue; for (int y = 1; y <= 4; y++) { a.set(q, y, ln, POLISHED_BLACKSTONE_BRICKS, 0); } } }
        }
        for (int zz = -H + 7; zz <= H - 7; zz += 7) a.line(-H, 21, zz, H, 21, zz, 1, POLISHED_BLACKSTONE_BRICKS);
        a.column(0, 16, 0, 5, CHAIN_M);
        a.block(0, 15, 0, SOUL_LANTERN);
        for (int k = 0; k < 4; k++) { a.block(x(3, k * Math.PI / 2), 15, z(3, k * Math.PI / 2), SOUL_LANTERN); a.column(x(3, k * Math.PI / 2), 16, z(3, k * Math.PI / 2), 5, CHAIN_M); }
        for (int xx = -4; xx <= 4; xx += 4) a.line(xx, 21, -3, xx, 21, 3, 1, POLISHED_BLACKSTONE_BRICKS);
        a.shell(0, 26, 0, 4, BLACK_CONCRETE, OBSIDIAN);
        for (int k = 0; k < 8; k++) a.block(-H + 3 + a.rnd.nextInt(40), 3, -H + 1, SHROOMLIGHT);
        for (int i = 0; i < 8; i++) a.tomb(-17 + (i % 4) * 11, 0, -17 + (i / 4) * 33);
        int[] cc = {-17, -10, -4, 3, 10, 17};
        for (int i = 0; i < 10; i++) a.enemy(cc[a.rnd.nextInt(6)], 0, cc[a.rnd.nextInt(6)]);
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) { a.lift(sx * 9, 0, sz * 9, 24); a.anchor(sx * 18, 14, sz * 18); a.anchor(sx * 18, 7, sz * 18); }
        a.owner(EX, 0, 14, -18);
        a.owner(RI, 5, 14, -18);
        a.owner(VO, -5, 14, -18);
    }

    // ================================================================ 14) GERÇEKLİĞİN ÇÖKÜŞÜ: batan zigurat
    static void collapseOfReality(Arena a) {
        int[] r = {46, 40, 34, 28, 22, 16};
        for (int k = 0; k < 6; k++) {
            a.ring(0, 2 * k, 0, r[k], 6, 2, k % 2 == 0 ? STONE_BRICKS : DEEPSLATE_BRICKS, k % 2 == 0 ? CRACKED_STONE_BRICKS : DEEPSLATE_TILES);
            for (int m = 0; m < 3; m++) {
                double ang = k * 0.9 + m * 2.09;
                if (k < 5) a.ramp(x(r[k] - 1, ang), 2 * k, z(r[k] - 1, ang), x(r[k] - 9, ang), 2 * k + 2, z(r[k] - 9, ang), 3, POLISHED_BLACKSTONE_WALL, k % 2 == 0 ? STONE_BRICKS : DEEPSLATE_BRICKS);
            }
            for (int m = 0; m < 6; m++) { double ang = m * Math.PI / 3 + k * 0.3; a.lamp(x(r[k] - 3, ang), 2 * k, z(r[k] - 3, ang), 2, POLISHED_BLACKSTONE_WALL, k % 2 == 0 ? SOUL_LANTERN : LANTERN); }
            for (int m = 0; m < 4; m++) { double ang = m * Math.PI / 2 + k * 0.7 + 0.5; a.cyl(x(r[k] - 4, ang), 2 * k + 1, z(r[k] - 4, ang), 1.2, 3 + a.rnd.nextInt(5), STONE_BRICKS, CRACKED_STONE_BRICKS); }
        }
        a.disc(0, 10, 0, 10, 1, POLISHED_BLACKSTONE_BRICKS, STONE_BRICKS);
        a.hang(0, -1, 0, 38, 26, DEEPSLATE, BASALT, COBBLED_DEEPSLATE);
        a.shell(0, 26, 0, 5, BLACK_CONCRETE, OBSIDIAN);
        a.ring(0, 26, 0, 9, 2, 1, GOLD_BLOCK, PURPLE_STAINED_GLASS);
        a.column(0, 11, 0, 12, GILDED_BLACKSTONE);
        for (int i = 0; i < 10; i++) { double ang = i * Math.PI / 5 + 0.2; a.enemy(x(42, ang), 0, z(42, ang)); }
        for (int k = 0; k < 4; k++) a.anchor(x(8, k * Math.PI / 2), 10, z(8, k * Math.PI / 2));
        a.owner(RA, 3, 10, 0);
        a.owner(RI, -3, 10, 0);
        a.owner(VO, 0, 10, 3);
    }

    // ================================================================ 15) DOMAIN ZERO: dört gerçekliğin kırık küresi
    static void fragment(Arena a, int type, int fx, int fy, int fz, int hub) {
        Arena.Mf top;
        Material[] under;
        switch (type) {
            case 0 -> { top = checker(RED_NETHER_BRICKS, NETHER_BRICKS); under = new Material[]{BLACKSTONE, BASALT}; }
            case 1 -> { top = checker(BLACKSTONE, GILDED_BLACKSTONE); under = new Material[]{BASALT, DEEPSLATE}; }
            case 2 -> { top = riftTop(13); under = new Material[]{AMETHYST_BLOCK, OBSIDIAN}; }
            default -> { top = checker(OBSIDIAN, POLISHED_BLACKSTONE); under = new Material[]{DEEPSLATE, OBSIDIAN}; }
        }
        a.island(fx, fy, fz, 13, 24, top, under);
        double outward = Math.atan2(fz, fx);
        switch (type) {
            case 0 -> {
                a.cyl(fx - 3, fy + 1, fz, 1, 10, POLISHED_BLACKSTONE_BRICKS); a.cyl(fx + 3, fy + 1, fz, 1, 10, POLISHED_BLACKSTONE_BRICKS);
                a.line(fx - 3, fy + 11, fz, fx + 3, fy + 11, fz, 1, BLACKSTONE);
                for (int bx = -2; bx <= 2; bx++) a.block(fx + bx, fy + 6, fz, bx == 0 ? QUARTZ_BLOCK : IRON_BLOCK);
                a.column(fx, fy + 7, fz, 4, CHAIN_M);
                for (int i = 0; i < 6; i++) a.tomb(fx + x(9, i * 1.05), fy, fz + z(9, i * 1.05));
                a.owner(EX, fx, fy, fz + 3);
            }
            case 1 -> {
                a.taper(fx, fy + 1, fz, 3.5, 2.2, 24, 1.2, BASALT, BLACKSTONE);
                a.spiral(fx, fz, 5.5, fy + 1, fy + 24, 3, BLACKSTONE_WALL, POLISHED_BLACKSTONE);
                a.disc(fx, fy + 24, fz, 4.5, 1, GILDED_BLACKSTONE);
                a.rock(fx, fy + 30, fz, 4.5, SHROOMLIGHT, RAW_GOLD_BLOCK);
                a.owner(RA, fx + 1, fy + 24, fz);
                a.enemy(fx, fy, fz + 8);
            }
            case 2 -> {
                for (int i = 0; i < 3; i++) a.cone(fx + x(8, i * 2.09), fy + 1, fz + z(8, i * 2.09), 1.8, 8, AMETHYST_BLOCK);
                a.owner(RI, fx, fy, fz);
            }
            default -> {
                for (int k = 0; k < 3; k++) a.lift(fx + x(7, k * 2.09), fy, fz + z(7, k * 2.09), 22);
                for (int i = 0; i < 5; i++) a.cone(fx + x(10, i * 1.25), fy + 1, fz + z(10, i * 1.25), 1.4, 7, OBSIDIAN);
                a.owner(VO, fx, fy, fz);
            }
        }
        int pp = a.portal(fx + x(6, outward), fy, fz + z(6, outward), fx, fz, 3, 4);
        a.dest(pp, hub);
        a.dest(hub, pp);
        a.anchor(fx, fy, fz);
        a.enemy(fx + x(9, outward + 1.1), fy, fz + z(9, outward + 1.1));
    }

    static void zero(Arena a) {
        a.island(0, -6, 0, 12, 12, (i, j) -> Math.hypot(i, j) < 4 ? GOLD_BLOCK : checker(BLACKSTONE, POLISHED_BLACKSTONE).m(i, j), BASALT, OBSIDIAN);
        int hub = a.portal(-3, -6, -8, 0, 0, 4, 5);
        a.shell(0, 30, 0, 14, BLACK_CONCRETE, OBSIDIAN);
        a.ring(0, 30, 0, 20, 2, 1, RED_CONCRETE);
        a.ring(0, 30, 0, 25, 2, 1, GOLD_BLOCK);
        a.ring(0, 30, 0, 30, 2, 1, PURPLE_CONCRETE);
        a.column(0, 45, 0, 20, PURPLE_STAINED_GLASS);
        int[] fh = {0, 3, 6, 9};
        Material[] deck = {POLISHED_BLACKSTONE_BRICKS, GILDED_BLACKSTONE, PURPUR_BLOCK, OBSIDIAN};
        for (int t = 0; t < 4; t++) {
            double ang = t * Math.PI / 2;
            int fx = x(54, ang), fz = z(54, ang);
            fragment(a, t, fx, fh[t], fz, hub);
            a.bridge(x(10, ang), -6, z(10, ang), x(41, ang), fh[t], z(41, ang), 5, BLACKSTONE_WALL, SEA_LANTERN, deck[t]);
        }
        for (int i = 0; i < 30; i++) { double ang = a.rnd.nextDouble() * 6.283, rr = 24 + a.rnd.nextInt(60); a.rock(x(rr, ang), a.rnd.nextInt(50) - 14, z(rr, ang), 1 + a.rnd.nextInt(3), BASALT, DEEPSLATE, OBSIDIAN, BLACKSTONE); }
        for (int i = 0; i < 16; i++) {
            double ang = i * Math.PI / 8 + 0.1;
            int ox = x(78, ang), oz = z(78, ang), oy = (i % 4) * 6;
            a.taper(ox, oy, oz, 1.8, 1.0, 18, 0, BLACKSTONE, POLISHED_BLACKSTONE);
            a.block(ox, oy + 18, oz, SEA_LANTERN);
        }
        for (int i = 0; i < 8; i++) a.enemy(x(7, i * Math.PI / 4), -6, z(7, i * Math.PI / 4));
        a.throne = a.stand(0, -6, 0);
    }
}
