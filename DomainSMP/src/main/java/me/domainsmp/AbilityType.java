package me.domainsmp;

import org.bukkit.Color;
import org.bukkit.Material;

public enum AbilityType {
    // Domain sahipleri (sıra önemli: EnumSet sırası birleşim anahtarını belirler)
    EXECUTION("İnfaz", true, Material.NETHERITE_SWORD, Material.RED_DYE, "#e01b24", Color.fromRGB(225, 25, 35),
            "Blood Chain", "Crimson Guillotine", "Kill Instinct", "RED FUNERAL", 14, 32),
    RAGNAROK("Yıkım", true, Material.MACE, Material.GOLD_INGOT, "#ffc233", Color.fromRGB(255, 196, 40),
            "Titan Slam", "Meteor Strike", "Overpower", "END OF EVERYTHING", 18, 40),
    RIFT("Uzay Yırtılması", true, Material.ENDER_EYE, Material.AMETHYST_SHARD, "#b04dff", Color.fromRGB(165, 65, 255),
            "Space Crush", "Dimensional Break", "Spatial Distortion", "FRACTURED REALITY", 15, 30),
    VOID("Hiçlik", true, Material.ECHO_SHARD, Material.CRYING_OBSIDIAN, "#7a2cff", Color.fromRGB(105, 25, 190),
            "Event Horizon", "Silence Field", "Void Presence", "THE LAST NOTHING", 18, 36),
    // Domain'i olmayanlar
    INFERNO("Cehennem Ateşi", false, Material.BLAZE_ROD, Material.MAGMA_CREAM, "#ff3b1f", Color.fromRGB(255, 60, 20),
            "Infernal Beam", "Phoenix Ascension", "Hellborn", null, 14, 32),
    OBLIVION("Lanetli Enerji", false, Material.WITHER_SKELETON_SKULL, Material.FERMENTED_SPIDER_EYE, "#a020f0", Color.fromRGB(160, 30, 240),
            "Cursed Barrage", "Cursed Overdrive", "Cursed Resonance", null, 12, 36),
    PHANTOM("Hayalet", false, Material.PHANTOM_MEMBRANE, Material.GHAST_TEAR, "#8fd3ff", Color.fromRGB(140, 210, 255),
            "Phantom Legion", "Haunted Field", "Ethereal", null, 16, 34),
    BLOOD_MOON("Kanlı Ay", false, Material.NETHERITE_AXE, Material.REDSTONE, "#b0001a", Color.fromRGB(176, 0, 26),
            "Blood Moon Descends", "Eclipse Rage", "Lunar Fury", null, 18, 42);

    public final String tr;
    public final boolean hasDomain;
    public final Material active, passive;
    public final String hex;
    public final Color color;
    public final String a1, a2, pName, domain;
    public final int cd1, cd2;

    AbilityType(String tr, boolean hasDomain, Material active, Material passive, String hex, Color color,
                String a1, String a2, String pName, String domain, int cd1, int cd2) {
        this.tr = tr; this.hasDomain = hasDomain; this.active = active; this.passive = passive;
        this.hex = hex; this.color = color; this.a1 = a1; this.a2 = a2; this.pName = pName;
        this.domain = domain; this.cd1 = cd1; this.cd2 = cd2;
    }

    public String tag() { return "<" + hex + ">"; }

    public static AbilityType parse(String s) {
        if (s == null) return null;
        String k = s.toUpperCase().replace(' ', '_').replace('-', '_');
        for (AbilityType t : values()) if (t.name().equals(k)) return t;
        return null;
    }
}
