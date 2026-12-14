package me.domainsmp;

import org.bukkit.*;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.*;

/** Domain arenalarının kurulduğu boş (void) dünya. Her tema kendi bölgesinde, bölgeye göre biyom (sis rengi) değişir. */
public final class DimensionWorld {
    private DimensionWorld() {}
    public static final String NAME = "domain_dimension";
    public static final int FLOOR_Y = 120;
    private static World world;
    private static final Map<Integer, Set<Integer>> used = new HashMap<>();

    private static Biome[] biomes() {
        return new Biome[]{
                Biome.CRIMSON_FOREST, Biome.BASALT_DELTAS, Biome.WARPED_FOREST, Biome.THE_END,
                Biome.CRIMSON_FOREST, Biome.SOUL_SAND_VALLEY, Biome.NETHER_WASTES, Biome.BASALT_DELTAS, Biome.THE_END, Biome.THE_END,
                Biome.NETHER_WASTES, Biome.CRIMSON_FOREST, Biome.SOUL_SAND_VALLEY, Biome.BASALT_DELTAS, Biome.THE_END};
    }

    public static final class VoidGen extends ChunkGenerator {
        @Override public Location getFixedSpawnLocation(World w, Random r) { return new Location(w, 0, 200, 0); }
        public boolean shouldGenerateNoise() { return false; }
        public boolean shouldGenerateSurface() { return false; }
        public boolean shouldGenerateCaves() { return false; }
        public boolean shouldGenerateDecorations() { return false; }
        public boolean shouldGenerateMobs() { return false; }
        public boolean shouldGenerateStructures() { return false; }
    }

    public static final class Biomes extends BiomeProvider {
        private final Biome[] b = biomes();
        @Override public Biome getBiome(WorldInfo wi, int x, int y, int z) { return b[Math.floorMod(Math.floorDiv(x, 1000), b.length)]; }
        @Override public List<Biome> getBiomes(WorldInfo wi) { return new ArrayList<>(new LinkedHashSet<>(Arrays.asList(b))); }
    }

    public static void init(DomainSMP pl) {
        try {
            WorldCreator wc = new WorldCreator(NAME).generator(new VoidGen()).biomeProvider(new Biomes())
                    .environment(World.Environment.NORMAL).generateStructures(false);
            world = Bukkit.createWorld(wc);
            if (world != null) {
                world.setAutoSave(false);
                world.setStorm(false);
                world.setThundering(false);
                world.setTime(18000);
                world.setSpawnLocation(0, 200, 0);
                pl.getLogger().info("Domain boyutu hazır: " + NAME);
            }
        } catch (Throwable t) {
            pl.getLogger().severe("Domain boyutu oluşturulamadı: " + t);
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
