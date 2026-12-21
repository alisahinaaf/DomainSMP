package me.domainsmp;

import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;

public final class Fx {
    private Fx() {}

    public static final Color RED = Color.fromRGB(225, 25, 35), DARKRED = Color.fromRGB(95, 0, 12),
            BLK = Color.fromRGB(10, 0, 14), GOLD = Color.fromRGB(255, 196, 40), PURPLE = Color.fromRGB(165, 65, 255),
            VIOLET = Color.fromRGB(105, 25, 190), WHITE = Color.fromRGB(255, 255, 255), ICE = Color.fromRGB(150, 215, 255),
            MOON = Color.fromRGB(205, 12, 28), ORANGE = Color.fromRGB(255, 90, 20);
    public static final Vector X = new Vector(1, 0, 0), Y = new Vector(0, 1, 0), Z = new Vector(0, 0, 1);

    private static final Set<Particle> BROKEN = new HashSet<>();
    private static final Random RND = new Random();
    static double density = 0.3;
    static float maxSize = 1.8f;

    public static void configure(org.bukkit.configuration.file.FileConfiguration c) {
        density = Math.max(0.05, Math.min(1.0, c.getDouble("particles.density", 0.3)));
        maxSize = (float) Math.max(0.5, c.getDouble("particles.max-size", 1.8));
    }
    public static Random rnd() { return RND; }

    private static Object defaultData(Particle pt) {
        Class<?> c = pt.getDataType();
        if (c == null || c == Void.class) return null;
        if (c == Color.class) return Color.WHITE;
        if (c == Float.class) return 1.0f;
        if (c == Integer.class) return 0;
        if (c == Particle.DustOptions.class) return new Particle.DustOptions(Color.WHITE, 1f);
        if (c == Particle.DustTransition.class) return new Particle.DustTransition(Color.WHITE, Color.BLACK, 1f);
        if (c == BlockData.class) return Material.STONE.createBlockData();
        return null;
    }

    /** Ana parçacık fonksiyonu. Sürüm farklarına karşı korumalı. */
    private static boolean probing;
    private static Color probed;

    /** Bir parçacık çizici lambdanın kullandığı rengi öğrenir (paket efektleri için). */
    public static Color probe(Consumer<Location> f, Location sample) {
        probing = true;
        probed = null;
        try { f.accept(sample.clone()); } catch (Throwable ignored) { } finally { probing = false; }
        return probed;
    }

    private static Color colorOf(Particle pt, Object data) {
        if (data instanceof Particle.DustOptions d) return d.getColor();
        if (data instanceof Particle.DustTransition t) return t.getColor();
        if (pt == Particle.FLAME) return ORANGE;
        if (pt == Particle.SOUL_FIRE_FLAME) return ICE;
        if (pt == Particle.END_ROD || pt == Particle.CRIT) return WHITE;
        return null;
    }

    public static void p(World w, Particle pt, Location l, int count, double dx, double dy, double dz, double speed, Object data) {
        if (probing) { if (probed == null) probed = colorOf(pt, data); return; }
        if (pt != Particle.FLASH && pt != Particle.EXPLOSION_EMITTER) {
            if (count <= 2) { if (RND.nextDouble() > density) return; }
            else count = Math.max(1, (int) Math.round(count * density));
        }
        pRaw(w, pt, l, count, dx, dy, dz, speed, data);
    }

    /** Seyreltilmez (aura / önemli göstergeler için). */
    public static void pRaw(World w, Particle pt, Location l, int count, double dx, double dy, double dz, double speed, Object data) {
        if (w == null || BROKEN.contains(pt)) return;
        try {
            Object d = data != null ? data : defaultData(pt);
            w.spawnParticle(pt, l, count, dx, dy, dz, speed, d, true);
        } catch (Throwable t) {
            BROKEN.add(pt);
            DomainSMP.get().getLogger().warning("Parçacık bu sürümde devre dışı: " + pt);
        }
    }

    public static void part(Location l, Particle pt, int n, double spread, double speed) {
        p(l.getWorld(), pt, l, n, spread, spread, spread, speed, null);
    }

    public static void dust(Location l, Color c, float size) {
        p(l.getWorld(), Particle.DUST, l, 1, 0, 0, 0, 0, new Particle.DustOptions(c, Math.min(size, maxSize)));
    }

    public static void dust(Location l, int n, double spread, Color c, float size) {
        p(l.getWorld(), Particle.DUST, l, n, spread, spread, spread, 0, new Particle.DustOptions(c, Math.min(size, maxSize)));
    }

    public static void trans(Location l, int n, double spread, Color a, Color b, float size) {
        p(l.getWorld(), Particle.DUST_COLOR_TRANSITION, l, n, spread, spread, spread, 0, new Particle.DustTransition(a, b, Math.min(size, maxSize)));
    }

    public static void flash(Location l) { p(l.getWorld(), Particle.FLASH, l, 1, 0, 0, 0, 0, null); }

    public static void snd(Location l, Sound s, float vol, float pitch) {
        l.getWorld().playSound(l, s, SoundCategory.MASTER, vol, pitch);
    }

    // ---------- aura (seyreltilmez) ----------
    public static void aura(Location l, Color c, float size) {
        pRaw(l.getWorld(), Particle.DUST, l, 1, 0, 0, 0, 0, new Particle.DustOptions(c, Math.min(size, 2.0f)));
    }
    public static void auraPart(Location l, Particle pt, int n, double spread, double speed) {
        pRaw(l.getWorld(), pt, l, n, spread, spread, spread, speed, null);
    }
    public static void auraRing(Location c, double r, int pts, double rot, Color col, float size) {
        ring(c, r, pts, rot, q -> aura(q, col, size));
    }

    // ---------- ses efektleri ----------
    public static void castSfx(Location l, AbilityType t, int slot) {
        float pv = slot == 1 ? 1.0f : 0.75f;
        switch (t) {
            case EXECUTION -> { snd(l, Sound.ENTITY_WITHER_SHOOT, 1.8f, 0.7f * pv + 0.3f); snd(l, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 2f, 0.6f); }
            case RAGNAROK -> { snd(l, Sound.ENTITY_IRON_GOLEM_ATTACK, 2.5f, 0.5f); snd(l, Sound.BLOCK_ANVIL_LAND, 1.5f, 0.5f * pv + 0.2f); }
            case RIFT -> { snd(l, Sound.ENTITY_ENDERMAN_TELEPORT, 2f, 0.7f); snd(l, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2.5f, 0.6f); }
            case VOID -> { snd(l, Sound.ENTITY_WARDEN_SONIC_CHARGE, 2f, 0.8f); snd(l, Sound.PARTICLE_SOUL_ESCAPE, 2.5f, 0.5f); }
            case INFERNO -> { snd(l, Sound.ENTITY_BLAZE_SHOOT, 2.5f, 0.6f); snd(l, Sound.ITEM_FIRECHARGE_USE, 2.5f, 0.7f); }
            case OBLIVION -> { snd(l, Sound.ENTITY_ILLUSIONER_CAST_SPELL, 2.5f, 0.6f); snd(l, Sound.ENTITY_EVOKER_PREPARE_ATTACK, 2f, 0.8f); }
            case PHANTOM -> { snd(l, Sound.ENTITY_PHANTOM_SWOOP, 2.5f, 1.2f); snd(l, Sound.ENTITY_VEX_CHARGE, 2f, 1.0f); }
            case BLOOD_MOON -> { snd(l, Sound.ENTITY_WITHER_AMBIENT, 2.2f, 0.6f); snd(l, Sound.ENTITY_RAVAGER_ROAR, 1.6f, 0.8f); }
        }
    }

    public static void impactSfx(Location l, float power) {
        snd(l, Sound.ENTITY_GENERIC_EXPLODE, 2.5f * power, 0.8f);
        snd(l, Sound.ITEM_TRIDENT_THUNDER, 2f * power, 1.0f);
    }

    // ---------- geometri ----------
    public static void ring(Location c, double r, int pts, double rot, Consumer<Location> f) {
        if (Vfx.on() && r >= 1.2 && pts >= 12) { Color col = probe(f, c); if (col != null && Vfx.ring(c, col, r, 3)) return; }
        for (int i = 0; i < pts; i++) {
            double a = rot + 2 * Math.PI * i / pts;
            f.accept(c.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r));
        }
    }

    public static void ringV(Location c, Vector u, Vector v, double r, int pts, double rot, Consumer<Location> f) {
        for (int i = 0; i < pts; i++) {
            double a = rot + 2 * Math.PI * i / pts;
            Vector o = u.clone().multiply(Math.cos(a) * r).add(v.clone().multiply(Math.sin(a) * r));
            f.accept(c.clone().add(o));
        }
    }

    public static void ringTilt(Location c, double r, int pts, double rot, double tx, double tz, Consumer<Location> f) {
        for (int i = 0; i < pts; i++) {
            double a = rot + 2 * Math.PI * i / pts;
            Vector v = new Vector(Math.cos(a) * r, 0, Math.sin(a) * r);
            v.rotateAroundX(tx);
            v.rotateAroundZ(tz);
            f.accept(c.clone().add(v));
        }
    }

    public static void sphere(Location c, double r, int n, double spin, Consumer<Location> f) {
        if (Vfx.on() && r >= 1.5 && n >= 20) { Color col = probe(f, c); if (col != null && Vfx.orb(c, col, r * 2.2, 3)) return; }
        for (int i = 0; i < n; i++) {
            double y = 1 - 2.0 * (i + 0.5) / n;
            double rad = Math.sqrt(Math.max(0, 1 - y * y));
            double th = i * 2.399963 + spin;
            f.accept(c.clone().add(Math.cos(th) * rad * r, y * r, Math.sin(th) * rad * r));
        }
    }

    public static void line(Location a, Location b, double step, Consumer<Location> f) {
        if (Vfx.on() && step >= 0.4 && a.getWorld() == b.getWorld() && a.distanceSquared(b) >= 64) { Color col = probe(f, a); if (col != null && Vfx.lineBeam(a, b, col, 1.2, 3)) return; }
        Vector d = b.toVector().subtract(a.toVector());
        double len = d.length();
        if (len < 1e-6) { f.accept(a.clone()); return; }
        d.normalize().multiply(step);
        Location cur = a.clone();
        int n = (int) Math.ceil(len / step);
        for (int i = 0; i <= n; i++) { f.accept(cur.clone()); cur.add(d); }
    }

    public static void column(Location base, double h, double step, Consumer<Location> f) {
        if (Vfx.on() && h >= 3) { Color col = probe(f, base); if (col != null && Vfx.lineBeam(base, base.clone().add(0, h, 0), col, 1.4, 4)) return; }
        for (double y = 0; y <= h; y += step) f.accept(base.clone().add(0, y, 0));
    }

    private static Location pt(Location c, Vector u, Vector v, double r, double a) {
        return c.clone().add(u.clone().multiply(Math.cos(a) * r)).add(v.clone().multiply(Math.sin(a) * r));
    }

    public static void star(Location c, Vector u, Vector v, double r, int n, int skip, double rot, double step, Consumer<Location> f) {
        for (int i = 0; i < n; i++) {
            Location a = pt(c, u, v, r, rot + 2 * Math.PI * i / n);
            Location b = pt(c, u, v, r, rot + 2 * Math.PI * ((i + skip) % n) / n);
            line(a, b, step, f);
        }
    }

    private static Location add(Location base, Vector side, double sx, double h) {
        return base.clone().add(side.getX() * sx, h, side.getZ() * sx);
    }

    /** Parçacıklardan insan silüeti. */
    public static void silhouette(Location feet, float yaw, double s, Consumer<Location> f) {
        double y = Math.toRadians(yaw);
        Vector side = new Vector(Math.cos(y), 0, Math.sin(y));
        double st = 0.22 * s;
        for (int sg = -1; sg <= 1; sg += 2) {
            line(add(feet, side, 0.14 * s * sg, 0), add(feet, side, 0.14 * s * sg, 0.75 * s), st, f);
            line(add(feet, side, 0.38 * s * sg, 1.4 * s), add(feet, side, 0.45 * s * sg, 0.8 * s), st, f);
        }
        line(add(feet, side, 0, 0.75 * s), add(feet, side, 0, 1.45 * s), st, f);
        line(add(feet, side, -0.38 * s, 1.4 * s), add(feet, side, 0.38 * s, 1.4 * s), st, f);
        Location hc = add(feet, side, 0, 1.68 * s);
        for (int k = 0; k < 8; k++) {
            double a = 2 * Math.PI * k / 8;
            f.accept(add(hc, side, Math.cos(a) * 0.2 * s, Math.sin(a) * 0.2 * s));
        }
    }

    public static Color hue(double h) {
        double x = (h * 6) % 6; if (x < 0) x += 6;
        double r = Math.max(0, Math.min(1, Math.abs(x - 3) - 1));
        double g = Math.max(0, Math.min(1, 2 - Math.abs(x - 2)));
        double b = Math.max(0, Math.min(1, 2 - Math.abs(x - 4)));
        return Color.fromRGB((int) (r * 255), (int) (g * 255), (int) (b * 255));
    }

    public static void arc(Location c, Vector u, Vector v, double r, double a0, double a1, int pts, Consumer<Location> f) {
        if (Vfx.on() && pts >= 10 && r >= 1.5 && Math.abs(a1 - a0) > 1.2) { Color col = probe(f, c); if (col != null && Vfx.crescent(c, u, v, r, a0, a1, col, 6)) return; }
        for (int i = 0; i <= pts; i++) f.accept(pt(c, u, v, r, a0 + (a1 - a0) * i / pts));
    }

    public static void helix(Location from, Vector dir, double len, double r, double turns, double rot, int pts, Consumer<Location> f) {
        Vector d = dir.clone().normalize();
        Vector u = Util.side(d);
        Vector v = u.clone().crossProduct(d).normalize();
        for (int i = 0; i <= pts; i++) {
            double t = (double) i / pts, a = rot + turns * 2 * Math.PI * t;
            f.accept(from.clone().add(d.clone().multiply(len * t)).add(u.clone().multiply(Math.cos(a) * r)).add(v.clone().multiply(Math.sin(a) * r)));
        }
    }
}
