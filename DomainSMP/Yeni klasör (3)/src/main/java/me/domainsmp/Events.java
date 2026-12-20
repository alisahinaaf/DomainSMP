package me.domainsmp;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public final class Events implements Listener {
    private final DomainSMP pl;
    public Events(DomainSMP pl) { this.pl = pl; }

    private boolean isDim(World w) { return w != null && w == DimensionWorld.get(); }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        pl.load(p);
        Bukkit.getScheduler().runTaskLater(pl, () -> { if (p.isOnline()) pl.domains.onJoin(p); }, 5L);
        Bukkit.getScheduler().runTaskLater(pl, () -> { if (p.isOnline()) Vfx.sendPack(p); }, 20L);
        Bukkit.getScheduler().runTaskLater(pl, () -> { if (p.isOnline() && pl.profile(p).type != null) Util.msg(p, "<gray>Yeteneklerini öğrenmek için: <yellow>/domain help"); }, 60L);
    }

    @EventHandler
    public void onPack(PlayerResourcePackStatusEvent e) {
        Vfx.setReady(e.getPlayer(), e.getStatus() == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Vfx.forget(e.getPlayer());
        pl.domains.onQuit(e.getPlayer());
        pl.abilities.restoreFlight(e.getPlayer());
        pl.save(e.getPlayer());
        pl.unload(e.getPlayer());
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        String kind = Items.kind(e.getItem());
        if (kind == null) return;
        Action a = e.getAction();
        Player p = e.getPlayer();
        if (a == Action.LEFT_CLICK_AIR || a == Action.LEFT_CLICK_BLOCK) {
            if (kind.equals("ACTIVE") && pl.domains.control(p, p.isSneaking())) e.setCancelled(true);
            return;
        }
        if (a != Action.RIGHT_CLICK_AIR && a != Action.RIGHT_CLICK_BLOCK) return;
        e.setUseItemInHand(Event.Result.DENY);
        if (kind.equals("ACTIVE")) pl.abilities.cast(p, p.isSneaking() ? 2 : 1);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        ItemStack st = e.getItemDrop().getItemStack();
        String kind = Items.kind(st);
        if (kind == null) return;
        e.setCancelled(true);
        AbilityType t = Items.typeOf(st);
        if (t == null) return;
        if (t.hasDomain) pl.domains.tryActivate(e.getPlayer());
        else pl.awakened.awaken(e.getPlayer());
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        if (Items.isKit(e.getItemInHand())) { e.setCancelled(true); return; }
        if (isDim(e.getBlock().getWorld()) && !e.getPlayer().hasPermission("domainsmp.admin")) e.setCancelled(true);
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        if (isDim(e.getBlock().getWorld()) && !e.getPlayer().hasPermission("domainsmp.admin")) e.setCancelled(true);
    }

    @EventHandler
    public void onSpawn(CreatureSpawnEvent e) {
        if (isDim(e.getLocation().getWorld())) e.setCancelled(true);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (e.getView().getTopInventory().getType() == InventoryType.CRAFTING) return;
        ItemStack hotbar = null;
        if (e.getClick() == ClickType.NUMBER_KEY && e.getHotbarButton() >= 0)
            hotbar = e.getWhoClicked().getInventory().getItem(e.getHotbarButton());
        if (Items.isKit(e.getCurrentItem()) || Items.isKit(e.getCursor()) || Items.isKit(hotbar)) {
            if (e.getClickedInventory() != e.getWhoClicked().getInventory() || e.isShiftClick()
                    || e.getClick() == ClickType.NUMBER_KEY || Items.isKit(e.getCursor())) e.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getType() == InventoryType.CRAFTING) return;
        if (Items.isKit(e.getOldCursor())) e.setCancelled(true);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        e.getDrops().removeIf(Items::isKit);
        Profile pr = pl.profile(e.getEntity());
        pr.ult *= 0.5;
        pr.empowered = false;
        pr.stacks = 0;
        pl.domains.onDeath(e.getEntity());
        pl.abilities.restoreFlight(e.getEntity());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            Profile pr = pl.profile(p);
            if (pr.type != null) Items.ensureKit(p, pr.type);
        }, 2L);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        long now = System.currentTimeMillis();
        double mul = 1.0;
        if (e.getEntity() instanceof Player v) {
            Profile vp = pl.profile(v);
            if (vp.eclipseUntil > now) mul *= 1.25;
            mul *= pl.domains.incoming(v);
        }
        Entity dmgr = e.getDamager();
        if (dmgr instanceof Projectile pj && pj.getShooter() instanceof Player sp) dmgr = sp;
        Player healer = null;
        if (dmgr instanceof Player a && !Abilities.inAbility) {
            Profile ap = pl.profile(a);
            if (ap.type != null) {
                if (ap.type.hasDomain) ap.addUlt(pl.getConfig().getDouble("ultimate.charge-per-hit", 2.5));
                if (ap.type == AbilityType.EXECUTION && ap.passiveOn) {
                    pl.abilities.stack(ap, a);
                    Domain d = pl.domains.ownerDomain(a);
                    if (d != null && d.comps.contains(AbilityType.EXECUTION))
                        DomainVisuals.crack(e.getEntity().getLocation(), Color.fromRGB(225, 25, 35));
                }
                if (ap.type == AbilityType.BLOOD_MOON && ap.passiveOn) mul *= 1 + pl.abilities.lunarBonus(a);
                if (ap.overdriveUntil > now && e.getEntity() instanceof LivingEntity lv) pl.abilities.overdriveWave(a, lv);
                if (ap.eclipseUntil > now) healer = a;
                if (ap.awakenUntil > now && e.getEntity() instanceof Player vo && pl.domains.ownerDomain(vo) != null) mul *= 1.5;
            }
        }
        if (mul != 1.0) e.setDamage(e.getDamage() * mul);
        if (healer != null) pl.abilities.healPlayer(healer, e.getFinalDamage() * 0.25);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFall(EntityDamageEvent e) {
        if (e.getCause() != EntityDamageEvent.DamageCause.FALL || !(e.getEntity() instanceof Player p)) return;
        if (isDim(p.getWorld())) { e.setCancelled(true); return; }
        Profile pr = pl.profile(p);
        if (pr.noFallUntil > System.currentTimeMillis()) { e.setCancelled(true); return; }
        if (pr.passiveOn && (pr.type == AbilityType.PHANTOM || pr.type == AbilityType.RIFT)) e.setDamage(e.getDamage() * 0.5);
    }

    @EventHandler
    public void onFallingBlock(EntityChangeBlockEvent e) {
        if (e.getEntity() instanceof FallingBlock && isDim(e.getBlock().getWorld())) { e.setCancelled(true); e.getEntity().remove(); }
    }

    @EventHandler
    public void onPortal(PlayerPortalEvent e) {
        if (isDim(e.getFrom().getWorld())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        Player p = e.getPlayer();
        World dim = DimensionWorld.get();
        if (dim != null && e.getTo() != null && !pl.domains.internalTp && !p.hasPermission("domainsmp.admin")) {
            boolean leaving = e.getFrom().getWorld() == dim && e.getTo().getWorld() != dim;
            boolean entering = e.getFrom().getWorld() != dim && e.getTo().getWorld() == dim;
            if (leaving || entering) {
                e.setCancelled(true);
                Util.bar(p, "<red>Domain'den kaçış yok!");
                return;
            }
        }
        PlayerTeleportEvent.TeleportCause c = e.getCause();
        if (c != PlayerTeleportEvent.TeleportCause.ENDER_PEARL && c != PlayerTeleportEvent.TeleportCause.CHORUS_FRUIT) return;
        if (pl.domains.teleportBlocked(p)) {
            e.setCancelled(true);
            Util.bar(p, "<red>Domain ışınlanmayı kısıtlıyor!");
        }
    }
}
