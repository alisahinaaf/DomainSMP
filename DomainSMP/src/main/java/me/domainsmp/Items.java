package me.domainsmp;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class Items {
    private Items() {}
    public static NamespacedKey KIND, TYPE;

    public static void init(DomainSMP pl) {
        KIND = new NamespacedKey(pl, "kind");
        TYPE = new NamespacedKey(pl, "type");
    }

    private static ItemStack make(Material m, String name, List<String> lore, String kind, AbilityType t) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Util.mm("<!italic>" + name));
        List<Component> l = new ArrayList<>();
        for (String s : lore) l.add(Util.mm("<!italic>" + s));
        meta.lore(l);
        meta.setUnbreakable(true);
        meta.setEnchantmentGlintOverride(true);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        meta.getPersistentDataContainer().set(KIND, PersistentDataType.STRING, kind);
        meta.getPersistentDataContainer().set(TYPE, PersistentDataType.STRING, t.name());
        it.setItemMeta(meta);
        return it;
    }

    public static ItemStack active(AbilityType t) {
        return make(t.active, t.tag() + "<bold>" + t.tr + " Yeteneği</bold>",
                List.of("<gray>Sağ tık: " + t.tag() + t.a1,
                        "<gray>Eğilerek sağ tık: " + t.tag() + t.a2,
                        "<dark_gray>Bekleme: " + t.cd1 + "sn / " + t.cd2 + "sn"), "ACTIVE", t);
    }

    public static ItemStack passive(AbilityType t) {
        return make(t.passive, t.tag() + "<bold>" + t.pName + "</bold> <gray>(Pasif)</gray>",
                List.of("<gray>Envanterinde bulunduğu sürece aktif.", "<gray>" + passiveDesc(t)), "PASSIVE", t);
    }

    public static ItemStack ultimate(AbilityType t) {
        return make(Material.NETHER_STAR, t.tag() + "<bold>Domain Çekirdeği: " + t.domain + "</bold>",
                List.of("<gray>Bar dolunca <white>yere at (Q)</white> → Domain Expansion",
                        "<gray>Eşya geri envanterine döner.",
                        "<dark_gray>3 sn içinde başka Domain açılırsa çakışır!"), "ULTIMATE", t);
    }

    private static String passiveDesc(AbilityType t) {
        return switch (t) {
            case EXECUTION -> "Vuruşlar enerji biriktirir; 5 birikimde sonraki yetenek güçlenir.";
            case RAGNAROK -> "10 sn içinde 3 yetenek kullan: sonraki yetenek devleşir.";
            case RIFT -> "Çevrede uzay bozulur, yakın düşmanlar yavaşlar, düşme hasarı yarıya iner.";
            case VOID -> "Yakındaki düşmanlar yavaşlar, yetenek sonrası mor aura.";
            case INFERNO -> "Ateş direnci; her yetenekte alev aurası, 3 kullanımda güçlenme.";
            case OBLIVION -> "3 rezonans puanında sonraki yetenek güçlenir.";
            case PHANTOM -> "Yavaşlatmalara direnç, düşme hasarı azalır, hayalet izi.";
            case BLOOD_MOON -> "Canın azaldıkça saldırı bonusu artar (sınırlı).";
        };
    }

    public static String kind(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        return it.getItemMeta().getPersistentDataContainer().get(KIND, PersistentDataType.STRING);
    }

    public static AbilityType typeOf(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        return AbilityType.parse(it.getItemMeta().getPersistentDataContainer().get(TYPE, PersistentDataType.STRING));
    }

    public static boolean isKit(ItemStack it) { return kind(it) != null; }
    public static boolean isActive(ItemStack it) { return "ACTIVE".equals(kind(it)); }

    public static boolean hasPassive(Player p, AbilityType t) {
        for (ItemStack it : p.getInventory().getContents())
            if ("PASSIVE".equals(kind(it)) && typeOf(it) == t) return true;
        return false;
    }

    public static void stripKit(Player p) {
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) if (isKit(inv.getItem(i))) inv.setItem(i, null);
        if (isKit(p.getItemOnCursor())) p.setItemOnCursor(null);
    }

    private static boolean has(Player p, String kind, AbilityType t) {
        for (ItemStack it : p.getInventory().getContents())
            if (kind.equals(kind(it)) && typeOf(it) == t) return true;
        return false;
    }

    private static void give(Player p, ItemStack it) {
        for (ItemStack left : p.getInventory().addItem(it).values())
            p.getWorld().dropItemNaturally(p.getLocation(), left);
    }

    /** Eksik kit parçalarını tamamlar. */
    public static void ensureKit(Player p, AbilityType t) {
        if (!has(p, "ACTIVE", t)) give(p, active(t));
        if (!has(p, "PASSIVE", t)) give(p, passive(t));
        if (t.hasDomain && !has(p, "ULTIMATE", t)) give(p, ultimate(t));
    }

    public static void giveKit(Player p, AbilityType t) {
        stripKit(p);
        ensureKit(p, t);
    }
}
