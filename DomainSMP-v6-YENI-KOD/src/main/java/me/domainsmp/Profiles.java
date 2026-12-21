package me.domainsmp;

import org.bukkit.entity.Player;

public final class Profiles {
    private Profiles() {}
    public static AbilityType type(Player p) { return DomainSMP.get().profile(p).type; }
}
