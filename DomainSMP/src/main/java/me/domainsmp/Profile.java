package me.domainsmp;

import net.kyori.adventure.bossbar.BossBar;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Profile {
    public final UUID id;
    public AbilityType type;
    public double ult;
    public int stacks;
    public boolean empowered, passiveOn;
    public long lastUse, weakenedUntil, overdriveUntil, eclipseUntil, noFallUntil, auraUntil, silencedUntil, awakenUntil;
    public final Map<String, Long> cd = new HashMap<>();
    public int riftCharges = 2;
    public long riftRecharge;
    public BossBar bar, barCharge, barCd1, barCd2, barDom;
    public final Map<String, Long> cdTotal = new HashMap<>();
    public long riftTotal = 1;

    public Profile(UUID id) { this.id = id; }

    public void addUlt(double v) { ult = Math.max(0, Math.min(100, ult + v)); }
}
