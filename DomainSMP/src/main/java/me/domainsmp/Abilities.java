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
        String key = slot == 1 ? "A1" : "A2";
        long until = pr.cd.getOrDefault(key, 0L);
        if (until > now) {
            Util.bar(p, t.tag() + "<bold>" + (slot == 1 ? t.a1 : t.a2) + "</bold> <gray>bekleme: <white>" + String.format("%.1f", (until - now) / 1000.0) + "sn");
            return;
        }
        if (t == AbilityType.BLOOD_MOON && slot == 1 && p.getHealth() <= 4.0) { Util.bar(p, "<red>Moonfall için canın çok düşük!"); return; }
        if (t == AbilityType.RIFT && slot == 2 && pl.domains.teleportBlocked(p)) { Util.bar(p, "<red>Düşman Domain'i ışınlanmayı kısıtlıyor!"); return; }

        boolean emp = pr.empowered;
        pr.empowered = false;
        if (t == AbilityType.EXECUTION) pr.stacks = 0;
        double dm = dmgMult(p, pr, t, now) * (emp ? 1.5 : 1.0);
        double sc = pl.domains.areaMult(p) * (emp ? 1.35 : 1.0);
        Ctx cx = new Ctx(dm, sc, emp);
        double cdSec = (slot == 1 ? t.cd1 : t.cd2) * pl.domains.cdMult(p);
        pr.cd.put(key, now + (long) (cdSec * 1000));
        if (emp) {
            Fx.ring(p.getLocation().add(0, 0.2, 0), 2, 30, 0, q -> Fx.dust(q, t.color, 2f));
            Fx.snd(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1.5f, 1.4f);
        }

        switch (t) {
            case EXECUTION -> { if (slot == 1) bloodRush(p, cx); else crimsonExecution(p, cx); }
            case RAGNAROK -> { if (slot == 1) worldBreaker(p, cx); else collapse(p, cx); }
            case RIFT -> { if (slot == 1) spaceCrush(p, cx); else dimensionalBreak(p, cx); }
            case VOID -> { if (slot == 1) devour(p, cx); else nullification(p, cx); }
            case INFERNO -> { if (slot == 1) hellfire(p, cx); else infernalAscension(p, cx); }
            case OBLIVION -> { if (slot == 1) cursedImpact(p, cx); else cursedOverdrive(p, cx); }
            case PHANTOM -> { if (slot == 1) afterimage(p, cx); else phantomField(p, cx); }
            case BLOOD_MOON -> { if (slot == 1) moonfall(p, cx); else eclipseRage(p, cx); }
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
                case OBLIVION -> {
                    if (++pr.stacks >= 3) { pr.empowered = true; pr.stacks = 0; Util.bar(p, "<light_purple><bold>REZONANS!"); }
                }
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
        return m;
    }

    public double lunarBonus(Player p) {
        AttributeInstance a = p.getAttribute(Attribute.MAX_HEALTH);
        double max = a != null ? a.getValue() : 20.0;
        double low = Math.max(0, 1 - p.getHealth() / max);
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

    public void hit(Player owner, LivingEntity t, double dmg) {
        t.setNoDamageTicks(0);
        inAbility = true;
        try { t.damage(dmg, owner); } finally { inAbility = false; }
        Profile pr = pl.profile(owner);
        if (pr.type != null && pr.type.hasDomain) pr.addUlt(pl.getConfig().getDouble("ultimate.charge-per-hit", 2.5));
        if (pr.type == AbilityType.EXECUTION && pr.passiveOn) stack(pr, owner);
    }

    // ====================================================== EXECUTION
    private void bloodRush(Player p, Ctx cx) {
        Location st = p.getLocation().clone();
        Vector d = p.getLocation().getDirection();
        d.setY(Math.max(-0.15, Math.min(0.2, d.getY()))).normalize();
        Fx.snd(st, Sound.ENTITY_PLAYER_ATTACK_STRONG, 2f, 0.6f);
        Fx.snd(st, Sound.ENTITY_BLAZE_SHOOT, 1.5f, 0.5f);
        Fx.ring(st.clone().add(0, 0.1, 0), 1.3 * cx.sc(), 30, 0, q -> Fx.dust(q, Fx.RED, 1.7f));
        Fx.ring(st.clone().add(0, 0.1, 0), 0.8 * cx.sc(), 20, 0, q -> Fx.dust(q, Fx.BLK, 1.4f));
        float yaw = st.getYaw();
        Tasks.repeat(20, i -> { if (i % 2 == 0) Fx.silhouette(st, yaw, 1.0, q -> Fx.trans(q, 1, 0, Fx.RED, Fx.BLK, 1.1f)); }, null);
        Set<UUID> hurt = new HashSet<>();
        boolean[] stop = {false};
        Tasks.repeat(8, i -> {
            if (!p.isOnline()) return;
            Location loc = p.getLocation().add(0, 0.9, 0);
            if (!stop[0]) p.setVelocity(new Vector(d.getX() * 1.6, Math.max(0.05, d.getY() * 1.2), d.getZ() * 1.6));
            Fx.trans(loc, 8, 0.3, Fx.BLK, Fx.DARKRED, 1.7f);
            Fx.part(loc, Particle.CRIT, 3, 0.4, 0.1);
            for (LivingEntity e : Util.targets(loc, 2.0 * cx.sc(), p)) {
                if (!hurt.add(e.getUniqueId())) continue;
                hit(p, e, 7 * cx.dmg());
                e.setVelocity(d.clone().multiply(0.9).setY(0.3));
                Fx.part(e.getLocation().add(0, 1, 0), Particle.SWEEP_ATTACK, 1, 0, 0);
                stop[0] = true;
            }
        }, () -> {
            Location e0 = p.getLocation().clone();
            Fx.flash(e0);
            Fx.snd(e0, Sound.ENTITY_GENERIC_EXPLODE, 1.2f, 1.4f);
            Tasks.repeat(7, k -> Fx.ring(e0.clone().add(0, 0.2, 0), (k + 1) * 0.9 * cx.sc(), 30 + k * 6, k * 0.3,
                    q -> Fx.dust(q, k % 2 == 0 ? Fx.RED : Fx.DARKRED, 2f)), null);
            Fx.part(e0.clone().add(0, 1, 0), Particle.CRIT, 30, 1.2, 0.3);
            for (LivingEntity v : Util.targets(e0, 3.5 * cx.sc(), p))
                if (!hurt.contains(v.getUniqueId())) hit(p, v, 4 * cx.dmg());
        });
    }

    private void crimsonExecution(Player p, Ctx cx) {
        Location eye = p.getEyeLocation();
        Vector d = eye.getDirection().normalize();
        Location ctr = eye.clone().add(d.clone().multiply(4.5));
        Vector u = Util.side(d);
        Vector v = u.clone().crossProduct(d).normalize();
        double R = 3.0 * cx.sc();
        Fx.snd(eye, Sound.ENTITY_WARDEN_SONIC_CHARGE, 2f, 1.2f);
        Tasks.repeat(22, i -> {
            Fx.ringV(ctr, u, v, R, 44, i * 0.12, q -> Fx.dust(q, Fx.RED, 1.5f));
            Fx.ringV(ctr, u, v, R * 0.72, 30, -i * 0.18, q -> Fx.dust(q, Fx.BLK, 1.3f));
            double sr = R * 0.6 * (i < 16 ? 1.0 : Math.max(0.0, 1 - (i - 16) / 6.0));
            Fx.star(ctr, u, v, sr, 5, 2, i * 0.2, 0.3, q -> Fx.dust(q, Fx.BLK, 1.1f));
        }, () -> {
            Fx.flash(ctr);
            Fx.snd(ctr, Sound.ENTITY_WARDEN_SONIC_BOOM, 2f, 1.0f);
            Set<UUID> hurt = new HashSet<>();
            Tasks.repeat(14, k -> {
                Location wc = ctr.clone().add(d.clone().multiply(1.0 + k));
                double wr = (1.2 + k * 0.5) * cx.sc();
                Fx.ringV(wc, u, v, wr, 36 + k * 2, 0, q -> Fx.dust(q, Fx.RED, 1.8f));
                Fx.ringV(wc, u, v, wr * 0.9, 18, 0.2, q -> Fx.part(q, Particle.CRIT, 1, 0.05, 0.02));
                for (LivingEntity e : Util.targets(wc, wr + 0.8, p)) {
                    if (!hurt.add(e.getUniqueId())) continue;
                    hit(p, e, 9 * cx.dmg());
                    e.setVelocity(d.clone().setY(0.4));
                }
            }, null);
        });
    }

    // ====================================================== RAGNAROK
    private void worldBreaker(Player p, Ctx cx) {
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
                    if (RND.nextInt(6) == 0) Fx.p(w, Particle.BLOCK_MARKER, lp.clone().add(0, 0.5, 0), 1, 0, 0, 0, 0, Material.GOLD_BLOCK.createBlockData());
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
        for (LivingEntity e : Util.targets(c, R, p)) {
            hit(p, e, 11 * cx.dmg());
            Util.pushAway(e, c, 1.1, 0.9);
        }
    }

    private void collapse(Player p, Ctx cx) {
        Location tg = Util.snapDown(Util.aimPoint(p, 30));
        Location orb = tg.clone().add(0, 9, 0);
        double R0 = 4.2 * cx.sc();
        Fx.snd(orb, Sound.ENTITY_WARDEN_SONIC_CHARGE, 3f, 0.5f);
        Tasks.repeat(60, i -> {
            double r = R0 * (1 - 0.7 * (i / 60.0));
            Fx.sphere(orb, r, 70, i * 0.05, q -> Fx.dust(q, Fx.GOLD, 1.6f));
            Fx.sphere(orb, r * 0.7, 40, -i * 0.08, q -> Fx.dust(q, Fx.BLK, 2f));
            for (int k = 0; k < 3; k++)
                Fx.ringTilt(orb, r + 1.0 + 0.5 * k, 16, i * 0.2 + k * 2, k * 1.0, k * 0.6, q -> Fx.dust(q, Fx.GOLD, 1.1f));
            if (i % 5 == 0) Fx.ring(tg.clone().add(0, 0.2, 0), 12 * cx.sc(), 50, 0, q -> Fx.dust(q, Fx.GOLD, 1.2f));
            if (i > 10 && i % 3 == 0) {
                for (LivingEntity e : Util.targets(orb, 12 * cx.sc(), p)) {
                    Vector pull = tg.toVector().subtract(e.getLocation().toVector());
                    if (pull.lengthSquared() > 1) e.setVelocity(e.getVelocity().add(pull.normalize().multiply(0.1)));
                }
            }
        }, () -> {
            Fx.flash(orb);
            Fx.snd(orb, Sound.ENTITY_GENERIC_EXPLODE, 4f, 0.5f);
            Fx.part(orb, Particle.EXPLOSION_EMITTER, 3, 1.5, 0);
            double R = 14 * cx.sc();
            Tasks.repeat(10, k -> Fx.sphere(orb, (k + 1) * R / 10.0, 80, 0, q -> Fx.dust(q, k % 2 == 0 ? Fx.GOLD : Fx.BLK, 2.4f)), null);
            Tasks.repeat(10, k -> Fx.ring(tg.clone().add(0, 0.3, 0), (k + 1) * R / 10.0, 70, 0, q -> Fx.dust(q, Fx.GOLD, 2.2f)), null);
            for (LivingEntity e : Util.targets(tg.clone().add(0, 4, 0), R * 0.85, p)) {
                hit(p, e, 12 * cx.dmg());
                Util.pushAway(e, tg, 1.3, 0.7);
            }
        });
    }

    // ====================================================== RIFT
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
        Tasks.repeat(26, i -> {
            if (!p.isOnline()) return;
            Location hand = p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(1.6)).add(0, -0.3, 0);
            double r = i < 18 ? 0.55 : 0.55 * (1 - (i - 18) / 8.0) + 0.05;
            Fx.sphere(hand, r, 24, i * 0.4, q -> Fx.dust(q, Fx.BLK, 1.6f));
            Fx.ringTilt(hand, r + 0.5, 16, i * 0.5, 0.3, 0, q -> Fx.dust(q, Fx.PURPLE, 1.2f));
            Fx.ringTilt(hand, r + 0.8, 20, -i * 0.4, -0.5, 0.3, q -> Fx.dust(q, Fx.WHITE, 1.0f));
            Fx.part(hand, Particle.PORTAL, 4, 0.5, 0.5);
            Fx.ring(T, 1.2 + Math.sin(i * 0.4) * 0.6, 20, i * 0.3, q -> Fx.part(q, Particle.REVERSE_PORTAL, 1, 0.05, 0.02));
            Fx.sphere(T, 1.8 * (1 - i / 26.0) + 0.3, 20, i * 0.2, q -> Fx.part(q, Particle.REVERSE_PORTAL, 1, 0, 0));
        }, () -> {
            Fx.flash(T);
            Fx.snd(T, Sound.ENTITY_GENERIC_EXPLODE, 2f, 1.5f);
            Fx.part(T, Particle.DRAGON_BREATH, 60, 1.4, 0.04);
            for (int k = 0; k < 14; k++) {
                Vector rv = Util.rv().multiply(2.8 * cx.sc());
                Fx.line(T, T.clone().add(rv), 0.3, q -> Fx.part(q, Particle.END_ROD, 1, 0, 0));
            }
            Tasks.repeat(10, k -> Fx.sphere(T, 3.0 * (1 - k / 10.0) + 0.2, 30, k, q -> Fx.dust(q, Fx.BLK, 1.4f)), null);
            List<LivingEntity> vs = Util.targets(T, 6 * cx.sc(), p);
            for (LivingEntity e : vs) {
                hit(p, e, 5 * cx.dmg());
                Vector pull = T.toVector().subtract(e.getLocation().toVector());
                if (pull.lengthSquared() > 0.01) e.setVelocity(pull.normalize().multiply(0.7));
                e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 6));
            }
            Tasks.repeat(30, k -> {
                for (LivingEntity e : vs)
                    if (e.isValid()) e.setVelocity(new Vector(0, Math.min(0, e.getVelocity().getY()), 0));
            }, null);
        });
    }

    private Location safe(Location l, Location fallback) {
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

    private void dimensionalBreak(Player p, Ctx cx) {
        Location eye = p.getEyeLocation();
        Vector d = eye.getDirection().normalize();
        double dist = 16 * cx.sc();
        RayTraceResult rr = p.getWorld().rayTraceBlocks(eye, d, dist, FluidCollisionMode.NEVER, true);
        Location raw = (rr != null && rr.getHitPosition() != null)
                ? rr.getHitPosition().toLocation(p.getWorld()).subtract(d.clone().multiply(0.9))
                : eye.clone().add(d.clone().multiply(dist));
        raw.subtract(0, 1.62, 0);
        final Location dst = safe(raw, p.getLocation());
        Vector fl = d.clone().setY(0);
        final Vector flat = fl.lengthSquared() < 1e-4 ? new Vector(0, 0, 1) : fl.normalize();
        final Location door = p.getLocation().add(flat.clone().multiply(2.2)).add(0, 1.7, 0);
        final Vector u = Util.side(flat);
        Fx.snd(door, Sound.BLOCK_END_PORTAL_SPAWN, 1.5f, 1.6f);
        Tasks.repeat(24, i -> {
            if (!p.isOnline()) return;
            if (i < 6) {
                double len = 3.8 * (i + 1) / 6.0;
                Location top = door.clone().add(0, 1.9, 0);
                Fx.line(top, top.clone().add(0, -len, 0), 0.2, q -> Fx.part(q, Particle.END_ROD, 1, 0.01, 0));
            } else if (i < 16) {
                double hwMax = 1.5 * (i - 5) / 10.0;
                for (double y = -1.9; y <= 1.9; y += 0.3) {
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
            } else if (i == 16) {
                p.teleport(dst);
                p.setFallDistance(0);
                Fx.snd(dst, Sound.ENTITY_ENDERMAN_TELEPORT, 2f, 0.5f);
                Fx.flash(dst);
                Fx.part(dst.clone().add(0, 1, 0), Particle.PORTAL, 80, 0.7, 0.8);
                Fx.ring(dst.clone().add(0, 0.2, 0), 2.5, 30, 0, q -> Fx.dust(q, Fx.PURPLE, 1.8f));
                for (LivingEntity e : Util.targets(dst, 4 * cx.sc(), p)) { hit(p, e, 4 * cx.dmg()); Util.pushAway(e, dst, 0.9, 0.4); }
                if (pl.profile(p).passiveOn) p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 1));
                Fx.part(door, Particle.END_ROD, 40, 1.4, 0.3);
                Fx.part(door, Particle.ELECTRIC_SPARK, 20, 1.2, 0.2);
                Fx.part(door, Particle.SCULK_SOUL, 8, 1.0, 0.05);
            } else if (i < 22) {
                Fx.part(door, Particle.END_ROD, 5, 1.0, 0.15);
            }
        }, null);
    }

    // ====================================================== VOID
    private void devour(Player p, Ctx cx) {
        Location c = p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(3.5));
        double R = 2.4 * cx.sc(), pullR = 10 * cx.sc();
        Fx.snd(c, Sound.ENTITY_WARDEN_SONIC_CHARGE, 2f, 0.5f);
        Tasks.repeat(34, i -> {
            double r = i < 28 ? 0.6 + (R - 0.6) * (i / 28.0) : R * (1 - (i - 28) / 6.0) + 0.2;
            Fx.sphere(c, r, 50, i * 0.1, q -> Fx.dust(q, Fx.BLK, 2.2f));
            Fx.ringTilt(c, r + 0.8, 24, i * 0.2, 0.5, 0.2, q -> Fx.dust(q, Fx.PURPLE, 1.4f));
            Fx.ringTilt(c, r + 1.2, 24, -i * 0.2, -0.6, 0.1, q -> Fx.dust(q, Fx.VIOLET, 1.3f));
            Fx.part(c, Particle.REVERSE_PORTAL, 12, 3, 0.05);
            Fx.part(c, Particle.SCULK_SOUL, 1, 2, 0.01);
            for (LivingEntity e : Util.targets(c, pullR, p)) {
                Vector pull = c.toVector().subtract(e.getLocation().add(0, 1, 0).toVector());
                if (pull.lengthSquared() < 0.25) continue;
                Vector nv = e.getVelocity().add(pull.normalize().multiply(0.12));
                if (nv.length() > 1.2) nv.normalize().multiply(1.2);
                e.setVelocity(nv);
                if (i % 10 == 0) e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 25, 1));
            }
        }, () -> {
            Fx.flash(c);
            Fx.snd(c, Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.6f);
            double BR = 7 * cx.sc();
            Tasks.repeat(8, k -> {
                Fx.ringTilt(c, (k + 1) * BR / 8.0, 50, 0, 0, 0, q -> Fx.dust(q, Fx.PURPLE, 2f));
                Fx.part(c, Particle.DRAGON_BREATH, 6, (k + 1) * BR / 16.0, 0.02);
            }, null);
            for (LivingEntity e : Util.targets(c, BR, p)) { hit(p, e, 8 * cx.dmg()); Util.pushAway(e, c, 0.9, 0.4); }
        });
    }

    private void nullification(Player p, Ctx cx) {
        Location tg = Util.snapDown(Util.aimPoint(p, 16)).add(0, 0.15, 0);
        double R = 6 * cx.sc();
        Fx.snd(tg, Sound.ENTITY_WARDEN_SONIC_CHARGE, 2f, 0.7f);
        Tasks.repeat(50, i -> {
            Fx.ring(tg, R, 50, 0, q -> Fx.dust(q, Fx.BLK, 1.8f));
            Fx.ring(tg, R * 0.8, 36, i * 0.1, q -> Fx.dust(q, Fx.PURPLE, 1.3f));
            Fx.star(tg, Fx.X, Fx.Z, R * 0.65, 6, 2, -i * 0.07, 0.4, q -> Fx.dust(q, Fx.VIOLET, 1.2f));
            Fx.ring(tg.clone().add(0, 0.05, 0), Math.min(1.8, i * 0.06), 16, 0, q -> Fx.dust(q, Fx.BLK, 2.4f));
            for (int k = 0; k < 6; k++) {
                double rr = R - ((i * 0.35 + k * R / 6.0) % R), a = k * 1.047 + i * 0.2;
                Fx.dust(tg.clone().add(Math.cos(a) * rr, 0.1, Math.sin(a) * rr), Fx.VIOLET, 1.2f);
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
        if (e instanceof Player pp) {
            Profile pr = pl.profile(pp);
            pr.weakenedUntil = System.currentTimeMillis() + 5000;
            pr.empowered = false;
            pr.stacks = 0;
        }
    }

    // ====================================================== INFERNO
    private void hellfire(Player p, Ctx cx) {
        Vector d = p.getEyeLocation().getDirection().normalize();
        Fx.snd(p.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 2f, 0.5f);
        Tasks.repeat(10, i -> {
            if (!p.isOnline()) return;
            Location hand = p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(1.5)).add(0, -0.25, 0);
            double r = 0.2 + i * 0.055;
            Fx.sphere(hand, r, 22, i * 0.3, q -> Fx.dust(q, Fx.BLK, 1.5f));
            Fx.ringTilt(hand, r + 0.35, 14, i * 0.5, 0.6, 0.2, q -> Fx.dust(q, Fx.RED, 1.2f));
            if (i >= 6) Fx.part(hand, Particle.END_ROD, 1, 0.05, 0);
            Fx.part(hand, Particle.SOUL_FIRE_FLAME, 2, 0.15, 0.01);
        }, () -> {
            if (!p.isOnline()) return;
            Location[] cur = {p.getEyeLocation().add(d.clone().multiply(1.5)).add(0, -0.25, 0)};
            Fx.snd(cur[0], Sound.ENTITY_GHAST_SHOOT, 2f, 0.6f);
            Tasks.until(40, t -> {
                for (int s = 0; s < 2; s++) {
                    cur[0].add(d.clone().multiply(0.7));
                    Location pt = cur[0];
                    Fx.sphere(pt, 0.55 * cx.sc(), 16, t * 0.5, q -> Fx.dust(q, Fx.BLK, 1.7f));
                    Fx.ringTilt(pt, 0.9 * cx.sc(), 12, t * 0.6, 0.4, 0.4, q -> Fx.dust(q, Fx.RED, 1.3f));
                    Fx.part(pt, Particle.FLAME, 3, 0.2, 0.01);
                    Fx.part(pt, Particle.SOUL_FIRE_FLAME, 2, 0.2, 0.01);
                    Fx.part(pt, Particle.LARGE_SMOKE, 1, 0.2, 0.01);
                    if (pt.getBlock().getType().isSolid()) return true;
                    if (!Util.targets(pt, 1.3 * cx.sc(), p).isEmpty()) return true;
                }
                return false;
            }, () -> explode(p, cur[0].clone(), cx));
        });
    }

    private void explode(Player p, Location at, Ctx cx) {
        Fx.flash(at);
        Fx.snd(at, Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.7f);
        Fx.part(at, Particle.EXPLOSION_EMITTER, 2, 0.8, 0);
        Fx.part(at, Particle.LARGE_SMOKE, 70, 2.5, 0.08);
        Fx.part(at, Particle.FLAME, 90, 2.5, 0.12);
        Fx.part(at, Particle.SOUL_FIRE_FLAME, 50, 2.0, 0.1);
        Fx.part(at, Particle.LAVA, 30, 2.0, 0);
        double R = 5.5 * cx.sc();
        for (LivingEntity e : Util.targets(at, R, p)) {
            hit(p, e, 9 * cx.dmg());
            e.setFireTicks(80);
            Util.pushAway(e, at, 0.8, 0.4);
        }
        double lr = 4 * cx.sc();
        Tasks.repeat(80, i -> {
            if (i % 4 != 0) return;
            for (int k = 0; k < 10; k++) {
                double a = RND.nextDouble() * 6.283, rr = Math.sqrt(RND.nextDouble()) * lr;
                Location g = at.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr);
                g.setY(Util.groundAt(g.getWorld(), g.getX(), g.getZ(), at.getY()));
                Fx.part(g, Particle.FLAME, 1, 0.1, 0.01);
                if (k % 3 == 0) Fx.part(g, Particle.SOUL_FIRE_FLAME, 1, 0.1, 0.01);
            }
            if (i % 20 == 0) for (LivingEntity e : Util.targets(at, lr, p)) { e.setFireTicks(40); hit(p, e, 1.5 * cx.dmg()); }
        }, null);
    }

    private void infernalAscension(Player p, Ctx cx) {
        Fx.snd(p.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 2f, 0.4f);
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 70, 1));
        Tasks.repeat(30, i -> {
            if (!p.isOnline()) return;
            Location l = p.getLocation();
            for (int k = 0; k < 3; k++) {
                double h = (i * 0.25 + k * 1.2) % 3.6;
                Fx.ring(l.clone().add(0, h, 0), 1.4 * cx.sc(), 20, i * 0.2, q -> Fx.dust(q, Fx.RED, 1.5f));
                double a = i * 0.5 + k * 2.09, rr = 1.2 + 0.5 * Math.sin(i * 0.3);
                Location sp = l.clone().add(Math.cos(a) * rr, (i * 0.2 + k) % 3, Math.sin(a) * rr);
                Fx.part(sp, Particle.FLAME, 2, 0.1, 0.01);
                Fx.part(sp, Particle.SOUL_FIRE_FLAME, 1, 0.1, 0.01);
            }
            if (i == 5) {
                p.setVelocity(new Vector(0, 1.1, 0));
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 80, 0));
            }
        }, () -> {
            Location c = p.getLocation().clone();
            Fx.flash(c);
            Fx.snd(c, Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.6f);
            double R = 10 * cx.sc();
            Tasks.repeat(10, k -> {
                double r = (k + 1) * R / 10.0;
                Fx.ring(c.clone().add(0, 0.3, 0), r, 60, 0, q -> Fx.dust(q, k % 2 == 0 ? Fx.RED : Fx.ORANGE, 2.2f));
                Fx.part(c.clone().add(0, 0.5, 0), Particle.FLAME, 12, r * 0.6, 0.05);
                Fx.part(c.clone().add(0, 0.8, 0), Particle.LARGE_SMOKE, 6, r * 0.6, 0.03);
            }, null);
            Fx.part(c.clone().add(0, 1, 0), Particle.LAVA, 40, 3, 0);
            for (LivingEntity e : Util.targets(c, R * 0.9, p)) {
                hit(p, e, 8 * cx.dmg());
                e.setFireTicks(60);
                Util.pushAway(e, c, 1.2, 0.5);
            }
        });
    }

    // ====================================================== OBLIVION
    private void cursedImpact(Player p, Ctx cx) {
        Fx.snd(p.getLocation(), Sound.ENTITY_ILLUSIONER_PREPARE_MIRROR, 2f, 0.8f);
        Tasks.repeat(8, i -> {
            if (!p.isOnline()) return;
            Location hand = p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(0.9)).add(0, -0.4, 0);
            Fx.trans(hand, 4, 0.25, Fx.PURPLE, Fx.BLK, 1.3f);
            Fx.part(hand, Particle.ENCHANTED_HIT, 2, 0.2, 0.1);
        }, () -> {
            if (!p.isOnline()) return;
            Vector d = p.getEyeLocation().getDirection().normalize();
            p.setVelocity(new Vector(d.getX() * 0.9, 0.1, d.getZ() * 0.9));
            Location st = p.getEyeLocation();
            Vector u = Util.side(d);
            Vector v = u.clone().crossProduct(d).normalize();
            Fx.snd(st, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 2f, 0.6f);
            double range = 8 * cx.sc();
            Tasks.repeat(6, k -> Fx.ringV(st.clone().add(d.clone().multiply(1 + k * 1.2)), u, v, 0.6 + k * 0.35, 24, 0, q -> Fx.dust(q, Fx.PURPLE, 1.6f)), null);
            Location end = st.clone().add(d.clone().multiply(range));
            Tasks.repeat(10, k -> {
                if (k % 2 == 0) Fx.line(st, end, 0.5, q -> Fx.trans(q, 1, 0.05, Fx.PURPLE, Fx.BLK, 1.4f));
            }, null);
            RayTraceResult rr = p.getWorld().rayTrace(st, d, range, FluidCollisionMode.NEVER, true, 1.2,
                    en -> en instanceof LivingEntity && en != p && !(en instanceof ArmorStand));
            if (rr != null && rr.getHitEntity() instanceof LivingEntity t) {
                Location tl = t.getLocation().add(0, 1, 0);
                hit(p, t, 8 * cx.dmg());
                t.setVelocity(d.clone().multiply(1.1).setY(0.35));
                Fx.part(tl, Particle.ENCHANTED_HIT, 20, 0.5, 0.2);
                Fx.part(tl, Particle.CRIT, 30, 0.5, 0.3);
                Fx.part(tl, Particle.SWEEP_ATTACK, 1, 0, 0);
                Fx.trans(tl, 25, 0.6, Fx.PURPLE, Fx.BLK, 1.8f);
                Fx.snd(tl, Sound.ENTITY_GENERIC_EXPLODE, 1f, 1.6f);
            }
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
            Vector dir = l.getDirection().setY(0);
            if (dir.lengthSquared() < 1e-4) dir = new Vector(0, 0, 1);
            dir.normalize();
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
            Fx.trans(l.clone().add(0, 1, 0), 2, 0.3, Fx.PURPLE, Fx.BLK, 1.2f);
        }, () -> {
            Location c = p.getLocation().clone();
            Fx.flash(c);
            Fx.snd(c, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.8f);
            Tasks.repeat(8, k -> Fx.ring(c.clone().add(0, 0.5, 0), (k + 1) * 0.85, 40, 0, q -> Fx.dust(q, Fx.PURPLE, 2f)), null);
            for (LivingEntity e : Util.targets(c, 6.5 * cx.sc(), p)) { hit(p, e, 6 * cx.dmg()); Util.pushAway(e, c, 1.0, 0.4); }
        });
    }

    // ====================================================== PHANTOM
    private void afterimage(Player p, Ctx cx) {
        Location st = p.getLocation().clone();
        Vector dd = st.getDirection().setY(0);
        final Vector dir = dd.lengthSquared() < 1e-4 ? new Vector(0, 0, 1) : dd.normalize();
        float yaw = st.getYaw();
        double[] angs = {-0.9, 0.0, 0.9};
        Fx.snd(st, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 2f, 1.2f);
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 50, 2, false, false, false));
        Tasks.repeat(5, i -> p.setVelocity(new Vector(dir.getX() * 1.5, 0.1, dir.getZ() * 1.5)), null);
        for (LivingEntity e : Util.targets(st, 10 * cx.sc(), p)) if (e instanceof Mob m) m.setTarget(null);
        Tasks.repeat(26, i -> {
            for (int k = 0; k < 3; k++) {
                Vector back = dir.clone().multiply(-1).rotateAroundY(angs[k]);
                Location cp = st.clone().add(back.multiply(0.18 * i));
                if (i % 2 == 0) Fx.silhouette(cp, yaw, 1.0, q -> Fx.trans(q, 1, 0, Fx.ICE, Fx.WHITE, 1.0f));
                Fx.part(cp.clone().add(0, 1, 0), Particle.SOUL, 1, 0.3, 0.01);
            }
            if (p.isOnline()) {
                Location l = p.getLocation().add(0, 1, 0);
                Fx.dust(l, 4, 0.4, Fx.ICE, 1.2f);
                Fx.part(l, Particle.GLOW, 2, 0.4, 0.02);
            }
        }, () -> {
            for (int k = 0; k < 3; k++) {
                Vector back = dir.clone().multiply(-1).rotateAroundY(angs[k]);
                Location cp = st.clone().add(back.multiply(0.18 * 26)).add(0, 1, 0);
                Fx.part(cp, Particle.END_ROD, 25, 0.5, 0.05);
                Fx.part(cp, Particle.CLOUD, 12, 0.4, 0.02);
            }
        });
    }

    private void phantomField(Player p, Ctx cx) {
        Location c = p.getLocation().clone();
        double R = 7 * cx.sc();
        List<Location> fakes = new ArrayList<>();
        Fx.snd(c, Sound.ENTITY_ILLUSIONER_CAST_SPELL, 2f, 1.4f);
        Tasks.repeat(160, i -> {
            if (i % 20 == 0) {
                fakes.clear();
                for (int k = 0; k < 4; k++) {
                    double a = RND.nextDouble() * 6.283, rr = RND.nextDouble() * R * 0.85;
                    Location fl = c.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr);
                    fl.setYaw((float) (RND.nextDouble() * 360));
                    fakes.add(fl);
                }
            }
            Fx.ring(c.clone().add(0, 0.1, 0), R, 44, i * 0.02, q -> Fx.dust(q, Fx.ICE, 1.3f));
            if (i % 2 == 0) {
                for (Location fl : fakes) Fx.silhouette(fl, fl.getYaw(), 1.0, q -> Fx.dust(q, Fx.ICE, 1.0f));
                for (int k = 0; k < 6; k++) {
                    double a = i * 0.07 + k * Math.PI / 3;
                    Location gp = c.clone().add(Math.cos(a) * R * 0.95, 0.4 + Math.sin(i * 0.1 + k) * 0.3, Math.sin(a) * R * 0.95);
                    Fx.silhouette(gp, (float) Math.toDegrees(a), 0.45, q -> Fx.part(q, Particle.SOUL, 1, 0.02, 0));
                }
            }
            if (p.isOnline() && p.getWorld() == c.getWorld() && p.getLocation().distanceSquared(c) <= R * R) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 15, 0, false, false, false));
                p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 25, 0, false, false, false));
            }
            if (i % 10 == 0) for (LivingEntity e : Util.targets(c, R, p)) if (e instanceof Mob m) m.setTarget(null);
        }, () -> {
            for (Location fl : fakes) Fx.part(fl.clone().add(0, 1, 0), Particle.END_ROD, 20, 0.5, 0.05);
            Fx.ring(c.clone().add(0, 0.3, 0), R, 60, 0, q -> Fx.part(q, Particle.CLOUD, 1, 0.1, 0.02));
            Fx.snd(c, Sound.ENTITY_PHANTOM_FLAP, 2f, 1.5f);
        });
    }

    // ====================================================== BLOOD MOON
    private void moonfall(Player p, Ctx cx) {
        p.setHealth(Math.max(1.0, p.getHealth() - 3));
        Location tg = Util.snapDown(Util.aimPoint(p, 32));
        Vector back = p.getLocation().getDirection().setY(0);
        if (back.lengthSquared() < 1e-4) back = new Vector(0, 0, 1);
        back.normalize().multiply(-6);
        Location moon = p.getLocation().add(back).add(0, 12, 0);
        for (Player o : p.getWorld().getPlayers()) if (o.getLocation().distanceSquared(p.getLocation()) < 1600) Util.skyFlash(o, 80);
        Fx.snd(p.getLocation(), Sound.ENTITY_WITHER_SPAWN, 1.5f, 1.6f);
        Tasks.repeat(26, i -> {
            Fx.sphere(moon, 5, 90, i * 0.03, q -> Fx.dust(q, Fx.MOON, 3.5f));
            Fx.ringTilt(moon, 7, 50, i * 0.1, 0.5, 0.2, q -> Fx.dust(q, Fx.BLK, 2f));
            Fx.ringTilt(moon, 8, 50, -i * 0.1, -0.4, 0.3, q -> Fx.dust(q, Fx.BLK, 2f));
            double pulse = 3 * cx.sc() * (0.7 + 0.3 * Math.sin(i * 0.5));
            Fx.ring(tg.clone().add(0, 0.2, 0), pulse, 40, i * 0.1, q -> Fx.dust(q, Fx.RED, 1.6f));
            Fx.star(tg.clone().add(0, 0.2, 0), Fx.X, Fx.Z, pulse * 0.8, 5, 2, i * 0.1, 0.4, q -> Fx.dust(q, Fx.WHITE, 1.0f));
        }, () -> {
            Fx.snd(tg, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 3f, 0.5f);
            Tasks.repeat(6, k -> {
                double top = 30 - k * 5.0;
                Location base = tg.clone().add(0, Math.max(0, top - 8), 0);
                Fx.column(base, Math.min(8, top), 0.5, q -> {
                    Fx.dust(q, Fx.RED, 2.2f);
                    Fx.dust(q.clone().add(0.4, 0, 0), Fx.WHITE, 1.6f);
                    Fx.dust(q.clone().add(-0.4, 0, 0.3), Fx.WHITE, 1.6f);
                });
            }, () -> {
                Fx.flash(tg);
                Fx.snd(tg, Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.6f);
                Fx.part(tg, Particle.EXPLOSION_EMITTER, 2, 1, 0);
                double R = 7 * cx.sc();
                Tasks.repeat(10, k -> Fx.ring(tg.clone().add(0, 0.3, 0), (k + 1) * R / 10.0, 60, 0,
                        q -> Fx.dust(q, k % 2 == 0 ? Fx.RED : Fx.WHITE, 2.2f)), null);
                for (LivingEntity e : Util.targets(tg, 5.5 * cx.sc(), p)) { hit(p, e, 11 * cx.dmg()); Util.pushAway(e, tg, 1.0, 0.6); }
            });
        });
    }

    private void eclipseRage(Player p, Ctx cx) {
        Profile pr = pl.profile(p);
        pr.eclipseUntil = System.currentTimeMillis() + 10000;
        p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 200, 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 1));
        Fx.snd(p.getLocation(), Sound.ENTITY_WITHER_AMBIENT, 2f, 0.5f);
        Tasks.repeat(200, i -> {
            if (!p.isOnline()) return;
            Location l = p.getLocation();
            double off = 0.9 + 0.3 * Math.sin(i * 0.1);
            Fx.ring(l.clone().add(0, 0.1, 0), 2.2, 40, 0, q -> {
                double a = Math.atan2(q.getZ() - l.getZ(), q.getX() - l.getX());
                double cx2 = l.getX() + Math.cos(i * 0.05) * off, cz2 = l.getZ() + Math.sin(i * 0.05) * off;
                if (Math.hypot(q.getX() - cx2, q.getZ() - cz2) > 1.9) Fx.dust(q, Fx.RED, 1.5f);
            });
            Fx.ringTilt(l.clone().add(0, 1, 0), 1.1, 20, i * 0.3, 0.3, 0.2, q -> Fx.dust(q, Fx.BLK, 1.3f));
            Fx.ringTilt(l.clone().add(0, 1, 0), 1.3, 20, -i * 0.3, -0.3, 0.2, q -> Fx.dust(q, Fx.BLK, 1.3f));
            Fx.dust(l.clone().add((RND.nextDouble() - 0.5) * 0.8, (i % 20) * 0.1, (RND.nextDouble() - 0.5) * 0.8), Fx.RED, 1.2f);
            if (i % 4 == 0) {
                Vector bk = l.getDirection().setY(0);
                if (bk.lengthSquared() > 1e-4) {
                    Location mp = l.clone().add(bk.normalize().multiply(-3.5)).add(0, 2.5, 0);
                    Fx.sphere(mp, 2.5, 50, i * 0.02, q -> Fx.dust(q, Fx.MOON, 2.6f));
                }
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
