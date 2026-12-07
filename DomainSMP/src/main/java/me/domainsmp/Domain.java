package me.domainsmp;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

import java.util.*;

public final class Domain {
    public static final class Floater {
        public final Entity e; public final Location base; public final double phase, amp, spin;
        public Floater(Entity e, Location base, double phase, double amp, double spin) {
            this.e = e; this.base = base; this.phase = phase; this.amp = amp; this.spin = spin;
        }
    }

    public final String key, name, sub;
    public final EnumSet<AbilityType> comps;
    public final List<UUID> owners;
    public final Location center;
    public final double radius;
    public final int duration;
    public final boolean barrier;
    public int age;
    public final List<Floater> floaters = new ArrayList<>();
    public final Set<UUID> inside = new HashSet<>();
    public final List<Location> cracks = new ArrayList<>();
    public final List<double[]> tears = new ArrayList<>();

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
