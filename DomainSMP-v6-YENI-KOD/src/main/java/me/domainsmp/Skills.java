package me.domainsmp;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.*;

/** İnfaz (yeniden görselleştirildi) + Domain'siz 4 sınıfın temel yetenekleri. */
public final class Skills {
    private final DomainSMP pl;
    private final Abilities ab;
    private static final Random RND = Fx.rnd();

    public Skills(DomainSMP pl, Abilities ab) { this.pl = pl; this.ab = ab; }

    // ============================================================ İNFAZ
    void bloodChain(Player p, Abilities.Ctx cx) {
        LivingEntity tgt = ab.nearestInCone(p, 16 * Math.min(1.5, cx.sc()), 0.55);
        Location st = p.getLocation().clone();
        final Vector dir = ab.flatDir(p);
        Location d0 = tgt != null ? tgt.getLocation().subtract(dir.clone().multiply(1.5)) : st.clone().add(dir.clone().multiply(10));
        final Location dst = ab.safe(d0, st);
        Fx.snd(st, Sound.ENTITY_PLAYER_ATTACK_STRONG, 2f, 0.6f);
        Fx.snd(st, Sound.ENTITY_WITHER_SHOOT, 1.6f, 1.4f);
        int segs = Math.max(2, (int) (st.distance(dst) / 3.5));
        for (int k = 0; k < segs; k++) {
            final int kk = k;
            Location c = st.clone().add(dst.toVector().subtract(st.toVector()).multiply((k + 0.5) / segs)).add(0, 1.1, 0);
            Tasks.later(k, () -> ab.slashArc(c, dir, kk * 50.0, 2.0, Fx.RED));
        }
        ab.moveTo(p, dst, 4, () -> {
            if (tgt == null || !tgt.isValid()) {
                Location e0 = p.getLocation();
                Fx.flash(e0);
                Fx.ring(e0.clone().add(0, 0.3, 0), 3 * cx.sc(), 30, 0, q -> Fx.dust(q, Fx.RED, 1.6f));
                for (LivingEntity v : Util.targets(e0, 3.5 * cx.sc(), p)) ab.hit(p, v, 4 * cx.dmg());
                return;
            }
            for (int k = 0; k < 4; k++) {
                final int kk = k;
                Tasks.later(k * 3, () -> {
                    if (!tgt.isValid() || !p.isOnline()) return;
                    Location c = tgt.getLocation().add(0, tgt.getHeight() / 2, 0);
                    Vector f = p.getLocation().getDirection();
                    ab.slashArc(c, f, kk * 47.0, 2.4, Fx.RED);
                    Fx.part(c, Particle.CRIT, 8, 0.5, 0.3);
                    double m = (kk == 3 && tgt.getHealth() < ab.maxHp(tgt) * 0.35) ? 1.6 : 1.0;
                    ab.hit(p, tgt, (kk == 3 ? 5 : 2.6) * cx.dmg() * m);
                    tgt.setVelocity(new Vector(0, 0.08, 0));
                    if (kk == 3) { Fx.flash(c); Fx.ring(c, 2.2, 24, 0, q -> Fx.dust(q, Fx.WHITE, 1.4f)); Fx.impactSfx(c, 0.6f); }
                });
            }
            Tasks.repeat(80, i -> {
                if (i % 10 != 0 || !tgt.isValid()) return;
                ab.hit(p, tgt, 1.0 * cx.dmg());
                Location b = tgt.getLocation().add(0, 1.6, 0);
                Fx.line(b, b.clone().add(0, -1.4, 0), 0.4, q -> Fx.dust(q, Fx.RED, 1.1f));
            }, null);
        });
    }

    void guillotine(Player p, Abilities.Ctx cx) {
        List<LivingEntity> all = Util.targets(p.getLocation(), 14 * cx.sc(), p);
        all.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())));
        final List<LivingEntity> marks = all.size() > 4 ? new ArrayList<>(all.subList(0, 4)) : all;
        final Location fixed = marks.isEmpty() ? Util.snapDown(Util.aimPoint(p, 25).add(0, 2, 0)) : null;
        Fx.snd(p.getLocation(), Sound.ENTITY_WARDEN_SONIC_CHARGE, 3f, 0.8f);
        Tasks.repeat(22, i -> {
            List<Location> gs = new ArrayList<>();
            for (LivingEntity e : marks) if (e.isValid()) gs.add(e.getLocation().add(0, 0.1, 0));
            if (fixed != null) gs.add(fixed.clone().add(0, 0.2, 0));
            for (Location g : gs) {
                Fx.ring(g, 2.2, 22, i * 0.25, q -> Fx.dust(q, Fx.RED, 1.2f));
                if (i % 2 == 0) Fx.star(g, Fx.X, Fx.Z, 1.8, 5, 2, -i * 0.2, 0.5, q -> Fx.dust(q, Fx.DARKRED, 1.0f));
                if (i % 7 == 0) Fx.snd(g, Sound.BLOCK_NOTE_BLOCK_BELL, 1.5f, 0.5f + i * 0.04f);
            }
        }, () -> {
            List<Location> spots = new ArrayList<>();
            for (LivingEntity e : marks) if (e.isValid()) spots.add(e.getLocation());
            if (fixed != null) spots.add(fixed);
            Fx.snd(p.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 3f, 1.2f);
            Tasks.repeat(6, k -> {
                for (Location L : spots) {
                    Location bc = L.clone().add(0, 24 - k * 5.0, 0);
                    Fx.arc(bc, Fx.X, Fx.Y, 5, Math.PI + 0.35, 2 * Math.PI - 0.35, 24, q -> Fx.dust(q, Fx.WHITE, 1.4f));
                    Fx.arc(bc.clone().add(0, 0.8, 0), Fx.X, Fx.Y, 5.4, Math.PI + 0.45, 2 * Math.PI - 0.45, 18, q -> Fx.dust(q, Fx.RED, 1.8f));
                    Fx.column(bc.clone().add(0, 1, 0), 6, 1.2, q -> Fx.dust(q, Fx.DARKRED, 1.1f));
                }
            }, () -> {
                for (Location L : spots) {
                    Fx.flash(L);
                    Fx.snd(L, Sound.ENTITY_GENERIC_EXPLODE, 2.5f, 1.1f);
                    Tasks.repeat(6, k -> Fx.ring(L.clone().add(0, 0.3, 0), (k + 1) * 0.7, 36, 0, q -> Fx.dust(q, k % 2 == 0 ? Fx.RED : Fx.WHITE, 1.8f)), null);
                    for (Vector v : new Vector[]{new Vector(1, 0, 1).normalize(), new Vector(1, 0, -1).normalize()})
                        Fx.line(L.clone().add(v.clone().multiply(-7)).add(0, 1, 0), L.clone().add(v.clone().multiply(7)).add(0, 1, 0), 0.6, q -> Fx.dust(q, Fx.RED, 1.8f));
                    for (LivingEntity v : Util.targets(L, 3.8, p)) {
                        ab.hit(p, v, 10 * cx.dmg());
                        ab.heal(p, 10 * cx.dmg() * 0.2);
                        v.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 25, 6));
                    }
                }
            });
        });
    }

    // ============================================================ INFERNO: ejderha
    void dragonRush(Player p, Abilities.Ctx cx) {
        Location st = p.getLocation().clone();
        final Vector d = ab.flatDir(p);
        final Location dst = ab.safe(st.clone().add(d.clone().multiply(13 * Math.min(1.3, cx.sc()))), st);
        Fx.snd(st, Sound.ENTITY_BLAZE_SHOOT, 3f, 0.5f);
        Fx.snd(st, Sound.ENTITY_ENDER_DRAGON_SHOOT, 2f, 1.3f);
        Set<UUID> hurt = new HashSet<>();
        Vector full = dst.toVector().subtract(st.toVector());
        Tasks.repeat(5, i -> {
            if (!p.isOnline()) return;
            Location l = st.clone().add(full.clone().multiply((i + 1) / 5.0));
            l.setYaw(p.getLocation().getYaw());
            l.setPitch(p.getLocation().getPitch());
            p.teleport(l);
            p.setFallDistance(0);
            Location c = l.clone().add(0, 1, 0);
            Fx.part(c, Particle.FLAME, 12, 0.6, 0.05);
            Fx.part(c, Particle.SOUL_FIRE_FLAME, 4, 0.5, 0.03);
            Fx.part(c, Particle.LAVA, 2, 0.4, 0);
            for (LivingEntity e : Util.targets(c, 2.6, p))
                if (hurt.add(e.getUniqueId())) { ab.hit(p, e, 6 * cx.dmg()); e.setFireTicks(80); Util.pushAway(e, c, 0.8, 0.5); }
            Location wl = l.clone();
            Tasks.repeat(50, k -> {
                if (k % 4 == 0) { Fx.part(wl.clone().add(0, 0.3, 0), Particle.FLAME, 3, 0.5, 0.01); Fx.part(wl.clone().add(0, 0.9, 0), Particle.LARGE_SMOKE, 1, 0.3, 0.01); }
                if (k % 10 == 0) for (LivingEntity e : Util.targets(wl, 1.8, p)) { e.setFireTicks(40); ab.hit(p, e, 1.5 * cx.dmg()); }
            }, null);
        }, () -> {
            Location e0 = dst.clone();
            Fx.flash(e0);
            Fx.impactSfx(e0, 1.0f);
            Tasks.repeat(6, k -> Fx.ring(e0.clone().add(0, 0.3, 0), (k + 1) * 0.9, 30, 0, q -> Fx.dust(q, Fx.ORANGE, 1.6f)), null);
            for (LivingEntity e : Util.targets(e0, 5, p)) { ab.hit(p, e, 5 * cx.dmg()); Util.pushAway(e, e0, 1.0, 0.6); e.setFireTicks(60); }
        });
    }

    void infernoNova(Player p, Abilities.Ctx cx) {
        Fx.snd(p.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 3f, 0.4f);
        double R = 9 * cx.sc();
        Tasks.repeat(22, i -> {
            if (!p.isOnline()) return;
            Location l = p.getLocation();
            Fx.ring(l.clone().add(0, 0.2, 0), R * (1 - i / 22.0) + 1, 36, i * 0.3, q -> Fx.dust(q, Fx.ORANGE, 1.3f));
            Fx.helix(l, Fx.Y, 3.5, 1.2, 2, i * 0.4, 14, q -> Fx.part(q, Particle.FLAME, 1, 0.05, 0.01));
            if (i % 6 == 0) Fx.snd(l, Sound.ITEM_FIRECHARGE_USE, 2f, 0.6f + i * 0.03f);
        }, () -> {
            Location c = p.getLocation().clone();
            Fx.flash(c);
            Fx.impactSfx(c, 1.4f);
            Fx.part(c, Particle.EXPLOSION_EMITTER, 2, 1, 0);
            Tasks.repeat(8, k -> Fx.ring(c.clone().add(0, 0.4, 0), (k + 1) * R / 8.0, 50, 0, q -> Fx.dust(q, k % 2 == 0 ? Fx.RED : Fx.ORANGE, 1.8f)), null);
            for (LivingEntity e : Util.targets(c, R, p)) { ab.hit(p, e, 11 * cx.dmg()); e.setFireTicks(100); Util.pushAway(e, c, 1.1, 1.0); }
            for (int k = 0; k < 6; k++) {
                double a = k * Math.PI / 3 + 0.3;
                Location fp = c.clone().add(Math.cos(a) * R * 0.6, 0, Math.sin(a) * R * 0.6);
                Tasks.repeat(60, i -> {
                    if (i % 3 == 0) Fx.column(fp, 3 + Math.sin(i * 0.2), 0.8, q -> Fx.part(q, Particle.FLAME, 1, 0.2, 0.01));
                    if (i % 15 == 0) for (LivingEntity e : Util.targets(fp, 2.2, p)) { e.setFireTicks(40); ab.hit(p, e, 1.8 * cx.dmg()); }
                }, null);
            }
        });
    }

    // ============================================================ OBLIVION: lanet
    void cursedChains(Player p, Abilities.Ctx cx) {
        Fx.snd(p.getLocation(), Sound.BLOCK_ANVIL_PLACE, 2f, 0.6f);
        Fx.snd(p.getLocation(), Sound.ENTITY_ILLUSIONER_CAST_SPELL, 2.5f, 0.6f);
        Location eye = p.getEyeLocation();
        Set<UUID> pulled = new HashSet<>();
        for (int k = -1; k <= 1; k++) {
            Vector d = eye.getDirection().clone().rotateAroundY(Math.toRadians(k * 22)).normalize();
            RayTraceResult rr = p.getWorld().rayTrace(eye, d, 15, FluidCollisionMode.NEVER, true, 1.0,
                    en -> en instanceof LivingEntity && en != p && !(en instanceof ArmorStand));
            LivingEntity target = rr != null && rr.getHitEntity() instanceof LivingEntity le ? le : null;
            Location end = target != null ? target.getLocation().add(0, 1, 0)
                    : (rr != null && rr.getHitPosition() != null ? rr.getHitPosition().toLocation(p.getWorld()) : eye.clone().add(d.clone().multiply(15)));
            Tasks.repeat(8, i -> {
                Location a = p.getLocation().add(0, 1.2, 0);
                Vector full = end.toVector().subtract(a.toVector());
                Location tip = a.clone().add(full.clone().multiply(Math.min(1.0, (i + 1) / 4.0)));
                Fx.line(a, tip, 0.7, q -> Fx.dust(q, RND.nextBoolean() ? Fx.PURPLE : Fx.BLK, 1.2f));
                if (target != null && target.isValid() && i >= 4) {
                    Vector pull = a.toVector().subtract(target.getLocation().add(0, 1, 0).toVector());
                    if (pull.lengthSquared() > 4) target.setVelocity(pull.normalize().multiply(0.6));
                }
            }, () -> {
                if (target != null && target.isValid() && pulled.add(target.getUniqueId())) {
                    ab.hit(p, target, 6 * cx.dmg());
                    target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 50, 2));
                    Fx.part(target.getLocation().add(0, 1, 0), Particle.ENCHANTED_HIT, 12, 0.5, 0.2);
                }
            });
        }
    }

    void cursedSeal(Player p, Abilities.Ctx cx) {
        Location tg = Util.snapDown(Util.aimPoint(p, 16).add(0, 2, 0)).add(0, 0.15, 0);
        double R = 6 * cx.sc();
        Fx.snd(tg, Sound.ENTITY_EVOKER_PREPARE_ATTACK, 3f, 0.6f);
        Tasks.repeat(70, i -> {
            if (i % 3 == 0) {
                Fx.ring(tg, R, 44, i * 0.04, q -> Fx.dust(q, Fx.PURPLE, 1.3f));
                Fx.star(tg, Fx.X, Fx.Z, R * 0.8, 6, 2, -i * 0.05, 0.6, q -> Fx.dust(q, Fx.VIOLET, 1.0f));
            }
            if (i % 5 == 0) for (int k = 0; k < 3; k++) {
                double a = RND.nextDouble() * 6.283, rr = Math.sqrt(RND.nextDouble()) * R;
                Fx.column(tg.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr), 2.5, 0.6, q -> Fx.dust(q, Fx.BLK, 1.1f));
            }
            if (i % 10 == 0) for (LivingEntity e : Util.targets(tg, R, p)) { ab.hit(p, e, 2.5 * cx.dmg()); e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 25, 1)); }
            if (i % 20 == 0) Fx.snd(tg, Sound.BLOCK_BEACON_AMBIENT, 2f, 0.5f);
        }, () -> {
            Fx.flash(tg);
            Fx.impactSfx(tg, 1.2f);
            Tasks.repeat(7, k -> Fx.ring(tg, (k + 1) * R / 7.0, 50, 0, q -> Fx.dust(q, Fx.PURPLE, 1.8f)), null);
            for (LivingEntity e : Util.targets(tg, R, p)) { ab.hit(p, e, 10 * cx.dmg()); Util.pushAway(e, tg, 1.0, 0.7); }
        });
    }

    // ============================================================ PHANTOM: hayalet
    void spiritDash(Player p, Abilities.Ctx cx) {
        Location st = p.getLocation().clone();
        final Vector d = ab.flatDir(p);
        final Location dst = ab.safe(st.clone().add(d.clone().multiply(13)), st);
        float yaw = st.getYaw();
        p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 50, 0, false, false, false));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 50, 1, false, false, false));
        Fx.snd(st, Sound.ENTITY_PHANTOM_SWOOP, 3f, 1.4f);
        Fx.snd(st, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 3f, 1.2f);
        Vector full = dst.toVector().subtract(st.toVector());
        Set<UUID> hurt = new HashSet<>();
        for (int k = 0; k < 3; k++) {
            Location sp = st.clone().add(full.clone().multiply(k / 3.0));
            Tasks.repeat(14, i -> { if (i % 3 == 0) Fx.silhouette(sp, yaw, 1.0, q -> Fx.dust(q, Fx.ICE, 1.0f)); }, null);
        }
        Tasks.repeat(5, i -> {
            if (!p.isOnline()) return;
            Location l = st.clone().add(full.clone().multiply((i + 1) / 5.0));
            l.setYaw(p.getLocation().getYaw());
            l.setPitch(p.getLocation().getPitch());
            p.teleport(l);
            p.setFallDistance(0);
            Location c = l.clone().add(0, 1, 0);
            Fx.part(c, Particle.SOUL, 4, 0.4, 0.02);
            Fx.part(c, Particle.GLOW, 3, 0.4, 0.02);
            for (LivingEntity e : Util.targets(c, 2.4, p))
                if (hurt.add(e.getUniqueId())) { ab.hit(p, e, 7 * cx.dmg()); ab.slashArc(e.getLocation().add(0, 1, 0), d, RND.nextInt(180), 2.0, Fx.ICE); }
        }, () -> {
            Fx.part(dst.clone().add(0, 1, 0), Particle.END_ROD, 14, 0.5, 0.05);
            Fx.snd(dst, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 2f, 1.4f);
        });
    }

    boolean soulDrain(Player p, Abilities.Ctx cx) {
        LivingEntity tg = ab.nearestInCone(p, 14, 0.4);
        if (tg == null) {
            List<LivingEntity> near = Util.targets(p.getLocation(), 10, p);
            if (!near.isEmpty()) tg = near.get(0);
        }
        if (tg == null) { Util.bar(p, "<gray>Hedef yok (bekleme sıfırlandı)."); return false; }
        final LivingEntity t = tg;
        Fx.snd(p.getLocation(), Sound.ENTITY_VEX_CHARGE, 3f, 0.8f);
        Tasks.repeat(50, i -> {
            if (!p.isOnline() || !t.isValid() || t.getWorld() != p.getWorld() || t.getLocation().distanceSquared(p.getLocation()) > 400) return;
            Location a = p.getLocation().add(0, 1.2, 0), b = t.getLocation().add(0, 1, 0);
            if (i % 2 == 0) Fx.line(a, b, 0.7, q -> { Fx.part(q, Particle.SOUL, 1, 0.05, 0); if (RND.nextInt(3) == 0) Fx.dust(q, Fx.ICE, 1.0f); });
            if (i % 5 == 0) {
                ab.hit(p, t, 2.2 * cx.dmg());
                ab.heal(p, 1.2);
                t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 15, 1));
                Fx.snd(b, Sound.PARTICLE_SOUL_ESCAPE, 1.8f, 1.2f);
            }
        }, () -> Fx.part(t.getLocation().add(0, 1, 0), Particle.SOUL, 20, 0.6, 0.1));
        return true;
    }

    // ============================================================ BLOOD MOON: vampir
    void bloodScythe(Player p, Abilities.Ctx cx) {
        Vector d0 = p.getEyeLocation().getDirection();
        d0.setY(d0.getY() * 0.3);
        final Vector dir = d0.normalize();
        final Vector side = Util.side(dir);
        Location[] pos = {p.getEyeLocation().add(0, -0.6, 0).add(dir.clone().multiply(1.5))};
        Set<UUID> hurt = new HashSet<>();
        Fx.snd(p.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 3f, 0.5f);
        Fx.snd(p.getLocation(), Sound.ENTITY_WITHER_SHOOT, 2f, 0.8f);
        Tasks.until(16, i -> {
            Location c = pos[0];
            c.add(dir.clone().multiply(1.5));
            double r = 3.4 * cx.sc();
            Fx.arc(c, dir, side, r, -1.25, 1.25, 20, q -> Fx.dust(q, Fx.WHITE, 1.3f));
            Fx.arc(c, dir, side, r * 1.18, -1.15, 1.15, 16, q -> Fx.dust(q, Fx.RED, 1.7f));
            Fx.part(c, Particle.SWEEP_ATTACK, 1, 0, 0);
            if (i % 3 == 0) Fx.snd(c, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.8f, 0.6f + i * 0.03f);
            for (LivingEntity e : Util.targets(c, r, p))
                if (hurt.add(e.getUniqueId())) { ab.hit(p, e, 8 * cx.dmg()); ab.heal(p, 2); Util.pushAway(e, c.clone().subtract(dir.clone().multiply(2)), 1.0, 0.4); }
            return c.getBlock().getType().isSolid();
        }, () -> Fx.part(pos[0], Particle.CRIMSON_SPORE, 12, 0.6, 0.1));
    }

    void crimsonFrenzy(Player p, Abilities.Ctx cx) {
        Profile pr = pl.profile(p);
        pr.eclipseUntil = System.currentTimeMillis() + 8000;
        p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 160, 0));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 160, 1));
        Fx.snd(p.getLocation(), Sound.ENTITY_WITHER_AMBIENT, 2.5f, 0.5f);
        Location s0 = p.getLocation().clone();
        Fx.flash(s0);
        Tasks.repeat(6, k -> Fx.ring(s0.clone().add(0, 0.4, 0), (k + 1) * 0.7, 30, 0, q -> Fx.dust(q, Fx.RED, 1.6f)), null);
        for (LivingEntity e : Util.targets(s0, 4 * cx.sc(), p)) { ab.hit(p, e, 4 * cx.dmg()); Util.pushAway(e, s0, 0.9, 0.3); }
        Tasks.repeat(160, i -> {
            if (!p.isOnline()) return;
            Location l = p.getLocation();
            if (i % 2 == 0) Fx.arc(l.clone().add(0, 2.5, 0), Util.side(ab.flatDir(p)), Fx.Y, 0.8, 0.6, 2.5, 10, q -> Fx.dust(q, Fx.RED, 1.3f));
            if (i % 4 == 0) Fx.ring(l.clone().add(0, 0.1, 0), 1.8, 12, i * 0.2, q -> Fx.dust(q, Fx.DARKRED, 1.0f));
        }, () -> {
            Location c = p.getLocation().clone();
            Fx.flash(c);
            Fx.snd(c, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.8f);
            Tasks.repeat(5, k -> Fx.ring(c.clone().add(0, 0.5, 0), (k + 1) * 0.8, 30, 0, q -> Fx.dust(q, Fx.RED, 1.6f)), null);
        });
    }
}
