package me.domainsmp;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class DomainSMP extends JavaPlugin {
    private static DomainSMP inst;
    private final Map<UUID, Profile> profiles = new HashMap<>();
    public DomainManager domains;
    public Abilities abilities;
    public Awakened awakened;
    private NamespacedKey keyType, keyUlt;

    public static DomainSMP get() { return inst; }

    @Override
    public void onEnable() {
        inst = this;
        saveDefaultConfig();
        if (getConfig().getInt("config-version", 1) < 2) { saveResource("config.yml", true); reloadConfig(); }
        Fx.configure(getConfig());
        Items.init(this);
        keyType = new NamespacedKey(this, "ability_type");
        keyUlt = new NamespacedKey(this, "ult_charge");
        domains = new DomainManager(this);
        abilities = new Abilities(this);
        awakened = new Awakened(this, abilities);
        getServer().getPluginManager().registerEvents(new Events(this), this);
        DomainCommand cmd = new DomainCommand(this);
        getCommand("domain").setExecutor(cmd);
        getCommand("domain").setTabCompleter(cmd);
        for (Player p : Bukkit.getOnlinePlayers()) load(p);
        Bukkit.getScheduler().runTask(this, () -> DimensionWorld.init(this));
        new BukkitRunnable() {
            int t = 0;
            @Override public void run() { t++; domains.tick(); mainTick(t); }
        }.runTaskTimer(this, 1L, 1L);
        getLogger().info("Domain SMP aktif!");
    }

    @Override
    public void onDisable() {
        if (domains != null) domains.shutdown();
        if (abilities != null) abilities.restoreAllFlight();
        for (Player p : Bukkit.getOnlinePlayers()) {
            save(p);
            Profile pr = profiles.get(p.getUniqueId());
            if (pr != null && pr.bar != null) p.hideBossBar(pr.bar);
        }
    }

    // ------------------------------------------------ profil
    public Profile profile(Player p) { return profiles.computeIfAbsent(p.getUniqueId(), Profile::new); }

    public void load(Player p) {
        Profile pr = profile(p);
        String ty = p.getPersistentDataContainer().get(keyType, PersistentDataType.STRING);
        pr.type = AbilityType.parse(ty);
        Double u = p.getPersistentDataContainer().get(keyUlt, PersistentDataType.DOUBLE);
        pr.ult = u == null ? 0 : u;
        if (pr.type != null) Items.ensureKit(p, pr.type);
        updateBar(p, pr);
    }

    public void save(Player p) {
        Profile pr = profiles.get(p.getUniqueId());
        if (pr == null) return;
        if (pr.type == null) p.getPersistentDataContainer().remove(keyType);
        else p.getPersistentDataContainer().set(keyType, PersistentDataType.STRING, pr.type.name());
        p.getPersistentDataContainer().set(keyUlt, PersistentDataType.DOUBLE, pr.ult);
    }

    public void unload(Player p) {
        Profile pr = profiles.remove(p.getUniqueId());
        if (pr != null && pr.bar != null) p.hideBossBar(pr.bar);
    }

    public void updateBar(Player p, Profile pr) {
        if (pr.type == null) {
            if (pr.bar != null) { p.hideBossBar(pr.bar); pr.bar = null; }
            return;
        }
        if (pr.bar == null) {
            pr.bar = BossBar.bossBar(Component.empty(), 0f, BossBar.Color.PURPLE, BossBar.Overlay.NOTCHED_10);
            p.showBossBar(pr.bar);
        }
        boolean ready = pr.ult >= 100;
        pr.bar.progress((float) Math.max(0, Math.min(1, pr.ult / 100.0)));
        pr.bar.color(ready ? BossBar.Color.GREEN : BossBar.Color.PURPLE);
        pr.bar.name(Util.mm(pr.type.tag() + "<bold>" + (pr.type.hasDomain ? pr.type.domain : "UYANIŞ") + "</bold> "
                + (ready ? "<green><bold>HAZIR! <gray>Eşyayı yere at (Q)" : "<gray>" + (int) pr.ult + "%")));
    }

    // ------------------------------------------------ ana döngü
    private void mainTick(int t) {
        double rate = getConfig().getDouble("ultimate.charge-per-second", 0.9) / 20.0;
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            Profile pr = profiles.get(p.getUniqueId());
            if (pr == null || pr.type == null || p.isDead()) continue;
            if (!domains.isCasting(p) && !domains.ownsActive(p) && pr.awakenUntil < now) pr.addUlt(rate);
            if (t % 4 == 0) passive(p, pr, now);
            if (t % 5 == 0) {
                updateBar(p, pr);
                if (Items.isActive(p.getInventory().getItemInMainHand())) {
                    AbilityType ty = pr.type;
                    Util.bar(p, ty.tag() + "<bold>" + ty.a1 + "</bold> " + cd(pr, "A1", now)
                            + " <dark_gray>|</dark_gray> " + ty.tag() + "<bold>" + ty.a2 + "</bold> " + cd(pr, "A2", now)
                            + (pr.empowered ? " <gold>⚡GÜÇLENDİ" : (pr.stacks > 0 ? " <gray>[" + pr.stacks + "]" : "")));
                }
            }
        }
    }

    private String cd(Profile pr, String key, long now) {
        long u = pr.cd.getOrDefault(key, 0L);
        return u <= now ? "<green>✔</green>" : "<red>" + String.format("%.1f", (u - now) / 1000.0) + "s</red>";
    }

    private void passive(Player p, Profile pr, long now) {
        AbilityType t = pr.type;
        pr.passiveOn = Items.hasPassive(p, t);
        if (!pr.passiveOn) return;
        org.bukkit.Location l = p.getLocation().add(0, 1, 0);
        if (pr.empowered)
            Fx.ring(p.getLocation().add(0, 0.2, 0), 1.3, 16, now / 200.0, q -> Fx.dust(q, t.color, 1.4f));
        switch (t) {
            case EXECUTION -> Fx.dust(l, 2 + pr.stacks, 0.5, Fx.RED, 1.1f);
            case RAGNAROK -> Fx.dust(l, 2, 0.5, Fx.GOLD, 1.1f);
            case RIFT -> {
                Fx.dust(l, 3, 0.6, Fx.PURPLE, 1f);
                Fx.part(l, Particle.PORTAL, 2, 0.5, 0.2);
                for (LivingEntity e : Util.targets(p.getLocation(), 4, p))
                    e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 25, 0, true, false, false));
            }
            case VOID -> {
                Fx.dust(l, 3, 0.5, Fx.BLK, 1.3f);
                if (now < pr.auraUntil) Fx.trans(l, 6, 0.6, Fx.PURPLE, Fx.BLK, 1.4f);
                for (LivingEntity e : Util.targets(p.getLocation(), 5, p))
                    e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 25, 0, true, false, false));
            }
            case INFERNO -> {
                p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 40, 0, true, false, false));
                if (now < pr.auraUntil) {
                    Fx.part(l, Particle.FLAME, 6, 0.5, 0.02);
                    Fx.part(l, Particle.SOUL_FIRE_FLAME, 3, 0.5, 0.02);
                }
            }
            case OBLIVION -> {
                if (pr.stacks > 0) Fx.trans(l, 2 * pr.stacks, 0.5, Fx.PURPLE, Fx.BLK, 1.2f);
            }
            case PHANTOM -> {
                PotionEffect pe = p.getPotionEffect(PotionEffectType.SLOWNESS);
                if (pe != null && pe.getDuration() <= 100 && !domains.insideEnemy(p)) p.removePotionEffect(PotionEffectType.SLOWNESS);
                Vector vel = p.getVelocity();
                if (vel.lengthSquared() > 0.01) Fx.part(l, Particle.SOUL, 1, 0.3, 0.01);
                Fx.dust(l, 1, 0.4, Fx.ICE, 1f);
            }
            case BLOOD_MOON -> Fx.dust(l, 1 + (int) (abilities.lunarBonus(p) * 16), 0.5, Fx.RED, 1.2f);
        }
    }
}
