package me.domainsmp;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.util.Vector;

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
    public static void init(Domain d) { /* arena kurulumu DomainManager'da; çatlaklar kurulum bitince üretilir */ }

    private static void genCracks(Domain d) {
        double Rr = Math.min(d.radius, 40);
        int lines = d.size() == 1 ? 16 : 12;
        for (int k = 0; k < lines; k++) {
            double ang = k * 2 * Math.PI / lines + R.nextDouble() * 0.3, x = 0, z = 0;
            for (double s = 1; s < Rr * 0.95; s += 0.9) {
                ang += (R.nextDouble() - 0.5) * 0.35;
                x += Math.cos(ang) * 0.9; z += Math.sin(ang) * 0.9;
                Location l = d.center.clone().add(x, 0, z);
                double y = Util.groundAt(l.getWorld(), l.getX(), l.getZ(), d.center.getY());
                if (Math.abs(y - d.center.getY()) > 0.01) { l.setY(y); d.cracks.add(l); }
            }
        }
    }

    public static void cleanup(Domain d) { d.props.clear(); }

    // ------------------------------------------------------------ parçacıktan yüzen objeler
    private static void props(Domain d) {
        if (d.age % 2 != 0) return;
        World w = d.center.getWorld();
        for (double[] p : d.props) {
            Location c = new Location(w, p[0], p[1] + Math.sin(d.age * 0.04 + p[5]) * 0.8, p[2]);
            double size = p[4], ang = p[5] + d.age * p[6];
            switch ((int) p[3]) {
                case 0 -> {
                    Fx.sphere(c, size * 0.7, 16, ang, q -> Fx.dust(q, Fx.BLK, 2.4f));
                    Fx.sphere(c, size * 0.9, 8, -ang, q -> Fx.dust(q, Fx.GOLD, 1.4f));
                    Fx.part(c.clone().add(0, -size, 0), Particle.ASH, 2, 0.3, 0.01);
                }
                case 1 -> {
                    Fx.ringTilt(c, size, 28, ang, 0.05, 0.05, q -> Fx.dust(q, Fx.PURPLE, 1.6f));
                    Fx.ring(c, size * 0.6, 16, -ang, q -> Fx.dust(q, Fx.BLK, 1.8f));
                    Fx.ring(c, size * 0.25, 8, ang, q -> Fx.dust(q, Fx.WHITE, 1.2f));
                    Fx.part(c.clone().add(0, -0.3, 0), Particle.END_ROD, 1, size * 0.5, 0.01);
                }
                default -> {
                    Location top = c.clone().add(0, size, 0), bot = c.clone().add(0, -size * 0.8, 0);
                    Location sa = c.clone().add(Math.cos(ang) * size * 0.35, 0, Math.sin(ang) * size * 0.35);
                    Location sb = c.clone().add(-Math.cos(ang) * size * 0.35, 0, -Math.sin(ang) * size * 0.35);
                    Fx.line(top, sa, 0.35, q -> Fx.dust(q, Fx.WHITE, 1.0f));
                    Fx.line(sa, bot, 0.35, q -> Fx.dust(q, Fx.PURPLE, 1.0f));
                    Fx.line(bot, sb, 0.35, q -> Fx.dust(q, Fx.WHITE, 1.0f));
                    Fx.line(sb, top, 0.35, q -> Fx.dust(q, Fx.PURPLE, 1.0f));
                }
            }
        }
    }

    // ------------------------------------------------------------ ana render
    public static void render(Domain d) {
        lightning(d);
        if (d.comps.contains(EX)) { execution(d); executionEvents(d); }
        if (d.comps.contains(RA)) { ragnarok(d); ragnarokEvents(d); }
        if (d.comps.contains(RI)) { rift(d); riftEvents(d); }
        if (d.comps.contains(VO)) { voidD(d); voidEvents(d); }
        fusion(d);
        auras(d);
        props(d);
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
        if (d.cracks.isEmpty() && d.arena != null && d.arena.buildDone && t % 4 == 0) genCracks(d);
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
            Color col = ty.color;
            Location b = p.getLocation();
            if (t % 2 == 0) {
                Fx.ring(b.clone().add(0, 2.5, 0), 0.6, 10, t * 0.25, q -> Fx.dust(q, col, 1.0f));
                for (int k = 0; k < 3; k++) {
                    double a = t * 0.18 + k * 2.09;
                    Location o = b.clone().add(Math.cos(a) * 1.5, 1.0 + Math.sin(t * 0.1 + k) * 0.5, Math.sin(a) * 1.5);
                    Fx.dust(o, col, 1.4f);
                    Fx.part(o, Particle.END_ROD, 1, 0.02, 0);
                }
            }
            if (t % 4 == 0) {
                double a = t * 0.3;
                Fx.dust(b.clone().add(Math.cos(a) * 1.2, (t * 0.1) % 2, Math.sin(a) * 1.2), col, 1.2f);
                Fx.ring(b.clone().add(0, 0.1, 0), 1.9, 14, -t * 0.1, q -> Fx.dust(q, col, 0.9f));
            }
        }
    }

    // ============================================================ KUBBE, YILDIRIM, OLAYLAR
    private static void lightning(Domain d) {
        if (d.age % 15 != 0 || d.age < 20) return;
        double a = R.nextDouble() * 6.283, rr = Math.sqrt(R.nextDouble()) * d.radius * 0.9;
        Location g = gl(d, d.center.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr));
        Location top = d.center.clone().add(Math.cos(a) * rr, 55, Math.sin(a) * rr);
        List<AbilityType> cl = new ArrayList<>(d.comps);
        Color col = cl.get(R.nextInt(cl.size())).color;
        List<Location> pts = new ArrayList<>();
        Vector step = g.toVector().subtract(top.toVector()).multiply(1.0 / 14);
        Location cur = top.clone();
        pts.add(cur.clone());
        for (int i = 1; i <= 14; i++) {
            cur.add(step);
            Location j = cur.clone();
            if (i < 14) j.add((R.nextDouble() - 0.5) * 4, 0, (R.nextDouble() - 0.5) * 4);
            pts.add(j);
        }
        for (int i = 0; i < pts.size() - 1; i++)
            Fx.line(pts.get(i), pts.get(i + 1), 0.6, q -> { Fx.part(q, Particle.END_ROD, 1, 0, 0); Fx.dust(q, col, 1.8f); });
        Fx.flash(g);
        if (R.nextInt(3) == 0) Fx.snd(g, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 2f, 1.3f);
    }

    private static Player firstOwner(Domain d) {
        for (Player p : owners(d)) return p;
        return null;
    }

    static List<LivingEntity> enemies(Domain d, int max) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : d.center.getWorld().getNearbyLivingEntities(d.center, d.radius)) {
            if (e instanceof ArmorStand || d.isOwner(e.getUniqueId()) || !d.contains(e.getLocation())) continue;
            if (e instanceof Player p && p.getGameMode() == GameMode.SPECTATOR) continue;
            out.add(e);
        }
        Collections.shuffle(out, R);
        return out.size() > max ? new ArrayList<>(out.subList(0, max)) : out;
    }

    static void dmg(Domain d, LivingEntity e, double a) {
        a *= Abilities.dmgScale();
        Fx.snd(e.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.8f, 0.7f);
        Player s = firstOwner(d);
        Abilities.inAbility = true;
        try { if (s != null) e.damage(a, s); else e.damage(a); }
        finally { Abilities.inAbility = false; }
    }

    private static Location spotFor(Domain d, List<LivingEntity> es, int i) {
        if (i < es.size()) return Util.snapDown(es.get(i).getLocation().add(0, 1, 0));
        double a = R.nextDouble() * 6.283, rr = Math.sqrt(R.nextDouble()) * d.radius * 0.85;
        return Util.snapDown(d.center.clone().add(Math.cos(a) * rr, 2, Math.sin(a) * rr));
    }

    // ---- EXECUTION: kan yağmuru + dev X kesikleri
    private static void executionEvents(Domain d) {
        int t = d.age;
        for (int k = 0; k < 14; k++) {
            double a = R.nextDouble() * 6.283, rr = Math.sqrt(R.nextDouble()) * d.radius * 0.95;
            Location top = d.center.clone().add(Math.cos(a) * rr, 8 + R.nextDouble() * 30, Math.sin(a) * rr);
            Fx.line(top, top.clone().add(0, -2.4, 0), 0.8, q -> Fx.dust(q, Fx.RED, 1.1f));
        }
        if (t >= 40 && t % 70 == 0) {
            List<LivingEntity> es = enemies(d, 3);
            for (int i = 0; i < Math.max(2, es.size()); i++) slash(d, spotFor(d, es, i));
        }
    }

    static void slash(Domain d, Location g) {
        Vector[] dirs = {new Vector(1, 0, 1).normalize(), new Vector(1, 0, -1).normalize()};
        Fx.snd(g, Sound.ENTITY_WARDEN_SONIC_CHARGE, 2f, 1.5f);
        Tasks.repeat(18, i -> {
            double len = 3 + Math.sin(i * 0.5);
            for (Vector v : dirs)
                Fx.line(g.clone().add(v.clone().multiply(-len)), g.clone().add(v.clone().multiply(len)), 0.5, q -> Fx.dust(q, Fx.RED, 1.3f));
            Fx.ring(g.clone().add(0, 0.1, 0), 4.5, 30, i * 0.2, q -> Fx.dust(q, Fx.DARKRED, 1.3f));
        }, () -> {
            Fx.snd(g, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 3f, 0.5f);
            Fx.snd(g, Sound.ENTITY_GENERIC_EXPLODE, 2f, 1.3f);
            Fx.flash(g);
            for (Vector v : dirs) {
                Location a = g.clone().add(v.clone().multiply(-14)).add(0, 1, 0);
                Location b = g.clone().add(v.clone().multiply(14)).add(0, 1, 0);
                Fx.line(a, b, 0.5, q -> {
                    Fx.dust(q, Fx.RED, 2.4f);
                    Fx.dust(q, Fx.WHITE, 1.2f);
                    if (R.nextInt(4) == 0) Fx.part(q, Particle.SWEEP_ATTACK, 1, 0, 0);
                });
            }
            for (LivingEntity e : Util.targets(g, 5, null))
                if (!d.isOwner(e.getUniqueId())) { dmg(d, e, 8); Util.pushAway(e, g, 1.0, 0.5); }
        });
    }

    // ---- RAGNAROK: göktaşı yağmuru
    private static void ragnarokEvents(Domain d) {
        if (d.age >= 30 && d.age % 25 == 0) {
            List<LivingEntity> es = enemies(d, 2);
            for (int i = 0; i < Math.max(1, es.size()); i++) meteor(d, spotFor(d, es, i));
        }
    }

    static void meteor(Domain d, Location tg) {
        Location start = tg.clone().add((R.nextDouble() - 0.5) * 30, 55, (R.nextDouble() - 0.5) * 30);
        Vector dirn = tg.toVector().subtract(start.toVector()).normalize();
        Vector full = tg.toVector().subtract(start.toVector());
        Fx.snd(tg, Sound.ENTITY_GHAST_SHOOT, 3f, 0.5f);
        Tasks.repeat(24, i -> {
            double f = (i + 1) / 24.0;
            Location pos = start.clone().add(full.clone().multiply(f));
            Fx.sphere(pos, 1.3, 20, i, q -> Fx.dust(q, Fx.BLK, 2.6f));
            Fx.sphere(pos, 1.7, 12, -i, q -> Fx.dust(q, Fx.GOLD, 2f));
            Fx.line(pos, pos.clone().subtract(dirn.clone().multiply(9)), 0.9, q -> Fx.part(q, Particle.FLAME, 1, 0.25, 0.01));
            Fx.part(pos, Particle.LARGE_SMOKE, 2, 0.3, 0.02);
            Fx.ring(tg.clone().add(0, 0.1, 0), 4.5 * f, 30, 0, q -> Fx.dust(q, Fx.GOLD, 1.3f));
        }, () -> {
            Fx.flash(tg);
            Fx.snd(tg, Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.7f);
            Fx.part(tg, Particle.EXPLOSION_EMITTER, 2, 0.8, 0);
            Fx.part(tg, Particle.FLAME, 40, 1.8, 0.1);
            Tasks.repeat(6, k -> Fx.ring(tg.clone().add(0, 0.3, 0), (k + 1) * 0.9, 36, 0,
                    q -> Fx.dust(q, k % 2 == 0 ? Fx.GOLD : Fx.BLK, 2f)), null);
            for (LivingEntity e : Util.targets(tg, 5, null))
                if (!d.isOwner(e.getUniqueId())) { dmg(d, e, 6); Util.pushAway(e, tg, 1.0, 0.7); }
        });
    }

    // ---- RIFT: boyut ışınları + gerçeklik kayması
    private static void riftEvents(Domain d) {
        int t = d.age;
        if (t >= 40 && t % 45 == 0) {
            List<LivingEntity> es = enemies(d, 2);
            for (int i = 0; i < Math.max(1, es.size()); i++) beam(d, spotFor(d, es, i));
        }
        if (t >= 100 && t % 160 == 0) displace(d);
    }

    static void beam(Domain d, Location g) {
        Location src = sky(d, RI, 54);
        Tasks.repeat(15, i -> Fx.ring(g.clone().add(0, 0.1, 0), 2.5, 24, i * 0.3, q -> Fx.dust(q, Fx.PURPLE, 1.5f)), () -> {
            Fx.snd(g, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 2f, 1.6f);
            Fx.flash(g);
            Fx.line(src, g, 0.6, q -> {
                Fx.part(q, Particle.END_ROD, 1, 0.05, 0);
                Fx.dust(q, Fx.WHITE, 1.8f);
                if (R.nextInt(3) == 0) Fx.dust(q, Fx.PURPLE, 2.4f);
            });
            Tasks.repeat(6, k -> Fx.ring(g.clone().add(0, 0.2, 0), (k + 1) * 0.5, 24, 0, q -> Fx.dust(q, Fx.PURPLE, 1.8f)), null);
            for (LivingEntity e : Util.targets(g, 2.8, null))
                if (!d.isOwner(e.getUniqueId())) { dmg(d, e, 4); e.setVelocity(new Vector(0, 0.5, 0)); }
        });
    }

    static void displace(Domain d) {
        for (LivingEntity e : enemies(d, 8)) {
            Location from = e.getLocation();
            double a = R.nextDouble() * 6.283, dist = 8 + R.nextDouble() * 8;
            Location to = from.clone().add(Math.cos(a) * dist, 0, Math.sin(a) * dist);
            if (!d.contains(to)) continue;
            to = Util.snapDown(to.add(0, 3, 0));
            if (!to.getBlock().isPassable() || !to.clone().add(0, 1, 0).getBlock().isPassable()) continue;
            Fx.part(from.clone().add(0, 1, 0), Particle.PORTAL, 40, 0.6, 0.6);
            e.teleport(to);
            Fx.part(to.clone().add(0, 1, 0), Particle.PORTAL, 40, 0.6, 0.6);
            Fx.flash(to);
            if (e instanceof Player p) Util.bar(p, "<light_purple>Gerçeklik kırıldı!");
        }
        Fx.snd(d.center, Sound.ENTITY_ENDERMAN_TELEPORT, 6f, 0.5f);
    }

    // ---- VOID: spiral kollar, yerçekimi, kara delik çöküşü
    private static void voidEvents(Domain d) {
        int t = d.age;
        Location c = d.center;
        if (t % 2 == 0) {
            for (int arm = 0; arm < 4; arm++)
                for (int s = 1; s <= 24; s++) {
                    double r = s * d.radius / 26.0, ang = arm * Math.PI / 2 + t * 0.03 + r * 0.12;
                    Location p = gl(d, c.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r));
                    Fx.dust(p, s % 2 == 0 ? Fx.BLK : Fx.VIOLET, 2.2f);
                }
        }
        if (t % 4 == 0) {
            for (LivingEntity e : enemies(d, 60)) {
                Vector v = c.toVector().subtract(e.getLocation().toVector()).setY(0);
                double len = v.length();
                if (len > 4 && len < 24) e.setVelocity(e.getVelocity().add(v.normalize().multiply(0.07)));
            }
        }
        if (t >= 100 && t % 140 == 0) voidCollapse(d, d.center);
    }

    static void voidCollapse(Domain d, Location c0) {
        Location c = Util.snapDown(c0.clone().add(0, 2, 0));
        Fx.snd(c, Sound.ENTITY_WARDEN_SONIC_CHARGE, 6f, 0.5f);
        Tasks.repeat(16, i -> {
            Location mid = c.clone().add(0, 3, 0);
            Fx.sphere(mid, 6 * (1 - i / 16.0) + 0.5, 60, i * 0.3, q -> Fx.dust(q, Fx.BLK, 3f));
            Fx.ringTilt(mid, 8 * (1 - i / 16.0) + 1, 40, i * 0.4, 0.4, 0.2, q -> Fx.dust(q, Fx.PURPLE, 2.2f));
            for (LivingEntity e : enemies(d, 60)) {
                Vector v = c.toVector().subtract(e.getLocation().toVector()).setY(0);
                double len = v.length();
                if (len > 2 && len < 26) e.setVelocity(e.getVelocity().add(v.normalize().multiply(0.25)));
            }
        }, () -> {
            Fx.flash(c);
            Fx.snd(c, Sound.ENTITY_GENERIC_EXPLODE, 6f, 0.5f);
            Tasks.repeat(10, k -> Fx.ring(c.clone().add(0, 0.4, 0), (k + 1) * 0.8, 50, 0, q -> Fx.dust(q, Fx.PURPLE, 2.4f)), null);
            Fx.part(c.clone().add(0, 2, 0), Particle.DRAGON_BREATH, 60, 3, 0.05);
            for (LivingEntity e : Util.targets(c, 8, null))
                if (!d.isOwner(e.getUniqueId())) { dmg(d, e, 6); Util.pushAway(e, c, 1.2, 0.6); }
        });
    }

    /** Domain sahibinin domain içindeki komutu (Shift + sol tık): nişan aldığı yere alan olayı. */
    static void command(Domain d, Player p, Location aim, AbilityType t) {
        Fx.snd(aim, Sound.BLOCK_BEACON_ACTIVATE, 3f, 1.6f);
        switch (t) {
            case EXECUTION -> {
                slash(d, aim);
                for (int k = 0; k < 2; k++) {
                    double a = k * Math.PI + 0.7;
                    slash(d, Util.snapDown(aim.clone().add(Math.cos(a) * 6, 2, Math.sin(a) * 6)));
                }
            }
            case RAGNAROK -> {
                for (int k = 0; k < 3; k++) {
                    double a = k * 2.09;
                    meteor(d, Util.snapDown(aim.clone().add(Math.cos(a) * 5, 2, Math.sin(a) * 5)));
                }
            }
            case RIFT -> {
                d.arena.shufflePortals(R);
                Fx.snd(aim, Sound.ENTITY_ENDERMAN_TELEPORT, 6f, 0.5f);
                for (UUID id : d.inside) { Player in = Bukkit.getPlayer(id); if (in != null) Util.bar(in, "<light_purple><bold>Portallar yeniden dizildi!"); }
                beam(d, aim);
            }
            case VOID -> DomainMechanics.bridge(d, p);
            default -> {}
        }
    }
}
