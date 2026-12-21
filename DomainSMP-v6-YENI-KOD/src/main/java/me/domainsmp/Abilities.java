package me.domainsmp;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.*;

public final class Abilities {
    private final DomainSMP pl;
    public static boolean inAbility = false;
    private static final Random RND = Fx.rnd();

    record Ctx(double dmg, double sc, boolean emp) {}

    public Abilities(DomainSMP pl) { this.pl = pl; }

    // ====================================================== ortak
    public void cast(Player p, int slot) {
        Profile pr = pl.profile(p);
        AbilityType t = pr.type;
        if (t == null || p.getGameMode() == GameMode.SPECTATOR) return;
        if (pl.domains.isCasting(p)) return;
        long now = System.currentTimeMillis();
        if (pr.silencedUntil > now) { Util.bar(p, "<dark_purple><bold>Susturuldun! <gray>" + String.format("%.1f", (pr.silencedUntil - now) / 1000.0) + "sn"); return; }
        boolean awakened = !t.hasDomain && pr.awakenUntil > now;
        String key = (awakened ? "W" : "A") + slot;
        long until = pr.cd.getOrDefault(key, 0L);
        boolean riftStack = t == AbilityType.RIFT && slot == 2 && !awakened;
        double cfgCd = pl.getConfig().getDouble("combat.cooldown-multiplier", 1.0);
        if (riftStack) {
            long cdMs = (long) (t.cd2 * 1000.0 * pl.domains.cdMult(p) * cfgCd);
            if (pr.riftCharges < 2 && now >= pr.riftRecharge) { pr.riftCharges++; pr.riftRecharge = pr.riftCharges < 2 ? now + cdMs : 0; }
            until = pr.riftCharges <= 0 ? pr.riftRecharge : pr.cd.getOrDefault(key, 0L);
        }
        if (until > now) {
            Util.bar(p, t.tag() + "<bold>" + (slot == 1 ? t.a1 : t.a2) + "</bold> <gray>bekleme: <white>" + String.format("%.1f", (until - now) / 1000.0) + "sn");
            return;
        }
        if (t == AbilityType.RIFT && slot == 2 && pl.domains.teleportBlocked(p)) { Util.bar(p, "<red>Düşman Domain'i ışınlanmayı kısıtlıyor!"); return; }

        boolean emp = pr.empowered;
        pr.empowered = false;
        if (t == AbilityType.EXECUTION) pr.stacks = 0;
        double dm = dmgMult(p, pr, t, now) * (emp ? 1.5 : 1.0);
        double sc = pl.domains.areaMult(p) * (emp ? 1.35 : 1.0);
        Ctx cx = new Ctx(dm, sc, emp);
        double cdSec = awakened ? (slot == 1 ? 6.0 : 11.0)
                : (slot == 1 ? t.cd1 : t.cd2) * pl.domains.cdMult(p) * pl.getConfig().getDouble("combat.cooldown-multiplier", 1.0) * (t.hasDomain ? 1.0 : 0.75);
        if (riftStack) {
            long cdMs2 = (long) (t.cd2 * 1000.0 * pl.domains.cdMult(p) * cfgCd);
            if (pr.riftCharges == 2) pr.riftRecharge = now + cdMs2;
            pr.riftTotal = cdMs2;
            pr.riftCharges--;
            pr.cd.put(key, now + 1200);
            Util.bar(p, "<light_purple>Dimensional Break <gray>kalan: <white>" + pr.riftCharges + "/2");
        } else { pr.cd.put(key, now + (long) (cdSec * 1000)); pr.cdTotal.put(key, (long) (cdSec * 1000)); }
        if (emp) {
            Fx.ring(p.getLocation().add(0, 0.2, 0), 2, 30, 0, q -> Fx.dust(q, t.color, 2f));
            Fx.snd(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1.5f, 1.4f);
        }

        Fx.castSfx(p.getLocation(), t, slot);
        if (awakened) { if (!pl.awakened.cast(p, slot, cx)) pr.cd.remove(key); }
        else switch (t) {
            case EXECUTION -> { if (slot == 1) pl.skills.bloodChain(p, cx); else pl.skills.guillotine(p, cx); }
            case RAGNAROK -> { if (slot == 1) titanSlam(p, cx); else meteorStrike(p, cx); }
            case RIFT -> { if (slot == 1) spaceCrush(p, cx); else riftBlink(p, cx); }
            case VOID -> { if (slot == 1) eventHorizon(p, cx); else silenceField(p, cx); }
            case INFERNO -> { if (slot == 1) pl.skills.dragonRush(p, cx); else pl.skills.infernoNova(p, cx); }
            case OBLIVION -> { if (slot == 1) pl.skills.cursedChains(p, cx); else pl.skills.cursedSeal(p, cx); }
            case PHANTOM -> { if (slot == 1) pl.skills.spiritDash(p, cx); else if (!pl.skills.soulDrain(p, cx)) pr.cd.remove(key); }
            case BLOOD_MOON -> { if (slot == 1) pl.skills.bloodScythe(p, cx); else pl.skills.crimsonFrenzy(p, cx); }
        }

        long prev = pr.lastUse;
        pr.lastUse = now;
        if (pr.passiveOn) {
            switch (t) {
                case RAGNAROK -> {
                    pr.stacks = (now - prev < 10000) ? pr.stacks + 1 : 1;
                    if (pr.stacks >= 3) {
                        pr.empowered = true; pr.stacks = 0;
                        p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 100, 0));
                        Util.bar(p, "<gold><bold>OVERPOWER!");
                    }
                }
                case INFERNO -> {
                    pr.auraUntil = now + 5000;
                    if (++pr.stacks >= 3) { pr.empowered = true; pr.stacks = 0; Util.bar(p, "<red><bold>HELLBORN yükseldi!"); }
                }
                case OBLIVION -> { if (++pr.stacks >= 3) { pr.empowered = true; pr.stacks = 0; Util.bar(p, "<light_purple><bold>REZONANS!"); } }
                case VOID -> pr.auraUntil = now + 3000;
                default -> {}
            }
        }
        if (t.hasDomain) pr.addUlt(pl.getConfig().getDouble("ultimate.charge-per-ability", 4.0));
    }

    private double dmgMult(Player p, Profile pr, AbilityType t, long now) {
        double m = 1.0;
        if (pr.weakenedUntil > now) m *= 0.7;
        if (pr.overdriveUntil > now) m *= 1.3;
        if (pr.eclipseUntil > now) m *= 1.2;
        if (t == AbilityType.BLOOD_MOON && pr.passiveOn) m *= 1 + lunarBonus(p);
        if (!t.hasDomain) m *= 1.15;
        return m;
    }

    double maxHp(LivingEntity e) {
        AttributeInstance a = e.getAttribute(Attribute.MAX_HEALTH);
        return a != null ? a.getValue() : 20.0;
    }

    void heal(Player p, double v) { p.setHealth(Math.min(maxHp(p), p.getHealth() + v)); }

    public double lunarBonus(Player p) {
        double low = Math.max(0, 1 - p.getHealth() / maxHp(p));
        return Math.min(0.5, low * 0.6);
    }

    public void stack(Profile pr, Player p) {
        if (pr.stacks < 5) pr.stacks++;
        if (pr.stacks >= 5 && !pr.empowered) {
            pr.empowered = true;
            Util.bar(p, "<red><bold>KILL INSTINCT hazır!");
            Fx.snd(p.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 2f, 1f);
        }
    }

    public static double dmgScale() { return DomainSMP.get().getConfig().getDouble("combat.damage-multiplier", 1.8); }

    public void hit(Player owner, LivingEntity t, double dmg) {
        dmg *= dmgScale();
        Fx.snd(t.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.8f, 0.7f + (float) RND.nextDouble() * 0.4f);
        Fx.part(t.getLocation().add(0, 1, 0), Particle.CRIT, 6, 0.3, 0.2);
        t.setNoDamageTicks(0);
        inAbility = true;
        try { t.damage(dmg, owner); } finally { inAbility = false; }
        Profile pr = pl.profile(owner);
        if (pr.type != null && pr.type.hasDomain) pr.addUlt(pl.getConfig().getDouble("ultimate.charge-per-hit", 2.5));
        if (pr.type == AbilityType.EXECUTION && pr.passiveOn) stack(pr, owner);
    }

    /** Overdrive: her yakın dövüş vuruşu ileriye ek bir kesik dalgası yollar. */
    public void overdriveWave(Player p, LivingEntity victim) {
        Vector d = p.getEyeLocation().getDirection().normalize();
        Location mid = p.getEyeLocation().add(d.clone().multiply(3.5)).add(0, -0.4, 0);
        slashArc(mid, d, RND.nextInt(180), 3.2, Fx.PURPLE);
        slashArc(mid.clone().add(d.clone().multiply(2)), d, RND.nextInt(180), 3.8, Fx.BLK);
        Fx.part(mid, Particle.ENCHANTED_HIT, 15, 1.2, 0.2);
        for (LivingEntity e : Util.targets(mid, 4.5, p)) if (e != victim) hit(p, e, 3.2);
    }

    public void healPlayer(Player p, double v) { heal(p, v); }

    // ---------------------------------------------------- yardımcılar
    LivingEntity nearestInCone(Player p, double range, double minDot) {
        Location eye = p.getEyeLocation();
        Vector look = eye.getDirection();
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (LivingEntity e : Util.targets(p.getLocation(), range, p)) {
            Vector to = e.getLocation().add(0, e.getHeight() / 2, 0).toVector().subtract(eye.toVector());
            double dist = to.length();
            if (dist < 0.5) continue;
            if (to.normalize().dot(look) < minDot) continue;
            if (dist < bd) { bd = dist; best = e; }
        }
        return best;
    }

    void moveTo(Player p, Location dest, int steps, Runnable after) {
        Location from = p.getLocation().clone();
        Tasks.repeat(steps, i -> {
            if (!p.isOnline()) return;
            double f = (i + 1) / (double) steps;
            Location l = from.clone().add(dest.toVector().subtract(from.toVector()).multiply(f));
            l.setYaw(p.getLocation().getYaw());
            l.setPitch(p.getLocation().getPitch());
            p.teleport(l);
            p.setFallDistance(0);
        }, after);
    }

    void slashArc(Location c, Vector fwd, double angDeg, double r, Color col) {
        Vector f = fwd.clone().normalize();
        Vector u = Util.side(f).rotateAroundAxis(f, Math.toRadians(angDeg));
        Fx.arc(c, u, f, r, -1.3, 1.3, 28, q -> { Fx.dust(q, col, 1.9f); Fx.dust(q, Fx.WHITE, 0.9f); });
        Fx.part(c, Particle.SWEEP_ATTACK, 1, 0, 0);
        Fx.snd(c, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.6f, 0.8f + (float) RND.nextDouble() * 0.5f);
    }

    Location safe(Location l, Location fallback) {
        Location t = l.clone();
        for (int i = 0; i < 5; i++) {
            if (t.getBlock().isPassable() && t.clone().add(0, 1, 0).getBlock().isPassable()) {
                t.setYaw(fallback.getYaw());
                t.setPitch(fallback.getPitch());
                return t;
            }
            t.add(0, 1, 0);
        }
        return fallback.clone();
    }

    Vector flatDir(Player p) {
        Vector f = p.getLocation().getDirection().setY(0);
        return f.lengthSquared() < 1e-4 ? new Vector(0, 0, 1) : f.normalize();
    }

    // ====================================================== EXECUTION
    private void bloodChain(Player p, Ctx cx) {
        LivingEntity tgt = nearestInCone(p, 16 * Math.min(1.5, cx.sc()), 0.55);
        Location st = p.getLocation().clone();
        final Vector dir = flatDir(p);
        Location dst0 = tgt != null ? tgt.getLocation().subtract(dir.clone().multiply(1.5)) : st.clone().add(dir.clone().multiply(10));
        final Location dst = safe(dst0, st);
        Fx.snd(st, Sound.ENTITY_PLAYER_ATTACK_STRONG, 2f, 0.6f);
        Fx.snd(st, Sound.ENTITY_BLAZE_SHOOT, 1.5f, 0.5f);
        float yaw = st.getYaw();
        for (int k = 0; k < 2; k++) {
            Location sp = st.clone().add(dst.toVector().subtract(st.toVector()).multiply(k / 2.0));
            Tasks.repeat(10, i -> { if (i % 2 == 0) Fx.silhouette(sp, yaw, 1.0, q -> Fx.trans(q, 1, 0, Fx.RED, Fx.BLK, 1.2f)); }, null);
        }
        Fx.line(st.clone().add(0, 1, 0), dst.clone().add(0, 1, 0), 0.4, q -> { Fx.dust(q, Fx.RED, 1.8f); Fx.part(q, Particle.CRIT, 1, 0.1, 0.02); });
        Fx.ring(st.clone().add(0, 0.1, 0), 1.6, 30, 0, q -> Fx.dust(q, Fx.RED, 1.7f));
        moveTo(p, dst, 4, () -> {
            if (tgt == null || !tgt.isValid()) {
                Location e0 = p.getLocation();
                Fx.flash(e0);
                Tasks.repeat(6, k -> Fx.ring(e0.clone().add(0, 0.3, 0), (k + 1) * 0.8 * cx.sc(), 30, 0, q -> Fx.dust(q, Fx.RED, 2f)), null);
                for (LivingEntity v : Util.targets(e0, 3.5 * cx.sc(), p)) hit(p, v, 4 * cx.dmg());
                return;
            }
            Tasks.repeat(16, i -> {
                if (!tgt.isValid() || !p.isOnline() || i % 4 != 0) return;
                int k = i / 4;
                Location c = tgt.getLocation().add(0, tgt.getHeight() / 2, 0);
                Vector f = p.getLocation().getDirection();
                slashArc(c, f, k * 47.0, 2.2, Fx.RED);
                Fx.part(c, Particle.CRIT, 25, 0.6, 0.3);
                double m = (k == 3 && tgt.getHealth() < maxHp(tgt) * 0.35) ? 1.6 : 1.0;
                hit(p, tgt, (k == 3 ? 5 : 2.6) * cx.dmg() * m);
                tgt.setVelocity(new Vector(0, 0.08, 0));
                Fx.snd(c, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.5f, 0.8f + k * 0.2f);
            }, () -> Tasks.repeat(80, i -> {
                if (i % 10 != 0 || !tgt.isValid()) return;
                hit(p, tgt, 1.0 * cx.dmg());
                Location b = tgt.getLocation().add(0, 1.6, 0);
                Fx.line(b, b.clone().add(0, -1.5, 0), 0.3, q -> Fx.dust(q, Fx.RED, 1.3f));
            }, null));
        });
    }

    private void guillotine(Player p, Ctx cx) {
        List<LivingEntity> all = Util.targets(p.getLocation(), 14 * cx.sc(), p);
        all.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())));
        final List<LivingEntity> marks = all.size() > 4 ? new ArrayList<>(all.subList(0, 4)) : all;
        final Location fixed = marks.isEmpty() ? Util.snapDown(Util.aimPoint(p, 25).add(0, 2, 0)) : null;
        Fx.snd(p.getLocation(), Sound.ENTITY_WARDEN_SONIC_CHARGE, 3f, 0.8f);
        Tasks.repeat(24, i -> {
            Location seal = p.getLocation().add(0, 0.1, 0);
            Fx.ring(seal, 3, 36, i * 0.2, q -> Fx.dust(q, Fx.RED, 1.6f));
            Fx.star(seal, Fx.X, Fx.Z, 2.5, 7, 3, -i * 0.15, 0.4, q -> Fx.dust(q, Fx.BLK, 1.3f));
            for (LivingEntity e : marks) {
                Location hd = e.getEyeLocation().add(0, 1.8, 0);
                Fx.star(hd, Fx.X, Fx.Z, 0.9, 5, 2, i * 0.4, 0.25, q -> Fx.dust(q, Fx.RED, 1.2f));
                Fx.ring(hd, 1.2, 14, -i * 0.3, q -> Fx.dust(q, Fx.WHITE, 1.0f));
                Fx.line(hd, hd.clone().add(0, 8, 0), 0.6, q -> Fx.dust(q, Fx.DARKRED, 1.0f));
                if (i % 6 == 0) Fx.snd(e.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 1.5f, 0.5f + i * 0.04f);
            }
            if (fixed != null) {
                Fx.star(fixed.clone().add(0, 0.2, 0), Fx.X, Fx.Z, 3, 6, 2, i * 0.3, 0.4, q -> Fx.dust(q, Fx.RED, 1.3f));
                Fx.ring(fixed.clone().add(0, 0.2, 0), 3.5, 30, 0, q -> Fx.dust(q, Fx.DARKRED, 1.3f));
            }
        }, () -> {
            List<Location> spots = new ArrayList<>();
            for (LivingEntity e : marks) spots.add(e.getLocation());
            if (fixed != null) spots.add(fixed);
            Fx.snd(p.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 3f, 1.2f);
            Tasks.repeat(6, k -> {
                for (Location L : spots) {
                    double top = 26 - k * 6.5;
                    Location bc = L.clone().add(0, top + 5, 0);
                    Fx.arc(bc, Fx.X, Fx.Y, 5, Math.PI + 0.35, 2 * Math.PI - 0.35, 26, q -> Fx.dust(q, Fx.WHITE, 1.4f));
                    Fx.arc(bc.clone().add(0, 0.8, 0), Fx.X, Fx.Y, 5.4, Math.PI + 0.45, 2 * Math.PI - 0.45, 20, q -> Fx.dust(q, Fx.RED, 1.8f));
                    Fx.column(bc.clone().add(0, 0.5, 0), 7, 1.0, q -> Fx.dust(q, Fx.DARKRED, 1.2f));
                    Fx.part(bc.clone().add(0, -5, 0), Particle.ELECTRIC_SPARK, 3, 0.8, 0.1);
                }
            }, () -> {
                for (Location L : spots) {
                    Fx.flash(L);
                    Fx.snd(L, Sound.ENTITY_GENERIC_EXPLODE, 2.5f, 1.1f);
                    Tasks.repeat(7, k -> Fx.ring(L.clone().add(0, 0.3, 0), (k + 1) * 0.7, 40, 0, q -> Fx.dust(q, k % 2 == 0 ? Fx.RED : Fx.WHITE, 2.2f)), null);
                    for (Vector v : new Vector[]{new Vector(1, 0, 1).normalize(), new Vector(1, 0, -1).normalize()})
                        Fx.line(L.clone().add(v.clone().multiply(-8)).add(0, 1, 0), L.clone().add(v.clone().multiply(8)).add(0, 1, 0), 0.5,
                                q -> { Fx.dust(q, Fx.RED, 2.2f); if (RND.nextInt(4) == 0) Fx.part(q, Particle.SWEEP_ATTACK, 1, 0, 0); });
                    for (LivingEntity v : Util.targets(L, 3.8, p)) {
                        hit(p, v, 10 * cx.dmg());
                        heal(p, 10 * cx.dmg() * 0.2);
                        v.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 25, 6));
                    }
                }
            });
        });
    }

    // ====================================================== RAGNAROK
    private void titanSlam(Player p, Ctx cx) {
        pl.profile(p).noFallUntil = System.currentTimeMillis() + 7000;
        boolean[] slammed = {false};
        Fx.snd(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 2f, 0.5f);
        Tasks.repeat(48, i -> {
            if (!p.isOnline() || slammed[0]) return;
            Location l = p.getLocation();
            if (i < 15) {
                double r = 4.5 * (1 - i / 15.0) + 0.5;
                Fx.ring(l.clone().add(0, 0.3 + i * 0.08, 0), r, 20, i * 0.5, q -> Fx.dust(q, Fx.GOLD, 1.6f));
                Fx.ring(l.clone().add(0, 0.1 + i * 0.12, 0), r * 0.7, 14, -i * 0.5, q -> Fx.dust(q, Fx.BLK, 1.6f));
                Fx.part(l.clone().add(0, 1, 0), Particle.END_ROD, 2, 0.8, 0.02);
                Fx.p(l.getWorld(), Particle.BLOCK, l.clone().add(0, 0.2, 0), 4, r * 0.4, 0.1, r * 0.4, 0.05, Material.GILDED_BLACKSTONE.createBlockData());
            } else if (i == 15) {
                p.setVelocity(new Vector(0, 1.1, 0));
                Fx.snd(l, Sound.ENTITY_WARDEN_SONIC_CHARGE, 2f, 0.6f);
            } else if (i == 24) {
                p.setVelocity(new Vector(0, -2.4, 0));
            } else if (i < 24) {
                Fx.trans(l, 6, 0.4, Fx.GOLD, Fx.BLK, 1.5f);
            }
            if (i >= 26 && p.isOnGround()) { slammed[0] = true; slam(p, cx); }
        }, () -> { if (!slammed[0] && p.isOnline()) { slammed[0] = true; slam(p, cx); } });
    }

    private void slam(Player p, Ctx cx) {
        Location c = p.getLocation().clone();
        World w = c.getWorld();
        double R = 9 * cx.sc();
        p.setFallDistance(0);
        Fx.snd(c, Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.6f);
        Fx.snd(c, Sound.ENTITY_WARDEN_SONIC_BOOM, 2f, 0.7f);
        Fx.flash(c);
        List<Location> pts = new ArrayList<>(), ends = new ArrayList<>();
        int n = 10;
        for (int k = 0; k < n; k++) {
            double ang = k * 2 * Math.PI / n + RND.nextDouble() * 0.4, x = 0, z = 0;
            Location last = c;
            for (double s = 0.6; s < R; s += 0.5) {
                ang += (RND.nextDouble() - 0.5) * 0.5;
                x += Math.cos(ang) * 0.5; z += Math.sin(ang) * 0.5;
                Location lp = c.clone().add(x, 0, z);
                lp.setY(Util.groundAt(w, lp.getX(), lp.getZ(), c.getY()) + 0.05);
                pts.add(lp);
                last = lp;
            }
            ends.add(last);
        }
        Tasks.repeat(10, j -> {
            double lim = R * (j + 1) / 10.0;
            for (Location lp : pts) {
                double dd = Math.hypot(lp.getX() - c.getX(), lp.getZ() - c.getZ());
                if (dd <= lim && dd > lim - R / 10.0) {
                    Fx.dust(lp, Fx.GOLD, 1.8f);
                    Fx.dust(lp.clone().add(0, 0.3, 0), Fx.BLK, 1.3f);
                    if (RND.nextInt(8) == 0) Fx.part(lp.clone().add(0, 0.4, 0), Particle.ELECTRIC_SPARK, 2, 0.3, 0.1);
                }
            }
            Fx.ring(c.clone().add(0, 0.2, 0), lim, 48, 0, q -> Fx.dust(q, Fx.GOLD, 2f));
            if (j % 3 == 0) Fx.part(c.clone().add(0, 0.5, 0), Particle.EXPLOSION, 3, lim * 0.5, 0);
        }, null);
        Tasks.repeat(80, j -> { if (j % 4 == 0) for (int q = 0; q < pts.size(); q += 2) Fx.dust(pts.get(q), Fx.GOLD, 1.2f); }, null);
        Tasks.later(8, () -> Tasks.repeat(12, h -> {
            for (Location e : ends) Fx.column(e, (h + 1) * 0.7 * cx.sc(), 0.4, q -> {
                Fx.dust(q, Fx.BLK, 1.9f);
                if (RND.nextInt(3) == 0) Fx.dust(q, Fx.GOLD, 1.4f);
            });
        }, null));
        for (LivingEntity e : Util.targets(c, R, p)) { hit(p, e, 11 * cx.dmg()); Util.pushAway(e, c, 1.1, 0.9); }
        for (int wv = 1; wv <= 2; wv++) {
            final int ww = wv;
            Tasks.later(10 * ww, () -> {
                double rr = R * (1 + 0.35 * ww);
                Fx.snd(c, Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.5f + 0.1f * ww);
                Tasks.repeat(8, j -> Fx.ring(c.clone().add(0, 0.3, 0), (j + 1) * rr / 8.0, 60, 0, q -> Fx.dust(q, Fx.GOLD, 2.2f)), null);
                for (LivingEntity e : Util.targets(c, rr, p)) { hit(p, e, 5 * cx.dmg()); Util.pushAway(e, c, 0.9, 0.8); }
            });
        }
        for (int g = 0; g < 8; g++) {
            double ang = RND.nextDouble() * 6.283, rr = 3 + RND.nextDouble() * R;
            Location gz = c.clone().add(Math.cos(ang) * rr, 0, Math.sin(ang) * rr);
            gz.setY(Util.groundAt(w, gz.getX(), gz.getZ(), c.getY()));
            Tasks.later(8 + g * 2, () -> {
                Fx.column(gz, 7, 0.4, q -> { Fx.dust(q, Fx.GOLD, 2f); Fx.dust(q, Fx.BLK, 1.5f); });
                Fx.p(w, Particle.BLOCK, gz.clone().add(0, 1, 0), 40, 1, 1, 1, 0.3, Material.STONE.createBlockData());
                Fx.snd(gz, Sound.BLOCK_STONE_BREAK, 2f, 0.6f);
                for (LivingEntity e : Util.targets(gz, 2.5, p)) { hit(p, e, 3 * cx.dmg()); e.setVelocity(new Vector(0, 1.2, 0)); }
            });
        }
    }

    private void meteorStrike(Player p, Ctx cx) {
        Location tg = Util.snapDown(Util.aimPoint(p, 45).add(0, 2, 0));
        final Vector off = flatDir(p);
        final Location start = tg.clone().subtract(off.clone().multiply(30)).add(0, 60, 0);
        final Vector full = tg.toVector().subtract(start.toVector());
        final Vector dirn = full.clone().normalize();
        double R = 7 * cx.sc();
        Fx.snd(tg, Sound.ENTITY_GHAST_SHOOT, 5f, 0.4f);
        Tasks.repeat(30, i -> {
            double f = (i + 1) / 30.0;
            Location pos = start.clone().add(full.clone().multiply(f));
            Fx.sphere(pos, 3.2 * cx.sc(), 50, i * 0.3, q -> Fx.dust(q, Fx.BLK, 3.5f));
            Fx.sphere(pos, 3.9 * cx.sc(), 30, -i * 0.3, q -> Fx.dust(q, Fx.ORANGE, 2.6f));
            Fx.line(pos, pos.clone().subtract(dirn.clone().multiply(18)), 0.7, q -> { Fx.part(q, Particle.FLAME, 2, 0.5, 0.02); Fx.part(q, Particle.LARGE_SMOKE, 1, 0.4, 0.01); });
            Fx.part(pos, Particle.LAVA, 4, 2, 0);
            Fx.ring(tg.clone().add(0, 0.1, 0), R * f, 60, i * 0.1, q -> Fx.dust(q, Fx.RED, 1.6f));
            Fx.star(tg.clone().add(0, 0.2, 0), Fx.X, Fx.Z, R * 0.7, 6, 2, i * 0.15, 0.5, q -> Fx.dust(q, Fx.GOLD, 1.3f));
            if (i == 18) Fx.snd(tg, Sound.ENTITY_WARDEN_SONIC_CHARGE, 5f, 0.5f);
        }, () -> {
            Fx.flash(tg);
            Fx.snd(tg, Sound.ENTITY_GENERIC_EXPLODE, 5f, 0.5f);
            Fx.snd(tg, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 5f, 0.6f);
            Fx.part(tg, Particle.EXPLOSION_EMITTER, 4, 2.5, 0);
            Fx.p(tg.getWorld(), Particle.BLOCK, tg.clone().add(0, 1, 0), 150, 3, 1.5, 3, 0.4, Material.BLACKSTONE.createBlockData());
            Fx.part(tg, Particle.FLAME, 120, 4, 0.2);
            Fx.part(tg, Particle.LARGE_SMOKE, 80, 4, 0.1);
            Tasks.repeat(12, k -> {
                Fx.ring(tg.clone().add(0, 0.4, 0), (k + 1) * (R * 1.6) / 12.0, 80, 0, q -> Fx.dust(q, k % 2 == 0 ? Fx.ORANGE : Fx.BLK, 2.6f));
                Fx.sphere(tg.clone().add(0, 2, 0), (k + 1) * R / 12.0, 60, 0, q -> Fx.dust(q, Fx.GOLD, 2.4f));
            }, null);
            for (LivingEntity e : Util.targets(tg, R, p)) {
                hit(p, e, 14 * cx.dmg());
                e.setFireTicks(80);
                Util.pushAway(e, tg, 1.2, 1.1);
            }
            for (int k = 0; k < 6; k++) {
                double a = k * Math.PI / 3, rr = R * 0.7;
                Location fp = tg.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr);
                Tasks.repeat(60, i -> {
                    Fx.column(fp, 2.5 + Math.sin(i * 0.3), 0.4, q -> { Fx.part(q, Particle.FLAME, 1, 0.2, 0.01); Fx.dust(q, Fx.ORANGE, 1.3f); });
                    if (i % 20 == 0) for (LivingEntity e : Util.targets(fp, 2, p)) { e.setFireTicks(40); hit(p, e, 1.5 * cx.dmg()); }
                }, null);
            }
            for (int k = 0; k < 4; k++) {
                double a = RND.nextDouble() * 6.283, rr = 5 + RND.nextDouble() * 6;
                Location mp = Util.snapDown(tg.clone().add(Math.cos(a) * rr, 2, Math.sin(a) * rr));
                Tasks.later(6 + k * 3, () -> {
                    Location top = mp.clone().add(0, 30, 0);
                    Tasks.repeat(8, i -> {
                        Location pos = top.clone().add(0, -30 * (i + 1) / 8.0, 0);
                        Fx.sphere(pos, 1.0, 14, i, q -> Fx.dust(q, Fx.ORANGE, 2.2f));
                        Fx.line(pos, pos.clone().add(0, 6, 0), 0.8, q -> Fx.part(q, Particle.FLAME, 1, 0.2, 0.01));
                    }, () -> {
                        Fx.part(mp, Particle.EXPLOSION_EMITTER, 1, 0.5, 0);
                        Fx.snd(mp, Sound.ENTITY_GENERIC_EXPLODE, 3f, 1.1f);
                        Tasks.repeat(5, j -> Fx.ring(mp.clone().add(0, 0.3, 0), (j + 1) * 0.7, 30, 0, q -> Fx.dust(q, Fx.ORANGE, 2f)), null);
                        for (LivingEntity e : Util.targets(mp, 3.2, p)) { hit(p, e, 5 * cx.dmg()); Util.pushAway(e, mp, 0.8, 0.6); }
                    });
                });
            }
        });
    }

    // ====================================================== RIFT
    private void slashWave(Player p, Location T, Ctx cx, int w) {
        Vector dv = Util.rv();
        double len = 9 * cx.sc();
        Vector perp = Util.side(dv);
        Fx.flash(T);
        Fx.snd(T, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 3f, 0.6f + w * 0.15f);
        for (int k = -1; k <= 1; k++) {
            Vector o = perp.clone().multiply(k * 0.35);
            Location a = T.clone().add(dv.clone().multiply(-len)).add(o);
            Location b = T.clone().add(dv.clone().multiply(len)).add(o);
            final int kk = k;
            Fx.line(a, b, 0.4, q -> {
                if (kk == 0) { Fx.part(q, Particle.END_ROD, 1, 0.02, 0); Fx.dust(q, Fx.WHITE, 1.6f); }
                else Fx.dust(q, Fx.PURPLE, 1.6f);
                if (RND.nextInt(6) == 0) Fx.part(q, Particle.ELECTRIC_SPARK, 2, 0.2, 0.1);
            });
        }
        Fx.ringV(T, dv, perp, 2.5, 30, 0, q -> Fx.dust(q, Fx.VIOLET, 2f));
        for (LivingEntity e : Util.targets(T, 5 * cx.sc(), p)) hit(p, e, 3.5 * cx.dmg());
    }

    private void spaceCrush(Player p, Ctx cx) {
        Location eye = p.getEyeLocation();
        Vector d = eye.getDirection().normalize();
        RayTraceResult rr = p.getWorld().rayTrace(eye, d, 30, FluidCollisionMode.NEVER, true, 0.6,
                en -> en instanceof LivingEntity && en != p && !(en instanceof ArmorStand));
        Location tg0;
        if (rr != null && rr.getHitEntity() != null) tg0 = rr.getHitEntity().getLocation().add(0, rr.getHitEntity().getHeight() / 2, 0);
        else if (rr != null && rr.getHitPosition() != null) tg0 = rr.getHitPosition().toLocation(p.getWorld());
        else tg0 = eye.clone().add(d.clone().multiply(18));
        final Location T = tg0;
        Fx.snd(eye, Sound.ENTITY_ILLUSIONER_CAST_SPELL, 2f, 0.6f);
        Tasks.repeat(22, i -> {
            if (!p.isOnline()) return;
            Location hand = p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(1.6)).add(0, -0.3, 0);
            double r = i < 14 ? 0.55 : 0.55 * (1 - (i - 14) / 8.0) + 0.05;
            Fx.sphere(hand, r, 24, i * 0.4, q -> Fx.dust(q, Fx.BLK, 1.6f));
            Fx.ringTilt(hand, r + 0.5, 16, i * 0.5, 0.3, 0, q -> Fx.dust(q, Fx.PURPLE, 1.2f));
            Fx.ringTilt(hand, r + 0.8, 20, -i * 0.4, -0.5, 0.3, q -> Fx.dust(q, Fx.WHITE, 1.0f));
            Fx.part(hand, Particle.PORTAL, 4, 0.5, 0.5);
            Fx.ring(T, 1.2 + Math.sin(i * 0.4) * 0.6, 20, i * 0.3, q -> Fx.part(q, Particle.REVERSE_PORTAL, 1, 0.05, 0.02));
            Fx.sphere(T, 1.8 * (1 - i / 22.0) + 0.3, 20, i * 0.2, q -> Fx.part(q, Particle.REVERSE_PORTAL, 1, 0, 0));
            Fx.line(hand, T, 0.8, q -> Fx.dust(q, Fx.VIOLET, 0.9f));
        }, () -> {
            Fx.flash(T);
            Fx.snd(T, Sound.ENTITY_GENERIC_EXPLODE, 2f, 1.5f);
            Fx.part(T, Particle.DRAGON_BREATH, 60, 1.4, 0.04);
            List<LivingEntity> vs = Util.targets(T, 7 * cx.sc(), p);
            for (LivingEntity e : vs) e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 6));
            Tasks.repeat(54, k -> {
                Fx.sphere(T, 1.4 + Math.sin(k * 0.4) * 0.4, 30, k * 0.3, q -> Fx.dust(q, Fx.BLK, 2.2f));
                Fx.ringTilt(T, 3, 40, k * 0.3, 0.6, 0.2, q -> Fx.dust(q, Fx.PURPLE, 1.6f));
                for (LivingEntity e : vs) {
                    if (!e.isValid()) continue;
                    Vector pull = T.toVector().subtract(e.getLocation().add(0, 1, 0).toVector());
                    if (pull.lengthSquared() > 0.5) e.setVelocity(pull.multiply(0.12));
                }
            }, null);
            for (int w = 0; w < 4; w++) { final int wv = w; Tasks.later(8 + wv * 9, () -> slashWave(p, T, cx, wv)); }
            Tasks.later(50, () -> {
                Fx.flash(T);
                Fx.snd(T, Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.8f);
                Tasks.repeat(8, k -> Fx.sphere(T, (k + 1) * 0.9, 50, 0, q -> Fx.dust(q, Fx.WHITE, 2.4f)), null);
                for (LivingEntity e : Util.targets(T, 6 * cx.sc(), p)) { hit(p, e, 6 * cx.dmg()); Util.pushAway(e, T, 1.2, 0.8); }
            });
        });
    }

    private void riftBlink(Player p, Ctx cx) {
        LivingEntity tgt = nearestInCone(p, 26 * cx.sc(), 0.8);
        Location st = p.getLocation().clone();
        Location dest;
        if (tgt != null) {
            Vector tf = tgt.getLocation().getDirection().setY(0);
            if (tf.lengthSquared() < 1e-4) tf = new Vector(0, 0, 1);
            dest = tgt.getLocation().subtract(tf.normalize().multiply(1.6));
        } else {
            Location eye = p.getEyeLocation();
            Vector d = eye.getDirection().normalize();
            double dist = 18 * cx.sc();
            RayTraceResult rr = p.getWorld().rayTraceBlocks(eye, d, dist, FluidCollisionMode.NEVER, true);
            dest = (rr != null && rr.getHitPosition() != null)
                    ? rr.getHitPosition().toLocation(p.getWorld()).subtract(d.clone().multiply(0.9)).subtract(0, 1.62, 0)
                    : eye.clone().add(d.clone().multiply(dist)).subtract(0, 1.62, 0);
        }
        final Location dst = safe(dest, st);
        final Vector flat = flatDir(p);
        final Location door = st.clone().add(flat.clone().multiply(1.8)).add(0, 1.7, 0);
        final Vector u = Util.side(flat);
        Fx.snd(door, Sound.BLOCK_END_PORTAL_SPAWN, 1.5f, 1.6f);
        Tasks.repeat(12, i -> {
            double hwMax = 1.5 * Math.min(1.0, (i + 1) / 8.0);
            for (double y = -1.9; y <= 1.9; y += 0.25) {
                double hw = hwMax * Math.sqrt(Math.max(0, 1 - (y * y) / (1.9 * 1.9)));
                for (int sg = -1; sg <= 1; sg += 2) {
                    Location e = door.clone().add(u.clone().multiply(hw * sg)).add(0, y, 0);
                    Fx.dust(e, i % 2 == 0 ? Fx.PURPLE : Fx.WHITE, 1.3f);
                    Fx.part(e, Particle.END_ROD, 1, 0.02, 0);
                }
                if (hw > 0.2) {
                    Location in = door.clone().add(u.clone().multiply((RND.nextDouble() - 0.5) * 2 * hw)).add(0, y, 0);
                    Fx.part(in, Particle.PORTAL, 3, 0.1, 0.3);
                    Fx.dust(in, Fx.BLK, 1.4f);
                }
            }
        }, () -> {
            if (!p.isOnline()) return;
            p.teleport(dst);
            p.setFallDistance(0);
            Fx.snd(dst, Sound.ENTITY_ENDERMAN_TELEPORT, 2f, 0.5f);
            Fx.flash(dst);
            Fx.part(dst.clone().add(0, 1, 0), Particle.PORTAL, 100, 0.8, 0.8);
            Tasks.repeat(6, k -> Fx.ring(dst.clone().add(0, 0.2, 0), (k + 1) * 0.6, 30, 0, q -> Fx.dust(q, Fx.PURPLE, 1.8f)), null);
            if (pl.profile(p).passiveOn) p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 1));
            if (tgt != null && tgt.isValid()) {
                hit(p, tgt, 7 * cx.dmg());
                Vector f = tgt.getLocation().toVector().subtract(p.getLocation().toVector());
                if (f.lengthSquared() < 1e-4) f = new Vector(0, 0, 1);
                final Vector face = f.normalize();
                Tasks.repeat(9, k -> {
                    if (k % 3 != 0 || !tgt.isValid()) return;
                    Location c = tgt.getLocation().add(0, tgt.getHeight() / 2, 0);
                    slashArc(c, face, k * 40.0, 2.2, Fx.PURPLE);
                    slashArc(c, face, k * 40.0 + 30, 1.7, Fx.WHITE);
                    hit(p, tgt, 2.5 * cx.dmg());
                    Fx.part(c, Particle.END_ROD, 20, 0.6, 0.2);
                }, null);
            } else {
                for (LivingEntity e : Util.targets(dst, 4 * cx.sc(), p)) { hit(p, e, 4 * cx.dmg()); Util.pushAway(e, dst, 0.9, 0.4); }
            }
            Tasks.repeat(30, k -> {
                Fx.sphere(st.clone().add(0, 1, 0), 3.0 * (1 - k / 30.0) + 0.3, 30, k * 0.3, q -> Fx.dust(q, Fx.VIOLET, 2f));
                Fx.part(st.clone().add(0, 1, 0), Particle.REVERSE_PORTAL, 6, 2, 0.05);
            }, () -> {
                Fx.flash(st);
                Fx.snd(st, Sound.ENTITY_GENERIC_EXPLODE, 2f, 1.4f);
                Fx.part(st.clone().add(0, 1, 0), Particle.DRAGON_BREATH, 40, 1.2, 0.04);
                for (LivingEntity e : Util.targets(st, 6 * cx.sc(), p)) {
                    Vector pull = st.toVector().subtract(e.getLocation().toVector());
                    if (pull.lengthSquared() > 0.01) e.setVelocity(pull.normalize().multiply(0.8));
                    hit(p, e, 4 * cx.dmg());
                }
            });
        });
    }

    // ====================================================== VOID
    private void eventHorizon(Player p, Ctx cx) {
        final Vector dir = flatDir(p);
        Location[] c = {p.getEyeLocation().add(dir.clone().multiply(3.5)).add(0, -0.3, 0)};
        Fx.snd(c[0], Sound.ENTITY_WARDEN_SONIC_CHARGE, 2f, 0.5f);
        Tasks.repeat(60, i -> {
            c[0].add(dir.clone().multiply(0.12));
            Location cc = c[0];
            double r = 1.0 + 2.2 * cx.sc() * Math.min(1, i / 30.0);
            Fx.sphere(cc, r, 60, i * 0.1, q -> Fx.dust(q, Fx.BLK, 3f));
            Fx.ringTilt(cc, r * 2.0, 70, i * 0.25, 0.35, 0.1, q -> Fx.dust(q, Fx.GOLD, 2f));
            Fx.ringTilt(cc, r * 2.4, 90, -i * 0.3, 0.35, 0.1, q -> Fx.dust(q, Fx.PURPLE, 2.2f));
            for (int k = 0; k < 6; k++) {
                double a = i * 0.4 + k * 1.05, rr = r * 3 - ((i * 0.3 + k) % (r * 2.2));
                Fx.dust(cc.clone().add(Math.cos(a) * rr, Math.sin(a * 0.7) * 0.8, Math.sin(a) * rr), Fx.VIOLET, 1.5f);
            }
            Fx.part(cc, Particle.REVERSE_PORTAL, 12, r * 2, 0.1);
            Fx.part(cc, Particle.SCULK_SOUL, 2, r, 0.02);
            for (LivingEntity e : Util.targets(cc, 11 * cx.sc(), p)) {
                Vector pull = cc.toVector().subtract(e.getLocation().add(0, 1, 0).toVector());
                double dist = pull.length();
                if (dist < 0.5) continue;
                Vector nv = e.getVelocity().add(pull.normalize().multiply(0.13));
                if (nv.length() > 1.2) nv.normalize().multiply(1.2);
                e.setVelocity(nv);
                if (i % 8 == 0 && dist < r + 1.5) hit(p, e, 1.8 * cx.dmg());
            }
        }, () -> {
            final Location cc = c[0].clone();
            Tasks.repeat(6, k -> Fx.sphere(cc, 3.2 * (1 - k / 6.0) + 0.3, 50, k, q -> Fx.dust(q, Fx.BLK, 3f)), () -> {
                Fx.flash(cc);
                Fx.snd(cc, Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.6f);
                double BR = 8 * cx.sc();
                Tasks.repeat(10, k -> {
                    Fx.sphere(cc, (k + 1) * BR / 10.0, 60, 0, q -> Fx.dust(q, Fx.PURPLE, 2.4f));
                    Fx.part(cc, Particle.DRAGON_BREATH, 6, (k + 1) * BR / 16.0, 0.02);
                }, null);
                for (LivingEntity e : Util.targets(cc, BR, p)) { hit(p, e, 9 * cx.dmg()); Util.pushAway(e, cc, 1.0, 0.5); }
            });
        });
    }

    private void silenceField(Player p, Ctx cx) {
        Location tg = Util.snapDown(Util.aimPoint(p, 18).add(0, 2, 0)).add(0, 0.15, 0);
        double R = 7 * cx.sc();
        Fx.snd(tg, Sound.ENTITY_WARDEN_SONIC_CHARGE, 2f, 0.7f);
        Tasks.repeat(70, i -> {
            Fx.ring(tg, R, 60, 0, q -> Fx.dust(q, Fx.BLK, 1.9f));
            Fx.ring(tg, R * 0.8, 40, i * 0.1, q -> Fx.dust(q, Fx.PURPLE, 1.3f));
            Fx.star(tg, Fx.X, Fx.Z, R * 0.65, 6, 2, -i * 0.07, 0.4, q -> Fx.dust(q, Fx.VIOLET, 1.2f));
            Fx.ring(tg.clone().add(0, 0.05, 0), Math.min(1.8, i * 0.06), 16, 0, q -> Fx.dust(q, Fx.BLK, 2.4f));
            for (int k = 0; k < 6; k++) {
                double rr = R - ((i * 0.35 + k * R / 6.0) % R), a = k * 1.047 + i * 0.2;
                Fx.dust(tg.clone().add(Math.cos(a) * rr, 0.1, Math.sin(a) * rr), Fx.VIOLET, 1.2f);
            }
            if (i % 3 == 0) {
                for (int k = 0; k < 4; k++) {
                    double a = RND.nextDouble() * 6.283, rr = Math.sqrt(RND.nextDouble()) * R;
                    Location tp = tg.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr);
                    Fx.column(tp, 1.5 + 2.5 * RND.nextDouble(), 0.35, q -> {
                        Fx.dust(q, Fx.BLK, 1.6f);
                        if (RND.nextInt(3) == 0) Fx.part(q, Particle.SCULK_SOUL, 1, 0.05, 0.02);
                    });
                }
            }
            if (i % 5 == 0) for (LivingEntity e : Util.targets(tg, R, p)) strip(e);
        }, () -> {
            Fx.snd(tg, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.8f);
            Tasks.repeat(8, k -> Fx.ring(tg, (k + 1) * R / 8.0, 60, 0, q -> Fx.dust(q, Fx.BLK, 2.2f)), null);
            for (LivingEntity e : Util.targets(tg, R, p)) { strip(e); hit(p, e, 3 * cx.dmg()); }
        });
    }

    private void strip(LivingEntity e) {
        for (PotionEffect pe : new ArrayList<>(e.getActivePotionEffects()))
            if (Util.BENEFICIAL.contains(pe.getType())) e.removePotionEffect(pe.getType());
        e.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 80, 0));
        e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 30, 0));
        if (e instanceof Player pp) {
            Profile pr = pl.profile(pp);
            pr.weakenedUntil = System.currentTimeMillis() + 5000;
            pr.silencedUntil = System.currentTimeMillis() + 4000;
            pr.empowered = false;
            pr.stacks = 0;
        }
    }

    // ====================================================== INFERNO
    private void infernoBeam(Player p, Ctx cx) {
        Fx.snd(p.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 2f, 0.4f);
        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 45, 3));
        Tasks.repeat(44, i -> {
            if (!p.isOnline()) return;
            Location eye = p.getEyeLocation();
            Vector d = eye.getDirection().normalize();
            Location hand = eye.clone().add(d.clone().multiply(1.2)).add(0, -0.3, 0);
            if (i < 8) {
                double r = 0.2 + i * 0.07;
                Fx.sphere(hand, r, 24, i * 0.3, q -> Fx.dust(q, Fx.BLK, 1.8f));
                Fx.ringTilt(hand, r + 0.4, 16, i * 0.5, 0.6, 0.2, q -> Fx.dust(q, Fx.RED, 1.3f));
                Fx.part(hand, Particle.SOUL_FIRE_FLAME, 3, 0.2, 0.02);
                return;
            }
            double len = 22 * Math.min(1.3, cx.sc());
            RayTraceResult rr = p.getWorld().rayTraceBlocks(eye, d, len, FluidCollisionMode.NEVER, true);
            double L = rr != null && rr.getHitPosition() != null ? rr.getHitPosition().distance(eye.toVector()) : len;
            Location tip = eye.clone().add(d.clone().multiply(L));
            Fx.line(hand, tip, 0.5, q -> { Fx.dust(q, Fx.BLK, 2.6f); Fx.dust(q, Fx.RED, 1.8f); });
            Fx.helix(hand, d, L, 0.9, L / 3, i * 0.6, (int) (L * 4), q -> Fx.part(q, Particle.FLAME, 1, 0.03, 0.01));
            Fx.helix(hand, d, L, 1.4, L / 4, -i * 0.5, (int) (L * 3), q -> Fx.dust(q, Fx.ORANGE, 1.6f));
            Fx.helix(hand, d, L, 1.0, L / 5, i * 0.3, (int) (L * 2), q -> Fx.part(q, Particle.SOUL_FIRE_FLAME, 1, 0.03, 0.01));
            Fx.sphere(tip, 1.4, 20, i, q -> Fx.dust(q, Fx.RED, 2.4f));
            Fx.part(tip, Particle.EXPLOSION, 1, 0.3, 0);
            Fx.part(tip, Particle.LAVA, 2, 0.6, 0);
            if (i % 6 == 0) Fx.snd(tip, Sound.ENTITY_BLAZE_SHOOT, 1.5f, 0.5f);
            if (i % 4 == 0) {
                for (double s = 0; s <= L; s += 3) {
                    Location sp = eye.clone().add(d.clone().multiply(s));
                    for (LivingEntity e : Util.targets(sp, 2.2, p)) { hit(p, e, 2.4 * cx.dmg()); e.setFireTicks(60); }
                }
            }
        }, () -> {
            Location b = p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(2));
            Fx.part(b, Particle.LARGE_SMOKE, 30, 1, 0.05);
            Fx.part(b, Particle.FLAME, 30, 1, 0.1);
        });
    }

    private final Set<UUID> flying = new HashSet<>();
    private final Map<UUID, Boolean> prevAllow = new HashMap<>();

    public void restoreFlight(Player p) {
        UUID id = p.getUniqueId();
        if (!flying.remove(id)) return;
        boolean prev = prevAllow.getOrDefault(id, false);
        if (p.getGameMode() != GameMode.CREATIVE && p.getGameMode() != GameMode.SPECTATOR) p.setFlying(false);
        p.setAllowFlight(prev || p.getGameMode() == GameMode.CREATIVE);
        p.setFlySpeed(0.1f);
    }

    public void restoreAllFlight() {
        for (UUID id : new ArrayList<>(flying)) { Player p = Bukkit.getPlayer(id); if (p != null) restoreFlight(p); }
    }

    private void wings(Player p, int t) {
        Location base = p.getLocation().add(0, 1.3, 0);
        Vector back = flatDir(p).multiply(-1);
        Vector side = Util.side(back);
        double flap = Math.sin(t * 0.3) * 0.45;
        for (int sg = -1; sg <= 1; sg += 2) {
            for (int f = 0; f < 5; f++) {
                double ang = 0.3 + f * 0.28 + flap, len = 4.2 - f * 0.45;
                for (double s = 0.6; s <= len; s += 0.7) {
                    Location pt = base.clone().add(side.clone().multiply(sg * Math.cos(ang) * s)).add(0, Math.sin(ang) * s * 0.9, 0).add(back.clone().multiply(0.3 + s * 0.12));
                    Fx.dust(pt, f % 2 == 0 ? Fx.ORANGE : Fx.RED, 1.1f);
                    if (s > len - 0.8) Fx.part(pt, Particle.FLAME, 1, 0.04, 0.01);
                }
            }
        }
    }

    /** Phoenix Ascension: gerçek uçuş, alev kanatları, tüy yağmuru, Shift ile (ya da süre dolunca) dalış bombası. */
    private void phoenix(Player p, Ctx cx) {
        UUID id = p.getUniqueId();
        Location t0 = p.getLocation().clone();
        pl.profile(p).noFallUntil = System.currentTimeMillis() + 14000;
        prevAllow.put(id, p.getAllowFlight());
        flying.add(id);
        Fx.snd(t0, Sound.ENTITY_BLAZE_SHOOT, 3f, 0.4f);
        Fx.snd(t0, Sound.ITEM_FIRECHARGE_USE, 3f, 0.6f);
        Fx.impactSfx(t0, 0.8f);
        Fx.flash(t0);
        Tasks.repeat(6, k -> Fx.ring(t0.clone().add(0, 0.3, 0), (k + 1) * 0.9, 30, 0, q -> Fx.dust(q, Fx.ORANGE, 1.6f)), null);
        Fx.column(t0, 10, 0.7, q -> Fx.part(q, Particle.FLAME, 1, 0.3, 0.02));
        for (LivingEntity e : Util.targets(t0, 5 * cx.sc(), p)) { hit(p, e, 5 * cx.dmg()); e.setFireTicks(60); Util.pushAway(e, t0, 1.0, 0.6); }
        p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 200, 0));
        p.setAllowFlight(true);
        p.setVelocity(new Vector(0, 1.0, 0));
        boolean[] diving = {false}, landed = {false};
        int[] dt = {0};
        Vector[] dv = {new Vector(0, -2, 0)};
        Tasks.repeat(130, i -> {
            if (!p.isOnline() || landed[0]) return;
            Location l = p.getLocation();
            if (!diving[0]) {
                if (i == 5) { p.setFlying(true); p.setFlySpeed(0.13f); }
                wings(p, i);
                Fx.part(l.clone().add(0, 0.5, 0), Particle.FLAME, 2, 0.4, 0.02);
                Fx.part(l.clone().add(0, 0.5, 0), Particle.LAVA, 1, 0.3, 0);
                if (i % 10 == 0) Fx.snd(l, Sound.ENTITY_ENDER_DRAGON_FLAP, 2.5f, 1.1f);
                if (i > 8 && i % 7 == 0) {
                    List<LivingEntity> es = Util.targets(l, 26, p);
                    if (!es.isEmpty()) {
                        LivingEntity e = es.get(RND.nextInt(es.size()));
                        Location tl = e.getLocation();
                        Fx.line(l.clone().add(0, 1.5, 0), tl.clone().add(0, 1, 0), 0.6, q -> { Fx.part(q, Particle.FLAME, 1, 0.1, 0.01); Fx.dust(q, Fx.ORANGE, 1.4f); });
                        Fx.part(tl, Particle.EXPLOSION_EMITTER, 1, 0.3, 0);
                        Fx.snd(tl, Sound.ENTITY_GENERIC_EXPLODE, 2f, 1.5f);
                        hit(p, e, 4 * cx.dmg());
                        e.setFireTicks(60);
                    }
                }
                if ((i > 20 && p.isSneaking()) || i >= 85) {
                    diving[0] = true;
                    restoreFlight(p);
                    Vector v = Util.aimPoint(p, 50).toVector().subtract(l.toVector());
                    if (v.lengthSquared() < 4) v = new Vector(0, -1, 0);
                    dv[0] = v.normalize().multiply(2.1);
                    Fx.snd(l, Sound.ENTITY_GHAST_SHOOT, 3f, 0.5f);
                    Fx.snd(l, Sound.ENTITY_ENDER_DRAGON_GROWL, 3f, 1.4f);
                }
            } else {
                dt[0]++;
                p.setVelocity(dv[0]);
                Fx.trans(l.clone().add(0, 1, 0), 8, 0.4, Fx.ORANGE, Fx.RED, 1.6f);
                Fx.part(l.clone().add(0, 1, 0), Particle.FLAME, 6, 0.4, 0.05);
                if (dt[0] > 3 && (p.isOnGround() || dt[0] > 40)) { landed[0] = true; phoenixLand(p, cx); }
            }
        }, () -> { restoreFlight(p); if (!landed[0] && p.isOnline()) { landed[0] = true; phoenixLand(p, cx); } });
    }

    private void phoenixLand(Player p, Ctx cx) {
        Location c = p.getLocation().clone();
        p.setFallDistance(0);
        Fx.flash(c);
        Fx.impactSfx(c, 1.6f);
        Fx.snd(c, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 5f, 0.6f);
        double R = 11 * cx.sc();
        Tasks.repeat(10, k -> {
            double r = (k + 1) * R / 10.0;
            Fx.ring(c.clone().add(0, 0.3, 0), r, 70, 0, q -> Fx.dust(q, k % 2 == 0 ? Fx.RED : Fx.ORANGE, 2f));
            Fx.part(c.clone().add(0, 0.5, 0), Particle.FLAME, 14, r * 0.6, 0.05);
            Fx.part(c.clone().add(0, 0.8, 0), Particle.LARGE_SMOKE, 6, r * 0.6, 0.03);
        }, null);
        Fx.part(c.clone().add(0, 1, 0), Particle.LAVA, 60, 3, 0);
        Fx.part(c, Particle.EXPLOSION_EMITTER, 3, 1.5, 0);
        for (LivingEntity e : Util.targets(c, R * 0.9, p)) { hit(p, e, 11 * cx.dmg()); e.setFireTicks(100); Util.pushAway(e, c, 1.3, 0.7); }
        heal(p, 4);
        p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 1));
        Tasks.repeat(80, i -> {
            if (i % 4 != 0) return;
            for (int k = 0; k < 8; k++) {
                double a = RND.nextDouble() * 6.283, rr = Math.sqrt(RND.nextDouble()) * R * 0.6;
                Location g = c.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr);
                g.setY(Util.groundAt(g.getWorld(), g.getX(), g.getZ(), c.getY()));
                Fx.part(g, Particle.FLAME, 1, 0.1, 0.01);
            }
            if (i % 20 == 0) for (LivingEntity e : Util.targets(c, R * 0.6, p)) { e.setFireTicks(40); hit(p, e, 2 * cx.dmg()); }
        }, null);
    }

    // ====================================================== OBLIVION
    private void cursedBarrage(Player p, Ctx cx) {
        LivingEntity tgt = nearestInCone(p, 10 * cx.sc(), 0.2);
        if (tgt == null) {
            List<LivingEntity> near = Util.targets(p.getLocation(), 8 * cx.sc(), p);
            near.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())));
            if (!near.isEmpty()) tgt = near.get(0);
        }
        final LivingEntity t = tgt;
        Fx.snd(p.getLocation(), Sound.ENTITY_ILLUSIONER_PREPARE_MIRROR, 2f, 0.8f);
        Tasks.repeat(8, i -> {
            if (!p.isOnline()) return;
            Location hand = p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(0.9)).add(0, -0.4, 0);
            Fx.trans(hand, 6, 0.3, Fx.PURPLE, Fx.BLK, 1.4f);
            Fx.part(hand, Particle.ENCHANTED_HIT, 3, 0.25, 0.1);
        }, () -> {
            if (!p.isOnline()) return;
            if (t == null || !t.isValid()) {
                Vector d = flatDir(p);
                p.setVelocity(new Vector(d.getX() * 1.2, 0.15, d.getZ() * 1.2));
                for (int k = 0; k < 3; k++) {
                    final int kk = k;
                    Tasks.later(kk * 4, () -> slashArc(p.getEyeLocation().add(d.clone().multiply(2.5)), d, kk * 60.0, 2.6, Fx.PURPLE));
                }
                Fx.snd(p.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 2f, 0.6f);
                return;
            }
            Location st = p.getLocation().clone();
            Vector tf = t.getLocation().toVector().subtract(st.toVector()).setY(0);
            if (tf.lengthSquared() < 1e-4) tf = new Vector(0, 0, 1);
            final Vector face = tf.normalize();
            Location adj = safe(t.getLocation().subtract(face.clone().multiply(1.4)), st);
            adj.setDirection(face);
            moveTo(p, adj, 3, () -> Tasks.repeat(28, i -> {
                if (!t.isValid() || !p.isOnline()) return;
                if (i % 4 == 0 && i < 24) {
                    int k = i / 4;
                    Location c = t.getLocation().add(0, t.getHeight() / 2, 0);
                    slashArc(c, face, k * 60 + 10.0, 2.4, Fx.PURPLE);
                    slashArc(c, face, k * 60 + 40.0, 1.8, Fx.BLK);
                    hit(p, t, 2.4 * cx.dmg());
                    t.setVelocity(new Vector(0, 0.06, 0));
                    Fx.part(c, Particle.ENCHANTED_HIT, 20, 0.5, 0.2);
                    Fx.part(c, Particle.CRIT, 15, 0.5, 0.3);
                    Fx.snd(c, Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.5f, 0.7f + k * 0.12f);
                }
                if (i == 24) {
                    Location c = t.getLocation().add(0, 1, 0);
                    hit(p, t, 4 * cx.dmg());
                    t.setVelocity(new Vector(0, 1.3, 0));
                    Fx.flash(c);
                    Fx.snd(c, Sound.ENTITY_GENERIC_EXPLODE, 2f, 1.5f);
                    Tasks.repeat(6, k -> Fx.ringTilt(c, (k + 1) * 0.7, 40, 0, 0.5, 0, q -> Fx.dust(q, Fx.PURPLE, 2f)), null);
                    Fx.trans(c, 40, 0.8, Fx.PURPLE, Fx.BLK, 2f);
                }
            }, null));
        });
    }

    private void cursedOverdrive(Player p, Ctx cx) {
        Profile pr = pl.profile(p);
        pr.overdriveUntil = System.currentTimeMillis() + 8000;
        p.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 160, 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 160, 0));
        Fx.snd(p.getLocation(), Sound.ENTITY_WITHER_SPAWN, 1.5f, 1.4f);
        Tasks.repeat(160, i -> {
            if (!p.isOnline()) return;
            Location l = p.getLocation();
            Vector dir = flatDir(p);
            Vector sd = Util.side(dir);
            if (i < 25) Fx.ring(l.clone().add(0, 0.1, 0), 1.6, 28, i * 0.2, q -> Fx.dust(q, Fx.PURPLE, 1.5f));
            for (int sg = -1; sg <= 1; sg += 2) {
                Location sh = l.clone().add(sd.clone().multiply(0.4 * sg)).add(0, 1.4, 0);
                Fx.column(sh, 1.4, 0.35, q -> Fx.dust(q, Fx.PURPLE, 1.1f));
                Location eye = p.getEyeLocation().add(dir.clone().multiply(0.25)).add(sd.clone().multiply(0.12 * sg));
                Fx.dust(eye, 2, 0.02, Fx.WHITE, 0.8f);
                Fx.dust(eye, 1, 0.03, Fx.PURPLE, 1.2f);
            }
            if (i % 3 == 0) Fx.silhouette(l.clone().add(dir.clone().multiply(-1.8)), l.getYaw(), 1.8, q -> Fx.dust(q, Fx.VIOLET, 1.5f));
            if (i % 6 == 0) {
                Location ghost = l.clone();
                float yw = l.getYaw();
                Tasks.repeat(14, k -> { if (k % 2 == 0) Fx.silhouette(ghost, yw, 1.0, q -> Fx.dust(q, Fx.VIOLET, 1.3f)); }, null);
            }
            Fx.trans(l.clone().add(0, 1, 0), 3, 0.35, Fx.PURPLE, Fx.BLK, 1.3f);
            Fx.part(l.clone().add(0, 1, 0), Particle.ENCHANTED_HIT, 1, 0.5, 0.1);
        }, () -> {
            Location c = p.getLocation().clone();
            Fx.flash(c);
            Fx.snd(c, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.8f);
            Tasks.repeat(8, k -> Fx.ring(c.clone().add(0, 0.5, 0), (k + 1) * 0.85, 40, 0, q -> Fx.dust(q, Fx.PURPLE, 2f)), null);
            for (LivingEntity e : Util.targets(c, 6.5 * cx.sc(), p)) { hit(p, e, 6 * cx.dmg()); Util.pushAway(e, c, 1.0, 0.4); }
        });
    }

    // ====================================================== PHANTOM
    private void legion(Player p, Ctx cx) {
        Location st = p.getLocation().clone();
        final Vector dir = flatDir(p);
        final Vector side = Util.side(dir);
        final float yaw = st.getYaw();
        List<LivingEntity> es = Util.targets(st, 18 * cx.sc(), p);
        es.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(st)));
        Fx.snd(st, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 2f, 1.2f);
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 2, false, false, false));
        p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 30, 0, false, false, false));
        Fx.ring(st.clone().add(0, 0.2, 0), 2, 30, 0, q -> Fx.dust(q, Fx.ICE, 1.8f));
        for (int k = 0; k < 3; k++) {
            final LivingEntity tg = k < es.size() ? es.get(k) : null;
            final double off = (k - 1) * 2.4;
            final Location[] pos = {st.clone()};
            final boolean[] done = {false};
            Tasks.repeat(36, i -> {
                if (done[0]) return;
                Location target;
                if (i < 8) target = st.clone().add(side.clone().multiply(off)).add(dir.clone().multiply(-1.5));
                else if (tg != null && tg.isValid()) target = tg.getLocation();
                else target = st.clone().add(dir.clone().multiply(10)).add(side.clone().multiply(off * 2));
                Vector mv = target.toVector().subtract(pos[0].toVector());
                double dist = mv.length();
                double sp = i < 8 ? 0.5 : 2.4;
                if (dist > 0.01) pos[0].add(mv.normalize().multiply(Math.min(sp, dist)));
                if (i % 2 == 0) Fx.silhouette(pos[0], yaw, 1.0, q -> Fx.trans(q, 1, 0, Fx.ICE, Fx.WHITE, 1.1f));
                Fx.part(pos[0].clone().add(0, 1, 0), Particle.SOUL, 1, 0.3, 0.01);
                Fx.part(pos[0].clone().add(0, 1, 0), Particle.GLOW, 2, 0.3, 0.01);
                if (i >= 8 && tg != null && tg.isValid() && dist < 1.8) {
                    done[0] = true;
                    Location c = tg.getLocation().add(0, 1, 0);
                    hit(p, tg, 4.5 * cx.dmg());
                    slashArc(c, dir, RND.nextInt(180), 2.4, Fx.ICE);
                    slashArc(c, dir, RND.nextInt(180), 2.0, Fx.WHITE);
                    Fx.flash(c);
                    Fx.part(c, Particle.END_ROD, 30, 0.8, 0.2);
                    Fx.snd(c, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 2f, 1.3f);
                    Util.pushAway(tg, pos[0], 0.7, 0.3);
                }
            }, () -> {
                Fx.part(pos[0].clone().add(0, 1, 0), Particle.END_ROD, 25, 0.5, 0.05);
                Fx.part(pos[0].clone().add(0, 1, 0), Particle.CLOUD, 12, 0.4, 0.02);
            });
        }
    }

    private void hauntedField(Player p, Ctx cx) {
        Location c = p.getLocation().clone();
        double R = 8 * cx.sc();
        int G = 5;
        Location[] gp = new Location[G];
        LivingEntity[] gt = new LivingEntity[G];
        int[] cool = new int[G];
        for (int g = 0; g < G; g++) gp[g] = c.clone().add(Math.cos(g * 1.256) * R * 0.8, 1.5, Math.sin(g * 1.256) * R * 0.8);
        Fx.snd(c, Sound.ENTITY_ILLUSIONER_CAST_SPELL, 2f, 1.4f);
        Tasks.repeat(160, i -> {
            Fx.ring(c.clone().add(0, 0.1, 0), R, 60, i * 0.02, q -> Fx.dust(q, Fx.ICE, 1.3f));
            Fx.ring(c.clone().add(0, 0.1, 0), R * 0.6, 40, -i * 0.03, q -> Fx.dust(q, Fx.WHITE, 1.0f));
            Fx.star(c.clone().add(0, 0.1, 0), Fx.X, Fx.Z, R * 0.9, 7, 3, i * 0.02, 0.7, q -> Fx.dust(q, Fx.ICE, 1.0f));
            Fx.part(c.clone().add((RND.nextDouble() - 0.5) * R * 1.6, 0.3, (RND.nextDouble() - 0.5) * R * 1.6), Particle.CLOUD, 4, 0.6, 0.01);
            for (int g = 0; g < G; g++) {
                if (gt[g] != null && gt[g].isValid()) {
                    Vector mv = gt[g].getEyeLocation().toVector().subtract(gp[g].toVector());
                    double dist = mv.length();
                    if (dist < 1.6) {
                        hit(p, gt[g], 2.8 * cx.dmg());
                        gt[g].addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 30, 0));
                        Util.pushAway(gt[g], gp[g], 0.8, 0.3);
                        Fx.part(gp[g], Particle.SOUL, 20, 0.6, 0.1);
                        Fx.snd(gp[g], Sound.ENTITY_PHANTOM_SWOOP, 2f, 1.3f);
                        gt[g] = null;
                        cool[g] = i + 18;
                    } else gp[g].add(mv.normalize().multiply(1.6));
                } else {
                    double a = i * 0.05 + g * 1.256;
                    Location orb = c.clone().add(Math.cos(a) * R * 0.8, 1.5 + Math.sin(i * 0.1 + g) * 0.4, Math.sin(a) * R * 0.8);
                    gp[g].add(orb.toVector().subtract(gp[g].toVector()).multiply(0.25));
                    if (i > cool[g] && i % 14 == g) {
                        List<LivingEntity> es = Util.targets(c, R, p);
                        if (!es.isEmpty()) gt[g] = es.get(RND.nextInt(es.size()));
                    }
                }
                if (i % 2 == 0) Fx.silhouette(gp[g].clone().add(0, -1, 0), (float) Math.toDegrees(i * 0.05 + g), 1.6, q -> { Fx.dust(q, Fx.ICE, 1.1f); Fx.part(q, Particle.SOUL, 1, 0.05, 0); });
                Fx.part(gp[g], Particle.SOUL, 2, 0.4, 0.02);
            }
            if (p.isOnline() && p.getWorld() == c.getWorld() && p.getLocation().distanceSquared(c) <= R * R) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 15, 1, false, false, false));
                p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 25, 0, false, false, false));
                if (i % 20 == 0) heal(p, 1);
            }
            if (i % 10 == 0) for (LivingEntity e : Util.targets(c, R, p)) if (e instanceof Mob m) m.setTarget(null);
        }, () -> {
            for (int g = 0; g < G; g++) Fx.part(gp[g], Particle.END_ROD, 25, 0.6, 0.05);
            Fx.ring(c.clone().add(0, 0.3, 0), R, 60, 0, q -> Fx.part(q, Particle.CLOUD, 1, 0.1, 0.02));
            Fx.snd(c, Sound.ENTITY_PHANTOM_FLAP, 2f, 1.5f);
        });
    }

    // ====================================================== BLOOD MOON
    private void moonDescends(Player p, Ctx cx) {
        p.setHealth(Math.max(1.0, p.getHealth() - 3));
        Location tg = Util.snapDown(Util.aimPoint(p, 34).add(0, 2, 0));
        double R = 5.5 * cx.sc();
        for (Player o : p.getWorld().getPlayers()) if (o.getLocation().distanceSquared(p.getLocation()) < 2500) Util.skyFlash(o, 120);
        Fx.snd(p.getLocation(), Sound.ENTITY_WITHER_SPAWN, 1.5f, 1.6f);
        Tasks.repeat(44, i -> {
            double f = Math.min(1, i / 38.0);
            Location moon = tg.clone().add(0, 3 + 36 * (1 - f * f), 0);
            Fx.sphere(moon, R, 60, i * 0.04, q -> Fx.dust(q, Fx.MOON, 4f));
            Fx.sphere(moon, R * 0.6, 30, -i * 0.05, q -> Fx.dust(q, Fx.DARKRED, 3f));
            Fx.ringTilt(moon, R * 1.4, 70, i * 0.15, 0.3, 0.2, q -> Fx.dust(q, Fx.BLK, 2.4f));
            Fx.part(moon, Particle.END_ROD, 6, R, 0.03);
            for (int k = 0; k < 4; k++) {
                double a = RND.nextDouble() * 6.283, rr = Math.sqrt(RND.nextDouble()) * 10 * cx.sc();
                Location top = tg.clone().add(Math.cos(a) * rr, 6 + RND.nextDouble() * 20, Math.sin(a) * rr);
                Fx.line(top, top.clone().add(0, -2.5, 0), 0.8, q -> Fx.dust(q, Fx.RED, 1.1f));
            }
            Fx.ring(tg.clone().add(0, 0.1, 0), 8 * cx.sc() * f, 60, i * 0.1, q -> Fx.dust(q, Fx.RED, 1.6f));
            Fx.star(tg.clone().add(0, 0.2, 0), Fx.X, Fx.Z, 6 * cx.sc() * f, 5, 2, i * 0.1, 0.5, q -> Fx.dust(q, Fx.WHITE, 1.0f));
            if (f > 0.6 && i % 10 == 0) for (LivingEntity e : Util.targets(tg, 10 * cx.sc(), p)) hit(p, e, 1.5 * cx.dmg());
        }, () -> {
            Fx.flash(tg);
            Fx.snd(tg, Sound.ENTITY_GENERIC_EXPLODE, 4f, 0.5f);
            Fx.snd(tg, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 4f, 0.5f);
            Fx.part(tg, Particle.EXPLOSION_EMITTER, 4, 2, 0);
            Fx.p(tg.getWorld(), Particle.BLOCK, tg.clone().add(0, 1, 0), 120, 3, 1, 3, 0.4, Material.RED_NETHER_BRICKS.createBlockData());
            double RR = 9 * cx.sc();
            Tasks.repeat(12, k -> {
                Fx.ring(tg.clone().add(0, 0.3, 0), (k + 1) * RR / 12.0, 80, 0, q -> Fx.dust(q, k % 2 == 0 ? Fx.RED : Fx.WHITE, 2.4f));
                Fx.sphere(tg.clone().add(0, 2, 0), (k + 1) * RR / 20.0, 60, 0, q -> Fx.dust(q, Fx.MOON, 2.6f));
            }, null);
            for (int k = 0; k < 6; k++) {
                double a = k * Math.PI / 3, rr = RR * 0.6;
                Location bp = tg.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr);
                Fx.column(bp, 25, 0.6, q -> { Fx.dust(q, Fx.RED, 2.2f); Fx.dust(q, Fx.WHITE, 1.2f); });
            }
            int hits = 0;
            for (LivingEntity e : Util.targets(tg, RR, p)) { hit(p, e, 13 * cx.dmg()); Util.pushAway(e, tg, 1.1, 0.8); hits++; }
            if (hits > 0) heal(p, 3);
        });
    }

    private void eclipseRage(Player p, Ctx cx) {
        Profile pr = pl.profile(p);
        pr.eclipseUntil = System.currentTimeMillis() + 10000;
        p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 200, 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 1));
        Fx.snd(p.getLocation(), Sound.ENTITY_WITHER_AMBIENT, 2f, 0.5f);
        Location s0 = p.getLocation().clone();
        Fx.flash(s0);
        Tasks.repeat(8, k -> Fx.ring(s0.clone().add(0, 0.4, 0), (k + 1) * 0.6, 40, 0, q -> Fx.dust(q, Fx.RED, 2f)), null);
        for (LivingEntity e : Util.targets(s0, 4 * cx.sc(), p)) { hit(p, e, 4 * cx.dmg()); Util.pushAway(e, s0, 0.9, 0.3); }
        Tasks.repeat(200, i -> {
            if (!p.isOnline()) return;
            Location l = p.getLocation();
            double off = 0.9 + 0.3 * Math.sin(i * 0.1);
            double ox = l.getX() + Math.cos(i * 0.05) * off, oz = l.getZ() + Math.sin(i * 0.05) * off;
            Fx.ring(l.clone().add(0, 0.1, 0), 2.2, 40, 0, q -> {
                if (Math.hypot(q.getX() - ox, q.getZ() - oz) > 1.9) Fx.dust(q, Fx.RED, 1.5f);
            });
            Fx.ringTilt(l.clone().add(0, 1, 0), 1.1, 20, i * 0.3, 0.3, 0.2, q -> Fx.dust(q, Fx.BLK, 1.3f));
            Fx.ringTilt(l.clone().add(0, 1, 0), 1.3, 20, -i * 0.3, -0.3, 0.2, q -> Fx.dust(q, Fx.BLK, 1.3f));
            Fx.dust(l.clone().add((RND.nextDouble() - 0.5) * 0.8, (i % 20) * 0.1, (RND.nextDouble() - 0.5) * 0.8), Fx.RED, 1.2f);
            Fx.part(l.clone().add(0, 1, 0), Particle.CRIMSON_SPORE, 2, 0.5, 0.02);
            if (i % 4 == 0) {
                Vector bk = flatDir(p).multiply(-3.5);
                Fx.sphere(l.clone().add(bk).add(0, 2.5, 0), 2.5, 50, i * 0.02, q -> Fx.dust(q, Fx.MOON, 2.6f));
            }
        }, () -> {
            Location c = p.getLocation().clone();
            Fx.flash(c);
            Fx.snd(c, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.8f);
            Tasks.repeat(8, k -> Fx.ring(c.clone().add(0, 0.5, 0), (k + 1) * 0.65, 40, 0, q -> Fx.dust(q, k % 2 == 0 ? Fx.RED : Fx.BLK, 2f)), null);
            for (LivingEntity e : Util.targets(c, 4 * cx.sc(), p)) { hit(p, e, 4 * cx.dmg()); Util.pushAway(e, c, 0.9, 0.3); }
        });
    }
}
