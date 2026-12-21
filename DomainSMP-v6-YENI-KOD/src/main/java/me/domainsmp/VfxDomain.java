package me.domainsmp;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Vector;

import java.util.Map;
import java.util.Random;

/** Texture paketi ile domain atmosferi: gökyüzü nesneleri, zemin mühürleri, ışık sütunları, Rift yırtıkları. */
final class VfxDomain {
    private VfxDomain() {}
    private static final Random R = new Random();
    private static final Color LAV = Color.fromRGB(200, 170, 255);

    private static void keep(Domain d, ItemDisplay e) {
        if (e == null) return;
        d.vfx.add(e);
    }

    private static void spinner(Domain d, ItemDisplay e, double size, boolean flat, double dir) {
        if (e == null) return;
        d.spinners.add(new Object[]{e, size, flat, dir});
    }

    static void spawn(Domain d) {
        Arena a = d.arena;
        for (Map.Entry<AbilityType, Location> en : a.ownerByType.entrySet()) {
            ItemDisplay s = Vfx.flat(en.getValue().clone().add(0, -0.94, 0), "sigil", en.getKey().color, 10);
            keep(d, s);
            spinner(d, s, 10, true, 1);
        }
        if (a.throne != null) {
            ItemDisplay s = Vfx.flat(a.throne.clone().add(0, -0.92, 0), "sigil", Fx.WHITE, 15);
            keep(d, s);
            spinner(d, s, 15, true, -1);
        }
        for (AbilityType t : d.comps) {
            Location sky = DomainVisuals.sky(d, t, 58);
            switch (t) {
                case EXECUTION -> {
                    keep(d, Vfx.board(sky, "orb", Fx.MOON, 46));
                    keep(d, Vfx.board(sky, "ring", Fx.DARKRED, 62));
                    keep(d, Vfx.board(sky.clone().add(0, 0, 0), "burst", Fx.RED, 80));
                }
                case RAGNAROK -> {
                    keep(d, Vfx.board(sky, "orb", Color.fromRGB(10, 6, 0), 40));
                    keep(d, Vfx.board(sky, "ring", Fx.GOLD, 64));
                    keep(d, Vfx.board(sky, "burst", Fx.GOLD, 90));
                }
                case RIFT -> {
                    ItemDisplay m1 = Vfx.flat(sky.clone().add(0, 0, 0), "mandala", Fx.PURPLE, 110);
                    ItemDisplay m2 = Vfx.flat(sky.clone().add(0, 1, 0), "mandala", LAV, 70);
                    keep(d, m1); keep(d, m2);
                    spinner(d, m1, 110, true, 1);
                    spinner(d, m2, 70, true, -1);
                    for (int i = 0; i < 7; i++) {
                        double ang = i * 2 * Math.PI / 7;
                        Location sp = d.center.clone().add(Math.cos(ang) * d.radius * 0.55, 20 + (i % 3) * 8, Math.sin(ang) * d.radius * 0.55);
                        ItemDisplay sh = Vfx.shard(sp, i % 2 == 0 ? Fx.PURPLE : LAV, 7);
                        keep(d, sh);
                        spinner(d, sh, 7, false, i % 2 == 0 ? 1 : -1);
                    }
                }
                case VOID -> {
                    keep(d, Vfx.board(sky, "orb", Color.fromRGB(0, 0, 0), 34));
                    keep(d, Vfx.board(sky, "ring", Fx.VIOLET, 66));
                    ItemDisplay disc = Vfx.flat(sky.clone().add(0, -1, 0), "ring", Fx.PURPLE, 70);
                    keep(d, disc);
                    spinner(d, disc, 70, true, 1);
                }
            }
        }
        if (d.size() == 4) keep(d, Vfx.board(DomainVisuals.sky(d, AbilityType.RIFT, 90), "ring", Fx.WHITE, 120));
        int n = 4;
        for (int i = 0; i < n; i++) {
            double ang = i * 2 * Math.PI / n + 0.5;
            AbilityType t = d.comps.toArray(new AbilityType[0])[i % d.size()];
            Location base = d.center.clone().add(Math.cos(ang) * d.radius * 0.7, -3, Math.sin(ang) * d.radius * 0.7);
            d.vfxBeams.add(new Object[]{base, t.color});
        }
        spawnBeams(d);
    }

    private static void spawnBeams(Domain d) {
        for (Object[] b : d.vfxBeams) {
            Location base = (Location) b[0];
            Vfx.lineBeam(base, base.clone().add(0, 70, 0), (Color) b[1], 3.0, Math.max(40, d.duration));
        }
    }

    static void tick(Domain d) {
        int t = d.age;
        if (t % 90 == 8) {
            double k = (t / 90 + 1) * 2.6;
            for (Object[] s : d.spinners) {
                ItemDisplay e = (ItemDisplay) s[0];
                if (e.isValid()) Vfx.spin(e, (Double) s[1], (Boolean) s[2], (Double) s[3] * k, 90);
            }
        }
        if (d.comps.contains(AbilityType.RIFT) && t % 24 == 0) {
            double a = R.nextDouble() * 6.283, rr = 6 + R.nextDouble() * Math.min(36, d.radius * 0.6);
            Location g = Util.snapDown(d.center.clone().add(Math.cos(a) * rr, 2, Math.sin(a) * rr));
            Vector face = d.center.toVector().subtract(g.toVector()).setY(0);
            if (face.lengthSquared() < 1e-3) face = new Vector(0, 0, 1);
            Vfx.tear(g, R.nextBoolean() ? Fx.PURPLE : LAV, 7 + R.nextDouble() * 5, face.normalize(), 60);
        }
    }
}
