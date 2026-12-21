package me.domainsmp;

import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public final class DomainDefs {
    private DomainDefs() {}

    public static int theme(String key) {
        return switch (key) {
            case "EXECUTION" -> 0; case "RAGNAROK" -> 1; case "RIFT" -> 2; case "VOID" -> 3;
            case "EXECUTION+RAGNAROK" -> 4; case "EXECUTION+RIFT" -> 5; case "EXECUTION+VOID" -> 6;
            case "RAGNAROK+RIFT" -> 7; case "RAGNAROK+VOID" -> 8; case "RIFT+VOID" -> 9;
            case "EXECUTION+RAGNAROK+RIFT" -> 10; case "EXECUTION+RAGNAROK+VOID" -> 11;
            case "EXECUTION+RIFT+VOID" -> 12; case "RAGNAROK+RIFT+VOID" -> 13;
            default -> 14;
        };
    }

    public static String keyOf(EnumSet<AbilityType> comps) {
        return comps.stream().map(Enum::name).collect(Collectors.joining("+"));
    }

    public static final String[] ALL = {"EXECUTION", "RAGNAROK", "RIFT", "VOID", "EXECUTION+RAGNAROK", "EXECUTION+RIFT", "EXECUTION+VOID",
            "RAGNAROK+RIFT", "RAGNAROK+VOID", "RIFT+VOID", "EXECUTION+RAGNAROK+RIFT", "EXECUTION+RAGNAROK+VOID",
            "EXECUTION+RIFT+VOID", "RAGNAROK+RIFT+VOID", "EXECUTION+RAGNAROK+RIFT+VOID"};

    public static Domain create(DomainSMP pl, EnumSet<AbilityType> comps, List<UUID> owners, Location c) {
        return create(pl, comps, owners, c, 0);
    }

    public static Domain create(DomainSMP pl, EnumSet<AbilityType> comps, List<UUID> owners, Location c, int durOverride) {
        FileConfiguration cf = pl.getConfig();
        int n = comps.size();
        String key = comps.stream().map(Enum::name).collect(Collectors.joining("+"));
        String name, sub;
        double radius;
        int secs;
        switch (n) {
            case 1 -> {
                AbilityType t = comps.iterator().next();
                name = t.domain;
                sub = t.tr + " Domain'i";
                radius = cf.getDouble("domain.radius.single", 52);
                secs = cf.getInt("domain.duration.single", 70);
            }
            case 2 -> {
                name = switch (key) {
                    case "EXECUTION+RAGNAROK" -> "BLOOD APOCALYPSE";
                    case "EXECUTION+RIFT" -> "FRACTURED FUNERAL";
                    case "EXECUTION+VOID" -> "BLOOD VOID";
                    case "RAGNAROK+RIFT" -> "WORLD FRACTURE";
                    case "RAGNAROK+VOID" -> "SINGULARITY";
                    default -> "INFINITE NOTHING";
                };
                sub = "Birleşik Domain";
                radius = cf.getDouble("domain.radius.pair", 66);
                secs = cf.getInt("domain.duration.combined", 80);
            }
            case 3 -> {
                name = switch (key) {
                    case "EXECUTION+RAGNAROK+RIFT" -> "CHAOS PARADISE";
                    case "EXECUTION+RAGNAROK+VOID" -> "END OF BLOOD";
                    case "EXECUTION+RIFT+VOID" -> "ETERNAL NIGHTMARE";
                    default -> "COLLAPSE OF REALITY";
                };
                sub = "Üçlü Birleşik Domain";
                radius = cf.getDouble("domain.radius.triple", 80);
                secs = cf.getInt("domain.duration.combined", 80);
            }
            default -> {
                name = "DOMAIN ZERO";
                sub = "THE FINAL REALITY";
                radius = cf.getDouble("domain.radius.zero", 100);
                secs = cf.getInt("domain.duration.zero", 100);
            }
        }
        boolean barrier = n == 4 || (n >= 2 && comps.contains(AbilityType.RAGNAROK));
        return new Domain(key, name, sub, comps, owners, c, radius, (durOverride > 0 ? durOverride : secs * 20), barrier);
    }
}
