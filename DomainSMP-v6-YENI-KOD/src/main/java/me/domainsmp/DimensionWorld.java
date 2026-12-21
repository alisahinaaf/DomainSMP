package me.domainsmp;

import org.bukkit.*;
import org.bukkit.generator.ChunkGenerator;

import java.util.*;

/** Domain arenalarının kurulduğu TAMAMEN BOŞ (void) dünya. */
public final class DimensionWorld {
    private DimensionWorld() {}
    public static final String NAME = "domain_void";
    public static final int FLOOR_Y = 120;
    private static World world;
    private static final Map<Integer, Set<Integer>> used = new HashMap<>();

    public static final class VoidGen extends ChunkGenerator {
        @Override public Location getFixedSpawnLocation(World w, Random r) { return new Location(w, 0, 200, 0); }
        public boolean shouldGenerateNoise() { return false; }
        public boolean shouldGenerateSurface() { return false; }
        public boolean shouldGenerateCaves() { return false; }
        public boolean shouldGenerateDecorations() { return false; }
        public boolean shouldGenerateMobs() { return false; }
        public boolean shouldGenerateStructures() { return false; }
    }

    private static boolean isVoid(World w) {
        for (int x : new int[]{0, 500, 1500, 3500})
            for (int y = w.getMinHeight(); y < 140; y += 3)
                if (!w.getBlockAt(x, y, 0).getType().isAir()) return false;
        return true;
    }

    private static void setup(World w) {
        w.setAutoSave(false);
        w.setStorm(false);
        w.setThundering(false);
        w.setTime(18000);
        w.setSpawnLocation(0, 200, 0);
    }

    public static void init(DomainSMP pl) {
        World w = null;
        try {
            WorldCreator wc = new WorldCreator(NAME).environment(World.Environment.NORMAL).type(WorldType.FLAT).generateStructures(false)
                    .generatorSettings("{\"layers\":[{\"block\":\"minecraft:air\",\"height\":1}],\"biome\":\"minecraft:the_void\",\"features\":false,\"lakes\":false,\"structure_overrides\":[]}");
            w = Bukkit.createWorld(wc);
        } catch (Throwable t) {
            pl.getLogger().warning("Flat-void dünya oluşturulamadı: " + t);
        }
        if (w == null || !isVoid(w)) {
            try {
                WorldCreator wc = new WorldCreator(NAME + "_alt").generator(new VoidGen()).environment(World.Environment.NORMAL).generateStructures(false);
                World alt = Bukkit.createWorld(wc);
                if (alt != null) w = alt;
            } catch (Throwable t) {
                pl.getLogger().severe("Yedek void dünya da oluşturulamadı: " + t);
            }
        }
        world = w;
        if (world != null) {
            setup(world);
            pl.getLogger().info("Domain boyutu hazır: " + world.getName() + (isVoid(world) ? " (void doğrulandı)" : " (UYARI: dünya tam boş değil!)"));
        }
    }

    public static World get() { return world; }

    public static synchronized int alloc(int theme) {
        Set<Integer> s = used.computeIfAbsent(theme, k -> new HashSet<>());
        int i = 0;
        while (s.contains(i)) i++;
        s.add(i);
        return i;
    }

    public static synchronized void free(int theme, int slot) {
        Set<Integer> s = used.get(theme);
        if (s != null) s.remove(slot);
    }

    public static Location center(int theme, int slot) {
        return new Location(world, theme * 1000 + 500.5, FLOOR_Y + 1, slot * 600 + 0.5);
    }
}
