package me.domainsmp;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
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

    @EventHandler
    public void onJoin(PlayerJoinEvent e) { pl.load(e.getPlayer()); }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        pl.domains.onQuit(e.getPlayer());
        pl.save(e.getPlayer());
        pl.unload(e.getPlayer());
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        String kind = Items.kind(e.getItem());
        if (kind == null) return;
        Action a = e.getAction();
        if (a != Action.RIGHT_CLICK_AIR && a != Action.RIGHT_CLICK_BLOCK) return;
        e.setUseItemInHand(Event.Result.DENY);
        Player p = e.getPlayer();
        if (kind.equals("ACTIVE")) pl.abilities.cast(p, p.isSneaking() ? 2 : 1);
        else if (kind.equals("ULTIMATE")) Util.bar(p, "<gray>Domain'i açmak için çekirdeği <white>yere at (Q)");
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        String kind = Items.kind(e.getItemDrop().getItemStack());
        if (kind == null) return;
        e.setCancelled(true);
        if (kind.equals("ULTIMATE")) pl.domains.tryActivate(e.getPlayer());
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        if (Items.isKit(e.getItemInHand())) e.setCancelled(true);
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
                if (ap.overdriveUntil > now) {
                    Fx.part(e.getEntity().getLocation().add(0, 1, 0), org.bukkit.Particle.ENCHANTED_HIT, 15, 0.5, 0.2);
                    Fx.trans(e.getEntity().getLocation().add(0, 1, 0), 10, 0.5, Fx.PURPLE, Fx.BLK, 1.5f);
                }
            }
        }
        if (mul != 1.0) e.setDamage(e.getDamage() * mul);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFall(EntityDamageEvent e) {
        if (e.getCause() != EntityDamageEvent.DamageCause.FALL || !(e.getEntity() instanceof Player p)) return;
        Profile pr = pl.profile(p);
        if (pr.noFallUntil > System.currentTimeMillis()) { e.setCancelled(true); return; }
        if (pr.passiveOn && (pr.type == AbilityType.PHANTOM || pr.type == AbilityType.RIFT)) e.setDamage(e.getDamage() * 0.5);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        PlayerTeleportEvent.TeleportCause c = e.getCause();
        if (c != PlayerTeleportEvent.TeleportCause.ENDER_PEARL && c != PlayerTeleportEvent.TeleportCause.CHORUS_FRUIT) return;
        if (pl.domains.teleportBlocked(e.getPlayer())) {
            e.setCancelled(true);
            Util.bar(e.getPlayer(), "<red>Domain ışınlanmayı kısıtlıyor!");
        }
    }
}
