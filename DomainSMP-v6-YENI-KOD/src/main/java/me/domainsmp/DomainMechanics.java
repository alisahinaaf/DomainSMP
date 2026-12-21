package me.domainsmp;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

/** Domain içi oynanış: ruh toplama (İnfaz), sarsıntı halkaları (Yıkım), portallar (Rift), yükselme akımları (Hiçlik). */
public final class DomainMechanics {
    private DomainMechanics() {}
    private static final Random R = new Random();

    static void tick(DomainManager dm, Domain d) {
        Arena a = d.arena;
        if (a == null || !a.buildDone) return;
        if (d.comps.contains(AbilityType.EXECUTION)) souls(d);
        if (d.comps.contains(AbilityType.RAGNAROK)) quake(d);
        if (!a.portals.isEmpty()) portals(dm, d);
        if (!a.lifts.isEmpty()) lifts(d);
        orbs(d);
    }

    private static void healPlayer(Player p, double v) {
        AttributeInstance a = p.getAttribute(Attribute.MAX_HEALTH);
        double max = a != null ? a.getValue() : 20.0;
        p.setHealth(Math.min(max, p.getHealth() + v));
    }

    // ============================================================ İNFAZ: ruh toplama
    private static void souls(Domain d) {
        Arena a = d.arena;
        int t = d.age;
        if (t % 100 == 40 && d.souls.size() < 4 && !a.soulSpots.isEmpty()) {
            Location s = a.soulSpots.get(R.nextInt(a.soulSpots.size())).clone().add(0, 0.8, 0);
            d.souls.add(s);
            Fx.snd(s, Sound.PARTICLE_SOUL_ESCAPE, 3f, 0.8f);
            Fx.part(s, Particle.SOUL, 15, 0.4, 0.1);
            for (UUID id : d.inside) { Player p = Bukkit.getPlayer(id); if (p != null) Util.bar(p, "<red>☠ Bir ruh belirdi! <gray>Topla: sahip güçlenir, düşman iyileşir ama işaretlenir."); }
        }
        Iterator<Location> it = d.souls.iterator();
        while (it.hasNext()) {
            Location s = it.next();
            if (t % 3 == 0) {
                double ang = t * 0.2;
                Fx.part(s.clone().add(Math.cos(ang) * 0.4, Math.sin(t * 0.1) * 0.2, Math.sin(ang) * 0.4), Particle.SOUL, 1, 0.05, 0);
                Fx.part(s, Particle.SOUL_FIRE_FLAME, 2, 0.15, 0.01);
                Fx.dust(s, 2, 0.2, Fx.RED, 1.2f);
                Fx.column(s, 6, 0.9, q -> Fx.dust(q, Fx.RED, 0.9f));
            }
            boolean taken = false;
            for (UUID id : d.inside) {
                Player p = Bukkit.getPlayer(id);
                if (p == null || p.isDead() || p.getWorld() != s.getWorld()) continue;
                if (p.getLocation().add(0, 1, 0).distanceSquared(s) > 2.9) continue;
                if (d.isOwner(id)) {
                    healPlayer(p, 6);
                    DomainSMP.get().profile(p).empowered = true;
                    p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 160, 1));
                    Util.bar(p, "<red><bold>Ruh emildi! <gray>Sonraki yeteneğin güçlendi.");
                } else {
                    healPlayer(p, 8);
                    p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 160, 0));
                    Util.bar(p, "<red>Ruh iyileştirdi ama <bold>işaretlendin!");
                }
                Fx.snd(s, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 2f, 0.6f);
                Fx.snd(s, Sound.BLOCK_BEACON_POWER_SELECT, 2f, 1.4f);
                Fx.part(s, Particle.SOUL, 25, 0.6, 0.15);
                Fx.ring(s, 1.4, 16, 0, q -> Fx.dust(q, Fx.RED, 1.2f));
                taken = true;
                break;
            }
            if (taken) it.remove();
        }
    }

    // ============================================================ YIKIM: sarsıntı halkaları (zıpla!)
    private static void quake(Domain d) {
        int period = 180, phase = d.age % period;
        if (d.age < 100) return;
        Location c = d.center;
        if (phase == 120) {
            Fx.snd(c, Sound.ENTITY_WARDEN_ROAR, 8f, 0.6f);
            for (UUID id : d.inside) { Player p = Bukkit.getPlayer(id); if (p != null) Util.bar(p, "<gold><bold>⚠ ZIPLA! <gray>Yer sarsılıyor — sütunlara çık ya da zıpla."); }
        }
        if (phase >= 120 && phase < 150 && phase % 6 == 0)
            Fx.ring(c.clone().add(0, 0.3, 0), 5 + (phase - 120) * 0.5, 36, 0, q -> Fx.dust(DomainVisuals.gl(d, q), Fx.GOLD, 1.5f));
        if (phase == 150) Fx.snd(c, Sound.ENTITY_GENERIC_EXPLODE, 10f, 0.5f);
        if (phase < 150) return;
        double r = (phase - 150 + 1) * 1.8;
        if (phase % 2 == 0) {
            Fx.ring(c.clone().add(0, 0.3, 0), r, (int) Math.min(110, r * 3 + 10), 0, q -> {
                Fx.dust(DomainVisuals.gl(d, q), Fx.GOLD, 1.8f);
                if (R.nextInt(6) == 0) Fx.part(q, Particle.FLAME, 1, 0.1, 0.02);
            });
        }
        int ringId = d.age / period;
        for (UUID id : d.inside) {
            Player p = Bukkit.getPlayer(id);
            if (p == null || p.isDead() || d.isOwner(id) || p.getWorld() != c.getWorld()) continue;
            if (Integer.valueOf(ringId).equals(d.ringHit.get(id))) continue;
            Location l = p.getLocation();
            double dist = Math.hypot(l.getX() - c.getX(), l.getZ() - c.getZ());
            if (Math.abs(dist - r) < 1.9 && p.isOnGround() && l.getY() < c.getY() + 1.6) {
                d.ringHit.put(id, ringId);
                DomainVisuals.dmg(d, p, 7);
                Util.pushAway(p, c, 0.6, 0.9);
                Fx.snd(l, Sound.ENTITY_PLAYER_ATTACK_KNOCKBACK, 2f, 0.6f);
                Fx.part(l.clone().add(0, 0.3, 0), Particle.EXPLOSION, 2, 0.4, 0);
            }
        }
    }

    // ============================================================ PORTALLAR (gerçek blok portal çerçeveleri)
    private static void portals(DomainManager dm, Domain d) {
        Arena a = d.arena;
        int t = d.age;
        long now = System.currentTimeMillis();
        if (t % 8 == 0) for (Arena.Portal po : a.portals) Fx.part(po.center, Particle.REVERSE_PORTAL, 2, 0.8, 0.02);
        if (t % 2 != 0) return;
        for (UUID id : new ArrayList<>(d.inside)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null || p.isDead() || p.getWorld() != a.w) continue;
            if (d.portalCd.getOrDefault(id, 0L) > now) continue;
            Location pc = p.getLocation().add(0, 1, 0);
            for (Arena.Portal po : a.portals) {
                if (!po.contains(pc)) continue;
                int dest = po.next(R);
                if (dest < 0 || dest >= a.portals.size()) break;
                usePortal(dm, d, p, po, a.portals.get(dest));
                break;
            }
        }
    }

    private static void usePortal(DomainManager dm, Domain d, Player p, Arena.Portal from, Arena.Portal to) {
        d.portalCd.put(p.getUniqueId(), System.currentTimeMillis() + 2500);
        Location exit = to.exit.clone();
        exit.setPitch(0);
        Fx.snd(from.center, Sound.ENTITY_ENDERMAN_TELEPORT, 2.5f, 0.8f);
        dm.teleportTo(p, exit);
        Fx.flash(exit);
        Fx.snd(exit, Sound.ENTITY_ENDERMAN_TELEPORT, 2.5f, 1.4f);
        Fx.snd(exit, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2f, 0.7f);
        if (d.isOwner(p.getUniqueId())) {
            Tasks.repeat(5, k -> Fx.ring(exit.clone().add(0, 0.3, 0), (k + 1) * 0.8, 24, 0, q -> Fx.dust(q, Fx.PURPLE, 1.6f)), null);
            Fx.snd(exit, Sound.ENTITY_GENERIC_EXPLODE, 2f, 1.3f);
            for (LivingEntity e : Util.targets(exit, 3.6, p)) {
                if (d.isOwner(e.getUniqueId())) continue;
                DomainVisuals.dmg(d, e, 5);
                Util.pushAway(e, exit, 0.9, 0.5);
            }
        }
    }

    // ============================================================ GÜÇ KÜRELERİ (yüksek noktalarda)
    private static void orbs(Domain d) {
        Arena a = d.arena;
        int t = d.age;
        if (a.anchors.isEmpty()) return;
        if (t % 260 == 120 && d.orbs.size() < 3) {
            Location s = a.anchors.get(R.nextInt(a.anchors.size())).clone().add(0, 1.2, 0);
            d.orbs.add(s);
            Fx.snd(s, Sound.BLOCK_BEACON_ACTIVATE, 4f, 1.4f);
            for (UUID id : d.inside) { Player p = Bukkit.getPlayer(id); if (p != null) Util.bar(p, "<yellow>✦ Bir güç küresi belirdi! <gray>Yüksek bir noktada altın ışık sütunu ara."); }
        }
        Iterator<Location> it = d.orbs.iterator();
        while (it.hasNext()) {
            Location s = it.next();
            if (t % 3 == 0) {
                Fx.auraPart(s, Particle.END_ROD, 2, 0.2, 0.02);
                Fx.auraRing(s, 0.7, 8, t * 0.2, Fx.GOLD, 1.3f);
                Fx.column(s, 8, 1.0, q -> Fx.aura(q, Fx.GOLD, 1.0f));
            }
            boolean taken = false;
            for (UUID id : d.inside) {
                Player p = Bukkit.getPlayer(id);
                if (p == null || p.isDead() || p.getWorld() != s.getWorld()) continue;
                if (p.getLocation().add(0, 1, 0).distanceSquared(s) > 3.2) continue;
                switch (R.nextInt(5)) {
                    case 0 -> { p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 200, 1)); Util.bar(p, "<red><bold>Güç küresi: Güç II"); }
                    case 1 -> { p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 2)); Util.bar(p, "<aqua><bold>Güç küresi: Hız III"); }
                    case 2 -> { healPlayer(p, 10); p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 300, 1)); Util.bar(p, "<green><bold>Güç küresi: İyileşme + Kalkan"); }
                    case 3 -> {
                        Util.bar(p, "<gold><bold>Güç küresi: Şok dalgası!");
                        Tasks.repeat(6, k -> Fx.ring(p.getLocation().add(0, 0.3, 0), (k + 1) * 1.2, 40, 0, q -> Fx.dust(q, Fx.GOLD, 1.6f)), null);
                        for (LivingEntity e : Util.targets(p.getLocation(), 7, p)) { if (d.isOwner(e.getUniqueId()) && !d.isOwner(id)) continue; DomainVisuals.dmg(d, e, 6); Util.pushAway(e, p.getLocation(), 1.3, 0.8); }
                    }
                    default -> { p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 160, 2)); p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 160, 1)); Util.bar(p, "<blue><bold>Güç küresi: Direnç + Yenilenme"); }
                }
                Fx.snd(s, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 2f, 0.6f);
                Fx.snd(s, Sound.BLOCK_BEACON_POWER_SELECT, 2f, 1.4f);
                Fx.auraPart(s, Particle.END_ROD, 25, 0.6, 0.15);
                taken = true;
                break;
            }
            if (taken) it.remove();
        }
    }

    // ============================================================ HİÇLİK: yükselme akımları
    private static void lifts(Domain d) {
        int t = d.age;
        if (t % 2 == 0) {
            for (Arena.Lift lf : d.arena.lifts) {
                for (int k = 0; k < 3; k++) {
                    double a = t * 0.25 + k * 2.09, h = (t * 0.35 + k * 3) % lf.h;
                    Fx.dust(lf.base.clone().add(Math.cos(a) * 0.9, h, Math.sin(a) * 0.9), Fx.VIOLET, 1.1f);
                }
                Fx.part(lf.base.clone().add(0, 0.3, 0), Particle.REVERSE_PORTAL, 2, 0.4, 0.05);
            }
        }
        if (t % 3 != 0) return;
        for (UUID id : d.inside) {
            Player p = Bukkit.getPlayer(id);
            if (p == null || p.isDead() || p.getWorld() != d.center.getWorld()) continue;
            Location l = p.getLocation();
            for (Arena.Lift lf : d.arena.lifts) {
                double dx = l.getX() - lf.base.getX(), dz = l.getZ() - lf.base.getZ();
                if (dx * dx + dz * dz < 2.9 && l.getY() > lf.base.getY() - 1.5 && l.getY() < lf.base.getY() + lf.h) {
                    p.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 14, 2, true, false, false));
                    break;
                }
            }
        }
    }

    /** Hiçlik sahibinin Domain komutu: bakılan yöne geçici köprü. */
    static void bridge(Domain d, Player p) {
        Arena a = d.arena;
        Location from = p.getLocation().clone();
        Vector dir = p.getEyeLocation().getDirection();
        dir.setY(Math.max(-0.15, Math.min(0.15, dir.getY()))).normalize();
        Vector side = Util.side(dir);
        List<int[]> placed = new ArrayList<>();
        Fx.snd(from, Sound.BLOCK_AMETHYST_BLOCK_PLACE, 3f, 0.6f);
        Tasks.repeat(30, i -> {
            for (int w = -1; w <= 1; w++) {
                Location pos = from.clone().add(dir.clone().multiply(i + 1.5)).add(side.clone().multiply(w));
                Block b = pos.getWorld().getBlockAt(pos.getBlockX(), from.getBlockY() - 1, pos.getBlockZ());
                if (b.getType().isAir()) {
                    b.setType(Material.CRYING_OBSIDIAN, false);
                    placed.add(new int[]{b.getX(), b.getY(), b.getZ()});
                    a.trackExtra(b.getX(), b.getY(), b.getZ());
                    Fx.part(b.getLocation().add(0.5, 1, 0.5), Particle.REVERSE_PORTAL, 2, 0.3, 0.05);
                }
            }
            if (i % 5 == 0) Fx.snd(from.clone().add(dir.clone().multiply(i)), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.5f, 0.5f + i * 0.02f);
        }, () -> Tasks.later(180, () -> {
            for (int[] c : placed) a.w.getBlockAt(c[0], c[1], c[2]).setType(Material.AIR, false);
            Fx.snd(from, Sound.BLOCK_GLASS_BREAK, 3f, 0.6f);
        }));
    }

    /** Domain sahibinin dramatik girişi. */
    static void entrance(Domain d, Player p, AbilityType ty) {
        Color col = ty != null ? ty.color : Fx.WHITE;
        String tag = ty != null ? ty.tag() : "<white>";
        Fx.snd(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 6f, 0.7f);
        Fx.snd(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 6f, 0.6f);
        Util.bar(p, tag + "<bold>Burası senin alanın.");
        if (Vfx.on()) {
            Location b0 = p.getLocation().clone();
            Vfx.lineBeam(b0, b0.clone().add(0, 45, 0), col, 3.5, 50);
            for (int k = 0; k < 4; k++) { final int kk = k; Tasks.later(k * 9, () -> { Vfx.ring(b0, col, 4 + kk * 3, 8); Vfx.burst(b0.clone().add(0, 1, 0), col, 5 + kk * 2); Fx.snd(b0, Sound.BLOCK_BEACON_POWER_SELECT, 2.5f, 0.6f + kk * 0.2f); }); }
            Tasks.later(50, () -> { Fx.flash(b0); Fx.snd(b0, Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.7f); });
            return;
        }
        Tasks.repeat(50, i -> {
            if (!p.isOnline()) return;
            Location b = p.getLocation();
            if (i % 2 == 0) Fx.helix(b, Fx.Y, 2 + i * 0.25, 1.2, 3, i * 0.3, 24, q -> Fx.dust(q, col, 1.5f));
            if (i % 10 == 0) {
                Tasks.repeat(6, k -> Fx.ring(b.clone().add(0, 0.3, 0), (k + 1) * 1.0, 28, 0, q -> Fx.dust(q, col, 1.6f)), null);
                Fx.snd(b, Sound.BLOCK_BEACON_POWER_SELECT, 2.5f, 0.6f + i * 0.02f);
            }
        }, () -> {
            Fx.flash(p.getLocation());
            Fx.snd(p.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.7f);
        });
    }
}
