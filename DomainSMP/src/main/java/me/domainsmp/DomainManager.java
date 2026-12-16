package me.domainsmp;

import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.*;

public final class DomainManager {
    private final DomainSMP pl;
    public final List<Domain> active = new ArrayList<>();
    private final List<Pending> pending = new ArrayList<>();
    private final List<Domain> clearing = new ArrayList<>();
    private final Map<UUID, Long> blinkCd = new HashMap<>(), cmdCd = new HashMap<>(), padCd = new HashMap<>();
    public boolean internalTp = false;
    private final Map<UUID, Boolean> prevFlight = new HashMap<>();
    private final Map<UUID, Deque<String>> tours = new HashMap<>();
    private final NamespacedKey retKey;
    private static final Random R = new Random();

    private static final class Pending {
        final Location origin;
        int age;
        boolean clash;
        final List<UUID> casters = new ArrayList<>();
        Pending(Location o) { origin = o.clone(); }
    }

    public DomainManager(DomainSMP pl) { this.pl = pl; retKey = new NamespacedKey(pl, "domain_return"); }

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

    public Domain insideDomainOf(Player p) {
        for (Domain d : active) if (d.inside.contains(p.getUniqueId()) && d.center.getWorld() == p.getWorld()) return d;
        return null;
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
        if (pl.profile(victim).awakenUntil > System.currentTimeMillis()) return 1.0;
        for (Domain d : inside(victim)) {
            if (d.isOwner(victim.getUniqueId())) continue;
            int c = 0;
            if (d.comps.contains(AbilityType.EXECUTION)) c++;
            if (d.comps.contains(AbilityType.RAGNAROK)) c++;
            if (d.comps.contains(AbilityType.VOID)) c++;
            m *= 1 + 0.12 * c;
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
        World dim = DimensionWorld.get();
        if (dim == null) { Util.bar(p, "<red>Domain boyutu yüklenemedi (konsola bak)."); return false; }
        if (p.getWorld() == dim) { Util.bar(p, "<red>Domain'in içinde Domain açılamaz!"); return false; }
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
            join.clash = true;
            for (Player o : p.getWorld().getPlayers()) {
                if (o.getLocation().distance(join.origin) < 160) {
                    Util.msg(o, "<bold><red>⚡ DOMAIN ÇAKIŞMASI! <gray>" + p.getName() + " " + t.tag() + t.domain + " <gray>açıyor...");
                    o.playSound(o.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.MASTER, 2f, 0.5f);
                }
            }
        }
        join.casters.add(p.getUniqueId());
        int ct = castTicks() + 90;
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
            buildStep(d);
            DomainVisuals.render(d);
            if (d.age % 5 == 0) effects(d);
            if (d.age % 3 == 0) floor(d);
            DomainMechanics.tick(this, d);
            if (d.key.equals("RAGNAROK+RIFT+VOID") && d.arena.buildDone && d.age >= 120 && d.age % 20 == 0) shrink(d);
            if (d.age >= d.duration) { end(d); it.remove(); }
        }
        for (Iterator<Domain> it = clearing.iterator(); it.hasNext(); ) {
            Domain c = it.next();
            if (c.arena.clearTick(Math.max(200, c.arena.total() / 30))) { DimensionWorld.free(c.theme, c.slot); it.remove(); }
        }
    }

    private void buildStep(Domain d) {
        Arena a = d.arena;
        if (a.buildDone) return;
        boolean done = a.tick(Math.max(150, a.total() / 80));
        double fr = a.frontRadius();
        if (fr > 0 && d.age % 2 == 0) {
            List<AbilityType> cl = new ArrayList<>(d.comps);
            int[] ix = {0};
            Fx.ring(d.center.clone().add(0, 0.5, 0), fr, (int) Math.min(180, fr * 5 + 16), d.age * 0.2,
                    q -> { Fx.dust(q, cl.get((ix[0]++) % cl.size()).color, 2.6f); if (ix[0] % 6 == 0) Fx.part(q, Particle.END_ROD, 1, 0.1, 0.1); });
        }
        if (done) {
            a.buildDone = true;
            Fx.snd(d.center, Sound.ENTITY_ENDER_DRAGON_GROWL, 6f, 0.6f);
            Fx.snd(d.center, Sound.BLOCK_BEACON_ACTIVATE, 6f, 0.5f);
        }
    }

    private void shrink(Domain d) {
        double f = 1 - (double) (d.age - 120) / Math.max(1, d.duration - 120);
        double r = 10 + 38 * Math.max(0, f);
        int n = d.arena.shrink(r, true);
        if (n > 0) {
            Fx.snd(d.center, Sound.ENTITY_GENERIC_EXPLODE, 5f, 0.5f);
            Fx.ring(d.center.clone().add(0, 0.5, 0), r, 120, 0, q -> { Fx.dust(q, Fx.GOLD, 2.6f); Fx.part(q, Particle.ASH, 3, 0.5, 0.05); });
            for (UUID id : d.inside) { Player p = Bukkit.getPlayer(id); if (p != null) Util.bar(p, "<red><bold>Gerçeklik çöküyor! <gray>Alan daralıyor..."); }
        }
    }

    // ------------------------------------------------------------ cast & çakışma
    private boolean tickPending(Pending pd) {
        pd.age++;
        List<Player> cs = casters(pd);
        if (cs.isEmpty()) return false;
        int base = castTicks();
        int total = pd.clash ? base + 40 : base;
        double prog = Math.min(1.0, pd.age / (double) base);
        double Rr = 4 + 24.0 * prog;
        List<Color> cols = new ArrayList<>();
        for (Player p : cs) cols.add(pl.profile(p).type.color);
        int[] cnt = {0};
        Fx.ring(pd.origin.clone().add(0, 0.3, 0), Rr, 70, pd.age * 0.05, q -> Fx.dust(q, cols.get((cnt[0]++) % cols.size()), 2f));
        for (Player p : cs) {
            AbilityType t = pl.profile(p).type;
            Location b = p.getLocation();
            Fx.column(b, Math.min(pd.age, base) * 0.45, 0.8, q -> Fx.dust(q, t.color, 2.2f));
            double a = pd.age * 0.4;
            for (int k = 0; k < 3; k++)
                Fx.part(b.clone().add(Math.cos(a + k * 2.09) * 1.4, (pd.age * 0.15) % 4, Math.sin(a + k * 2.09) * 1.4), Particle.END_ROD, 1, 0.05, 0.01);
            Fx.ring(b.clone().add(0, 0.1, 0), 3, 30, -pd.age * 0.1, q -> Fx.dust(q, t.color, 1.6f));
        }
        if (pd.age == 35) Fx.snd(pd.origin, Sound.ENTITY_ENDER_DRAGON_GROWL, 6f, 0.6f);
        if (pd.clash && cs.size() >= 2) clashVisual(pd, cs, base);
        if (pd.age >= total) { resolve(pd, cs); return false; }
        return true;
    }

    private void clashVisual(Pending pd, List<Player> cs, int base) {
        int t = pd.age;
        double mx = 0, my = 0, mz = 0;
        for (Player p : cs) { mx += p.getLocation().getX(); my += p.getLocation().getY(); mz += p.getLocation().getZ(); }
        Location mid = new Location(cs.get(0).getWorld(), mx / cs.size(), my / cs.size() + 9, mz / cs.size());
        double ph = Math.min(1.0, t / (double) (base + 40));
        int i = 0;
        for (Player p : cs) {
            Color col = pl.profile(p).type.color;
            Location from = p.getLocation().add(0, 2, 0);
            Vector dir = mid.toVector().subtract(from.toVector());
            double len = dir.length();
            if (len > 0.5) {
                Fx.line(from, mid, 1.0, q -> Fx.dust(q, col, 2.2f));
                Fx.helix(from, dir, len, 1.3, 6, t * 0.3, 70, q -> Fx.dust(q, col, 1.6f));
            }
            Fx.ringTilt(mid, (2 + 9 * ph) * 1.5, 50, t * 0.15 + i * 2, 0.3 * (i + 1), 0.5 * i, q -> Fx.dust(q, col, 2.4f));
            i++;
        }
        double r = 2 + 9 * ph;
        Fx.sphere(mid, r, 90, t * 0.2, q -> Fx.dust(q, Fx.WHITE, 3f));
        Fx.part(mid, Particle.END_ROD, 6, r * 0.5, 0.1);
        if (t % 8 == 0) {
            Tasks.repeat(10, k -> Fx.ring(mid, (k + 1) * 4.0, 70, 0, q -> Fx.dust(q, Fx.WHITE, 2f)), null);
            Fx.snd(mid, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 5f, 0.6f);
        }
        if (t % 3 == 0) {
            Location g = mid.clone().add((R.nextDouble() - 0.5) * 60, -30 - R.nextDouble() * 10, (R.nextDouble() - 0.5) * 60);
            Fx.line(mid, g, 1.2, q -> { Fx.part(q, Particle.END_ROD, 1, 0.05, 0); Fx.dust(q, Fx.WHITE, 1.6f); });
        }
        if (t == base + 1) {
            for (Player o : mid.getWorld().getPlayers())
                if (o.getLocation().distance(mid) < 150) {
                    o.showTitle(Title.title(Util.mm("<bold><gradient:#ff2a2a:#ffffff:#b04dff>⚡ ÇAKIŞMA ⚡"), Util.mm("<gray>Gerçeklikler birbirine giriyor..."),
                            Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(400))));
                }
            Fx.snd(mid, Sound.ENTITY_WARDEN_SONIC_BOOM, 10f, 0.5f);
        }
    }

    // ------------------------------------------------------------ çözümleme: arena kur + yakala + ışınla
    void teleportTo(Player p, Location to) {
        internalTp = true;
        try { p.teleport(to); } finally { internalTp = false; }
        p.setFallDistance(0);
        p.setVelocity(new Vector(0, 0, 0));
    }

    private void resolve(Pending pd, List<Player> cs) {
        World dim = DimensionWorld.get();
        if (dim == null) { for (Player p : cs) unlock(p); return; }
        EnumSet<AbilityType> comps = EnumSet.noneOf(AbilityType.class);
        List<UUID> owners = new ArrayList<>();
        for (Player p : cs) { comps.add(pl.profile(p).type); owners.add(p.getUniqueId()); }
        LinkedHashSet<Player> cap = new LinkedHashSet<>(cs);
        double capR = 60;
        for (Player o : pd.origin.getWorld().getPlayers()) {
            if (o.getGameMode() == GameMode.SPECTATOR || o.isDead() || o.getWorld() == dim) continue;
            for (Player c : cs) {
                if (c.getWorld() != o.getWorld()) continue;
                if (Math.hypot(c.getLocation().getX() - o.getLocation().getX(), c.getLocation().getZ() - o.getLocation().getZ()) <= capR) { cap.add(o); break; }
            }
        }
        for (Player p : cs) unlock(p);
        launch(comps, owners, cap, 0, false);
        for (Player p : cs) pl.profile(p).stacks = 0;
    }

    private Domain launch(EnumSet<AbilityType> comps, List<UUID> owners, Collection<Player> cap, int durTicks, boolean preview) {
        World dim = DimensionWorld.get();
        String key = DomainDefs.keyOf(comps);
        int theme = DomainDefs.theme(key), slot = DimensionWorld.alloc(theme);
        Location center = DimensionWorld.center(theme, slot);
        Domain d = DomainDefs.create(pl, comps, owners, center, durTicks);
        d.theme = theme;
        d.slot = slot;
        d.preview = preview;
        Arena a = new Arena(dim, center.getBlockX(), DimensionWorld.FLOOR_Y, center.getBlockZ());
        ArenaBuilders.build(a, d);
        a.launch();
        a.placeSpawnPads();
        d.arena = a;

        List<Location> es = new ArrayList<>(a.enemySpots);
        Collections.shuffle(es, R);
        int ei = 0, oi = 0;
        List<Player> ownerPlayers = new ArrayList<>();
        for (Player p : cap) {
            Location from = p.getLocation().clone();
            Fx.flash(from);
            Fx.sphere(from.clone().add(0, 1, 0), 2.5, 50, 0, q -> Fx.dust(q, Fx.WHITE, 2.2f));
            Fx.snd(from, Sound.ENTITY_ENDERMAN_TELEPORT, 3f, 0.5f);
            boolean owner = owners.contains(p.getUniqueId());
            Location to;
            if (owner) {
                AbilityType ty = pl.profile(p).type;
                if (ty == null || !comps.contains(ty)) ty = comps.iterator().next();
                to = a.ownerByType.get(ty);
                if (to == null) to = a.ownerSpots.get(oi++ % a.ownerSpots.size());
                ownerPlayers.add(p);
            } else {
                to = es.isEmpty() ? a.ownerSpots.get(0) : es.get(ei++ % es.size());
            }
            to = to.clone();
            to.setDirection(center.toVector().subtract(to.toVector()));
            to.setPitch(0);
            saveReturn(p, from);
            d.returns.put(p.getUniqueId(), from);
            teleportTo(p, to);
            p.setPlayerTime(18000, false);
            p.setPlayerWeather(WeatherType.CLEAR);
            p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 50, 4, false, false, false));
            if (preview) {
                prevFlight.put(p.getUniqueId(), p.getAllowFlight());
                p.setAllowFlight(true);
                p.setFlying(true);
            }
            d.inside.add(p.getUniqueId());
        }
        active.add(d);
        announce(d, cap);
        for (Player p : ownerPlayers) {
            AbilityType ty = pl.profile(p).type;
            DomainMechanics.entrance(d, p, ty != null && comps.contains(ty) ? ty : comps.iterator().next());
        }
        return d;
    }

    // ------------------------------------------------------------ önizleme / tur
    private EnumSet<AbilityType> parseKey(String raw) {
        EnumSet<AbilityType> set = EnumSet.noneOf(AbilityType.class);
        for (String part : raw.toUpperCase().replace('_', '+').split("\\+")) {
            AbilityType t = AbilityType.parse(part);
            if (t == null || !t.hasDomain) return null;
            set.add(t);
        }
        return set.isEmpty() ? null : set;
    }

    public boolean startPreview(Player p, String raw, int seconds) {
        World dim = DimensionWorld.get();
        if (dim == null) return false;
        EnumSet<AbilityType> comps = parseKey(raw);
        if (comps == null) return false;
        if (p.getWorld() == dim) {
            for (Domain d : active) if (d.preview && d.owners.contains(p.getUniqueId())) d.age = d.duration;
            Tasks.later(50, () -> { if (p.isOnline() && p.getWorld() != dim) startPreview(p, raw, seconds); });
            return true;
        }
        launch(comps, new ArrayList<>(List.of(p.getUniqueId())), List.of(p), seconds * 20, true);
        return true;
    }

    public void startTour(Player p) {
        tours.put(p.getUniqueId(), new ArrayDeque<>(Arrays.asList(DomainDefs.ALL)));
        nextTour(p.getUniqueId());
    }

    private void nextTour(UUID id) {
        Player p = Bukkit.getPlayer(id);
        Deque<String> q = tours.get(id);
        if (p == null || q == null || q.isEmpty()) { tours.remove(id); return; }
        String k = q.poll();
        Util.msg(p, "<gray>Önizleme: <white>" + k + " <dark_gray>(" + q.size() + " kaldı)");
        startPreview(p, k, 40);
    }

    public void stopPreview(Player p) {
        tours.remove(p.getUniqueId());
        for (Domain d : active) if (d.preview && d.owners.contains(p.getUniqueId())) d.age = d.duration;
    }

    private void announce(Domain d, Collection<Player> cap) {
        Title title;
        if (d.size() == 4) {
            title = Title.title(Util.mm("<bold><gradient:#ff2a2a:#ffd43b:#b04dff>DOMAIN ZERO</gradient>"), Util.mm("<white><bold>THE FINAL REALITY"),
                    Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(4), Duration.ofMillis(800)));
        } else if (d.size() > 1) {
            title = Title.title(Util.mm("<bold><red>⚡ DOMAIN ÇAKIŞMASI ⚡"), Util.mm(d.colored(d.name)),
                    Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(600)));
        } else {
            title = Title.title(Util.mm("<bold><white>DOMAIN EXPANSION"), Util.mm(d.colored(d.name)),
                    Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(600)));
        }
        for (Player o : cap) {
            o.showTitle(title);
            if (d.size() == 4) Util.bar(o, "<bold><gradient:#ff2a2a:#b04dff>FOUR DOMAINS HAVE BECOME ONE");
            else if (!d.preview) Util.bar(o, "<gray>Sahip: Sol tık = platforma ışınlan  |  Shift+Sol tık = Domain komutu");
        }
        if (d.size() > 1 && !d.preview) Bukkit.broadcast(Util.mm("<dark_gray>[<red>Domain<dark_gray>] " + d.colored(d.name) + " <gray>açıldı!"));
        Fx.snd(d.center, Sound.ENTITY_WARDEN_SONIC_BOOM, 10f, 0.6f);
        Fx.snd(d.center, Sound.ENTITY_WITHER_SPAWN, 8f, 0.7f);
        if (d.size() >= 3) Fx.snd(d.center, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 10f, 0.5f);
        if (d.size() == 4) {
            Fx.snd(d.center, Sound.UI_TOAST_CHALLENGE_COMPLETE, 10f, 0.5f);
            Fx.snd(d.center, Sound.BLOCK_END_PORTAL_SPAWN, 10f, 0.6f);
        }
    }

    // ------------------------------------------------------------ etkiler
    private void eff(LivingEntity e, PotionEffectType t, int dur, int amp) {
        e.addPotionEffect(new PotionEffect(t, dur, amp, true, false, false));
    }

    private void effects(Domain d) {
        boolean pots = d.age % 10 == 0;
        for (UUID id : new ArrayList<>(d.inside)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            if (p.isDead() || p.getWorld() != d.center.getWorld()) { d.inside.remove(id); continue; }
            if (d.age % 100 == 0) p.setPlayerTime(18000, false);
            if (!pots) continue;
            if (d.isOwner(id)) ownerBuffs(d, p); else debuff(d, p);
        }
        if (d.age > 60 && d.age % 20 == 0) {
            boolean any = false;
            for (UUID id : d.owners) {
                Player o = Bukkit.getPlayer(id);
                if (o != null && o.isOnline() && !o.isDead() && d.inside.contains(id)) any = true;
            }
            if (!any) d.age = d.duration;
        }
    }

    private void ownerBuffs(Domain d, Player p) {
        eff(p, PotionEffectType.FIRE_RESISTANCE, 60, 0);
        if (d.comps.contains(AbilityType.EXECUTION)) { eff(p, PotionEffectType.SPEED, 40, 1); eff(p, PotionEffectType.STRENGTH, 40, 0); }
        if (d.comps.contains(AbilityType.RAGNAROK)) { eff(p, PotionEffectType.STRENGTH, 40, 1); eff(p, PotionEffectType.RESISTANCE, 40, 0); }
        if (d.comps.contains(AbilityType.RIFT)) eff(p, PotionEffectType.SPEED, 40, 1);
        if (d.comps.contains(AbilityType.VOID)) { eff(p, PotionEffectType.RESISTANCE, 40, 0); eff(p, PotionEffectType.HASTE, 40, 1); }
        if (d.size() >= 3) eff(p, PotionEffectType.REGENERATION, 40, 0);
    }

    private void debuff(Domain d, Player p) {
        if (pl.profile(p).awakenUntil > System.currentTimeMillis()) return;
        int amp = d.size() == 1 ? 0 : Math.min(2, d.size() - 1);
        eff(p, PotionEffectType.SLOWNESS, 60, amp);
        if (d.comps.contains(AbilityType.RAGNAROK)) eff(p, PotionEffectType.WEAKNESS, 60, 0);
        if (d.comps.contains(AbilityType.VOID)) eff(p, PotionEffectType.DARKNESS, 60, 0);
        if (d.comps.contains(AbilityType.RAGNAROK) || d.comps.contains(AbilityType.VOID))
            pl.profile(p).weakenedUntil = System.currentTimeMillis() + 3000;
    }

    // ------------------------------------------------------------ zemin mekanikleri: boşluk, zıplatıcılar, taht
    private void floor(Domain d) {
        Arena a = d.arena;
        long now = System.currentTimeMillis();
        for (UUID id : d.inside) {
            Player p = Bukkit.getPlayer(id);
            if (p == null || p.isDead() || p.getWorld() != a.w) continue;
            Location l = p.getLocation();
            boolean owner = d.isOwner(id);
            if (l.getY() < a.cy - 45) { rescue(d, p, owner); continue; }
            if (l.clone().subtract(0, 0.3, 0).getBlock().getType() == Material.SLIME_BLOCK && padCd.getOrDefault(id, 0L) < now) {
                padCd.put(id, now + 1200);
                Vector v = d.center.toVector().subtract(l.toVector()).setY(0);
                double hl = v.length();
                if (hl > 0.5) v.normalize().multiply(Math.min(1.5, 0.6 + hl * 0.025));
                v.setY(1.3);
                p.setVelocity(v);
                Fx.snd(l, Sound.ENTITY_SLIME_JUMP, 2f, 0.6f);
                Fx.ring(l.clone().add(0, 0.2, 0), 1.6, 24, 0, q -> Fx.dust(q, Fx.WHITE, 1.6f));
                Fx.part(l.clone().add(0, 1, 0), Particle.CLOUD, 12, 0.5, 0.1);
            }
            if (owner && a.throne != null && d.age % 9 == 0 && l.getWorld() == a.throne.getWorld() && l.distanceSquared(a.throne) < 25) {
                eff(p, PotionEffectType.STRENGTH, 60, 1);
                eff(p, PotionEffectType.REGENERATION, 60, 1);
                Fx.ring(l.clone().add(0, 0.2, 0), 1.2, 20, d.age * 0.2, q -> Fx.dust(q, Fx.GOLD, 1.5f));
            }
        }
    }

    private void rescue(Domain d, Player p, boolean owner) {
        Arena a = d.arena;
        Location to = owner || a.enemySpots.isEmpty() ? a.ownerSpots.get(0) : a.enemySpots.get(R.nextInt(a.enemySpots.size()));
        to = to.clone();
        to.setYaw(p.getLocation().getYaw());
        teleportTo(p, to);
        if (!owner && p.getHealth() > 7) p.damage(6);
        Util.bar(p, "<dark_purple>Hiçliğe düştün!");
        Fx.part(to.clone().add(0, 1, 0), Particle.REVERSE_PORTAL, 40, 0.6, 0.3);
    }

    // ------------------------------------------------------------ etkileşim: sol tık ışınlanma / Shift+sol tık komut
    public boolean control(Player p, boolean sneak) {
        Domain d = ownerDomain(p);
        AbilityType t = pl.profile(p).type;
        if (d == null || t == null || d.arena == null || !d.arena.buildDone && d.age < 20) return false;
        UUID id = p.getUniqueId();
        long now = System.currentTimeMillis();
        if (sneak) {
            long u = cmdCd.getOrDefault(id, 0L);
            if (u > now) { Util.bar(p, "<red>Domain komutu: " + String.format("%.1f", (u - now) / 1000.0) + "sn"); return true; }
            cmdCd.put(id, now + 6000);
            Location aim = Util.snapDown(Util.aimPoint(p, 50).add(0, 2, 0));
            DomainVisuals.command(d, p, aim, t);
            return true;
        }
        if (blinkCd.getOrDefault(id, 0L) > now) return false;
        Location eye = p.getEyeLocation();
        Vector look = eye.getDirection();
        Location best = null;
        double bd = 0.965;
        for (Location an : d.arena.anchors) {
            Vector to = an.clone().add(0, 1, 0).toVector().subtract(eye.toVector());
            double dist = to.length();
            if (dist < 4 || dist > 110) continue;
            double dot = to.normalize().dot(look);
            if (dot > bd) { bd = dot; best = an; }
        }
        if (best == null) return false;
        blinkCd.put(id, now + 1200);
        Location from = p.getLocation().clone();
        Location dst = best.clone();
        dst.setYaw(from.getYaw());
        dst.setPitch(from.getPitch());
        Color col = t.color;
        Fx.line(from.clone().add(0, 1, 0), dst.clone().add(0, 1, 0), 0.5, q -> { Fx.dust(q, col, 2f); Fx.part(q, Particle.END_ROD, 1, 0.05, 0); });
        Fx.part(from.clone().add(0, 1, 0), Particle.PORTAL, 50, 0.6, 0.6);
        Fx.snd(from, Sound.ENTITY_ENDERMAN_TELEPORT, 2f, 1.3f);
        teleportTo(p, dst);
        Fx.part(dst.clone().add(0, 1, 0), Particle.PORTAL, 50, 0.6, 0.6);
        Fx.ring(dst.clone().add(0, 0.2, 0), 2, 30, 0, q -> Fx.dust(q, col, 1.8f));
        Fx.snd(dst, Sound.ENTITY_ENDERMAN_TELEPORT, 2f, 1.6f);
        return true;
    }

    // ------------------------------------------------------------ bitiş: herkes eski yerine
    private void saveReturn(Player p, Location l) {
        p.getPersistentDataContainer().set(retKey, PersistentDataType.STRING,
                l.getWorld().getName() + ";" + l.getX() + ";" + l.getY() + ";" + l.getZ() + ";" + l.getYaw() + ";" + l.getPitch());
    }

    private Location loadReturn(Player p) {
        String s = p.getPersistentDataContainer().get(retKey, PersistentDataType.STRING);
        if (s == null) return null;
        String[] a = s.split(";");
        World w = a.length >= 6 ? Bukkit.getWorld(a[0]) : null;
        if (w == null) return null;
        try {
            return new Location(w, Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3]), Float.parseFloat(a[4]), Float.parseFloat(a[5]));
        } catch (NumberFormatException e) { return null; }
    }

    private void clearReturn(Player p) { p.getPersistentDataContainer().remove(retKey); }

    private void returnPlayer(Player p, Domain d) {
        Location r = d != null ? d.returns.get(p.getUniqueId()) : null;
        if (r == null) r = loadReturn(p);
        if (r == null || r.getWorld() == null) r = Bukkit.getWorlds().get(0).getSpawnLocation();
        Fx.flash(p.getLocation());
        teleportTo(p, r);
        clearReturn(p);
        Boolean pf = prevFlight.remove(p.getUniqueId());
        if (pf != null) {
            if (p.getGameMode() != GameMode.CREATIVE && p.getGameMode() != GameMode.SPECTATOR) p.setFlying(false);
            p.setAllowFlight(pf || p.getGameMode() == GameMode.CREATIVE);
        }
        p.resetPlayerTime();
        p.resetPlayerWeather();
        Fx.ring(r.clone().add(0, 0.2, 0), 2, 30, 0, q -> Fx.dust(q, Fx.WHITE, 1.8f));
        Fx.part(r.clone().add(0, 1, 0), Particle.END_ROD, 30, 0.6, 0.1);
        Util.msg(p, "<gray>Domain çöktü. Eski yerine döndün.");
    }

    private void end(Domain d) {
        for (UUID id : new ArrayList<>(d.inside)) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && p.isOnline() && !p.isDead() && p.getWorld() == d.center.getWorld()) returnPlayer(p, d);
        }
        d.inside.clear();
        for (UUID id : d.owners) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) Util.msg(p, "<gray>Domain çöktü: " + d.colored(d.name));
        }
        DomainVisuals.cleanup(d);
        d.arena.startClear();
        clearing.add(d);
        if (d.preview && !d.owners.isEmpty()) {
            UUID oid = d.owners.get(0);
            if (tours.containsKey(oid)) Tasks.later(60, () -> nextTour(oid));
        }
    }

    public void forceEndAll() {
        for (Domain d : new ArrayList<>(active)) end(d);
        active.clear();
        for (Pending pd : pending) for (UUID id : pd.casters) { Player p = Bukkit.getPlayer(id); if (p != null) unlock(p); }
        pending.clear();
    }

    public void shutdown() {
        forceEndAll();
        for (Domain c : clearing) { c.arena.clearNow(); DimensionWorld.free(c.theme, c.slot); }
        clearing.clear();
    }

    // ------------------------------------------------------------ oyuncu olayları
    public void onJoin(Player p) {
        World dim = DimensionWorld.get();
        if (dim == null || p.getWorld() != dim) return;
        for (Domain d : active) {
            if (d.inside.contains(p.getUniqueId())) { p.setPlayerTime(18000, false); return; }
        }
        returnPlayer(p, null);
    }

    public void onDeath(Player p) {
        for (Domain d : active) d.inside.remove(p.getUniqueId());
        clearReturn(p);
        p.resetPlayerTime();
        p.resetPlayerWeather();
    }

    public void onQuit(Player p) {
        Boolean pf = prevFlight.remove(p.getUniqueId());
        if (pf != null) { if (p.getGameMode() != GameMode.CREATIVE) p.setFlying(false); p.setAllowFlight(pf); }
        tours.remove(p.getUniqueId());
        for (Pending pd : pending) if (pd.casters.remove(p.getUniqueId())) unlock(p);
    }
}
