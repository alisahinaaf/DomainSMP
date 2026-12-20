package me.domainsmp;

import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/** Texture paketi tabanlı efektler: ItemDisplay + özel modeller. Paket kapalıysa on() false döner, eski parçacıklar çalışır. */
public final class Vfx {
    private Vfx() {}
    private static DomainSMP pl;
    private static boolean enabled;
    private static final Set<UUID> ready = new HashSet<>();
    private static final List<Entity> live = new ArrayList<>();
    private static int budget = 80;
    private static final float VIEW = 2.5f;

    public static void init(DomainSMP plugin) {
        pl = plugin;
        enabled = !plugin.getConfig().getString("resource-pack.url", "").isBlank();
        Bukkit.getScheduler().runTaskTimer(plugin, () -> { budget = 80; live.removeIf(e -> !e.isValid()); }, 1L, 1L);
        if (!enabled) plugin.getLogger().info("Texture paketi kapalı (resource-pack.url boş): parçacık efektleri kullanılacak.");
    }

    public static boolean on() { return enabled; }
    public static void setReady(Player p, boolean ok) { if (ok) ready.add(p.getUniqueId()); else ready.remove(p.getUniqueId()); }
    public static void forget(Player p) { ready.remove(p.getUniqueId()); }

    public static void sendPack(Player p) {
        if (!enabled) return;
        String url = pl.getConfig().getString("resource-pack.url", "");
        String sha = pl.getConfig().getString("resource-pack.sha1", "");
        boolean req = pl.getConfig().getBoolean("resource-pack.required", false);
        byte[] hash = null;
        if (sha.length() == 40) {
            try {
                hash = new byte[20];
                for (int i = 0; i < 20; i++) hash[i] = (byte) Integer.parseInt(sha.substring(i * 2, i * 2 + 2), 16);
            } catch (NumberFormatException e) { hash = null; }
        }
        p.setResourcePack(url, hash, Util.mm("<gray>Domain SMP efekt paketi"), req);
    }

    // ------------------------------------------------------------ temel
    private static ItemStack stack(String model, Color col) {
        ItemStack it = new ItemStack(Material.LEATHER_HORSE_ARMOR);
        LeatherArmorMeta m = (LeatherArmorMeta) it.getItemMeta();
        m.setColor(col);
        m.setItemModel(NamespacedKey.fromString("domainsmp:" + model));
        it.setItemMeta(m);
        return it;
    }

    static Quaternionf basis(Vector f, Vector n) {
        Vector x = f.clone().normalize(), z = n.clone().normalize();
        Vector y = z.clone().crossProduct(x);
        Matrix3f m = new Matrix3f((float) x.getX(), (float) x.getY(), (float) x.getZ(),
                (float) y.getX(), (float) y.getY(), (float) y.getZ(),
                (float) z.getX(), (float) z.getY(), (float) z.getZ());
        return new Quaternionf().setFromNormalized(m);
    }

    static Quaternionf flatRot(double spin) { return new Quaternionf().rotateY((float) spin).rotateX((float) (-Math.PI / 2)); }

    private static ItemDisplay make(Location l, String model, Color col, Vector3f scale, Quaternionf rot, Display.Billboard bb) {
        World w = l.getWorld();
        if (w == null) return null;
        ItemStack it = stack(model, col);
        ItemDisplay d = w.spawn(l, ItemDisplay.class, e -> {
            e.setItemStack(it);
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            e.setBillboard(bb);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setViewRange(VIEW);
            e.setPersistent(false);
            e.setVisibleByDefault(false);
            e.setTransformation(new Transformation(new Vector3f(), rot, scale, new Quaternionf()));
        });
        for (Player v : w.getPlayers())
            if (ready.contains(v.getUniqueId()) && v.getLocation().distanceSquared(l) < 160 * 160) v.showEntity(pl, d);
        live.add(d);
        return d;
    }

    private static void timed(ItemDisplay d, int life) { if (d != null) Tasks.later(life, () -> remove(d)); }

    public static void remove(Entity e) {
        if (e == null) return;
        if (e.isValid()) e.remove();
        live.remove(e);
    }

    public static void clearAll() {
        for (Entity e : new ArrayList<>(live)) if (e.isValid()) e.remove();
        live.clear();
    }

    // ------------------------------------------------------------ kısa ömürlü efektler (false = bütçe doldu, parçacığa dön)
    public static boolean ring(Location c, Color col, double r, int life) {
        if (!enabled || budget-- <= 0) return false;
        timed(make(c.clone().add(0, 0.08, 0), "ring", col, new Vector3f((float) (2 * r), (float) (2 * r), 1f), flatRot(0), Display.Billboard.FIXED), life);
        return true;
    }

    public static boolean orb(Location c, Color col, double size, int life) {
        if (!enabled || budget-- <= 0) return false;
        timed(make(c, "orb", col, new Vector3f((float) size, (float) size, 1f), new Quaternionf(), Display.Billboard.CENTER), life);
        return true;
    }

    public static boolean lineBeam(Location a, Location b, Color col, double w, int life) {
        if (!enabled || budget-- <= 0) return false;
        Vector d = b.toVector().subtract(a.toVector());
        double len = d.length();
        if (len < 0.5) return false;
        d.normalize();
        Vector up = Math.abs(d.getY()) > 0.95 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
        Vector n1 = d.clone().crossProduct(up).normalize();
        Vector n2 = d.clone().crossProduct(n1).normalize();
        Location mid = a.clone().add(b.clone()).multiply(0.5);
        Vector3f sc = new Vector3f((float) len, (float) w, 1f);
        timed(make(mid, "line", col, sc, basis(d, n1), Display.Billboard.FIXED), life);
        timed(make(mid, "line", col, sc, basis(d, n2), Display.Billboard.FIXED), life);
        return true;
    }

    /** Ark -> hilal sprite'ı. c0 = arkın merkezi, ark u/v düzleminde a0..a1 açıları arasında. */
    public static boolean crescent(Location c0, Vector u, Vector v, double r, double a0, double a1, Color col, int life) {
        if (!enabled || budget-- <= 0) return false;
        double m = (a0 + a1) / 2;
        Vector f = u.clone().multiply(Math.cos(m)).add(v.clone().multiply(Math.sin(m))).normalize();
        Vector n = u.clone().crossProduct(v).normalize();
        Location pos = c0.clone().add(f.clone().multiply(0.5 * r));
        timed(make(pos, "slash", col, new Vector3f((float) (2 * r), (float) (2 * r), 1f), basis(f, n), Display.Billboard.FIXED), life);
        return true;
    }

    public static void burst(Location c, Color col, double size) {
        if (!enabled || budget-- <= 0) return;
        ItemDisplay d = make(c, "burst", col, new Vector3f((float) (size * 0.3), (float) (size * 0.3), 1f), new Quaternionf(), Display.Billboard.CENTER);
        if (d == null) return;
        Tasks.later(1, () -> {
            if (!d.isValid()) return;
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(4);
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f((float) size, (float) size, 1f), new Quaternionf()));
        });
        Tasks.later(8, () -> remove(d));
    }

    /** Dikey Rift yırtığı. */
    public static void tear(Location base, Color col, double h, Vector facing, int life) {
        if (!enabled || budget-- <= 0) return;
        double yaw = Math.atan2(facing.getX(), facing.getZ());
        Quaternionf rot = new Quaternionf().rotateY((float) yaw);
        Location pos = base.clone().add(0, h / 2, 0);
        ItemDisplay d = make(pos, "rift", col, new Vector3f(0.1f, 0.1f, 1f), rot, Display.Billboard.FIXED);
        if (d == null) return;
        Tasks.later(1, () -> grow(d, rot, (float) (h * 0.5), (float) h, 6));
        Tasks.later(Math.max(2, life - 8), () -> grow(d, rot, 0.05f, 0.05f, 8));
        Tasks.later(life, () -> remove(d));
    }

    private static void grow(ItemDisplay d, Quaternionf rot, float sx, float sy, int ticks) {
        if (!d.isValid()) return;
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(ticks);
        d.setTransformation(new Transformation(new Vector3f(), rot, new Vector3f(sx, sy, 1f), new Quaternionf()));
    }

    // ------------------------------------------------------------ kalıcı (çağıran temizler)
    public static ItemDisplay flat(Location c, String model, Color col, double size) {
        if (!enabled) return null;
        return make(c.clone().add(0, 0.06, 0), model, col, new Vector3f((float) size, (float) size, 1f), flatRot(0), Display.Billboard.FIXED);
    }

    public static ItemDisplay board(Location c, String model, Color col, double size) {
        if (!enabled) return null;
        return make(c, model, col, new Vector3f((float) size, (float) size, 1f), new Quaternionf(), Display.Billboard.CENTER);
    }

    public static ItemDisplay shard(Location c, Color col, double size) {
        if (!enabled) return null;
        return make(c, "shard", col, new Vector3f((float) size, (float) size, (float) size), new Quaternionf(), Display.Billboard.FIXED);
    }

    public static void spin(ItemDisplay d, double size, boolean flat, double phi, int ticks) {
        if (d == null || !d.isValid()) return;
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(ticks);
        Quaternionf q = flat ? flatRot(phi) : new Quaternionf().rotateY((float) phi);
        d.setTransformation(new Transformation(new Vector3f(), q, new Vector3f((float) size, (float) size, flat ? 1f : (float) size), new Quaternionf()));
    }
}
