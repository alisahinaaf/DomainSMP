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
    public Skills skills;
    private NamespacedKey keyType, keyUlt;

    public static DomainSMP get() { return inst; }

    @Override
    public void onEnable() {
        inst = this;
        saveDefaultConfig();
        if (getConfig().getInt("config-version", 1) < 4) { saveResource("config.yml", true); reloadConfig(); }
        Fx.configure(getConfig());
        Vfx.init(this);
        Items.init(this);
        keyType = new NamespacedKey(this, "ability_type");
        keyUlt = new NamespacedKey(this, "ult_charge");
        domains = new DomainManager(this);
        abilities = new Abilities(this);
        awakened = new Awakened(this, abilities);
        skills = new Skills(this, abilities);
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
        getLogger().info("Domain SMP v6.0.0 aktif! (/domain preview list)");
    }

    @Override
    public void onDisable() {
        if (domains != null) domains.shutdown();
        if (abilities != null) abilities.restoreAllFlight();
        Vfx.clearAll();
        for (Player p : Bukkit.getOnlinePlayers()) {
            save(p);
            Profile pr = profiles.get(p.getUniqueId());
            if (pr != null) clearBars(p, pr);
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
        if (pr != null) clearBars(p, pr);
    }

    private BossBar mkBar(Player p, BossBar cur, BossBar.Color col) {
        if (cur == null) { cur = BossBar.bossBar(Component.empty(), 0f, col, BossBar.Overlay.PROGRESS); p.showBossBar(cur); }
        else cur.color(col);
        return cur;
    }

    private BossBar dropBar(Player p, BossBar b) { if (b != null) p.hideBossBar(b); return null; }

    public void clearBars(Player p, Profile pr) {
        pr.barCharge = dropBar(p, pr.barCharge);
        pr.barDom = dropBar(p, pr.barDom);
        pr.barCd1 = dropBar(p, pr.barCd1);
        pr.barCd2 = dropBar(p, pr.barCd2);
    }

    private static float clamp01(double v) { return (float) Math.max(0, Math.min(1, v)); }

    public void updateBar(Player p, Profile pr) {
        AbilityType ty = pr.type;
        if (ty == null) { clearBars(p, pr); return; }
        long now = System.currentTimeMillis();
        Domain dom = domains.insideDomainOf(p);
        if (dom != null) {
            pr.barCharge = dropBar(p, pr.barCharge);
            pr.barDom = mkBar(p, pr.barDom, BossBar.Color.RED);
            pr.barDom.progress(clamp01(1.0 - (double) dom.age / dom.duration));
            pr.barDom.name(Util.mm("<red><bold>" + dom.name + " <white>" + Math.max(0, (dom.duration - dom.age) / 20) + "sn"));
        } else if (!ty.hasDomain && pr.awakenUntil > now) {
            int secs = getConfig().getInt("awakening.duration-seconds", 20);
            pr.barCharge = dropBar(p, pr.barCharge);
            pr.barDom = mkBar(p, pr.barDom, BossBar.Color.YELLOW);
            pr.barDom.progress(clamp01((pr.awakenUntil - now) / (secs * 1000.0)));
            pr.barDom.name(Util.mm(ty.tag() + "<bold>UYANIŞ <white>" + ((pr.awakenUntil - now) / 1000) + "sn"));
        } else {
            pr.barDom = dropBar(p, pr.barDom);
            boolean ready = pr.ult >= 100;
            pr.barCharge = mkBar(p, pr.barCharge, ready ? BossBar.Color.GREEN : BossBar.Color.PURPLE);
            pr.barCharge.progress(clamp01(pr.ult / 100.0));
            pr.barCharge.name(Util.mm(ready ? "<green><bold>HAZIR <gray>(Q)" : "<gray>" + (int) pr.ult + "%"));
        }
        boolean aw = !ty.hasDomain && pr.awakenUntil > now;
        pr.barCd1 = cdBar(p, pr.barCd1, pr, now, (aw ? "W" : "A") + "1", "1", BossBar.Color.BLUE);
        pr.barCd2 = cdBar(p, pr.barCd2, pr, now, (aw ? "W" : "A") + "2", "2", BossBar.Color.WHITE);
    }

    private BossBar cdBar(Player p, BossBar cur, Profile pr, long now, String key, String label, BossBar.Color col) {
        long rem, total;
        String extra = "";
        if (key.equals("A2") && pr.type == AbilityType.RIFT && pr.riftCharges < 2) {
            rem = pr.riftRecharge - now;
            total = Math.max(1, pr.riftTotal);
            extra = " <light_purple>" + pr.riftCharges + "/2";
        } else {
            rem = pr.cd.getOrDefault(key, 0L) - now;
            total = Math.max(1, pr.cdTotal.getOrDefault(key, 1L));
        }
        if (rem <= 0) return dropBar(p, cur);
        cur = mkBar(p, cur, col);
        cur.progress(clamp01(rem / (double) total));
        cur.name(Util.mm("<gray>" + label + " <white>" + String.format("%.1f", rem / 1000.0) + "s" + extra));
        return cur;
    }

    // ------------------------------------------------ ana döngü
    private void mainTick(int t) {
        double rate = getConfig().getDouble("ultimate.charge-per-second", 0.9) / 20.0;
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            Profile pr = profiles.get(p.getUniqueId());
            if (pr == null || pr.type == null || p.isDead()) continue;
            if (!domains.isCasting(p) && !domains.ownsActive(p) && pr.awakenUntil < now) pr.addUlt(pr.type.hasDomain ? rate : rate * 1.6);
            if (t % 4 == 0) passive(p, pr, now);
            if (t % 5 == 0) {
                updateBar(p, pr);
                if (Items.isActive(p.getInventory().getItemInMainHand())) {
                    AbilityType ty = pr.type;
                    Util.bar(p, ty.tag() + "<bold>" + an(pr, ty, now, 1) + "</bold> " + cd(pr, "A1", now)
                            + " <dark_gray>|</dark_gray> " + ty.tag() + "<bold>" + an(pr, ty, now, 2) + "</bold> " + cd2(pr, now)
                            + (pr.empowered ? " <gold>⚡GÜÇLENDİ" : (pr.stacks > 0 ? " <gray>[" + pr.stacks + "]" : "")));
                }
            }
        }
    }

    private String cd(Profile pr, String key, long now) {
        if (pr.awakenUntil > now && pr.type != null && !pr.type.hasDomain) key = "W" + key.substring(1);
        long u = pr.cd.getOrDefault(key, 0L);
        return u <= now ? "<green>✔</green>" : "<red>" + String.format("%.1f", (u - now) / 1000.0) + "s</red>";
    }

    private void passive(Player p, Profile pr, long now) {
        AbilityType t = pr.type;
        pr.passiveOn = Items.hasPassive(p, t);
        if (!pr.passiveOn) return;
        switch (t) {
            case RIFT -> {
                for (LivingEntity e : Util.targets(p.getLocation(), 4, p))
                    e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 25, 0, true, false, false));
            }
            case VOID -> {
                for (LivingEntity e : Util.targets(p.getLocation(), 5, p))
                    e.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 25, 0, true, false, false));
            }
            case INFERNO -> p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 40, 0, true, false, false));
            case PHANTOM -> {
                PotionEffect pe = p.getPotionEffect(PotionEffectType.SLOWNESS);
                if (pe != null && pe.getDuration() <= 100 && !domains.insideEnemy(p)) p.removePotionEffect(PotionEffectType.SLOWNESS);
            }
            default -> {}
        }
    }

    private String an(Profile pr, AbilityType ty, long now, int slot) {
        if (pr.awakenUntil > now && !ty.hasDomain) return Awakened.skillNames(ty)[slot - 1];
        return slot == 1 ? ty.a1 : ty.a2;
    }

    private String cd2(Profile pr, long now) {
        if (pr.type == AbilityType.RIFT && pr.awakenUntil <= now) {
            if (pr.riftCharges >= 2) return "<light_purple>2/2</light_purple>";
            long u = pr.riftCharges <= 0 ? pr.riftRecharge : pr.cd.getOrDefault("A2", 0L);
            return "<light_purple>" + pr.riftCharges + "/2</light_purple>" + (pr.riftCharges <= 0 && u > now ? " <red>" + String.format("%.1f", (u - now) / 1000.0) + "s</red>" : "");
        }
        return cd(pr, "A2", now);
    }
}
