package me.domainsmp;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.*;

public final class DomainVisuals {
    private DomainVisuals() {}
    private static final Random R = Fx.rnd();
    private static final AbilityType EX = AbilityType.EXECUTION, RA = AbilityType.RAGNAROK,
            RI = AbilityType.RIFT, VO = AbilityType.VOID;

    // ------------------------------------------------------------ yardımcılar
    static Location sky(Domain d, AbilityType t, double h) {
        Location c = d.center.clone();
        if (d.size() > 1) {
            int idx = 0;
            for (AbilityType x : d.comps) { if (x == t) break; idx++; }
            double a = idx * 2 * Math.PI / d.size() + 0.6;
            c.add(Math.cos(a) * d.radius * 0.33, 0, Math.sin(a) * d.radius * 0.33);
        }
        return c.add(0, h, 0);
    }

    static double skyR(Domain d) {
        return switch (d.size()) { case 1 -> 15.0; case 2 -> 12.0; case 3 -> 10.0; default -> 9.0; };
    }

    static Location gl(Domain d, Location l) {
        l.setY(Util.groundAt(l.getWorld(), l.getX(), l.getZ(), d.center.getY()));
        return l;
    }

    private static List<Player> owners(Domain d) {
        List<Player> out = new ArrayList<>();
        for (UUID id : d.owners) { Player p = Bukkit.getPlayer(id); if (p != null && p.isOnline()) out.add(p); }
        return out;
    }

    // ------------------------------------------------------------ başlatma
    public static void init(Domain d) {
        World w = d.center.getWorld();
        double Rr = d.radius;
        if (d.comps.contains(RA)) {
            int lines = d.size() == 1 ? 16 : 12;
            for (int k = 0; k < lines; k++) {
                double ang = k * 2 * Math.PI / lines + R.nextDouble() * 0.3;
                double x = 0, z = 0;
                for (double s = 1; s < Rr * 0.95; s += 0.9) {
                    ang += (R.nextDouble() - 0.5) * 0.35;
                    x += Math.cos(ang) * 0.9; z += Math.sin(ang) * 0.9;
                    d.cracks.add(gl(d, d.center.clone().add(x, 0, z)));
                }
            }
            Material[] ms = {Material.BLACKSTONE, Material.COBBLED_DEEPSLATE, Material.GILDED_BLACKSTONE, Material.RAW_GOLD_BLOCK, Material.BASALT};
            int n = d.size() == 1 ? 14 : 8;
            for (int i = 0; i < n; i++) {
                double a = R.nextDouble() * 6.283, rr = Rr * (0.15 + R.nextDouble() * 0.65);
                Location pos = d.center.clone().add(Math.cos(a) * rr, 7 + R.nextDouble() * 18, Math.sin(a) * rr);
                float s = (float) (1.2 + R.nextDouble() * 2.2);
                floater(d, pos, ms[R.nextInt(ms.length)], s, s * 0.8f, s, Color.fromRGB(255, 190, 30), 0.8);
            }
        }
        if (d.comps.contains(RI)) {
            Material[] ps = {Material.AMETHYST_BLOCK, Material.OBSIDIAN, Material.PURPUR_BLOCK};
            for (int i = 0; i < 8; i++) {
                double a = i * 2 * Math.PI / 8, rr = Rr * (0.2 + R.nextDouble() * 0.5);
                Location pos = d.center.clone().add(Math.cos(a) * rr, 3 + R.nextDouble() * 12, Math.sin(a) * rr);
                floater(d, pos, ps[R.nextInt(ps.length)], 4f, 0.6f, 4f, Color.fromRGB(170, 70, 255), 1.0);
            }
            for (int i = 0; i < 14; i++) {
                double a = R.nextDouble() * 6.283, rr = Rr * (0.1 + R.nextDouble() * 0.7);
                Location pos = d.center.clone().add(Math.cos(a) * rr, 4 + R.nextDouble() * 18, Math.sin(a) * rr);
                floater(d, pos, R.nextBoolean() ? Material.PURPLE_STAINED_GLASS : Material.GLASS, 0.5f, 1.8f, 0.12f, null, 0.6);
            }
        }
    }

    private static void floater(Domain d, Location pos, Material m, float sx, float sy, float sz, Color glow, double amp) {
        try {
            BlockDisplay bd = pos.getWorld().spawn(pos, BlockDisplay.class, e -> {
                e.setBlock(m.createBlockData());
                e.setTransformation(new Transformation(new Vector3f(-sx / 2f, -sy / 2f, -sz / 2f),
                        new AxisAngle4f((float) (R.nextDouble() * 0.8), 1f, 0f, 0.3f), new Vector3f(sx, sy, sz), new AxisAngle4f()));
                e.setPersistent(false);
                e.setViewRange(6f);
                e.setTeleportDuration(2);
                e.setBrightness(new Display.Brightness(15, 15));
                if (glow != null) { e.setGlowing(true); e.setGlowColorOverride(glow); }
            });
            d.floaters.add(new Domain.Floater(bd, pos.clone(), R.nextDouble() * 6.28, amp, (R.nextDouble() - 0.5) * 0.05));
        } catch (Throwable t) {
            DomainSMP.get().getLogger().warning("Display oluşturulamadı: " + t.getMessage());
        }
    }

    public static void cleanup(Domain d) {
        for (Domain.Floater f : d.floaters) if (f.e != null && f.e.isValid()) f.e.remove();
        d.floaters.clear();
    }

    private static void updateFloaters(Domain d) {
        if (d.age % 2 != 0) return;
        for (Domain.Floater f : d.floaters) {
            if (f.e == null || !f.e.isValid()) continue;
            double y = Math.sin(d.age * 0.04 + f.phase) * f.amp;
            Location nl = f.base.clone().add(0, y, 0);
            nl.setYaw((float) (f.e.getLocation().getYaw() + f.spin * 40));
            f.e.teleport(nl);
        }
    }

    // ------------------------------------------------------------ ana render
    public static void render(Domain d) {
        if (d.comps.contains(EX)) execution(d);
        if (d.comps.contains(RA)) ragnarok(d);
        if (d.comps.contains(RI)) rift(d);
        if (d.comps.contains(VO)) voidD(d);
        fusion(d);
        auras(d);
        updateFloaters(d);
    }

    // ------------------------------------------------------------ EXECUTION: RED FUNERAL
    private static void execution(Domain d) {
        int t = d.age; double Rr = d.radius; Location c = d.center;
        Location sky = sky(d, EX, 52); double sr = skyR(d);
        if (t % 3 == 0) {
            Fx.sphere(sky, sr, 100, t * 0.01, q -> Fx.dust(q, Fx.MOON, 4f));
            Fx.sphere(sky, sr * 0.55, 30, -t * 0.02, q -> Fx.dust(q, Fx.DARKRED, 3f));
            Fx.ringTilt(sky, sr * 1.4, 64, t * 0.04, 0.5, 0.3, q -> Fx.dust(q, Fx.BLK, 2.4f));
        }
        if (t % 4 == 0) {
            double[] radii = {Rr * 0.25, Rr * 0.5, Rr * 0.8};
            for (int k = 0; k < 3; k++) {
                final int kk = k;
                Fx.ring(c, radii[k], 36 + k * 14, t * 0.03 * (k % 2 == 0 ? 1 : -1), q -> Fx.dust(gl(d, q), kk == 1 ? Fx.BLK : Fx.RED, 1.6f));
            }
            Fx.star(c.clone().add(0, 0.1, 0), Fx.X, Fx.Z, Rr * 0.5, 7, 3, t * 0.02, 1.2, q -> Fx.dust(gl(d, q), Fx.BLK, 1.3f));
        }
        if (t % 2 == 0) {
            Location m = c.clone().add((R.nextDouble() - 0.5) * Rr * 1.6, R.nextDouble() * 20, (R.nextDouble() - 0.5) * Rr * 1.6);
            Fx.dust(m, 3, 1.0, Fx.RED, 1.4f);
        }
        if (t % 3 == 0) {
            for (Player p : owners(d)) {
                if (Profiles.type(p) != EX) continue;
                Vector back = p.getLocation().getDirection().setY(0);
                if (back.lengthSquared() < 1e-4) continue;
                back.normalize().multiply(-3.2);
                Location sl = p.getLocation().add(back);
                Fx.silhouette(sl, p.getLocation().getYaw(), 3.2, q -> Fx.dust(q, Color.fromRGB(30, 0, 8), 2f));
                Fx.dust(sl.clone().add(0, 5.2, 0.0), 2, 0.2, Fx.RED, 2f);
            }
        }
    }

    /** Execution sahibi vurunca zeminde kırmızı çatlak. */
    public static void crack(Location at, Color col) {
        World w = at.getWorld();
        for (int k = 0; k < 5; k++) {
            double ang = R.nextDouble() * 6.283, x = 0, z = 0;
            for (int s = 0; s < 8; s++) {
                ang += (R.nextDouble() - 0.5) * 0.6;
                x += Math.cos(ang) * 0.5; z += Math.sin(ang) * 0.5;
                Location l = at.clone().add(x, 0.1, z);
                l.setY(Util.groundAt(w, l.getX(), l.getZ(), at.getY()));
                Fx.dust(l, col, 1.5f);
                if (s % 3 == 0) Fx.part(l, Particle.CRIT, 1, 0.1, 0.02);
            }
        }
    }

    // ------------------------------------------------------------ RAGNAROK: END OF EVERYTHING
    private static void ragnarok(Domain d) {
        int t = d.age; Location sky = sky(d, RA, 58); double sr = skyR(d);
        if (t % 3 == 0) {
            Fx.sphere(sky, sr, 100, t * 0.01, q -> Fx.dust(q, Fx.BLK, 4f));
            Fx.sphere(sky, sr * 0.6, 30, -t * 0.02, q -> Fx.dust(q, Fx.GOLD, 2.2f));
            Fx.ringTilt(sky, sr * 1.5, 70, t * 0.03, 0.9, 0.2, q -> Fx.dust(q, Fx.GOLD, 2.6f));
            Fx.ringTilt(sky, sr * 1.8, 80, -t * 0.02, -0.5, 0.4, q -> Fx.dust(q, Fx.GOLD, 2f));
        }
        if (t % 4 == 0) {
            double reveal = d.radius * Math.min(1.0, t / 40.0);
            for (int i = (t / 4) % 2; i < d.cracks.size(); i += 2) {
                Location cp = d.cracks.get(i);
                if (Math.hypot(cp.getX() - d.center.getX(), cp.getZ() - d.center.getZ()) <= reveal) Fx.dust(cp, Fx.GOLD, 1.5f);
            }
        }
        for (Player p : owners(d)) {
            if (Profiles.type(p) != RA) continue;
            Location b = p.getLocation();
            for (int k = 0; k < 6; k++) {
                double a = t * 0.4 + k * 1.05, h = k * 0.4;
                Fx.dust(b.clone().add(Math.cos(a) * 1.1, h, Math.sin(a) * 1.1), k % 2 == 0 ? Fx.GOLD : Fx.BLK, 1.7f);
            }
            if (t % 3 == 0) Fx.part(b.clone().add(0, 1, 0), Particle.END_ROD, 1, 0.6, 0.02);
        }
        if (d.age >= 60 && d.age % 80 == 0) pillarStrike(d);
    }

    private static void pillarStrike(Domain d) {
        World w = d.center.getWorld();
        List<Location> spots = new ArrayList<>();
        for (LivingEntity e : w.getNearbyLivingEntities(d.center, d.radius)) {
            if (e instanceof ArmorStand || d.isOwner(e.getUniqueId()) || !d.contains(e.getLocation())) continue;
            spots.add(e.getLocation());
            if (spots.size() >= 3) break;
        }
        while (spots.size() < 2) {
            double a = R.nextDouble() * 6.283, rr = R.nextDouble() * d.radius * 0.8;
            spots.add(d.center.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr));
        }
        Player src = null;
        for (Player p : owners(d)) { src = p; break; }
        final Player owner = src;
        for (Location s : spots) {
            Location g = Util.snapDown(s.clone().add(0, 2, 0));
            Tasks.repeat(20, i -> Fx.ring(g, 2.5, 24, i * 0.3, q -> Fx.dust(q, Fx.GOLD, 1.5f)), () -> {
                Fx.snd(g, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 2f, 0.6f);
                Fx.flash(g);
                Tasks.repeat(10, k -> Fx.column(g, (k + 1) * 3.0, 0.5, q -> {
                    Fx.dust(q, Fx.GOLD, 2.2f);
                    Fx.dust(q.clone().add(0.4, 0, 0.4), Fx.BLK, 1.8f);
                }), null);
                for (LivingEntity e : Util.targets(g, 2.8, owner)) {
                    if (d.isOwner(e.getUniqueId())) continue;
                    if (owner != null) e.damage(6, owner); else e.damage(6);
                    e.setVelocity(new Vector(0, 1.0, 0));
                }
            });
        }
    }

    // ------------------------------------------------------------ RIFT: FRACTURED REALITY
    private static void rift(Domain d) {
        int t = d.age; World w = d.center.getWorld();
        Location eye = sky(d, RI, 54);
        double scale = d.size() == 1 ? 1.0 : 0.75;
        if (t % 3 == 0) {
            double W = 12 * scale, H = 4.8 * scale;
            for (int i = 0; i <= 60; i++) {
                double x = -W + 2 * W * i / 60.0, yh = H * (1 - (x / W) * (x / W));
                Fx.dust(eye.clone().add(x, 0, yh), i % 2 == 0 ? Fx.PURPLE : Fx.WHITE, 2f);
                Fx.dust(eye.clone().add(x, 0, -yh), i % 2 == 0 ? Fx.PURPLE : Fx.WHITE, 2f);
            }
            double pr = (3.4 + Math.sin(t * 0.05) * 0.6) * scale;
            Fx.ring(eye, 4.6 * scale, 40, t * 0.02, q -> Fx.dust(q, Fx.VIOLET, 2.4f));
            for (double r = 0.8 * scale; r <= pr; r += 1.0 * scale)
                Fx.ring(eye, r, (int) (8 + r * 5), -t * 0.03, q -> Fx.dust(q, Fx.BLK, 2.6f));
        }
        if (t % 12 == 0) {
            double a = R.nextDouble() * 6.283, rr = R.nextDouble() * d.radius * 0.8;
            Location tl = gl(d, d.center.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr)).add(0, 1.2 + R.nextDouble() * 3, 0);
            d.tears.add(new double[]{tl.getX(), tl.getY(), tl.getZ(), 0, 30 + R.nextInt(20), 2.5 + R.nextDouble() * 2.5});
        }
        Color ec = d.comps.contains(EX) ? Fx.RED : d.comps.contains(RA) ? Fx.GOLD : Fx.PURPLE;
        Iterator<double[]> it = d.tears.iterator();
        while (it.hasNext()) {
            double[] tr = it.next();
            tr[3]++;
            if (tr[3] >= tr[4]) { it.remove(); continue; }
            double pr = Math.sin(Math.PI * tr[3] / tr[4]), hh = tr[5] * pr, ww = 0.8 * pr;
            Location base = new Location(w, tr[0], tr[1], tr[2]);
            for (double y = 0; y <= hh; y += 0.35) {
                Location pt = base.clone().add(0, y - hh / 2, 0);
                double wd = ww * Math.sin(Math.PI * (y / Math.max(0.01, hh)));
                Fx.part(pt, Particle.END_ROD, 1, 0.02, 0);
                Fx.dust(pt.clone().add(wd, 0, 0), ec, 1.4f);
                Fx.dust(pt.clone().add(-wd, 0, 0), ec, 1.4f);
                if (R.nextInt(3) == 0) Fx.part(pt, Particle.PORTAL, 2, 0.2, 0.2);
            }
        }
        if (t % 2 == 0) {
            for (Player p : owners(d)) {
                if (Profiles.type(p) != RI) continue;
                Vector dir = p.getLocation().getDirection().setY(0);
                if (dir.lengthSquared() < 1e-4) continue;
                dir.normalize();
                Location sc = p.getLocation().add(dir.clone().multiply(-2.6)).add(0, 1.6, 0);
                Vector u = Util.side(dir);
                Fx.star(sc, u, Fx.Y, 2.4, 6, 2, t * 0.05, 0.4, q -> Fx.dust(q, Fx.PURPLE, 1.3f));
                Fx.ringV(sc, u, Fx.Y, 2.6, 36, -t * 0.03, q -> Fx.dust(q, Fx.WHITE, 1.2f));
            }
        }
    }

    // ------------------------------------------------------------ VOID: THE LAST NOTHING
    private static void voidD(Domain d) {
        int t = d.age; Location c = d.center; double Rr = d.radius;
        Location sky = sky(d, VO, 50); double sr = skyR(d);
        if (t % 3 == 0) {
            Fx.sphere(sky, sr, 100, t * 0.01, q -> Fx.dust(q, Fx.BLK, 4f));
            Fx.sphere(sky, sr * 0.6, 30, -t * 0.02, q -> Fx.dust(q, Fx.VIOLET, 3f));
            Fx.ringTilt(sky, sr * 1.4, 64, t * 0.03, 0.3, 0.4, q -> Fx.dust(q, Fx.PURPLE, 2.2f));
        }
        if (t % 2 == 0) {
            for (int k = 0; k < 3; k++) {
                double ph = ((t + k * 40) % 120) / 120.0, r = Rr * (1 - ph);
                if (r < 1) continue;
                int pts = (int) Math.min(90, 20 + r * 2);
                Fx.ring(c, r, pts, 0, q -> Fx.dust(gl(d, q), Fx.BLK, 2.2f));
                Fx.ring(c, r * 0.97, pts / 3, 0.3, q -> Fx.part(gl(d, q).add(0, 0.3, 0), Particle.REVERSE_PORTAL, 1, 0.05, 0.01));
            }
        }
        if (t % 2 == 0) {
            for (UUID id : d.inside) {
                Player p = Bukkit.getPlayer(id);
                if (p == null || d.isOwner(id)) continue;
                Fx.dust(p.getLocation().add(0, 0.1, 0), 2, 0.3, Fx.BLK, 1.8f);
                Fx.part(p.getLocation().add(0, 0.1, 0), Particle.SOUL, 1, 0.2, 0.01);
            }
        }
        for (int k = 0; k < 3; k++) {
            double a = R.nextDouble() * 6.283, rr = Rr * 0.9 * Math.sqrt(R.nextDouble());
            Fx.part(c.clone().add(Math.cos(a) * rr, 8 + R.nextDouble() * 50, Math.sin(a) * rr), Particle.END_ROD, 1, 0, 0);
        }
        if (t % 5 == 0) Fx.part(c.clone().add(0, 20, 0), Particle.WHITE_ASH, 20, Rr * 0.5, 0);
    }

    // ------------------------------------------------------------ birleşim efektleri
    private static void fusion(Domain d) {
        int t = d.age; Location c = d.center; World w = c.getWorld();
        if (d.size() >= 2 && t % 60 == 0) {
            List<Color> cols = new ArrayList<>();
            for (AbilityType x : d.comps) cols.add(x.color);
            int[] cnt = {0};
            Tasks.repeat(20, i -> Fx.ring(c.clone().add(0, 0.4, 0), (i + 1) * d.radius / 20.0, 80, 0,
                    q -> Fx.dust(gl(d, q), cols.get((cnt[0]++) % cols.size()), 2f)), null);
        }
        switch (d.key) {
            case "EXECUTION+VOID", "EXECUTION+RAGNAROK+VOID", "EXECUTION+RIFT+VOID" -> {
                if (t % 3 == 0) redEye(d);
                if (d.key.equals("EXECUTION+VOID") && t % 6 == 0) pools(d);
            }
            case "RAGNAROK+VOID", "RAGNAROK+RIFT+VOID" -> { if (t % 3 == 0) accretion(d); }
            case "RIFT+VOID" -> { if (t % 2 == 0) portalFrames(d); }
            case "EXECUTION+RAGNAROK+RIFT" -> {
                if (t % 3 == 0)
                    Fx.ring(d.center.clone().add(0, 0.5, 0), d.radius * 0.6, 120, t * 0.02, q -> Fx.dust(gl(d, q), Fx.hue((t * 0.01 + q.getX() * 0.02) % 1.0), 2.2f));
            }
            default -> {}
        }
        if (d.key.equals("EXECUTION+RAGNAROK+VOID")) {
            if (t % 40 == 0) {
                Location g = Util.snapDown(c.clone().add(0, 2, 0));
                Fx.part(g, Particle.EXPLOSION_EMITTER, 3, 3, 0);
                Fx.snd(g, Sound.ENTITY_GENERIC_EXPLODE, 4f, 0.6f);
                Player src = null;
                for (Player p : owners(d)) { src = p; break; }
                for (LivingEntity e : Util.targets(g, 9, src)) {
                    if (d.isOwner(e.getUniqueId())) continue;
                    if (src != null) e.damage(3, src); else e.damage(3);
                    Util.pushAway(e, g, 1.0, 0.5);
                }
            }
            if (t % 3 == 0) accretion(d);
        }
        if (d.key.equals("EXECUTION+RIFT+VOID") && t % 2 == 0) portalFrames(d);
        if (d.key.equals("EXECUTION+RAGNAROK+RIFT+VOID")) zero(d);
    }

    private static void redEye(Domain d) {
        Location e = d.center.clone().add(0, 58, 0);
        double W = 8, H = 3.5;
        for (int i = 0; i <= 40; i++) {
            double x = -W + 2 * W * i / 40.0, yh = H * (1 - (x / W) * (x / W));
            Fx.dust(e.clone().add(x, 0, yh), Fx.RED, 2.2f);
            Fx.dust(e.clone().add(x, 0, -yh), Fx.RED, 2.2f);
        }
        Fx.ring(e, 2.0, 20, 0, q -> Fx.dust(q, Fx.BLK, 2.8f));
    }

    private static void pools(Domain d) {
        Random rr = new Random(d.center.getBlockX() * 31L + d.center.getBlockZ());
        for (int k = 0; k < 6; k++) {
            double a = rr.nextDouble() * 6.283, r = rr.nextDouble() * d.radius * 0.7;
            Location p = d.center.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r);
            for (int ri = 1; ri <= 4; ri++) {
                final double rad = ri * 0.8;
                Fx.ring(p, rad, (int) (8 + rad * 6), 0, q -> Fx.dust(gl(d, q), rad > 2 ? Fx.DARKRED : Fx.BLK, 1.8f));
            }
        }
    }

    private static void accretion(Domain d) {
        Location core = d.center.clone().add(0, 55, 0);
        int t = d.age;
        Fx.sphere(core, 9, 60, t * 0.02, q -> Fx.dust(q, Fx.BLK, 4f));
        Fx.ringTilt(core, 16, 110, t * 0.04, 0.35, 0.1, q -> Fx.dust(q, Fx.GOLD, 3f));
        Fx.ringTilt(core, 20, 120, -t * 0.03, 0.35, 0.1, q -> Fx.dust(q, Fx.ORANGE, 2.2f));
        Fx.part(d.center.clone().add(0, 20, 0), Particle.REVERSE_PORTAL, 12, 10, 0.05);
    }

    private static void portalFrames(Domain d) {
        int t = d.age;
        for (int p = 0; p < 3; p++) {
            double a = p * 2.094 + t * 0.003;
            Location pos = d.center.clone().add(Math.cos(a) * d.radius * 0.45, 14, Math.sin(a) * d.radius * 0.45);
            Vector tan = new Vector(-Math.sin(a), 0, Math.cos(a));
            Vector nrm = new Vector(Math.cos(a), 0, Math.sin(a));
            for (int k = 0; k < 4; k++) {
                Location pc = pos.clone().add(nrm.clone().multiply(-k * 1.2));
                final int kk = k;
                Fx.ringV(pc, tan, Fx.Y, 6 - k * 1.4, 36, 0, q -> Fx.dust(q, kk % 2 == 0 ? Fx.PURPLE : Fx.BLK, 1.8f));
            }
            Fx.part(pos, Particle.PORTAL, 10, 3, 0.4);
        }
    }

    private static void zero(Domain d) {
        int t = d.age; Location core = d.center.clone().add(0, 60, 0); double r = 20;
        if (t % 2 == 0) {
            Fx.sphere(core, r, 160, t * 0.01, q -> Fx.dust(q, Fx.BLK, 4f));
            Fx.ringTilt(core, r * 1.3, 90, t * 0.03, 0.2, 0.0, q -> Fx.dust(q, Fx.RED, 3f));
            Fx.ringTilt(core, r * 1.55, 100, -t * 0.025, 0.5, 0.3, q -> Fx.dust(q, Fx.GOLD, 3f));
            Fx.ringTilt(core, r * 1.8, 110, t * 0.02, -0.4, 0.5, q -> Fx.dust(q, Fx.PURPLE, 3f));
        }
        if (t % 6 == 0) {
            double a = R.nextDouble() * 6.283, rr = d.radius * 0.7;
            Location g = gl(d, d.center.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr));
            Fx.line(g, core.clone().add(Util.rv().multiply(r * 0.8)), 1.3, q -> Fx.part(q, Particle.END_ROD, 1, 0.02, 0));
        }
    }

    // ------------------------------------------------------------ sahiplerin auraları
    private static void auras(Domain d) {
        int t = d.age;
        for (Player p : owners(d)) {
            AbilityType ty = Profiles.type(p);
            if (ty == null) continue;
            Location b = p.getLocation();
            for (int k = 0; k < 4; k++) {
                double a = t * 0.35 + k * 1.57, h = (t * 0.12 + k * 0.6) % 2.4;
                Fx.dust(b.clone().add(Math.cos(a) * 0.9, h, Math.sin(a) * 0.9), ty.color, 1.5f);
            }
            if (t % 4 == 0) Fx.part(b.clone().add(0, 1, 0), Particle.END_ROD, 1, 0.5, 0.01);
            if (d.size() == 4 && t % 2 == 0) Fx.column(b, 30, 1.0, q -> Fx.dust(q, ty.color, 2f));
        }
    }
}
