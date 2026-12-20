package me.domainsmp;

import org.bukkit.Axis;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Orientable;
import org.bukkit.entity.FallingBlock;
import org.bukkit.util.Vector;

import java.util.*;

/** Zamana yayılarak kurulan / geri silinen blok yapısı + arazi/yapı primitifleri. Koordinatlar merkeze göre göreli. */
public final class Arena {
    public record Op(int x, int y, int z, Material m, BlockData bd, int tag, int d2) {}
    public interface Hf { double h(int i, int j); }
    public interface Mf { Material m(int i, int j); }
    public interface Mu { Material m(int pct); }

    public final World w;
    public final int cx, cy, cz;
    public final Random rnd = new Random();
    private final long seed = new Random().nextLong();
    private final LinkedHashMap<Long, Op> map = new LinkedHashMap<>();
    private List<Op> ops = new ArrayList<>();
    private boolean[] gone = new boolean[0];
    private int idx = 0, clearIdx = -1, shrinkPtr = -1;
    private final List<int[]> extras = new ArrayList<>();
    public boolean buildDone = false;
    public final List<Location> anchors = new ArrayList<>(), enemySpots = new ArrayList<>(), ownerSpots = new ArrayList<>();
    public final Map<AbilityType, Location> ownerByType = new EnumMap<>(AbilityType.class);
    public Location throne;

    public static final class Portal {
        public final Location center, exit;
        public final boolean alongX;
        public final double halfW, halfH;
        public final List<Integer> dests = new ArrayList<>();
        public boolean random;
        public int cursor;
        Portal(Location c, Location e, boolean alongX, double hw, double hh) { center = c; exit = e; this.alongX = alongX; halfW = hw; halfH = hh; }
        public boolean contains(Location pc) {
            double dx = pc.getX() - center.getX(), dz = pc.getZ() - center.getZ(), dy = pc.getY() - center.getY();
            if (Math.abs(dy) > halfH) return false;
            return alongX ? (Math.abs(dx) <= halfW && Math.abs(dz) <= 0.9) : (Math.abs(dz) <= halfW && Math.abs(dx) <= 0.9);
        }
        public int next(Random r) {
            if (dests.isEmpty()) return -1;
            if (random) return dests.get(r.nextInt(dests.size()));
            int d = dests.get(cursor % dests.size());
            cursor++;
            return d;
        }
    }

    public static final class Lift {
        public final Location base;
        public final double h;
        Lift(Location b, double h) { this.base = b; this.h = h; }
    }

    public final List<Portal> portals = new ArrayList<>();
    public final List<Lift> lifts = new ArrayList<>();
    public final List<Location> soulSpots = new ArrayList<>();

    public Arena(World w, int cx, int cy, int cz) { this.w = w; this.cx = cx; this.cy = cy; this.cz = cz; }

    private static long key(int x, int y, int z) {
        return (((long) (x & 0x3FFFFFF)) << 38) | (((long) (z & 0x3FFFFFF)) << 12) | ((y + 64) & 0xFFF);
    }

    private Material pick(Material[] ms) { return ms[rnd.nextInt(ms.length)]; }

    // ---------------------------------------------------------------- gürültü
    private double hash(int x, int z) {
        long h = x * 374761393L + z * 668265263L + seed;
        h = (h ^ (h >>> 13)) * 1274126177L;
        h ^= (h >>> 16);
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }

    public double noise(double x, double z) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double fx = x - x0, fz = z - z0;
        double a = hash(x0, z0), b = hash(x0 + 1, z0), c = hash(x0, z0 + 1), d = hash(x0 + 1, z0 + 1);
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        return a + (b - a) * fx + (c - a) * fz + (a - b - c + d) * fx * fz;
    }

    // ---------------------------------------------------------------- temel
    public void set(int dx, int dy, int dz, Material m, int tag) {
        int x = cx + dx, y = cy + dy, z = cz + dz;
        if (y < w.getMinHeight() || y >= w.getMaxHeight()) return;
        map.put(key(x, y, z), new Op(x, y, z, m, null, tag, dx * dx + dz * dz));
    }

    public void setData(int dx, int dy, int dz, BlockData bd, int tag) {
        int x = cx + dx, y = cy + dy, z = cz + dz;
        if (y < w.getMinHeight() || y >= w.getMaxHeight()) return;
        map.put(key(x, y, z), new Op(x, y, z, bd.getMaterial(), bd, tag, dx * dx + dz * dz));
    }

    public void block(int dx, int dy, int dz, Material m) { set(dx, dy, dz, m, 0); }

    // ---------------------------------------------------------------- noktalar
    public Location stand(int dx, int dy, int dz) { return new Location(w, cx + dx + 0.5, cy + dy + 1, cz + dz + 0.5); }
    public void anchor(int dx, int dy, int dz) { anchors.add(stand(dx, dy, dz)); }
    public void enemy(int dx, int dy, int dz) { enemySpots.add(stand(dx, dy, dz)); }
    public void owner(AbilityType t, int dx, int dy, int dz) {
        Location l = stand(dx, dy, dz);
        ownerSpots.add(l);
        if (t != null) ownerByType.put(t, l);
        anchors.add(l);
    }
    public void pad(int dx, int dy, int dz) {
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) set(dx + i, dy, dz + j, Material.SLIME_BLOCK, 0);
    }
    public void lift(int dx, int dy, int dz, double h) { lifts.add(new Lift(stand(dx, dy, dz), h)); }
    public void trackExtra(int x, int y, int z) { extras.add(new int[]{x, y, z}); }

    // ---------------------------------------------------------------- portallar
    /** Gerçek blok portal çerçevesi. (px,py,pz)=sol iç sütun, (pcx,pcz)=çerçevenin "önünün" bakacağı merkez. */
    public int portal(int px, int py, int pz, int pcx, int pcz, int wd, int ht) {
        int rx = px - pcx, rz = pz - pcz;
        boolean alongX;
        int fx, fz;
        if (Math.abs(rx) >= Math.abs(rz)) { alongX = false; fx = rx >= 0 ? -1 : 1; fz = 0; }
        else { alongX = true; fx = 0; fz = rz >= 0 ? -1 : 1; }
        BlockData pd = Material.NETHER_PORTAL.createBlockData();
        if (pd instanceof Orientable o) o.setAxis(alongX ? Axis.X : Axis.Z);
        for (int a = -1; a <= wd; a++) {
            for (int b = 0; b <= ht + 1; b++) {
                boolean edge = a == -1 || a == wd || b == 0 || b == ht + 1;
                int bx = alongX ? px + a : px, bz = alongX ? pz : pz + a;
                if (edge) set(bx, py + b, bz, Material.CRYING_OBSIDIAN, 0);
                else setData(bx, py + b, bz, pd, 0);
            }
        }
        double wx = cx + (alongX ? px + wd / 2.0 : px + 0.5), wz = cz + (alongX ? pz + 0.5 : pz + wd / 2.0);
        double wy = cy + py + 1 + ht / 2.0;
        Location center = new Location(w, wx, wy, wz);
        Location exit = new Location(w, wx + fx * 2.6, cy + py + 1, wz + fz * 2.6);
        exit.setDirection(new Vector(fx, 0, fz));
        portals.add(new Portal(center, exit, alongX, wd / 2.0 + 0.3, ht / 2.0 + 0.3));
        return portals.size() - 1;
    }
    /** Dairesel (dev) portal alanı. */
    public int portalDisc(int pcx, int pcy, int pcz, double r, boolean alongX, int fx, int fz, double exitDist, int standDy) {
        BlockData pd = Material.NETHER_PORTAL.createBlockData();
        if (pd instanceof Orientable o) o.setAxis(alongX ? Axis.X : Axis.Z);
        int R = (int) Math.ceil(r);
        for (int i = -R; i <= R; i++) for (int k = -R; k <= R; k++) if (i * i + k * k <= r * r) {
            if (alongX) setData(pcx + i, pcy + k, pcz, pd, 0); else setData(pcx, pcy + k, pcz + i, pd, 0);
        }
        Location center = new Location(w, cx + pcx + 0.5, cy + pcy + 0.5, cz + pcz + 0.5);
        Location exit = new Location(w, center.getX() + fx * exitDist, cy + standDy + 1, center.getZ() + fz * exitDist);
        exit.setDirection(new Vector(fx, 0, fz));
        portals.add(new Portal(center, exit, alongX, r, r));
        return portals.size() - 1;
    }
    public void dest(int from, int to) { portals.get(from).dests.add(to); }
    public void link(int a, int b) { dest(a, b); dest(b, a); }
    public void chaotic() {
        for (int i = 0; i < portals.size(); i++) {
            Portal p = portals.get(i);
            p.dests.clear();
            for (int j = 0; j < portals.size(); j++) if (j != i) p.dests.add(j);
            p.random = true;
        }
    }
    public void shufflePortals(Random r) {
        int n = portals.size();
        if (n < 2) return;
        for (int i = 0; i < n; i++) {
            int j;
            do { j = r.nextInt(n); } while (j == i);
            Portal p = portals.get(i);
            p.dests.clear(); p.dests.add(j); p.random = false; p.cursor = 0;
        }
    }

    // ---------------------------------------------------------------- arazi & yapı primitifleri
    public void terrain(int dx, int dz, double r, int baseY, int depth, Hf f, Mf top, Material... body) {
        int R = (int) Math.ceil(r);
        for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) {
            if (i * i + j * j > r * r) continue;
            double hv = f.h(i, j);
            if (Double.isNaN(hv)) continue;
            int y = baseY + (int) Math.round(hv);
            set(dx + i, y, dz + j, top.m(i, j), 1);
            for (int t = 1; t < depth; t++) set(dx + i, y - t, dz + j, pick(body), 1);
        }
    }

    public void discF(int dx, int dy, int dz, double r, int th, Mf f) {
        int R = (int) Math.ceil(r);
        for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) {
            if (i * i + j * j > r * r) continue;
            for (int t = 0; t < th; t++) set(dx + i, dy - t, dz + j, f.m(i, j), 1);
        }
    }

    public void ringF(int dx, int dy, int dz, double r, double wd, int th, Mf f) {
        int R = (int) Math.ceil(r);
        double in = Math.max(0, r - wd);
        for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) {
            double d = i * i + j * j;
            if (d > r * r || d < in * in) continue;
            for (int t = 0; t < th; t++) set(dx + i, dy - t, dz + j, f.m(i, j), 1);
        }
    }

    public void disc(int dx, int dy, int dz, double r, int th, Material... ms) {
        int R = (int) Math.ceil(r);
        for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) {
            if (i * i + j * j > r * r) continue;
            for (int t = 0; t < th; t++) set(dx + i, dy - t, dz + j, pick(ms), 1);
        }
    }

    public void discSector(int dx, int dy, int dz, double r, int th, double a0, double a1, boolean holes, Material... ms) {
        int R = (int) Math.ceil(r);
        for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) {
            if (i * i + j * j > r * r) continue;
            double ang = Math.toDegrees(Math.atan2(j, i)); if (ang < 0) ang += 360;
            if (ang < a0 || ang >= a1) continue;
            if (holes && Math.floorMod(i + j, 7) == 0 && i * i + j * j > 100) continue;
            for (int t = 0; t < th; t++) set(dx + i, dy - t, dz + j, pick(ms), 1);
        }
    }

    public void ring(int dx, int dy, int dz, double r, double wd, int th, Material... ms) {
        ringSector(dx, dy, dz, r, wd, th, 0, 360, ms);
    }

    public void ringSector(int dx, int dy, int dz, double r, double wd, int th, double a0, double a1, Material... ms) {
        int R = (int) Math.ceil(r);
        double in = Math.max(0, r - wd);
        for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) {
            double d = i * i + j * j;
            if (d > r * r || d < in * in) continue;
            if (a1 - a0 < 360) {
                double ang = Math.toDegrees(Math.atan2(j, i)); if (ang < 0) ang += 360;
                if (ang < a0 || ang >= a1) continue;
            }
            for (int t = 0; t < th; t++) set(dx + i, dy - t, dz + j, pick(ms), 1);
        }
    }

    public void cyl(int dx, int dy, int dz, double r, int h, Material... ms) {
        int R = (int) Math.ceil(r);
        for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) {
            if (i * i + j * j > r * r) continue;
            for (int t = 0; t < h; t++) set(dx + i, dy + t, dz + j, pick(ms), 0);
        }
    }

    public void wallRing(int dx, int dy, int dz, double r, int h, double gapDeg, int gaps, double rotDeg, Material... ms) {
        double seg = gaps > 0 ? 360.0 / gaps : 360;
        for (double a = 0; a < 360; a += 0.5) {
            if (gaps > 0 && Math.floorMod((int) ((a - rotDeg) * 10), (int) (seg * 10)) < gapDeg * 10) continue;
            int x = (int) Math.round(Math.cos(Math.toRadians(a)) * r), z = (int) Math.round(Math.sin(Math.toRadians(a)) * r);
            for (int t = 0; t < h; t++) set(dx + x, dy + t, dz + z, pick(ms), 0);
        }
    }

    public void ball(int dx, int dy, int dz, double r, Material... ms) {
        int R = (int) Math.ceil(r);
        for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) for (int k = -R; k <= R; k++)
            if (i * i + j * j + k * k <= r * r) set(dx + i, dy + j, dz + k, pick(ms), 0);
    }

    public void shell(int dx, int dy, int dz, double r, Material... ms) {
        int R = (int) Math.ceil(r);
        double in = Math.max(0, r - 1.3);
        for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) for (int k = -R; k <= R; k++) {
            double d = i * i + j * j + k * k;
            if (d <= r * r && d >= in * in) set(dx + i, dy + j, dz + k, pick(ms), 0);
        }
    }

    /** Düzensiz kaya parçası. */
    public void rock(int dx, int dy, int dz, double r, Material... ms) {
        int R = (int) Math.ceil(r * 1.4);
        for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) for (int k = -R; k <= R; k++) {
            double d = Math.sqrt(i * i / (r * r) + j * j / (r * r * 0.55) + k * k / (r * r));
            double th = 0.85 + 0.35 * noise(i * 0.4 + dx * 0.13 + j * 0.2, k * 0.4 + dz * 0.13);
            if (d <= th) set(dx + i, dy + j, dz + k, pick(ms), 0);
        }
    }

    public void cone(int dx, int dy, int dz, double r0, int h, Material... ms) {
        for (int t = 0; t < h; t++) layer(dx, dy + t, dz, r0 * (1 - t / (double) h), ms);
    }

    public void icone(int dx, int dy, int dz, double r0, int h, Material... ms) {
        for (int t = 0; t < h; t++) layer(dx, dy - t, dz, r0 * (1 - t / (double) h), ms);
    }

    private void layer(int dx, int dy, int dz, double r, Material[] ms) {
        int R = (int) Math.ceil(r);
        for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++)
            if (i * i + j * j <= Math.max(0.3, r * r)) set(dx + i, dy, dz + j, pick(ms), 0);
    }

    /** Aşağı sarkan kaya kabuğu (yüzen ada görünümü). */
    public void hang(int dx, int dy, int dz, double r0, int h, Material... ms) {
        for (int t = 0; t < h; t++) {
            double r = r0 * Math.pow(1 - t / (double) h, 0.9);
            int R = (int) Math.ceil(r * 1.3);
            double in = Math.max(0, r - 1.8);
            for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) {
                double d = Math.hypot(i, j);
                double rn = r * (0.8 + 0.4 * noise(i * 0.25 + t * 0.1, j * 0.25 + 5));
                double inn = in * (0.8 + 0.4 * noise(i * 0.25 + t * 0.1, j * 0.25 + 5));
                if (d > rn || d < inn) continue;
                set(dx + i, dy - t, dz + j, pick(ms), 0);
            }
        }
    }

    /** Düzensiz yüzen ada: üst yüzey + alta sarkan kaya. */
    public void island(int dx, int dy, int dz, double r, int depth, Mf top, Material... under) {
        int R = (int) Math.ceil(r * 1.3);
        for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) {
            double ang = Math.atan2(j, i);
            double rad = r * (0.82 + 0.36 * noise(Math.cos(ang) * 2.2 + 11, Math.sin(ang) * 2.2 + 7));
            double d = Math.hypot(i, j);
            if (d > rad) continue;
            set(dx + i, dy, dz + j, top.m(i, j), 1);
            set(dx + i, dy - 1, dz + j, pick(under), 1);
            double u = 1 - d / rad;
            int len = (int) (depth * Math.pow(u, 0.8) * (0.7 + 0.6 * noise(i * 0.4 + 3, j * 0.4 + 9)));
            for (int t = 0; t < len; t++) set(dx + i, dy - 2 - t, dz + j, pick(under), 0);
        }
    }

    /** Katmanlı kabuk altlı ada (gezegen parçası): t=0.. derinlik indeksi. */
    public void islandL(int dx, int dy, int dz, double r, int depth, Mf top, Mu layers) {
        int R = (int) Math.ceil(r * 1.3);
        for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) {
            double ang = Math.atan2(j, i);
            double rad = r * (0.82 + 0.36 * noise(Math.cos(ang) * 2.2 + 3, Math.sin(ang) * 2.2 + 17));
            double d = Math.hypot(i, j);
            if (d > rad) continue;
            set(dx + i, dy, dz + j, top.m(i, j), 1);
            double u = 1 - d / rad;
            int len = (int) (depth * Math.pow(u, 0.7) * (0.75 + 0.5 * noise(i * 0.3 + 1, j * 0.3 + 4)));
            for (int t = 0; t < len; t++) set(dx + i, dy - 1 - t, dz + j, layers.m(t * 100 / Math.max(1, depth)), 0);
        }
    }

    public void taper(int dx, int dy, int dz, double r0, double r1, int h, double thick, Material... ms) {
        for (int t = 0; t < h; t++) {
            double r = r0 + (r1 - r0) * t / (double) h;
            int R = (int) Math.ceil(r);
            double in = thick > 0 ? Math.max(0, r - thick) : -1;
            for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) {
                double d = i * i + j * j;
                if (d > r * r || (thick > 0 && d < in * in)) continue;
                set(dx + i, dy + t, dz + j, pick(ms), 0);
            }
        }
    }

    public void fillBox(int x1, int y1, int z1, int x2, int y2, int z2, Material... ms) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) set(x, y, z, pick(ms), 0);
    }

    public void column(int dx, int dy, int dz, int h, Material... ms) {
        for (int t = 0; t < h; t++) set(dx, dy + t, dz, pick(ms), 0);
    }

    public void line(int x1, int y1, int z1, int x2, int y2, int z2, int wd, Material... ms) {
        int steps = Math.max(Math.abs(x2 - x1), Math.max(Math.abs(y2 - y1), Math.abs(z2 - z1))) * 2 + 1;
        int rr = (wd - 1) / 2;
        for (int s = 0; s <= steps; s++) {
            double t = s / (double) steps;
            int x = (int) Math.round(x1 + (x2 - x1) * t), y = (int) Math.round(y1 + (y2 - y1) * t), z = (int) Math.round(z1 + (z2 - z1) * t);
            for (int i = -rr; i <= rr; i++) for (int j = -rr; j <= rr; j++) set(x + i, y, z + j, pick(ms), 0);
        }
    }

    /** Yürünebilir rampa (adım adım 1 blok yükselir). Eğim <= ~0.5 olmalı. */
    public void ramp(int x1, int y1, int z1, int x2, int y2, int z2, int wd, Material rail, Material... ms) {
        double len = Math.hypot(x2 - x1, z2 - z1);
        if (len < 1) return;
        int steps = (int) Math.ceil(len * 2) + 1, rr = (wd - 1) / 2;
        double dxn = (x2 - x1) / len, dzn = (z2 - z1) / len;
        for (int s = 0; s <= steps; s++) {
            double t = s / (double) steps;
            double x = x1 + (x2 - x1) * t, z = z1 + (z2 - z1) * t;
            int y = (int) Math.round(y1 + (y2 - y1) * t);
            for (int q = -rr; q <= rr; q++) {
                int bx = (int) Math.round(x - dzn * q), bz = (int) Math.round(z + dxn * q);
                set(bx, y, bz, pick(ms), 1);
                set(bx, y - 1, bz, pick(ms), 1);
            }
            if (rail != null) for (int sg = -1; sg <= 1; sg += 2) {
                int bx = (int) Math.round(x - dzn * (rr + 1) * sg), bz = (int) Math.round(z + dxn * (rr + 1) * sg);
                set(bx, y + 1, bz, rail, 0);
            }
        }
    }

    public void bridge(int x1, int y1, int z1, int x2, int y2, int z2, int wd, Material rail, Material lamp, Material... deck) {
        ramp(x1, y1, z1, x2, y2, z2, wd, rail, deck);
        double len = Math.hypot(x2 - x1, z2 - z1);
        if (lamp == null || len < 6) return;
        double dxn = (x2 - x1) / len, dzn = (z2 - z1) / len;
        int rr = (wd - 1) / 2;
        for (double s = 5; s < len - 2; s += 9) {
            double t = s / len;
            int y = (int) Math.round(y1 + (y2 - y1) * t);
            for (int sg = -1; sg <= 1; sg += 2) {
                int bx = (int) Math.round(x1 + dxn * s - dzn * (rr + 1) * sg), bz = (int) Math.round(z1 + dzn * s + dxn * (rr + 1) * sg);
                set(bx, y + 2, bz, lamp, 0);
            }
        }
    }

    /** Sarmal rampa; pal(yüzde) rengi belirler. phase: başlangıç açısı. */
    public void spiral(int scx, int scz, double r, int y0, int y1, int wd, double phase, Material rail, Mu pal) {
        double circ = 2 * Math.PI * r, turns = (y1 - y0) / (0.4 * circ);
        int steps = (int) (turns * circ * 2) + 1, rr = (wd - 1) / 2;
        for (int s = 0; s <= steps; s++) {
            double t = s / (double) steps, a = phase + turns * 2 * Math.PI * t;
            int y = (int) Math.round(y0 + (y1 - y0) * t);
            Material m = pal.m((int) (t * 99));
            for (int q = -rr; q <= rr; q++) {
                int bx = (int) Math.round(scx + Math.cos(a) * (r + q)), bz = (int) Math.round(scz + Math.sin(a) * (r + q));
                set(bx, y, bz, m, 1);
                set(bx, y - 1, bz, m, 1);
            }
            if (rail != null) for (int sg = -1; sg <= 1; sg += 2) {
                int bx = (int) Math.round(scx + Math.cos(a) * (r + (rr + 1) * sg)), bz = (int) Math.round(scz + Math.sin(a) * (r + (rr + 1) * sg));
                set(bx, y + 1, bz, rail, 0);
            }
        }
    }

    public void spiral(int scx, int scz, double r, int y0, int y1, int wd, Material rail, Material... ms) {
        spiral(scx, scz, r, y0, y1, wd, 0, rail, p -> pick(ms));
    }

    /** Birbirine atlanabilir yüzen taşlar. */
    public void stepping(int x1, int y1, int z1, int x2, int y2, int z2, Material... ms) {
        double len = Math.hypot(x2 - x1, z2 - z1);
        int n = Math.max(1, (int) (len / 4.5));
        for (int s = 1; s < n; s++) {
            double t = s / (double) n;
            int bx = (int) Math.round(x1 + (x2 - x1) * t), bz = (int) Math.round(z1 + (z2 - z1) * t), by = (int) Math.round(y1 + (y2 - y1) * t);
            disc(bx, by, bz, 1.7, 1, ms);
        }
    }

    public void pane(int dx, int dy, int dz, int len, int hgt, double angle, Material m) {
        double ca = Math.cos(Math.toRadians(angle)), sa = Math.sin(Math.toRadians(angle));
        for (int l = -len / 2; l <= len / 2; l++) for (int h = 0; h < hgt; h++) {
            double shrink = 1 - Math.abs(h - hgt / 2.0) / (hgt / 2.0 + 1);
            if (Math.abs(l) > len / 2.0 * (0.4 + shrink * 0.6)) continue;
            set(dx + (int) Math.round(ca * l), dy + h, dz + (int) Math.round(sa * l), m, 0);
        }
    }

    public void arch(int dx, int dy, int dz, double angle, int wd, int hgt, Material m) {
        double ca = Math.cos(Math.toRadians(angle)), sa = Math.sin(Math.toRadians(angle));
        for (int l = -wd / 2; l <= wd / 2; l++) for (int h = 0; h < hgt; h++) {
            if (h != 0 && h != hgt - 1 && Math.abs(l) != wd / 2) continue;
            set(dx + (int) Math.round(ca * l), dy + h, dz + (int) Math.round(sa * l), m, 0);
        }
    }

    public void tomb(int dx, int dy, int dz) {
        set(dx, dy + 1, dz, Material.STONE_BRICK_WALL, 0);
        set(dx, dy + 2, dz, Material.STONE_BRICK_WALL, 0);
        set(dx, dy + 3, dz, Material.COBBLESTONE_SLAB, 0);
        set(dx + 1, dy + 1, dz, Material.COBBLESTONE_SLAB, 0);
        set(dx - 1, dy + 1, dz, Material.COBBLESTONE_SLAB, 0);
        set(dx, dy, dz + 1, Material.COARSE_DIRT, 0);
        set(dx, dy, dz + 2, Material.COARSE_DIRT, 0);
        soulSpots.add(stand(dx, dy, dz - 2));
    }

    public void deadTree(int dx, int dy, int dz, int h, Material log, Material leaf) {
        column(dx, dy + 1, dz, h, log);
        for (int b = 0; b < 4; b++) {
            double ang = rnd.nextDouble() * 6.283;
            int by = dy + h / 2 + rnd.nextInt(Math.max(1, h / 2));
            int ex = dx + (int) (Math.cos(ang) * 4), ez = dz + (int) (Math.sin(ang) * 4);
            line(dx, by, dz, ex, by + 3, ez, 1, log);
            set(ex, by + 4, ez, leaf, 0);
            set(ex + 1, by + 3, ez, leaf, 0);
        }
        set(dx, dy + h + 1, dz, leaf, 0);
    }

    public void lamp(int dx, int dy, int dz, int h, Material base, Material lamp) {
        column(dx, dy + 1, dz, h, base);
        set(dx, dy + h + 1, dz, lamp, 0);
    }

    public void brazier(int dx, int dy, int dz, Material fire) {
        set(dx, dy + 1, dz, Material.POLISHED_BLACKSTONE, 0);
        set(dx, dy + 2, dz, fire, 0);
    }

    // ---------------------------------------------------------------- yaşam döngüsü
    public void launch() {
        ops = new ArrayList<>(map.values());
        ops.sort(Comparator.comparingInt(Op::d2).thenComparingInt(Op::y));
        gone = new boolean[ops.size()];
        shrinkPtr = ops.size() - 1;
        map.clear();
    }

    public int total() { return ops.size(); }

    public void placeSpawnPads() {
        List<Location> all = new ArrayList<>(enemySpots);
        all.addAll(ownerSpots);
        for (Location l : all) {
            int bx = l.getBlockX(), by = l.getBlockY() - 1, bz = l.getBlockZ();
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
                Block b = w.getBlockAt(bx + i, by, bz + j);
                if (b.getType().isAir()) { b.setType(Material.POLISHED_BLACKSTONE_BRICKS, false); extras.add(new int[]{bx + i, by, bz + j}); }
            }
        }
    }

    /** true = kurulum bitti */
    public boolean tick(int budget) {
        if (idx >= ops.size()) return true;
        long end = System.nanoTime() + 9_000_000L;
        int n = 0;
        while (idx < ops.size() && n < budget) {
            Op o = ops.get(idx);
            if (!gone[idx]) {
                Block b = w.getBlockAt(o.x(), o.y(), o.z());
                if (o.bd() != null) b.setBlockData(o.bd(), false); else b.setType(o.m(), false);
            }
            idx++; n++;
            if ((n & 31) == 0 && System.nanoTime() > end) break;
        }
        return idx >= ops.size();
    }

    public double frontRadius() {
        if (ops.isEmpty() || idx >= ops.size()) return -1;
        return Math.sqrt(ops.get(idx).d2());
    }

    public int shrink(double r) { return shrink(r, false); }

    public int shrink(double r, boolean all) {
        int n = 0, falling = 0;
        double r2 = r * r;
        while (shrinkPtr >= 0 && ops.get(shrinkPtr).d2() > r2) {
            Op o = ops.get(shrinkPtr);
            if ((all || o.tag() == 1) && !gone[shrinkPtr]) {
                Block b = w.getBlockAt(o.x(), o.y(), o.z());
                if (falling < 30 && (o.y() & 1) == 0 && rnd.nextInt(6) == 0 && !b.getType().isAir()) {
                    try {
                        FallingBlock fb = w.spawnFallingBlock(b.getLocation().add(0.5, 0, 0.5), b.getBlockData());
                        fb.setDropItem(false);
                        fb.setHurtEntities(false);
                        falling++;
                    } catch (Throwable ignored) { }
                }
                b.setType(Material.AIR, false);
                gone[shrinkPtr] = true;
                n++;
            }
            shrinkPtr--;
        }
        return n;
    }

    public void startClear() { clearIdx = Math.min(idx, ops.size()) - 1; }

    /** true = temizlik bitti */
    public boolean clearTick(int budget) {
        long end = System.nanoTime() + 9_000_000L;
        int n = 0;
        while (clearIdx >= 0 && n < budget) {
            Op o = ops.get(clearIdx);
            if (!gone[clearIdx]) w.getBlockAt(o.x(), o.y(), o.z()).setType(Material.AIR, false);
            clearIdx--; n++;
            if ((n & 31) == 0 && System.nanoTime() > end) break;
        }
        if (clearIdx < 0) {
            for (int[] e : extras) w.getBlockAt(e[0], e[1], e[2]).setType(Material.AIR, false);
            extras.clear();
            return true;
        }
        return false;
    }

    public void clearNow() {
        startClear();
        while (!clearTick(1_000_000)) { /* bitene kadar */ }
    }
}
