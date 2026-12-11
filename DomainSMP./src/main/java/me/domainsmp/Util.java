package me.domainsmp;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.*;

public final class Util {
    private Util() {}
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Random R = new Random();

    public static final Set<PotionEffectType> BENEFICIAL = Set.of(
            PotionEffectType.SPEED, PotionEffectType.HASTE, PotionEffectType.STRENGTH, PotionEffectType.JUMP_BOOST,
            PotionEffectType.REGENERATION, PotionEffectType.RESISTANCE, PotionEffectType.FIRE_RESISTANCE,
            PotionEffectType.INVISIBILITY, PotionEffectType.ABSORPTION, PotionEffectType.SLOW_FALLING,
            PotionEffectType.NIGHT_VISION, PotionEffectType.WATER_BREATHING);

    public static Component mm(String s) { return MM.deserialize(s); }
    public static void msg(Player p, String s) { p.sendMessage(mm(s)); }
    public static void bar(Player p, String s) { p.sendActionBar(mm(s)); }

    public static List<LivingEntity> targets(Location c, double r, Entity owner) {
        List<LivingEntity> out = new ArrayList<>();
        if (c.getWorld() == null) return out;
        for (LivingEntity e : c.getWorld().getNearbyLivingEntities(c, r)) {
            if (e == owner || e instanceof ArmorStand || e.isDead()) continue;
            if (e instanceof Player pl && pl.getGameMode() == GameMode.SPECTATOR) continue;
            Location mid = e.getLocation().add(0, e.getHeight() / 2, 0);
            if (mid.distanceSquared(c) <= (r + 0.5) * (r + 0.5)) out.add(e);
        }
        return out;
    }

    public static Location aimPoint(Player p, double range) {
        Location eye = p.getEyeLocation();
        RayTraceResult rr = p.getWorld().rayTraceBlocks(eye, eye.getDirection(), range, FluidCollisionMode.NEVER, true);
        if (rr != null && rr.getHitPosition() != null) return rr.getHitPosition().toLocation(p.getWorld());
        return eye.clone().add(eye.getDirection().multiply(range));
    }

    public static Location snapDown(Location l) {
        Location g = l.clone();
        g.setY(groundAt(l.getWorld(), l.getX(), l.getZ(), l.getY()));
        return g;
    }

    public static double groundAt(World w, double x, double z, double refY) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        if (!w.isChunkLoaded(bx >> 4, bz >> 4)) return refY;
        int top = (int) Math.floor(refY) + 3;
        int bottom = Math.max(w.getMinHeight(), (int) Math.floor(refY) - 10);
        for (int y = top; y >= bottom; y--) {
            Block b = w.getBlockAt(bx, y, bz);
            if (!b.isPassable()) return y + 1.05;
        }
        return refY;
    }

    public static Vector side(Vector d) {
        Vector u = d.clone().crossProduct(new Vector(0, 1, 0));
        if (u.lengthSquared() < 1e-4) return new Vector(1, 0, 0);
        return u.normalize();
    }

    public static Vector rv() {
        Vector v = new Vector(R.nextGaussian(), R.nextGaussian(), R.nextGaussian());
        if (v.lengthSquared() < 1e-6) return new Vector(0, 1, 0);
        return v.normalize();
    }

    public static void pushAway(LivingEntity e, Location from, double h, double up) {
        Vector v = e.getLocation().toVector().subtract(from.toVector());
        v.setY(0);
        if (v.lengthSquared() < 1e-3) v = new Vector(R.nextDouble() - 0.5, 0, R.nextDouble() - 0.5);
        v.normalize().multiply(h).setY(up);
        e.setVelocity(v);
    }

    public static void skyFlash(Player pl, int ticks) {
        pl.setPlayerTime(18000, false);
        Tasks.later(ticks, () -> {
            if (pl.isOnline() && DomainSMP.get().domains.inside(pl).isEmpty()) pl.resetPlayerTime();
        });
    }
}
