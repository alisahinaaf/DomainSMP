#!/usr/bin/env python3
"""Domain SMP texture paketini üretir: python3 tools/make_pack.py  ->  DomainSMP-Pack.zip + sha1"""
import zlib, struct, math, os, json, zipfile, hashlib, random, sys

OUT = sys.argv[1] if len(sys.argv) > 1 else "DomainSMP-Pack.zip"
SRC = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "resourcepack")

def png(path, w, h, fn):
    rows = []
    for y in range(h):
        row = bytearray([0])
        for x in range(w):
            u = (x + 0.5) / w * 2 - 1
            v = 1 - (y + 0.5) / h * 2
            g, a = fn(u, v)
            g = max(0.0, min(1.0, g)); a = max(0.0, min(1.0, a))
            c = int(g * 255)
            row += bytes((c, c, c, int(a * 255)))
        rows.append(bytes(row))
    raw = b"".join(rows)
    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "wb").write(data)

def gauss(x): return math.exp(-x * x)
def smooth(a, b, x):
    t = max(0.0, min(1.0, (x - a) / (b - a)))
    return t * t * (3 - 2 * t)

def segd(px, py, ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    l2 = dx * dx + dy * dy
    t = 0 if l2 == 0 else max(0, min(1, ((px - ax) * dx + (py - ay) * dy) / l2))
    return math.hypot(px - ax - t * dx, py - ay - t * dy)

# ---------------------------------------------------------------- dokular (gri + alfa; renk oyunda boyanır)
def ring(u, v):
    d = math.hypot(u, v)
    a = gauss((d - 0.82) / 0.035) + 0.35 * gauss((d - 0.82) / 0.12) + 0.25 * gauss((d - 0.70) / 0.02)
    return 1, a * smooth(1.0, 0.93, d)

def orb(u, v):
    d = math.hypot(u, v)
    a = gauss(d / 0.16) + 0.55 * gauss(d / 0.45) + 0.2 * gauss(d / 0.85)
    return 1, a * smooth(1.0, 0.88, d)

def line(u, v):
    a = gauss(v / 0.12) + 0.4 * gauss(v / 0.5)
    return 1, a * smooth(1.0, 0.72, abs(u))

def slash(u, v):
    d1 = math.hypot(u + 0.5, v)      # dış daire (yay dışbükey +X yönüne)
    d2 = math.hypot(u + 0.9, v)
    inside = smooth(1.0, 0.96, d1) * smooth(1.0, 1.04, d2)
    if inside <= 0:
        glow = 0.3 * gauss((d1 - 1.0) / 0.07) * (1 if d2 >= 1 else 0)
        return 1, glow
    t = (d2 - 1.0) / 0.4
    bright = 0.55 + 0.45 * max(0, min(1, t))
    tail = 0.55 + 0.45 * (v + 1) / 2
    return bright, inside * tail + 0.3 * gauss((d1 - 1.0) / 0.06)

def sigil(u, v):
    d = math.hypot(u, v)
    a = 0.0
    for r, w in ((0.95, 0.012), (0.88, 0.006), (0.50, 0.010), (0.12, 0.008)):
        a = max(a, gauss((d - r) / w))
    ang = math.atan2(v, u)
    for k in range(12):
        t = k * math.pi / 6
        a = max(a, gauss(segd(u, v, math.cos(t) * 0.88, math.sin(t) * 0.88, math.cos(t) * 0.95, math.sin(t) * 0.95) / 0.008))
    for tri in (0, 1):
        pts = [(0.78 * math.cos(tri * math.pi / 3 + k * 2 * math.pi / 3 + math.pi / 2), 0.78 * math.sin(tri * math.pi / 3 + k * 2 * math.pi / 3 + math.pi / 2)) for k in range(3)]
        for i in range(3):
            p, q = pts[i], pts[(i + 1) % 3]
            a = max(a, gauss(segd(u, v, p[0], p[1], q[0], q[1]) / 0.010))
        for p in pts:
            a = max(a, gauss((math.hypot(u - p[0], v - p[1]) - 0.06) / 0.008))
    for k in range(24):
        t = k * math.pi / 12 + 0.13
        a = max(a, 0.8 * gauss(segd(u, v, math.cos(t) * 0.58, math.sin(t) * 0.58, math.cos(t) * 0.68, math.sin(t) * 0.68) / 0.007))
    glow = 0.18 * gauss((d - 0.9) / 0.15) + 0.12 * gauss(d / 0.4)
    return 1, (a + glow) * smooth(1.0, 0.97, d)

def burst(u, v):
    d = math.hypot(u, v)
    th = math.atan2(v, u)
    rays = abs(math.cos(4 * th)) ** 10
    a = 0.9 * rays * gauss(d / 0.7) + gauss(d / 0.14) + 0.4 * gauss(d / 0.4)
    return 1, a * smooth(1.0, 0.9, d)

def rift(u, v):
    def cx(y): return 0.12 * math.sin(7 * y) + 0.08 * math.sin(17 * y + 1.3) + 0.05 * math.sin(31 * y + 0.4)
    w = 0.30 * (1 - abs(v) ** 2.2) + 0.02
    x = u - cx(v)
    core = gauss(x / (w * 0.16))
    glow = 0.55 * gauss(x / w)
    fill = 0.22 if abs(x) < w * 0.7 else 0.0
    br = 0.25 * gauss((u - cx(v + 0.3) - 0.25) / 0.02) * (1 - abs(v)) + 0.25 * gauss((u - cx(v - 0.2) + 0.22) / 0.02) * (1 - abs(v))
    return 1, (core + glow + fill + br) * smooth(1.0, 0.9, abs(v)) * smooth(1.0, 0.85, abs(u))

random.seed(7)
CRACKS = []
for k in range(7):
    ang = k * 2 * math.pi / 7 + random.uniform(-0.2, 0.2)
    pts = [(0.0, 0.0)]
    r, a = 0.0, ang
    for _ in range(9):
        r += 0.11
        a += random.uniform(-0.45, 0.45)
        pts.append((r * math.cos(a), r * math.sin(a)))
    CRACKS.append(pts)

def crack(u, v):
    best = 0.0
    for pts in CRACKS:
        for i in range(len(pts) - 1):
            d = segd(u, v, *pts[i], *pts[i + 1])
            fade = 1 - i / len(pts)
            best = max(best, gauss(d / 0.014) * (0.4 + 0.6 * fade) + 0.25 * gauss(d / 0.05) * fade)
    return 1, best * smooth(1.0, 0.92, math.hypot(u, v))

def mandala(u, v):
    r = math.hypot(u, v)
    th = math.atan2(v, u)
    curves = (0.92, 0.80, 0.45 + 0.10 * math.cos(12 * th), 0.62 + 0.18 * math.cos(6 * th), 0.30 + 0.08 * math.cos(8 * th), 0.70 + 0.05 * math.cos(24 * th))
    a = 0.0
    for c in curves:
        a = max(a, gauss((r - c) / 0.010))
    for k in range(24):
        t = k * math.pi / 12
        a = max(a, 0.7 * gauss(segd(u, v, math.cos(t) * 0.2, math.sin(t) * 0.2, math.cos(t) * 0.78, math.sin(t) * 0.78) / 0.006))
    a = max(a, gauss((r - 0.06) / 0.01))
    return 1, (a + 0.1 * gauss(r / 0.5)) * smooth(1.0, 0.95, r)

def shard(u, v):
    return 0.75 + 0.25 * (v + 1) / 2, 1.0

def generic(frame):
    def f(u, v):
        d = math.hypot(u, v)
        return 1, gauss(d / 0.55) * (1.0 - frame * 0.09) * smooth(1.0, 0.8, d)
    return f

SPRITES = {"ring": (128, 128, ring), "orb": (128, 128, orb), "line": (256, 64, line), "slash": (256, 256, slash),
           "sigil": (256, 256, sigil), "burst": (128, 128, burst), "rift": (128, 256, rift), "crack": (128, 128, crack),
           "mandala": (256, 256, mandala)}

def jwrite(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w"), indent=1)

def build():
    base = os.path.join(SRC, "assets", "domainsmp")
    for name, (w, h, fn) in SPRITES.items():
        png(os.path.join(base, "textures", "item", name + ".png"), w, h, fn)
        face = {"uv": [0, 0, 16, 16], "texture": "#0", "tintindex": 0}
        jwrite(os.path.join(base, "models", "item", name + ".json"), {
            "textures": {"0": "domainsmp:item/" + name, "particle": "domainsmp:item/" + name},
            "elements": [{"from": [0, 0, 8], "to": [16, 16, 8], "faces": {"north": dict(face, uv=[16, 0, 0, 16]), "south": dict(face)}}]})
        jwrite(os.path.join(base, "items", name + ".json"), {"model": {"type": "minecraft:model", "model": "domainsmp:item/" + name,
                                                                         "tints": [{"type": "minecraft:dye", "default": -1}]}})
    png(os.path.join(base, "textures", "item", "shard.png"), 32, 32, shard)
    f6 = {k: {"uv": [0, 0, 16, 16], "texture": "#0", "tintindex": 0} for k in ("down", "up", "north", "south", "east", "west")}
    def box(a, b, rot=None):
        e = {"from": a, "to": b, "faces": f6}
        if rot: e["rotation"] = rot
        return e
    rot45 = {"angle": 45, "axis": "y", "origin": [8, 8, 8]}
    jwrite(os.path.join(base, "models", "item", "shard.json"), {
        "textures": {"0": "domainsmp:item/shard", "particle": "domainsmp:item/shard"},
        "elements": [box([6, 0, 6], [10, 10, 10]), box([6, 0, 6], [10, 10, 10], rot45), box([7, 10, 7], [9, 14, 9]), box([7, 10, 7], [9, 14, 9], rot45),
                     box([7.4, 14, 7.4], [8.6, 16, 8.6]), box([6.5, -5, 6.5], [9.5, 0, 9.5]), box([6.5, -5, 6.5], [9.5, 0, 9.5], rot45)]})
    jwrite(os.path.join(base, "items", "shard.json"), {"model": {"type": "minecraft:model", "model": "domainsmp:item/shard", "tints": [{"type": "minecraft:dye", "default": -1}]}})
    # vanilla toz/büyü parçacıklarını yumuşak ışıltıya çevir (renkli toz artık kare değil, parlayan küre)
    for i in range(8):
        png(os.path.join(SRC, "assets", "minecraft", "textures", "particle", "generic_%d.png" % i), 16, 16, generic(i))
    jwrite(os.path.join(SRC, "pack.mcmeta"), {"pack": {"description": "Domain SMP efektleri", "min_format": 46, "max_format": 120}})

build()
with zipfile.ZipFile(OUT, "w", zipfile.ZIP_DEFLATED) as z:
    for root, _, files in os.walk(SRC):
        for f in sorted(files):
            full = os.path.join(root, f)
            z.write(full, os.path.relpath(full, SRC).replace(os.sep, "/"))
print("sha1:", hashlib.sha1(open(OUT, "rb").read()).hexdigest())
