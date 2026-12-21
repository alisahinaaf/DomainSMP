package me.domainsmp;

import org.bukkit.Material;

import static me.domainsmp.ArenaBuilders.CHAIN_M;
import static me.domainsmp.ArenaBuilders.RAINBOW;
import static me.domainsmp.ArenaBuilders.checker;
import static me.domainsmp.ArenaBuilders.gothTop;
import static me.domainsmp.ArenaBuilders.x;
import static me.domainsmp.ArenaBuilders.yh;
import static me.domainsmp.ArenaBuilders.z;
import static org.bukkit.Material.*;

/** Yeni nesil domain tasarımları: Rift (geod), birleşimler, Zero (Babil kulesi). */
final class ArenaBuilders2 {
    private ArenaBuilders2() {}
    private static final AbilityType EX = AbilityType.EXECUTION, RA = AbilityType.RAGNAROK, RI = AbilityType.RIFT, VO = AbilityType.VOID;

    // ================================================================ RIFT: dev ametist geod mağarası
    static void riftGeode(Arena a) {
        final int R = 34, CY = 9;
        for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) for (int k = -R; k <= R; k++) {
            double d = Math.sqrt(i * i + j * j + k * k);
            if (d > R || d < R - 2.2) continue;
            int y = CY + k;
            if (y < -2) continue;
            if (a.noise(i * 0.13 + 7, j * 0.13 + k * 0.11) > 0.72) continue;
            Material m = d <= R - 1.2 ? (a.noise(i * 0.5, k * 0.5 + j * 0.3) > 0.82 ? BUDDING_AMETHYST : AMETHYST_BLOCK) : (d <= R - 0.6 ? CALCITE : SMOOTH_BASALT);
            a.set(i, y, j, m, 0);
        }
        a.discF(0, 0, 0, 32, 2, (i, j) -> {
            double d = Math.hypot(i, j);
            if (d < 5) return PURPUR_BLOCK;
            if (d >= 22 && d < 23.5) return CRYING_OBSIDIAN;
            if (d >= 30) return SMOOTH_BASALT;
            return ((Math.floorDiv(i, 3) + Math.floorDiv(j, 3)) & 1) == 0 ? AMETHYST_BLOCK : CALCITE;
        });
        a.disc(0, 1, 0, 6, 1, PURPUR_BLOCK, CALCITE);
        a.owner(RI, 0, 1, 0);
        java.util.List<Integer> towerPortals = new java.util.ArrayList<>(), floorPortals = new java.util.ArrayList<>();
        for (int i = 0; i < 7; i++) {
            double ang = i * 2 * Math.PI / 7 + 0.4;
            int dist = 24 + (i % 2) * 3, h = 12 + (i * 5) % 14;
            int tx = x(dist, ang), tz = z(dist, ang);
            a.taper(tx, 1, tz, 4.5, 2.5, h, 1.5, AMETHYST_BLOCK, CALCITE);
            a.spiral(tx, tz, 6.5, 1, h, 3, null, AMETHYST_BLOCK, CALCITE);
            a.disc(tx, h, tz, 4.2, 1, AMETHYST_BLOCK, CALCITE);
            a.cone(tx + 1, h + 1, tz, 1.5, 5, AMETHYST_BLOCK);
            a.anchor(tx, h, tz);
            towerPortals.add(a.portal(tx + x(2.3, ang + Math.PI), h, tz + z(2.3, ang + Math.PI), tx, tz, 2, 3));
        }
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI / 3 + 0.2;
            floorPortals.add(a.portal(x(27, ang), 0, z(27, ang), 0, 0, 3, 4));
        }
        for (int f : floorPortals) for (int t : towerPortals) { a.dest(f, t); a.dest(t, f); }
        for (int f : floorPortals) a.portals.get(f).random = true;
        for (int t : towerPortals) a.portals.get(t).random = true;
        for (int i = 0; i < 14; i++) {
            double ang = a.rnd.nextDouble() * 6.283, rr = a.rnd.nextDouble() * 28;
            int cyy = (int) (CY + Math.sqrt(R * R - rr * rr) - 2);
            a.icone(x(rr, ang), cyy, z(rr, ang), 2.2, 6 + a.rnd.nextInt(5), AMETHYST_BLOCK, CALCITE);
        }
        for (int i = 0; i < 16; i++) {
            double ang = a.rnd.nextDouble() * 6.283, rr = 8 + a.rnd.nextDouble() * 18;
            a.cone(x(rr, ang), 1, z(rr, ang), 1.6, 4 + a.rnd.nextInt(4), AMETHYST_BLOCK);
        }
        for (int i = 0; i < 8; i++) a.lamp(x(14, i * Math.PI / 4), 0, z(14, i * Math.PI / 4), 2, AMETHYST_BLOCK, SEA_LANTERN);
        for (int i = 0; i < 10; i++) a.enemy(x(30, i * Math.PI / 5 + 0.15), 0, z(30, i * Math.PI / 5 + 0.15));
    }

    // ================================================================ İNFAZ + RIFT: parçalanmış katedral
    static void fracturedFuneral(Arena a) {
        a.island(0, 0, 0, 34, 26, (i, j) -> Math.hypot(i, j) > 30 ? NETHER_BRICKS : checker(POLISHED_BLACKSTONE, BLACKSTONE).m(i, j), BLACKSTONE, DEEPSLATE, BASALT);
        for (int z0 = -20; z0 <= 12; z0++) for (int y = 1; y <= 14; y++) for (int s = -1; s <= 1; s += 2) {
            boolean pillar = Math.floorMod(z0, 4) == 0;
            a.block(8 * s, y, z0, (!pillar && y >= 4 && y <= 11) ? RED_STAINED_GLASS : POLISHED_BLACKSTONE_BRICKS);
        }
        for (int xx = -8; xx <= 8; xx++) for (int y = 1; y <= 17; y++) {
            if (Math.abs(xx) <= 2 && y <= 6) continue;
            double dd = Math.hypot(xx, y - 12);
            a.block(xx, y, 12, dd <= 3.2 ? RED_STAINED_GLASS : (dd <= 4.2 ? POLISHED_BLACKSTONE_BRICKS : BLACKSTONE));
        }
        for (int deg = 180; deg <= 360; deg += 2) {
            int ax = x(8, Math.toRadians(deg)), az = -20 + z(8, Math.toRadians(deg));
            for (int y = 1; y <= 14; y++) a.block(ax, y, az, (y >= 4 && y <= 11 && deg % 20 < 10) ? RED_STAINED_GLASS : POLISHED_BLACKSTONE_BRICKS);
        }
        for (int z0 = -20; z0 <= 12; z0 += 4) if (a.rnd.nextInt(100) > 35) a.line(-8, 15, z0, 8, 15, z0, 1, POLISHED_BLACKSTONE_BRICKS);
        for (int z0 = -18; z0 <= 10; z0++) { a.block(0, 1, z0, RED_CARPET); a.block(1, 1, z0, RED_CARPET); a.block(-1, 1, z0, RED_CARPET); }
        for (int z0 = -12; z0 <= 8; z0 += 3) for (int xx = 3; xx <= 6; xx++) { a.block(xx, 1, z0, POLISHED_BLACKSTONE_SLAB); a.block(-xx, 1, z0, POLISHED_BLACKSTONE_SLAB); }
        a.block(0, 1, -18, POLISHED_BLACKSTONE);
        a.block(0, 2, -18, SOUL_LANTERN);
        for (int zc : new int[]{-12, 0}) { a.column(0, 12, zc, 3, CHAIN_M); a.block(0, 11, zc, SOUL_LANTERN); }
        for (int s = -1; s <= 1; s += 2) {
            a.taper(14 * s, 1, 12, 3.5, 3, 30, 1.2, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE);
            a.spiral(14 * s, 12, 5.5, 1, 30, 3, BLACKSTONE_WALL, POLISHED_BLACKSTONE_BRICKS);
            a.disc(14 * s, 30, 12, 4.5, 1, POLISHED_BLACKSTONE_BRICKS);
            a.cone(14 * s, 31, 12, 3.5, 10, BLACKSTONE, POLISHED_BLACKSTONE_BRICKS);
            a.anchor(14 * s, 30, 12);
        }
        for (int i = 0; i < 16; i++) {
            int tx = (a.rnd.nextBoolean() ? 1 : -1) * (14 + a.rnd.nextInt(14)), tz = -18 + a.rnd.nextInt(40);
            if (i % 3 == 0) { tx = -10 + a.rnd.nextInt(21); tz = 17 + a.rnd.nextInt(10); }
            a.tomb(tx, 0, tz);
        }
        for (int i = 0; i < 6; i++) a.deadTree((i % 2 == 0 ? 1 : -1) * (20 + a.rnd.nextInt(8)), 0, -14 + i * 5, 8, CRIMSON_STEM, SHROOMLIGHT);
        int hub = a.portal(-2, 0, 22, 0, 0, 3, 4);
        for (int i = 0; i < 5; i++) {
            double ang = i * 2 * Math.PI / 5 + 0.6;
            int fx = x(50, ang), fz = z(50, ang), fy = 6 + (i * 4) % 16;
            a.island(fx, fy, fz, 7, 12, gothTop(7), BLACKSTONE, DEEPSLATE);
            a.cyl(fx - 2, fy + 1, fz, 1, 5, POLISHED_BLACKSTONE_BRICKS);
            a.cyl(fx + 2, fy + 1, fz, 1, 7, POLISHED_BLACKSTONE_BRICKS);
            a.tomb(fx, fy, fz + 2);
            a.lamp(fx + 3, fy, fz - 2, 2, POLISHED_BLACKSTONE_BRICKS, SOUL_LANTERN);
            int pp = a.portal(fx + x(2.5, ang), fy, fz + z(2.5, ang), fx, fz, 3, 4);
            a.dest(pp, hub);
            a.dest(hub, pp);
            a.anchor(fx, fy, fz);
            a.enemy(fx, fy, fz);
        }
        for (int i = 0; i < 6; i++) a.enemy(-8 + i * 3, 0, 24);
        a.owner(EX, 0, 0, -14);
        a.owner(RI, 4, 0, -14);
    }

    // ================================================================ YIKIM + RIFT: çatlayan dünya, ametist damarlar
    static void crackedEarth(Arena a) {
        final int R = 52;
        Arena.Hf th = (i, j) -> {
            double d = Math.hypot(i, j);
            if (d > 7 && Math.abs(a.noise(i * 0.07 + 3, j * 0.07 + 9) - 0.5) < 0.04) return Double.NaN;
            if (d > 15 && d < 19) {
                int m = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(j, i))), 90);
                if (m > 10 && m < 80) return Double.NaN;
            }
            double base = (a.noise(i * 0.05, j * 0.05) - 0.5) * 5;
            return d < 14 ? 2 + (14 - d) * 0.25 + base * 0.3 : base;
        };
        a.terrain(0, 0, R, 0, 2, th, (i, j) -> Math.floorMod(i * 3 + j * 5, 17) == 0 ? GILDED_BLACKSTONE : checker(BASALT, BLACKSTONE).m(i, j), DEEPSLATE);
        a.hang(0, -6, 0, R * 0.8, 24, DEEPSLATE, AMETHYST_BLOCK, MAGMA_BLOCK);
        int placed = 0;
        for (int t = 0; t < 900 && placed < 60; t++) {
            int i = a.rnd.nextInt(2 * R - 1) - R + 1, j = a.rnd.nextInt(2 * R - 1) - R + 1;
            if (Math.hypot(i, j) > R - 3) continue;
            double h = th.h(i, j);
            if (Double.isNaN(h)) continue;
            boolean edge = Double.isNaN(th.h(i + 2, j)) || Double.isNaN(th.h(i - 2, j)) || Double.isNaN(th.h(i, j + 2)) || Double.isNaN(th.h(i, j - 2));
            if (!edge) continue;
            a.cone(i, (int) Math.round(h) + 1, j, 1.5, 4 + a.rnd.nextInt(6), AMETHYST_BLOCK);
            placed++;
        }
        int by = yh(th, 0, 0);
        a.taper(0, by + 1, 0, 4.5, 3.5, 14, 1.2, GILDED_BLACKSTONE, POLISHED_BLACKSTONE_BRICKS);
        a.spiral(0, 0, 6.5, by + 1, by + 15, 3, BLACKSTONE_WALL, POLISHED_BLACKSTONE_BRICKS);
        a.disc(0, by + 15, 0, 5, 1, GILDED_BLACKSTONE, POLISHED_BLACKSTONE_BRICKS);
        a.owner(RA, 1, by + 15, 0);
        a.owner(RI, -1, by + 15, 1);
        for (int i = 0; i < 8; i++) { double ang = i * Math.PI / 4 + 0.3; int px = x(11, ang), pz = z(11, ang), py = yh(th, px, pz); a.cyl(px, py + 1, pz, 1.2, 6 + i % 3, BASALT, POLISHED_BASALT); a.cyl(px, py + 7 + i % 3, pz, 2, 1, GOLD_BLOCK); }
        int[] outer = {40, 160, 280}, inner = {100, 220, 340};
        for (int k = 0; k < 3; k++) {
            double ao = Math.toRadians(outer[k]), ai = Math.toRadians(inner[k]);
            int ox = x(26, ao), oz = z(26, ao), ix = x(9, ai), iz = z(9, ai);
            int oy = yh(th, ox, oz), iy = yh(th, ix, iz);
            a.disc(ox, oy, oz, 4, 1, POLISHED_BLACKSTONE_BRICKS);
            a.disc(ix, iy, iz, 4, 1, POLISHED_BLACKSTONE_BRICKS);
            int po = a.portal(ox, oy, oz, 0, 0, 3, 4), pi = a.portal(ix, iy, iz, 0, 0, 3, 4);
            a.link(po, pi);
        }
        for (int i = 0; i < 14; i++) {
            double ang = a.rnd.nextDouble() * 6.283, rr = 22 + a.rnd.nextInt(26);
            int px = x(rr, ang), pz = z(rr, ang);
            double h = th.h(px, pz);
            if (Double.isNaN(h)) continue;
            a.cyl(px, (int) Math.round(h) + 1, pz, 1.2, 4 + a.rnd.nextInt(5), BASALT, POLISHED_BASALT);
            if (i % 3 == 0) a.lamp(px + 2, (int) Math.round(h), pz, 2, BLACKSTONE_WALL, LANTERN);
        }
        for (int i = 0; i < 12; i++) {
            double ang = i * Math.PI / 6 + 0.2;
            int ex = x(36, ang), ez = z(36, ang);
            double h = th.h(ex, ez);
            if (!Double.isNaN(h)) a.enemy(ex, (int) Math.round(h), ez);
        }
        if (a.enemySpots.isEmpty()) a.enemy(30, by, 0);
    }

    // ================================================================ RIFT + HİÇLİK: sonsuz koridor (portallı döngü)
    static void infiniteCorridor(Arena a) {
        final int L = 46, RR = 10, CYT = 9;
        for (int xx = -L; xx <= L; xx++) for (int yy = 0; yy <= 2 * CYT + 1; yy++) for (int zz = -RR; zz <= RR; zz++) {
            double d = Math.hypot(yy - CYT, zz);
            if (d > RR || d < RR - 1.3) continue;
            int m6 = Math.floorMod(xx, 6);
            boolean rib = m6 == 0;
            boolean win = !rib && m6 >= 2 && m6 <= 4 && yy >= 5 && yy <= 14 && Math.abs(zz) > 3;
            Material m = rib ? POLISHED_BLACKSTONE_BRICKS : (win ? PURPLE_STAINED_GLASS : (a.noise(xx * 0.3, zz * 0.3 + yy * 0.2) > 0.8 ? CRYING_OBSIDIAN : BLACKSTONE));
            if (rib && yy == 2 * CYT && zz == 0) m = SEA_LANTERN;
            a.set(xx, yy, zz, m, 0);
        }
        for (int xx = -L; xx <= L; xx++) for (int zz = -7; zz <= 7; zz++) a.set(xx, 0, zz, ((Math.floorDiv(xx, 3) + Math.floorDiv(zz, 3)) & 1) == 0 ? POLISHED_BLACKSTONE : OBSIDIAN, 1);
        for (int xx = -L + 6; xx <= L - 6; xx += 6) a.line(xx, 9, -RR + 1, xx, 9, RR - 1, 1, POLISHED_BLACKSTONE_BRICKS);
        for (int xx = -L + 6; xx <= L - 6; xx++) for (int zz = -1; zz <= 1; zz++) a.set(xx, 10, zz, DEEPSLATE_TILES, 1);
        for (int xx = -L + 6; xx <= L - 6; xx++) { a.block(xx, 11, -2, POLISHED_BLACKSTONE_WALL); a.block(xx, 11, 2, POLISHED_BLACKSTONE_WALL); }
        a.disc(0, 1, 0, 4, 1, GILDED_BLACKSTONE, POLISHED_BLACKSTONE_BRICKS);
        int fa = a.portal(-(L - 6), 0, -2, 0, 0, 4, 4), fb = a.portal(L - 6, 0, -2, 0, 0, 4, 4);
        a.link(fa, fb);
        int ca = a.portal(-(L - 10), 10, -1, 0, 0, 3, 4), cb = a.portal(L - 10, 10, -1, 0, 0, 3, 4);
        a.link(ca, cb);
        for (int xx : new int[]{-24, 0, 24}) a.lift(xx, 0, 4, 11);
        for (int xx : new int[]{-30, -15, 0, 15, 30}) a.anchor(xx, 10, 0);
        for (int i = 0; i < 10; i++) a.enemy((i % 2 == 0 ? -1 : 1) * (14 + (i / 2) * 6), 0, i % 3 - 1);
        a.owner(RI, 1, 1, 0);
        a.owner(VO, -1, 1, 0);
    }

    // ================================================================ KAOS CENNETİ: gökkuşağı kulesi + parkur
    private static void parkour(Arena a, int x1, int y1, int z1, int x2, int y2, int z2) {
        double len = Math.hypot(x2 - x1, z2 - z1);
        int n = Math.max(3, (int) (len / 4.2));
        double dx = (x2 - x1) / len, dz = (z2 - z1) / len;
        for (int s = 1; s < n; s++) {
            double t = s / (double) n, lat = Math.sin(s * 1.3) * 2.8;
            int bx = (int) Math.round(x1 + (x2 - x1) * t - dz * lat), bz = (int) Math.round(z1 + (z2 - z1) * t + dx * lat);
            int by = y1 + (int) Math.round((y2 - y1) * t) + (s % 3 == 0 ? 1 : 0);
            a.disc(bx, by, bz, 1.5, 1, RAINBOW[s % 7]);
            if (s % 4 == 2) a.block(bx, by + 1, bz, SEA_LANTERN);
        }
    }

    static void chaosParkour(Arena a) {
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
            int ix = x(42, ang), iz = z(42, ang);
            a.island(ix, by, iz, 6, 10, (u, v) -> RAINBOW[((int) (Math.hypot(u, v) / 1.1)) % 7], WHITE_CONCRETE);
            parkour(a, x(10, ang), by, z(10, ang), x(36, ang), by, z(36, ang));
            a.disc(x(10, ang), by, z(10, ang), 2, 1, RAINBOW[i % 7]);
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

    // ================================================================ KANIN SONU: kaburga kafesine ekstra kemik detayı
    static void bloodExtras(Arena a) {
        final int L = 38;
        for (int zz = -34; zz <= 34; zz += 4) {
            a.cyl(0, 22, zz, 1.8, 2, BONE_BLOCK);
            a.block(0, 24, zz, BONE_BLOCK); a.block(0, 25, zz, BONE_BLOCK);
            a.block(1, 23, zz, BONE_BLOCK); a.block(-1, 23, zz, BONE_BLOCK);
        }
        for (int zc = -30; zc <= 30; zc += 6) {
            a.cone(0, 23, zc, 1.3, 5, BONE_BLOCK);
            a.cone(17, 1, zc, 1.2, 5, BONE_BLOCK);
            a.cone(-17, 1, zc, 1.2, 5, BONE_BLOCK);
            for (double t : new double[]{0.9, 1.3, 1.8, 2.2}) {
                int rx = (int) Math.round(17 * Math.cos(t)), ry = (int) Math.round(21 * Math.sin(t));
                int len = 4 + a.rnd.nextInt(5);
                a.column(rx, ry + 1 - len, zc, len, NETHER_WART_BLOCK);
            }
        }
        for (int i = 0; i < 12; i++) {
            int sx = (i % 2 == 0 ? -1 : 1) * (12 + a.rnd.nextInt(3)), sz = -32 + i * 5;
            a.column(sx, 1, sz, 3, IRON_BARS);
            a.block(sx, 4, sz, SKELETON_SKULL);
        }
        a.line(0, 13, 0, 16, 6, -14, 3, NETHER_WART_BLOCK, RED_CONCRETE);
        a.line(0, 13, 0, -16, 6, 14, 3, NETHER_WART_BLOCK, RED_CONCRETE);
        a.line(0, 13, 0, 16, 7, 14, 3, NETHER_WART_BLOCK, RED_CONCRETE);
        a.line(0, 13, 0, -16, 7, -14, 3, NETHER_WART_BLOCK, RED_CONCRETE);
        a.ball(0, 13, 0, 2.2, SHROOMLIGHT);
        for (int i = 0; i < 4; i++) {
            int mx = (i % 2 == 0 ? -1 : 1) * 10, mz = (i < 2 ? -1 : 1) * 24;
            a.cyl(mx, 1, mz, 2, 2, BONE_BLOCK);
            a.soulSpots.add(a.stand(mx, 2, mz));
        }
        a.cone(0, 1, L - 1, 3, 9, BONE_BLOCK);
        a.cone(0, 1, -L + 1, 3, 9, BONE_BLOCK);
    }

    // ================================================================ KANLI KIYAMET: yanardağa ekstra yapı
    static void volcanoExtras(Arena a) {
        final int R = 56;
        Arena.Hf th = (i, j) -> {
            double d = Math.hypot(i, j), n = (a.noise(i * 0.08, j * 0.08) - 0.5) * 3;
            if (d < 7) return 33;
            return Math.max(0, 40 * (1 - (d - 7) / (R - 7)) + n);
        };
        a.wallRing(0, 39, 0, 11, 5, 24, 4, 10, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE);
        a.wallRing(0, 44, 0, 11, 1, 0, 0, 0, BLACKSTONE_WALL);
        for (int k = 0; k < 8; k++) { double ang = k * Math.PI / 4; a.cone(x(8, ang), yh(th, x(8, ang), z(8, ang)) + 1, z(8, ang), 1.4, 6, OBSIDIAN); }
        a.spiral(0, 0, 5.5, 33, 38, 3, BLACKSTONE_WALL, POLISHED_BLACKSTONE_BRICKS);
        a.disc(0, 34, 0, 2.5, 1, GILDED_BLACKSTONE, POLISHED_BLACKSTONE_BRICKS);
        a.block(0, 35, 0, SOUL_LANTERN);
        for (int k = 0; k < 4; k++) {
            double ang = k * Math.PI / 2 + 0.7;
            for (int s = 9; s < R - 4; s++) { int i = x(s, ang), j = z(s, ang); a.block(i, yh(th, i, j), j, MAGMA_BLOCK); a.block(i - 1, yh(th, i - 1, j), j, MAGMA_BLOCK); }
        }
        for (int i = 0; i < 14; i++) {
            double ang = a.rnd.nextDouble() * 6.283, rr = 16 + a.rnd.nextInt(32);
            int tx = x(rr, ang), tz = z(rr, ang);
            if (i % 2 == 0) a.deadTree(tx, yh(th, tx, tz), tz, 7, CRIMSON_STEM, SHROOMLIGHT);
            else a.rock(tx, yh(th, tx, tz) + 1, tz, 2.5, BASALT, BLACKSTONE);
        }
        for (int k = 0; k < 4; k++) {
            double ang = k * Math.PI / 2 + Math.PI / 4;
            int tx = x(14, ang), tz = z(14, ang), ty = yh(th, tx, tz);
            a.taper(tx, ty + 1, tz, 3, 2.5, 10, 1, POLISHED_BLACKSTONE_BRICKS, BLACKSTONE);
            a.disc(tx, ty + 11, tz, 3.5, 1, POLISHED_BLACKSTONE_BRICKS);
            a.block(tx, ty + 12, tz, SOUL_LANTERN);
            a.anchor(tx, ty + 11, tz);
        }
    }

    // ================================================================ ABADİ KABUS: lanetli orman
    static void nightmareForest(Arena a) {
        final int R = 50;
        double[][] pits = new double[6][2];
        for (int i = 0; i < 6; i++) { double ang = i * Math.PI / 3 + 0.4; pits[i][0] = x(26 + (i % 2) * 8, ang); pits[i][1] = z(26 + (i % 2) * 8, ang); }
        Arena.Hf th = (i, j) -> {
            double d = Math.hypot(i, j);
            for (double[] pc : pits) if (Math.hypot(i - pc[0], j - pc[1]) < 5 + a.noise(i * 0.3, j * 0.3) * 1.5) return Double.NaN;
            double h = (a.noise(i * 0.07, j * 0.07) - 0.5) * 12 + (a.noise(i * 0.2, j * 0.2) - 0.5) * 2;
            if (d < 12) h = 2 + (12 - d) * 0.35;
            return h;
        };
        a.terrain(0, 0, R, 0, 2, th, (i, j) -> a.noise(i * 0.15 + 5, j * 0.15) > 0.55 ? SOUL_SOIL : (((i + j) & 1) == 0 ? BLACKSTONE : DEEPSLATE), DEEPSLATE);
        a.hang(0, -8, 0, R * 0.75, 26, DEEPSLATE, BLACKSTONE, SOUL_SOIL);
        for (int i = 0; i < 70; i++) {
            double ang = a.rnd.nextDouble() * 6.283, rr = 14 + a.rnd.nextDouble() * 34;
            int tx = x(rr, ang), tz = z(rr, ang);
            double h = th.h(tx, tz);
            if (Double.isNaN(h)) continue;
            int ty = (int) Math.round(h), tall = 9 + a.rnd.nextInt(8);
            a.deadTree(tx, ty, tz, tall, DARK_OAK_LOG, i % 4 == 0 ? SHROOMLIGHT : AIR);
            if (i % 3 == 0) { a.block(tx + 1, ty + tall / 2, tz, SHROOMLIGHT); a.block(tx + 1, ty + tall / 2, tz + 1, SHROOMLIGHT); }
            if (i % 5 == 0) { a.column(tx + 2, ty + tall - 3, tz, 3, CHAIN_M); a.block(tx + 2, ty + tall - 4, tz, SOUL_LANTERN); }
        }
        for (int i = 0; i < 22; i++) {
            double ang = a.rnd.nextDouble() * 6.283, rr = 8 + a.rnd.nextDouble() * 38;
            int tx = x(rr, ang), tz = z(rr, ang);
            double h = th.h(tx, tz);
            if (!Double.isNaN(h)) a.tomb(tx, (int) Math.round(h), tz);
        }
        int bh = yh(th, 0, 0);
        for (int y = 0; y < 42; y++) a.wallRing((int) (y * 0.2), bh + 1 + y, 0, 5, 1, 0, 0, 0, y % 9 == 0 ? POLISHED_BLACKSTONE_BRICKS : BLACKSTONE);
        for (int y = 0; y < 42; y += 7) a.disc((int) (y * 0.2), bh + 1 + y, 0, 4.5, 1, DEEPSLATE_TILES);
        a.disc(8, bh + 43, 0, 5, 1, POLISHED_BLACKSTONE_BRICKS);
        a.shell(14, bh + 52, 0, 4, WHITE_CONCRETE);
        a.block(8, bh + 44, 0, SOUL_LANTERN);
        a.lift(7, bh + 1, 0, 44);
        a.anchor(8, bh + 43, 0);
        a.owner(EX, 8, bh + 43, 2);
        a.owner(RI, 8, bh + 43, -2);
        a.owner(VO, 10, bh + 43, 0);
        for (int i = 0; i < 10; i++) {
            double ang = i * Math.PI / 5 + 0.2;
            int ex = x(34, ang), ez = z(34, ang);
            double h = th.h(ex, ez);
            if (!Double.isNaN(h)) a.enemy(ex, (int) Math.round(h), ez);
        }
        if (a.enemySpots.isEmpty()) a.enemy(20, bh, 0);
        for (int i = 0; i < 4; i++) { int lx = x(30, i * Math.PI / 2 + 0.8), lz = z(30, i * Math.PI / 2 + 0.8); double h = th.h(lx, lz); if (!Double.isNaN(h)) a.lift(lx, (int) Math.round(h), lz, 20); }
    }

    // ================================================================ DOMAIN ZERO: Gerçekliklerin Babil Kulesi
    static void zeroBabel(Arena a) {
        a.taper(0, -10, 0, 5, 4, 140, 1.3, BLACKSTONE, POLISHED_BLACKSTONE, OBSIDIAN);
        final int[] sy = {0, 30, 60, 90};
        final int[] sr = {42, 36, 30, 24};
        a.ringF(0, sy[0], 0, sr[0], sr[0] - 12, 1, checker(RED_NETHER_BRICKS, NETHER_BRICKS));
        a.ringF(0, sy[1], 0, sr[1], sr[1] - 12, 1, checker(BLACKSTONE, GILDED_BLACKSTONE));
        a.ringF(0, sy[2], 0, sr[2], sr[2] - 12, 1, (i, j) -> Math.hypot(i, j) / sr[2] < 0.55 ? PURPUR_BLOCK : (((i + j) & 1) == 0 ? AMETHYST_BLOCK : CALCITE));
        a.ringF(0, sy[3], 0, sr[3], sr[3] - 12, 1, checker(OBSIDIAN, CRYING_OBSIDIAN));
        Material[] und = {BLACKSTONE, BASALT, AMETHYST_BLOCK, OBSIDIAN};
        for (int k = 0; k < 4; k++) a.hang(0, sy[k] - 1, 0, sr[k] * 0.75, 12 + 4 * (3 - k), und[k], DEEPSLATE);
        a.spiral(0, 0, 8.5, 1, 112, 3, BLACKSTONE_WALL, POLISHED_BLACKSTONE_BRICKS, BASALT);
        double circ = 2 * Math.PI * 8.5, rise = 0.4 * circ;
        for (int k = 0; k < 4; k++) {
            double th = 2 * Math.PI * ((sy[k] - 1) / rise);
            a.line(x(10, th), sy[k], z(10, th), x(14, th), sy[k], z(14, th), 3, POLISHED_BLACKSTONE_BRICKS);
        }
        a.disc(0, 112, 0, 11, 1, GILDED_BLACKSTONE, POLISHED_BLACKSTONE);
        a.shell(0, 140, 0, 9, BLACK_CONCRETE, OBSIDIAN);
        a.ring(0, 140, 0, 14, 2, 1, RED_CONCRETE);
        a.ring(0, 140, 0, 19, 2, 1, GOLD_BLOCK);
        a.ring(0, 140, 0, 24, 2, 1, PURPLE_CONCRETE);
        a.column(0, 150, 0, 20, PURPLE_STAINED_GLASS);
        // gerçeklik 0: kanlı mezarlık
        for (int i = 0; i < 14; i++) a.tomb(x(36, i * Math.PI / 7 + 0.2), 0, z(36, i * Math.PI / 7 + 0.2));
        for (int i = 0; i < 6; i++) a.deadTree(x(39, i * Math.PI / 3), 0, z(39, i * Math.PI / 3), 9, CRIMSON_STEM, SHROOMLIGHT);
        a.cyl(24, 1, -3, 1, 10, POLISHED_BLACKSTONE_BRICKS); a.cyl(24, 1, 3, 1, 10, POLISHED_BLACKSTONE_BRICKS);
        a.line(24, 11, -3, 24, 11, 3, 1, BLACKSTONE);
        for (int zz = -2; zz <= 2; zz++) a.block(24, 6, zz, zz == 0 ? QUARTZ_BLOCK : IRON_BLOCK);
        for (int i = 0; i < 6; i++) a.brazier(x(18, i * Math.PI / 3), 0, z(18, i * Math.PI / 3), SOUL_CAMPFIRE);
        // gerçeklik 1: altın harabe
        for (int i = 0; i < 10; i++) { double ang = i * Math.PI / 5; a.cyl(x(31, ang), 31, z(31, ang), 1.3, 8 + (i % 3) * 3, BASALT, POLISHED_BASALT); a.cyl(x(31, ang), 39 + (i % 3) * 3, z(31, ang), 2, 1, GOLD_BLOCK); }
        for (int i = 0; i < 6; i++) a.brazier(x(18, i * Math.PI / 3 + 0.5), 30, z(18, i * Math.PI / 3 + 0.5), CAMPFIRE);
        for (int i = 0; i < 3; i++) a.disc(x(26, i * 2.1), 30, z(26, i * 2.1), 2.5, 1, MAGMA_BLOCK);
        // gerçeklik 2: kristaller
        for (int i = 0; i < 12; i++) a.cone(x(18 + (i % 3) * 4, i * 0.52), 61, z(18 + (i % 3) * 4, i * 0.52), 1.8, 7 + i % 4, AMETHYST_BLOCK);
        // gerçeklik 3: boşluk dikenleri
        for (int i = 0; i < 10; i++) a.cone(x(21, i * 0.63), 91, z(21, i * 0.63), 1.6, 8, OBSIDIAN);
        // portallar + liftler
        int hub = a.portal(x(27, 0.0), sy[2], z(27, 0.0), 0, 0, 3, 4);
        int[] others = {0, 1, 3};
        for (int k : others) { int pk = a.portal(x(sr[k] - 8, 0.6), sy[k], z(sr[k] - 8, 0.6), 0, 0, 3, 4); a.link(hub, pk); }
        for (int k = 0; k < 3; k++) a.lift(x(18, 2.2), sy[k], z(18, 2.2), 34);
        a.owner(EX, x(24, 0.3), 0, z(24, 0.3));
        a.owner(RA, x(22, 1.0), sy[1], z(22, 1.0));
        a.owner(RI, x(22, 2.0), sy[2], z(22, 2.0));
        a.owner(VO, x(18, 3.0), sy[3], z(18, 3.0));
        for (int k = 1; k < 4; k++) a.anchor(x(sr[k] - 3, Math.PI), sy[k], z(sr[k] - 3, Math.PI));
        a.anchor(8, 112, 0);
        for (int i = 0; i < 10; i++) a.enemy(x(38, i * Math.PI / 5 + 0.1), 0, z(38, i * Math.PI / 5 + 0.1));
        for (int i = 0; i < 25; i++) { double ang = a.rnd.nextDouble() * 6.283, rr = 50 + a.rnd.nextInt(40); a.rock(x(rr, ang), a.rnd.nextInt(120) - 10, z(rr, ang), 1 + a.rnd.nextInt(3), BASALT, DEEPSLATE, OBSIDIAN, BLACKSTONE); }
        a.throne = a.stand(8, 112, 0);
    }

    // ================================================================ RIFT: Nexus - devasa kapı, kademeli plaza, kristal kuleler
    static void riftNexus(Arena a) {
        for (int k = 0; k < 6; k++) {
            final int kk = k;
            final double rk = 14 + 6 * k;
            a.ringF(0, 5 - k, 0, rk, k == 0 ? rk : 6.5, 2, (i, j) -> {
                double d = Math.hypot(i, j);
                if (kk > 0 && Math.abs(d - (rk - 3)) < 0.7) return AMETHYST_BLOCK;
                return ((Math.floorDiv(i, 4) + Math.floorDiv(j, 4)) & 1) == 0 ? QUARTZ_BRICKS : SMOOTH_BASALT;
            });
        }
        a.hang(0, -1, 0, 34, 22, SMOOTH_BASALT, AMETHYST_BLOCK, DEEPSLATE);
        final int GY = 15;
        for (int i = -13; i <= 13; i++) for (int k = -13; k <= 13; k++) {
            double d = Math.hypot(i, k);
            if (d < 10 || d > 13.2) continue;
            int deg = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(k, i))), 30);
            for (int z0 = -1; z0 <= 1; z0++) {
                Material m = d < 11 ? AMETHYST_BLOCK : ((d >= 12 && deg < 6 && z0 != 0) ? SEA_LANTERN : CRYING_OBSIDIAN);
                a.set(i, GY + k, z0, m, 0);
            }
        }
        a.cyl(-14, 5, 0, 2, 6, QUARTZ_BRICKS);
        a.cyl(14, 5, 0, 2, 6, QUARTZ_BRICKS);
        int gate = a.portalDisc(0, GY, 0, 9.8, true, 0, 1, 3.5, 5);
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI / 3 + Math.PI / 6;
            int tx = x(31, ang), tz = z(31, ang), by = 2;
            a.taper(tx, by + 1, tz, 3.2, 2.2, 26, 1.2, QUARTZ_BRICKS, SMOOTH_BASALT);
            a.spiral(tx, tz, 5.2, by + 1, by + 26, 3, null, QUARTZ_BRICKS, SMOOTH_BASALT);
            a.disc(tx, by + 26, tz, 4, 1, QUARTZ_BRICKS, AMETHYST_BLOCK);
            a.cone(tx, by + 27, tz, 1.5, 7, AMETHYST_BLOCK);
            int pp = a.portal(tx + x(2.2, ang + Math.PI), by + 26, tz + z(2.2, ang + Math.PI), tx, tz, 2, 3);
            a.link(gate, pp);
            a.anchor(tx, by + 26, tz);
        }
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI / 4 + 0.4;
            int ax = x(40, ang), az = z(40, ang);
            a.arch(ax, 1, az, Math.toDegrees(ang) + 90, 7, 10, QUARTZ_BRICKS);
            a.pane(ax, 2, az, 5, 8, Math.toDegrees(ang) + 90, TINTED_GLASS);
        }
        for (int i = 0; i < 8; i++) a.lamp(x(18, i * Math.PI / 4), 4, z(18, i * Math.PI / 4), 2, QUARTZ_BRICKS, SEA_LANTERN);
        for (int i = 0; i < 10; i++) a.enemy(x(38, i * Math.PI / 5 + 0.15), 0, z(38, i * Math.PI / 5 + 0.15));
        a.owner(RI, 0, 5, 8);
        a.anchor(-14, 11, 0);
        a.anchor(14, 11, 0);
    }
}
