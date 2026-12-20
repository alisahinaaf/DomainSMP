package me.domainsmp;

import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.*;

/** Domain'i olmayan yetenekler için UYANIŞ: bir süre tüm yetenekler değişir. */
public final class Awakened {
    private final DomainSMP pl;
    private final Abilities ab;
    private static final Random RND = Fx.rnd();

    public Awakened(DomainSMP pl, Abilities ab) { this.pl = pl; this.ab = ab; }

    private static String formName(AbilityType t) {
        return switch (t) {
            case INFERNO -> "DRAGON LORD";
            case OBLIVION -> "CURSED KING";
            case PHANTOM -> "SPECTRE LORD";
            case BLOOD_MOON -> "CRIMSON SOVEREIGN";
            default -> t.name();
        };
    }

    public static String[] skillNames(AbilityType t) {
        return switch (t) {
            case INFERNO -> new String[]{"Dragon Breath", "Fire Tornado"};
            case OBLIVION -> new String[]{"Cursed Rift Dash", "Cursed Nova"};
            case PHANTOM -> new String[]{"Spectral Lances", "Soul Swap"};
            case BLOOD_MOON -> new String[]{"Blood Rain", "Moon Chains"};
            default -> new String[]{"-", "-"};
        };
    }

    public boolean awaken(Player p) {
        Profile pr = pl.profile(p);
        AbilityType t = pr.type;
        if (t == null || t.hasDomain) return false;
        long now = System.currentTimeMillis();
        if (pr.awakenUntil > now) { Util.bar(p, "<gray>Zaten uyanık."); return false; }
        if (pr.ult < 100) { Util.bar(p, "<red>Uyanış barı dolu değil: <white>" + (int) pr.ult + "%"); return false; }
        pr.ult = 0;
        int secs = pl.getConfig().getInt("awakening.duration-seconds", 20);
        pr.awakenUntil = now + secs * 1000L;
        pr.cd.remove("W1");
        pr.cd.remove("W2");
        p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, secs * 20, 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, secs * 20, 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, secs * 20, 0));
        String nm = formName(t);
        String[] sk = skillNames(t);
        Title title = Title.title(Util.mm(t.tag() + "<bold>" + nm), Util.mm("<gray>" + sk[0] + " • " + sk[1]),
                Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(3), Duration.ofMillis(500)));
        Location c = p.getLocation().clone();
        for (Player o : c.getWorld().getPlayers()) {
            if (o.getLocation().distanceSquared(c) < 4900) {
                o.showTitle(title);
                Util.msg(o, "<dark_gray>[<red>Uyanış<dark_gray>] " + t.tag() + "<bold>" + p.getName() + "</bold> <gray>→ " + t.tag() + nm);
            }
        }
        Fx.snd(c, Sound.ENTITY_ENDER_DRAGON_GROWL, 8f, 0.7f);
        Fx.snd(c, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 8f, 0.6f);
        Fx.snd(c, Sound.BLOCK_BEACON_ACTIVATE, 5f, 0.6f);
        Fx.flash(c);
        Tasks.repeat(12, k -> Fx.ring(c.clone().add(0, 0.3, 0), (k + 1) * 1.1, 40, 0, q -> Fx.dust(q, t.color, 1.8f)), null);
        Fx.helix(c, Fx.Y, 14, 1.4, 5, 0, 60, q -> Fx.dust(q, t.color, 1.6f));
        for (LivingEntity e : Util.targets(c, 9, p)) { ab.hit(p, e, 6); Util.pushAway(e, c, 1.3, 0.7); }
        Tasks.repeat(secs * 20, i -> {
            if (!p.isOnline() || pr.awakenUntil < System.currentTimeMillis()) return;
            Aura.render(p.getLocation(), t, i, 2);
            if (i % 20 == 0) Util.bar(p, t.tag() + "<bold>" + nm + " <gray>" + Math.max(0, (int) ((pr.awakenUntil - System.currentTimeMillis()) / 1000)) + "sn");
        }, () -> Util.bar(p, "<gray>Uyanış sona erdi."));
        return true;
    }

    public boolean cast(Player p, int slot, Abilities.Ctx cx) {
        AbilityType t = pl.profile(p).type;
        boolean ok = true;
        switch (t) {
            case INFERNO -> { if (slot == 1) dragonBreath(p, cx); else fireTornado(p, cx); }
            case OBLIVION -> { if (slot == 1) cursedDash(p, cx); else cursedNova(p, cx); }
            case PHANTOM -> { if (slot == 1) lances(p, cx); else ok = soulSwap(p, cx); }
            case BLOOD_MOON -> { if (slot == 1) bloodRain(p, cx); else ok = moonChains(p, cx); }
            default -> {}
        }
        return ok;
    }

    // ---------------------------------------------------------------- INFERNO
    private void dragonBreath(Player p, Abilities.Ctx cx) {
        Fx.snd(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_SHOOT, 3f, 0.8f);
        Tasks.repeat(36, i -> {
            if (!p.isOnline()) return;
            Location eye = p.getEyeLocation();
            Vector d = eye.getDirection().normalize();
            Location o = eye.clone().add(d.clone().multiply(1.0)).add(0, -0.3, 0);
            for (int k = 0; k < 10; k++) {
                Vector dv = d.clone().add(Util.rv().multiply(0.22)).normalize();
                Location pt = o.clone().add(dv.multiply(2 + RND.nextDouble() * 11));
                Fx.part(pt, k % 2 == 0 ? Particle.FLAME : Particle.SOUL_FIRE_FLAME, 1, 0.1, 0.01);
                if (k % 3 == 0) Fx.dust(pt, Fx.ORANGE, 1.3f);
            }
            if (i % 6 == 0) Fx.snd(o, Sound.ENTITY_BLAZE_SHOOT, 2.5f, 0.5f);
            if (i % 4 == 0) {
                for (LivingEntity e : Util.targets(o.clone().add(d.clone().multiply(6)), 8, p)) {
                    Vector to = e.getLocation().add(0, 1, 0).toVector().subtract(eye.toVector());
                    double dist = to.length();
                    if (dist > 13 || to.normalize().dot(d) < 0.88) continue;
                    ab.hit(p, e, 3.4 * cx.dmg());
                    e.setFireTicks(80);
                }
            }
        }, null);
    }

    private void fireTornado(Player p, Abilities.Ctx cx) {
        Location tg = Util.snapDown(Util.aimPoint(p, 20).add(0, 2, 0));
        Vector dir = ab.flatDir(p);
        Location[] c = {tg.clone()};
        Fx.snd(tg, Sound.ENTITY_GHAST_SHOOT, 4f, 0.5f);
        Tasks.repeat(70, i -> {
            c[0].add(dir.clone().multiply(0.25));
            Location cc = c[0];
            cc.setY(Util.groundAt(cc.getWorld(), cc.getX(), cc.getZ(), cc.getY()));
            for (int k = 0; k < 3; k++) {
                for (double h = 0; h < 9; h += 0.9) {
                    double a = i * 0.5 + k * 2.09 + h * 0.6, r = 0.8 + h * 0.3;
                    Location pt = cc.clone().add(Math.cos(a) * r, h, Math.sin(a) * r);
                    Fx.part(pt, Particle.FLAME, 1, 0.05, 0);
                    if (((int) (h / 0.9)) % 2 == 0) Fx.dust(pt, Fx.ORANGE, 1.2f);
                }
            }
            if (i % 5 == 0) Fx.snd(cc, Sound.ENTITY_BLAZE_BURN, 2.5f, 0.6f);
            for (LivingEntity e : Util.targets(cc, 5, p)) {
                Vector v = e.getLocation().toVector().subtract(cc.toVector());
                v.setY(0);
                Vector tan = new Vector(-v.getZ(), 0, v.getX());
                if (tan.lengthSquared() > 0.01) tan.normalize();
                Vector pull = v.lengthSquared() > 0.01 ? v.normalize().multiply(-0.15) : new Vector();
                e.setVelocity(tan.multiply(0.35).add(pull).setY(0.28));
                if (i % 8 == 0) { ab.hit(p, e, 2.5 * cx.dmg()); e.setFireTicks(60); }
            }
        }, () -> {
            Location cc = c[0].clone();
            Fx.part(cc, Particle.EXPLOSION_EMITTER, 2, 1, 0);
            Fx.impactSfx(cc, 1.2f);
            for (LivingEntity e : Util.targets(cc, 5, p)) { ab.hit(p, e, 6 * cx.dmg()); Util.pushAway(e, cc, 1.2, 0.8); }
        });
    }

    // ---------------------------------------------------------------- OBLIVION
    private void cursedDash(Player p, Abilities.Ctx cx) {
        Location st = p.getLocation().clone();
        Vector d = ab.flatDir(p);
        Location dst = ab.safe(st.clone().add(d.clone().multiply(13)), st);
        float yaw = st.getYaw();
        Fx.snd(st, Sound.ENTITY_ENDERMAN_TELEPORT, 3f, 0.5f);
        Fx.snd(st, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 3f, 0.5f);
        Fx.line(st.clone().add(0, 1, 0), dst.clone().add(0, 1, 0), 0.7, q -> Fx.trans(q, 1, 0, Fx.PURPLE, Fx.BLK, 1.6f));
        for (int k = 0; k < 4; k++) {
            Location sp = st.clone().add(dst.toVector().subtract(st.toVector()).multiply(k / 4.0));
            Tasks.repeat(16, i -> { if (i % 2 == 0) Fx.silhouette(sp, yaw, 1.0, q -> Fx.dust(q, Fx.VIOLET, 1.2f)); }, null);
        }
        ab.moveTo(p, dst, 5, () -> {
            Set<UUID> hurt = new HashSet<>();
            for (double f = 0; f <= 1.0; f += 0.1) {
                Location pt = st.clone().add(dst.toVector().subtract(st.toVector()).multiply(f)).add(0, 1, 0);
                for (LivingEntity e : Util.targets(pt, 2.6, p)) {
                    if (!hurt.add(e.getUniqueId())) continue;
                    ab.hit(p, e, 7 * cx.dmg());
                    ab.slashArc(e.getLocation().add(0, 1, 0), d, RND.nextInt(180), 2.2, Fx.PURPLE);
                    e.setVelocity(d.clone().multiply(0.5).setY(0.4));
                }
            }
            Fx.impactSfx(p.getLocation(), 0.8f);
        });
    }

    private void cursedNova(Player p, Abilities.Ctx cx) {
        Location tg = Util.snapDown(Util.aimPoint(p, 25).add(0, 2, 0));
        Fx.snd(tg, Sound.ENTITY_WARDEN_SONIC_CHARGE, 4f, 0.6f);
        Tasks.repeat(34, i -> {
            double r = 1 + 4 * (i / 34.0);
            Fx.sphere(tg.clone().add(0, 3, 0), r, 24, i * 0.3, q -> Fx.dust(q, Fx.PURPLE, 1.6f));
            Fx.ring(tg.clone().add(0, 0.2, 0), 10 * cx.sc(), 50, i * 0.1, q -> Fx.dust(q, Fx.VIOLET, 1.2f));
            if (i % 8 == 0) Fx.snd(tg, Sound.BLOCK_BEACON_POWER_SELECT, 2.5f, 0.5f + i * 0.03f);
        }, () -> {
            Fx.flash(tg);
            Fx.impactSfx(tg, 1.6f);
            Fx.part(tg, Particle.EXPLOSION_EMITTER, 3, 2, 0);
            Tasks.repeat(10, k -> Fx.ring(tg.clone().add(0, 0.4, 0), (k + 1) * cx.sc(), 60, 0, q -> Fx.dust(q, Fx.PURPLE, 2f)), null);
            for (LivingEntity e : Util.targets(tg, 10 * cx.sc(), p)) { ab.hit(p, e, 14 * cx.dmg()); Util.pushAway(e, tg, 1.3, 0.9); }
        });
    }

    // ---------------------------------------------------------------- PHANTOM
    private void lances(Player p, Abilities.Ctx cx) {
        Fx.snd(p.getLocation(), Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 3f, 1.3f);
        for (int k = 0; k < 5; k++) { final int kk = k; Tasks.later(kk * 3, () -> lance(p, cx, kk)); }
    }

    private void lance(Player p, Abilities.Ctx cx, int k) {
        if (!p.isOnline()) return;
        Vector d = p.getEyeLocation().getDirection().normalize();
        Vector sd = Util.side(d);
        LivingEntity tg = ab.nearestInCone(p, 30, 0.6);
        Location[] pos = {p.getEyeLocation().add(sd.clone().multiply((k - 2) * 0.8)).add(0, 0.2, 0)};
        Vector[] dir = {d.clone()};
        Fx.snd(pos[0], Sound.ENTITY_ARROW_SHOOT, 2.5f, 1.4f);
        Tasks.until(24, i -> {
            Location pp = pos[0];
            if (tg != null && tg.isValid()) {
                Vector to = tg.getLocation().add(0, 1, 0).toVector().subtract(pp.toVector());
                if (to.lengthSquared() > 0.01) dir[0] = dir[0].clone().multiply(0.7).add(to.normalize().multiply(0.3)).normalize();
            }
            Location prev = pp.clone();
            pp.add(dir[0].clone().multiply(1.6));
            Fx.line(prev, pp, 0.5, q -> Fx.dust(q, Fx.ICE, 1.2f));
            Fx.part(pp, Particle.END_ROD, 1, 0.05, 0);
            if (pp.getBlock().getType().isSolid()) return true;
            for (LivingEntity e : Util.targets(pp, 1.5, p)) {
                ab.hit(p, e, 5 * cx.dmg());
                e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 30, 1));
                return true;
            }
            return false;
        }, () -> {
            Fx.part(pos[0], Particle.END_ROD, 12, 0.4, 0.1);
            Fx.snd(pos[0], Sound.BLOCK_AMETHYST_BLOCK_BREAK, 2f, 1.5f);
        });
    }

    private boolean soulSwap(Player p, Abilities.Ctx cx) {
        LivingEntity tg = ab.nearestInCone(p, 24, 0.75);
        if (tg == null) { Util.bar(p, "<gray>Takas için hedef yok (bekleme sıfırlandı)."); return false; }
        Location a = p.getLocation().clone(), b = tg.getLocation().clone();
        Fx.snd(a, Sound.ENTITY_ENDERMAN_TELEPORT, 3f, 1.2f);
        Fx.part(a.clone().add(0, 1, 0), Particle.SOUL, 30, 0.6, 0.1);
        Fx.part(b.clone().add(0, 1, 0), Particle.SOUL, 30, 0.6, 0.1);
        Fx.line(a.clone().add(0, 1, 0), b.clone().add(0, 1, 0), 0.5, q -> Fx.dust(q, Fx.ICE, 1.3f));
        Location pa = b.clone(); pa.setYaw(a.getYaw()); pa.setPitch(a.getPitch());
        Location tb = a.clone(); tb.setYaw(b.getYaw()); tb.setPitch(b.getPitch());
        p.teleport(pa);
        tg.teleport(tb);
        ab.hit(p, tg, 4 * cx.dmg());
        Fx.snd(tb, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 3f, 1.4f);
        Tasks.repeat(40, i -> {
            Fx.ring(a.clone().add(0, 0.2, 0), 5 * cx.sc(), 36, i * 0.2, q -> Fx.dust(q, Fx.ICE, 1.3f));
            Fx.sphere(a.clone().add(0, 1, 0), 0.8 + i * 0.02, 14, i * 0.3, q -> Fx.dust(q, Fx.WHITE, 1.2f));
            if (i % 10 == 0) Fx.snd(a, Sound.BLOCK_NOTE_BLOCK_BELL, 2f, 0.6f + i * 0.02f);
        }, () -> {
            Fx.flash(a);
            Fx.impactSfx(a, 1.0f);
            Tasks.repeat(6, k -> Fx.ring(a.clone().add(0, 0.3, 0), (k + 1) * 0.9, 36, 0, q -> Fx.dust(q, Fx.ICE, 1.8f)), null);
            for (LivingEntity e : Util.targets(a, 5 * cx.sc(), p)) { ab.hit(p, e, 9 * cx.dmg()); Util.pushAway(e, a, 1.0, 0.7); }
        });
        return true;
    }

    // ---------------------------------------------------------------- BLOOD MOON
    private void bloodRain(Player p, Abilities.Ctx cx) {
        Location tg = Util.snapDown(Util.aimPoint(p, 30).add(0, 2, 0));
        double R = 9 * cx.sc();
        Fx.snd(tg, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 4f, 0.6f);
        for (Player o : p.getWorld().getPlayers()) if (o.getLocation().distanceSquared(p.getLocation()) < 2500) Util.skyFlash(o, 80);
        Tasks.repeat(60, i -> {
            for (int k = 0; k < 4; k++) {
                double a = RND.nextDouble() * 6.283, rr = Math.sqrt(RND.nextDouble()) * R;
                double off = 18 - ((i * 2.5 + k * 4) % 18);
                Location p0 = tg.clone().add(Math.cos(a) * rr, off, Math.sin(a) * rr);
                Fx.line(p0, p0.clone().add(0, 2.2, 0), 0.8, q -> Fx.dust(q, Fx.RED, 1.2f));
                if (off < 2) Fx.part(p0, Particle.CRIMSON_SPORE, 3, 0.3, 0.05);
            }
            if (i % 10 == 0) Fx.ring(tg.clone().add(0, 0.2, 0), R, 50, i * 0.1, q -> Fx.dust(q, Fx.RED, 1.3f));
            if (i % 5 == 0) {
                for (LivingEntity e : Util.targets(tg, R, p)) {
                    ab.hit(p, e, 2.6 * cx.dmg());
                    e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20, 0));
                }
            }
            if (i % 12 == 0) Fx.snd(tg, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 2f, 1.4f);
        }, () -> Fx.impactSfx(tg, 0.8f));
    }

    private boolean moonChains(Player p, Abilities.Ctx cx) {
        List<LivingEntity> es = Util.targets(p.getLocation(), 14, p);
        es.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())));
        final List<LivingEntity> ts = es.size() > 3 ? new ArrayList<>(es.subList(0, 3)) : es;
        final Location aim = Util.snapDown(Util.aimPoint(p, 18).add(0, 2, 0));
        Fx.snd(p.getLocation(), Sound.BLOCK_ANVIL_PLACE, 3f, 0.6f);
        Tasks.repeat(14, i -> {
            if (!p.isOnline()) return;
            if (ts.isEmpty()) {
                for (int k = 0; k < 4; k++) {
                    double a = k * 1.57 + i * 0.2;
                    Location b = aim.clone().add(Math.cos(a) * 3, 0, Math.sin(a) * 3);
                    Fx.line(b, b.clone().add(0, Math.min(6, i * 0.6), 0), 0.6, q -> Fx.dust(q, RND.nextBoolean() ? Fx.RED : Fx.BLK, 1.2f));
                }
                if (i % 4 == 0) Fx.snd(aim, Sound.BLOCK_ANVIL_LAND, 2.5f, 0.6f);
                return;
            }
            for (LivingEntity e : ts) {
                if (!e.isValid()) continue;
                Location a = p.getLocation().add(0, 1.2, 0), b = e.getLocation().add(0, 1, 0);
                Fx.line(a, b, 0.6, q -> { if (RND.nextBoolean()) Fx.dust(q, Fx.RED, 1.2f); else Fx.dust(q, Fx.BLK, 1.2f); });
                if (i < 10) {
                    Vector pull = a.toVector().subtract(b.toVector());
                    if (pull.lengthSquared() > 4) e.setVelocity(pull.normalize().multiply(0.55));
                }
            }
            if (i % 4 == 0) Fx.snd(p.getLocation(), Sound.BLOCK_ANVIL_LAND, 2.5f, 0.6f);
        }, () -> {
            if (ts.isEmpty()) {
                Fx.impactSfx(aim, 0.8f);
                for (LivingEntity e : Util.targets(aim, 6, p)) { ab.hit(p, e, 5 * cx.dmg()); Util.pushAway(e, aim, 1.0, 0.5); }
                return;
            }
            for (LivingEntity e : ts) {
                if (!e.isValid()) continue;
                Location l = e.getLocation().add(0, 1, 0);
                ab.hit(p, e, 7 * cx.dmg());
                e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 2));
                ab.heal(p, 2);
                Fx.part(l, Particle.CRIMSON_SPORE, 20, 0.5, 0.1);
            }
            Fx.impactSfx(p.getLocation(), 0.8f);
        });
        return true;
    }
}
