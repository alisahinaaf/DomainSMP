package me.domainsmp;

import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.*;

public final class DomainManager {
    private final DomainSMP pl;
    public final List<Domain> active = new ArrayList<>();
    private final List<Pending> pending = new ArrayList<>();

    private static final class Pending {
        final Location origin;
        int age;
        final List<UUID> casters = new ArrayList<>();
        Pending(Location o) { origin = o.clone(); }
    }

    public DomainManager(DomainSMP pl) { this.pl = pl; }

    private int castTicks() { return (int) (pl.getConfig().getDouble("domain.cast-seconds", 3.5) * 20); }
    private int windowTicks() { return (int) (pl.getConfig().getDouble("domain.collision-window-seconds", 3.0) * 20); }
    private double collisionDist() { return pl.getConfig().getDouble("domain.collision-max-distance", 150); }

    // ------------------------------------------------------------ sorgular
    public boolean isCasting(Player p) {
        for (Pending pd : pending) if (pd.casters.contains(p.getUniqueId())) return true;
        return false;
    }

    public List<Domain> inside(Player p) {
        List<Domain> out = new ArrayList<>();
        for (Domain d : active) if (d.contains(p.getLocation())) out.add(d);
        return out;
    }

    public Domain ownerDomain(Player p) {
        for (Domain d : active) if (d.isOwner(p.getUniqueId()) && d.contains(p.getLocation())) return d;
        return null;
    }

    public boolean ownsActive(Player p) {
        for (Domain d : active) if (d.isOwner(p.getUniqueId())) return true;
        return false;
    }

    public boolean insideEnemy(Player p) {
        for (Domain d : inside(p)) if (!d.isOwner(p.getUniqueId())) return true;
        return false;
    }

    public double areaMult(Player p) {
        Domain d = ownerDomain(p);
        if (d == null) return 1.0;
        return switch (d.size()) { case 1 -> 1.4; case 4 -> 1.9; default -> 1.6; };
    }

    public double cdMult(Player p) {
        Domain d = ownerDomain(p);
        double m = 1.0;
        if (d != null) m = switch (d.size()) { case 1 -> 0.6; case 4 -> 0.3; default -> 0.45; };
        for (Domain o : inside(p))
            if (!o.isOwner(p.getUniqueId()) && o.comps.contains(AbilityType.VOID)) m *= 1.5;
        return m;
    }

    public double incoming(Player victim) {
        double m = 1.0;
        for (Domain d : inside(victim)) {
            if (d.isOwner(victim.getUniqueId())) continue;
            int c = 0;
            if (d.comps.contains(AbilityType.EXECUTION)) c++;
            if (d.comps.contains(AbilityType.RAGNAROK)) c++;
            if (d.comps.contains(AbilityType.VOID)) c++;
            m *= 1 + 0.15 * c;
        }
        return m;
    }

    public boolean teleportBlocked(Player p) {
        for (Domain d : inside(p))
            if (!d.isOwner(p.getUniqueId()) && d.comps.contains(AbilityType.RIFT)) return true;
        return false;
    }

    // ------------------------------------------------------------ açma
    public boolean tryActivate(Player p) {
        Profile pr = pl.profile(p);
        AbilityType t = pr.type;
        if (t == null || !t.hasDomain) return false;
        if (isCasting(p)) return false;
        if (ownsActive(p)) { Util.bar(p, "<red>Domain'in zaten açık!"); return false; }
        if (pr.ult < 100) { Util.bar(p, "<red>Domain barı dolu değil: <white>" + (int) pr.ult + "%"); return false; }
        pr.ult = 0;

        Pending join = null;
        for (Pending pd : pending) {
            if (pd.origin.getWorld() == p.getWorld() && pd.age <= windowTicks()
                    && pd.origin.distance(p.getLocation()) <= collisionDist()) { join = pd; break; }
        }
        if (join == null) {
            join = new Pending(p.getLocation());
            pending.add(join);
            Fx.snd(p.getLocation(), Sound.ENTITY_WARDEN_SONIC_CHARGE, 6f, 0.7f);
        } else {
            for (Player o : p.getWorld().getPlayers()) {
                if (o.getLocation().distance(join.origin) < 160) {
                    Util.msg(o, "<bold><red>⚡ DOMAIN ÇAKIŞMASI! <gray>" + p.getName() + " " + t.tag() + t.domain + " <gray>açıyor...");
                    o.playSound(o.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.MASTER, 2f, 0.5f);
                }
            }
        }
        join.casters.add(p.getUniqueId());
        int ct = castTicks() + 10;
        p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, ct, 9, false, false, false));
        p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, ct, 4, false, false, false));
        p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, ct, 0, false, false, false));
        p.showTitle(Title.title(Util.mm(t.tag() + "<bold>DOMAIN EXPANSION"), Util.mm(t.tag() + t.domain),
                Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(400))));
        return true;
    }

    private List<Player> casters(Pending pd) {
        List<Player> out = new ArrayList<>();
        Iterator<UUID> it = pd.casters.iterator();
        while (it.hasNext()) {
            Player p = Bukkit.getPlayer(it.next());
            if (p == null || !p.isOnline() || p.isDead()) { it.remove(); continue; }
            out.add(p);
        }
        return out;
    }

    private void unlock(Player p) {
        p.removePotionEffect(PotionEffectType.SLOWNESS);
        p.removePotionEffect(PotionEffectType.RESISTANCE);
        p.removePotionEffect(PotionEffectType.GLOWING);
    }

    // ------------------------------------------------------------ tick
    public void tick() {
        for (Iterator<Pending> it = pending.iterator(); it.hasNext(); ) if (!tickPending(it.next())) it.remove();
        for (Iterator<Domain> it = active.iterator(); it.hasNext(); ) {
            Domain d = it.next();
            d.age++;
            DomainVisuals.render(d);
            if (d.age % 5 == 0) effects(d);
            if (d.age >= d.duration) { end(d); it.remove(); }
        }
    }

    private boolean tickPending(Pending pd) {
        pd.age++;
        List<Player> cs = casters(pd);
        if (cs.isEmpty()) return false;
        int ct = castTicks();
        double Rr = 4 + 24.0 * pd.age / ct;
        List<Color> cols = new ArrayList<>();
        for (Player p : cs) cols.add(pl.profile(p).type.color);
        int[] cnt = {0};
        Fx.ring(pd.origin.clone().add(0, 0.3, 0), Rr, 70, pd.age * 0.05, q -> Fx.dust(q, cols.get((cnt[0]++) % cols.size()), 2f));
        for (Player p : cs) {
            AbilityType t = pl.profile(p).type;
            Location b = p.getLocation();
            Fx.column(b, pd.age * 0.45, 0.8, q -> Fx.dust(q, t.color, 2.2f));
            double a = pd.age * 0.4;
            for (int k = 0; k < 3; k++)
                Fx.part(b.clone().add(Math.cos(a + k * 2.09) * 1.4, (pd.age * 0.15) % 4, Math.sin(a + k * 2.09) * 1.4), Particle.END_ROD, 1, 0.05, 0.01);
            Fx.ring(b.clone().add(0, 0.1, 0), 3, 30, -pd.age * 0.1, q -> Fx.dust(q, t.color, 1.6f));
        }
        if (pd.age == 35) Fx.snd(pd.origin, Sound.ENTITY_ENDER_DRAGON_GROWL, 6f, 0.6f);
        if (pd.age >= ct) { resolve(pd, cs); return false; }
        return true;
    }

    private void resolve(Pending pd, List<Player> cs) {
        EnumSet<AbilityType> comps = EnumSet.noneOf(AbilityType.class);
        List<UUID> owners = new ArrayList<>();
        double x = 0, y = 0, z = 0;
        for (Player p : cs) {
            comps.add(pl.profile(p).type);
            owners.add(p.getUniqueId());
            Location l = p.getLocation();
            x += l.getX(); y += l.getY(); z += l.getZ();
            unlock(p);
        }
        int n = cs.size();
        Location center = new Location(cs.get(0).getWorld(), x / n, y / n, z / n);
        Domain d = DomainDefs.create(pl, comps, owners, center);
        active.add(d);
        for (Player p : cs) pl.profile(p).stacks = 0;
        DomainVisuals.init(d);
        announce(d);
    }

    private void announce(Domain d) {
        World w = d.center.getWorld();
        Title title;
        if (d.size() == 4) {
            title = Title.title(Util.mm("<bold><gradient:#ff2a2a:#ffd43b:#b04dff>DOMAIN ZERO</gradient>"),
                    Util.mm("<white><bold>THE FINAL REALITY"),
                    Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(4), Duration.ofMillis(800)));
        } else if (d.size() > 1) {
            title = Title.title(Util.mm("<bold><red>⚡ DOMAIN ÇAKIŞMASI ⚡"), Util.mm(d.colored(d.name)),
                    Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(600)));
        } else {
            title = Title.title(Util.mm("<bold><white>DOMAIN EXPANSION"), Util.mm(d.colored(d.name)),
                    Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(600)));
        }
        for (Player o : w.getPlayers()) {
            double dx = o.getLocation().getX() - d.center.getX(), dz = o.getLocation().getZ() - d.center.getZ();
            if (Math.sqrt(dx * dx + dz * dz) > d.radius + 40) continue;
            o.showTitle(title);
            if (d.size() == 4) Util.bar(o, "<bold><gradient:#ff2a2a:#b04dff>FOUR DOMAINS HAVE BECOME ONE");
        }
        if (d.size() > 1) Bukkit.broadcast(Util.mm("<dark_gray>[<red>Domain<dark_gray>] " + d.colored(d.name) + " <gray>açıldı!"));
        Fx.snd(d.center, Sound.ENTITY_WARDEN_SONIC_BOOM, 10f, 0.6f);
        Fx.snd(d.center, Sound.ENTITY_WITHER_SPAWN, 8f, 0.7f);
        Fx.snd(d.center, Sound.ENTITY_GENERIC_EXPLODE, 8f, 0.5f);
        if (d.size() >= 3) Fx.snd(d.center, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 10f, 0.5f);
        if (d.size() == 4) {
            Fx.snd(d.center, Sound.UI_TOAST_CHALLENGE_COMPLETE, 10f, 0.5f);
            Fx.snd(d.center, Sound.BLOCK_END_PORTAL_SPAWN, 10f, 0.6f);
        }
        Fx.flash(d.center);
        Tasks.repeat(20, i -> Fx.ring(d.center.clone().add(0, 0.5, 0), (i + 1) * d.radius / 20.0, 120, 0,
                q -> Fx.dust(DomainVisuals.gl(d, q), Fx.WHITE, 2.4f)), null);
    }

    // ------------------------------------------------------------ etkiler
    private void eff(LivingEntity e, PotionEffectType t, int dur, int amp) {
        e.addPotionEffect(new PotionEffect(t, dur, amp, true, false, false));
    }

    private void effects(Domain d) {
        World w = d.center.getWorld();
        boolean pots = d.age % 10 == 0;
        Set<UUID> now = new HashSet<>();
        for (Player p : w.getPlayers()) {
            if (p.getGameMode() == GameMode.SPECTATOR || !d.contains(p.getLocation())) continue;
            UUID id = p.getUniqueId();
            now.add(id);
            if (!d.inside.contains(id)) enter(d, p);
            if (d.age % 100 == 0) p.setPlayerTime(18000, false);
            if (!pots) continue;
            if (d.isOwner(id)) ownerBuffs(d, p); else debuff(d, p);
        }
        for (UUID id : new ArrayList<>(d.inside)) {
            if (now.contains(id)) continue;
            Player p = Bukkit.getPlayer(id);
            if (p == null) { d.inside.remove(id); continue; }
            double dist = Math.hypot(p.getLocation().getX() - d.center.getX(), p.getLocation().getZ() - d.center.getZ());
            if (d.barrier && !d.isOwner(id) && dist < d.radius + 8 && p.getWorld() == w) {
                Vector v = d.center.toVector().subtract(p.getLocation().toVector()).setY(0);
                if (v.lengthSquared() > 0.01) p.setVelocity(v.normalize().multiply(0.7).setY(0.2));
            } else {
                leave(p);
                d.inside.remove(id);
            }
        }
        if (pots) {
            for (LivingEntity e : w.getNearbyLivingEntities(d.center, d.radius)) {
                if (e instanceof Player || e instanceof ArmorStand || !d.contains(e.getLocation())) continue;
                eff(e, PotionEffectType.SLOWNESS, 60, d.size() == 1 ? 1 : Math.min(3, d.size()));
            }
        }
    }

    private void enter(Domain d, Player p) {
        d.inside.add(p.getUniqueId());
        p.setPlayerTime(18000, false);
        p.setPlayerWeather(WeatherType.CLEAR);
        try {
            WorldBorder wb = Bukkit.createWorldBorder();
            wb.setCenter(d.center);
            wb.setSize(d.radius * 2 + 2);
            wb.setWarningDistance(100000);
            wb.setWarningTime(0);
            wb.setDamageAmount(0);
            wb.setSize(d.radius * 2 - 4, Math.max(1, (d.duration - d.age) / 20));
            p.setWorldBorder(wb);
        } catch (Throwable ignored) {}
    }

    private void leave(Player p) {
        p.resetPlayerTime();
        p.resetPlayerWeather();
        try { p.setWorldBorder(null); } catch (Throwable ignored) {}
    }

    private void ownerBuffs(Domain d, Player p) {
        if (d.comps.contains(AbilityType.EXECUTION)) { eff(p, PotionEffectType.SPEED, 40, 1); eff(p, PotionEffectType.STRENGTH, 40, 0); }
        if (d.comps.contains(AbilityType.RAGNAROK)) { eff(p, PotionEffectType.STRENGTH, 40, 1); eff(p, PotionEffectType.RESISTANCE, 40, 0); }
        if (d.comps.contains(AbilityType.RIFT)) { eff(p, PotionEffectType.SPEED, 40, 1); eff(p, PotionEffectType.SLOW_FALLING, 40, 0); }
        if (d.comps.contains(AbilityType.VOID)) { eff(p, PotionEffectType.RESISTANCE, 40, 0); eff(p, PotionEffectType.HASTE, 40, 1); }
        if (d.size() >= 3) eff(p, PotionEffectType.REGENERATION, 40, 0);
    }

    private void debuff(Domain d, Player p) {
        eff(p, PotionEffectType.SLOWNESS, 60, d.size() == 1 ? 1 : Math.min(3, d.size()));
        if (d.comps.contains(AbilityType.RAGNAROK)) eff(p, PotionEffectType.WEAKNESS, 60, 0);
        if (d.comps.contains(AbilityType.RIFT)) eff(p, PotionEffectType.NAUSEA, 100, 0);
        if (d.comps.contains(AbilityType.VOID)) eff(p, PotionEffectType.DARKNESS, 60, 0);
        if (d.comps.contains(AbilityType.RAGNAROK) || d.comps.contains(AbilityType.VOID))
            pl.profile(p).weakenedUntil = System.currentTimeMillis() + 3000;
    }

    // ------------------------------------------------------------ bitiş
    private void end(Domain d) {
        DomainVisuals.cleanup(d);
        for (UUID id : d.inside) { Player p = Bukkit.getPlayer(id); if (p != null) leave(p); }
        Fx.snd(d.center, Sound.BLOCK_GLASS_BREAK, 10f, 0.5f);
        Fx.snd(d.center, Sound.ENTITY_ENDER_DRAGON_FLAP, 8f, 0.5f);
        Tasks.repeat(12, i -> Fx.ring(d.center.clone().add(0, 0.5, 0), d.radius * (1 - i / 12.0), 90, 0,
                q -> Fx.dust(DomainVisuals.gl(d, q), Fx.GOLD, 2f)), null);
        for (UUID id : d.owners) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) Util.msg(p, "<gray>Domain çöktü: " + d.colored(d.name));
        }
    }

    public void forceEndAll() {
        for (Domain d : active) end(d);
        active.clear();
        for (Pending pd : pending) for (UUID id : pd.casters) { Player p = Bukkit.getPlayer(id); if (p != null) unlock(p); }
        pending.clear();
    }

    public void shutdown() { forceEndAll(); }

    public void onQuit(Player p) {
        for (Pending pd : pending) if (pd.casters.remove(p.getUniqueId())) unlock(p);
        leave(p);
        for (Domain d : active) d.inside.remove(p.getUniqueId());
    }
}
