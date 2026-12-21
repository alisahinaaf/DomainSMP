package me.domainsmp;

import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/** Her yetenek için TEK eşya: sağ tık, eğilerek sağ tık, Q (Domain) ve envanterde pasif. */
public final class Items {
    private Items() {}
    public static NamespacedKey KIND, TYPE;

    public static void init(DomainSMP pl) {
        KIND = new NamespacedKey(pl, "kind");
        TYPE = new NamespacedKey(pl, "type");
    }

    public static ItemStack active(AbilityType t) {
        ItemStack it = new ItemStack(t.active);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Util.mm("<!italic>" + t.tag() + "<bold>" + t.tr));
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Sağ tık: " + t.tag() + t.a1 + " <dark_gray>(" + t.cd1 + "sn)");
        lore.add("<dark_gray>  " + Guide.skill(t, 1));
        lore.add("<gray>Eğilerek sağ tık: " + t.tag() + t.a2 + " <dark_gray>(" + t.cd2 + "sn)");
        lore.add("<dark_gray>  " + Guide.skill(t, 2));
        if (t.hasDomain) {
            lore.add("<gray>Yere at (Q): " + t.tag() + "Domain Expansion: " + t.domain);
            lore.add("<dark_gray>Bar dolunca çalışır. 3 sn içinde başka Domain açılırsa çakışır!");
        }
        if (!t.hasDomain) lore.add("<gray>Yere at (Q): " + t.tag() + "Uyanış <gray>(" + Awakened.skillNames(t)[0] + " / " + Awakened.skillNames(t)[1] + ")");
        lore.add("<gray>Pasif: " + t.tag() + t.pName + " <gray>- " + passiveDesc(t));
        lore.add("<dark_gray>Pasif, eşya envanterinde olduğu sürece aktif.");
        lore.add("<yellow>/domain help " + t.name().toLowerCase() + " <gray>→ tüm açıklamalar");
        List<Component> comps = new ArrayList<>();
        for (String s : lore) comps.add(Util.mm("<!italic>" + s));
        meta.lore(comps);
        meta.setUnbreakable(true);
        meta.setEnchantmentGlintOverride(true);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        meta.getPersistentDataContainer().set(KIND, PersistentDataType.STRING, "ACTIVE");
        meta.getPersistentDataContainer().set(TYPE, PersistentDataType.STRING, t.name());
        it.setItemMeta(meta);
        return it;
    }

    private static String passiveDesc(AbilityType t) {
        return switch (t) {
            case EXECUTION -> "Vuruşlar enerji biriktirir; 5 birikimde sonraki yetenek güçlenir.";
            case RAGNAROK -> "10 sn içinde 3 yetenek kullan: sonraki yetenek devleşir.";
            case RIFT -> "Yakın düşmanlar yavaşlar, düşme hasarı yarıya iner.";
            case VOID -> "Yakındaki düşmanlar yavaşlar, yetenek sonrası mor aura.";
            case INFERNO -> "Ateş direnci; 3 kullanımda güçlenme.";
            case OBLIVION -> "3 rezonans puanında sonraki yetenek güçlenir.";
            case PHANTOM -> "Yavaşlatmalara direnç, düşme hasarı azalır.";
            case BLOOD_MOON -> "Canın azaldıkça saldırı bonusu artar.";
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
            if ("ACTIVE".equals(kind(it)) && typeOf(it) == t) return true;
        return false;
    }

    public static void stripKit(Player p) {
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) if (isKit(inv.getItem(i))) inv.setItem(i, null);
        if (isKit(p.getItemOnCursor())) p.setItemOnCursor(null);
    }

    /** Tek eşyayı garanti eder; eski sürümün pasif/ultimate parçalarını ve fazlalıkları siler. */
    public static void ensureKit(Player p, AbilityType t) {
        PlayerInventory inv = p.getInventory();
        boolean found = false;
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack it = inv.getItem(i);
            if (!isKit(it)) continue;
            if (!found && "ACTIVE".equals(kind(it)) && typeOf(it) == t) found = true;
            else inv.setItem(i, null);
        }
        if (!found)
            for (ItemStack left : inv.addItem(active(t)).values())
                p.getWorld().dropItemNaturally(p.getLocation(), left);
    }

    public static void giveKit(Player p, AbilityType t) {
        stripKit(p);
        ensureKit(p, t);
    }
}
