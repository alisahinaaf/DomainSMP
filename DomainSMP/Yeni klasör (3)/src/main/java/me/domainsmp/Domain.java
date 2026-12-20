package me.domainsmp;

import org.bukkit.Location;

import java.util.*;

public final class Domain {
    public final String key, name, sub;
    public final EnumSet<AbilityType> comps;
    public final List<UUID> owners;
    public final Location center;
    public final double radius;
    public final int duration;
    public final boolean barrier;
    public int age;
    public final java.util.List<org.bukkit.entity.Entity> vfx = new ArrayList<>();
    public final java.util.List<Object[]> spinners = new ArrayList<>();
    public final java.util.List<Object[]> vfxBeams = new ArrayList<>();
    public boolean preview;
    public final List<Location> souls = new ArrayList<>();
    public final List<Location> orbs = new ArrayList<>();
    public final Map<UUID, Long> portalCd = new HashMap<>();
    public final Map<UUID, Integer> ringHit = new HashMap<>();
    public int theme, slot;
    public Arena arena;
    public final Map<UUID, Location> returns = new HashMap<>();
    public final Set<UUID> inside = new HashSet<>();
    public final List<Location> cracks = new ArrayList<>();
    public final List<double[]> tears = new ArrayList<>();
    /** Parçacıktan yüzen objeler: {x,y,z,tür,boyut,faz,dönüş}  tür: 0 kaya, 1 platform, 2 cam kırığı */
    public final List<double[]> props = new ArrayList<>();

    public Domain(String key, String name, String sub, EnumSet<AbilityType> comps, List<UUID> owners,
                  Location center, double radius, int duration, boolean barrier) {
        this.key = key; this.name = name; this.sub = sub; this.comps = comps; this.owners = owners;
        this.center = center; this.radius = radius; this.duration = duration; this.barrier = barrier;
    }

    public int size() { return comps.size(); }

    public boolean contains(Location l) {
        if (l.getWorld() != center.getWorld()) return false;
        double dx = l.getX() - center.getX(), dz = l.getZ() - center.getZ();
        return dx * dx + dz * dz <= radius * radius && Math.abs(l.getY() - center.getY()) <= 100;
    }

    public boolean isOwner(UUID id) { return owners.contains(id); }

    /** MiniMessage renkli isim. */
    public String colored(String text) {
        if (comps.size() == 1) return comps.iterator().next().tag() + "<bold>" + text;
        StringBuilder sb = new StringBuilder("<bold><gradient");
        for (AbilityType t : comps) sb.append(':').append(t.hex);
        return sb.append('>').append(text).append("</gradient>").toString();
    }
}
