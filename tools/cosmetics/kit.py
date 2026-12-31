"""Model kit for the Void Visuals cosmetics: boxes, bones, painted textures, export and a small preview renderer.

Author space: x = right when you look at the player's face, y = up, z = back (the face looks to -z), unit = 1 skin pixel.
Head items: y 0 is the neck, the head is x -4..4, y 0..8, z -4..4. Back items: y 0 are the shoulders, the back is z = 2.
"""
import colorsys, json, math, os
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "..", "src/client/resources/assets/voidvisuals/cosmetics")

# ---------------------------------------------------------------- colors
def rgb(h): return np.array([(h >> 16) & 255, (h >> 8) & 255, h & 255], float) / 255
def mix(a, b, t): return a + (b - a) * t
def tone(c, k):
    """Darker (k < 0) or lighter (k > 0) with shifted hue, like hand painted pixel art."""
    h, s, v = colorsys.rgb_to_hsv(*c)
    if k < 0:
        d = ((0.74 - h + 0.5) % 1) - 0.5
        h = (h + d * min(1, -k) * 0.22) % 1; s = min(1, max(s * (1 + 0.3 * -k), 0.16 * -k)); v = v * (1 + max(-1, k) * 0.74)
    else:
        d = ((0.13 - h + 0.5) % 1) - 0.5
        h = (h + d * k * 0.12) % 1 if s > 0.05 else h; s = s * (1 - 0.6 * min(1, k)); v = v + (1 - v) * min(1, k) * 0.8
    return np.array(colorsys.hsv_to_rgb(h, s, v))
_T = {}
def tones(c, k, step=0.09):
    """Array of tone values -> array of colors, in steps."""
    q = np.clip(np.round(np.asarray(k) / step).astype(int), -11, 11); out = np.zeros(q.shape + (3,))
    key0 = tuple(np.round(c, 4))
    for n in np.unique(q):
        key = key0 + (int(n), step)
        if key not in _T: _T[key] = tone(c, n * step)
        out[q == n] = _T[key]
    return out
def rgba(col, a=1.0):
    al = np.broadcast_to(np.asarray(a, float), col.shape[:2]); return np.dstack([col, al])
def noise(w, h, rng, cell=3):
    gw, gh = w // cell + 3, h // cell + 3; g = rng.random((gh, gw)); y, x = np.mgrid[0:h, 0:w] / cell
    ox, oy = rng.random(2); x = x + ox; y = y + oy; x0 = x.astype(int); y0 = y.astype(int); fx = x - x0; fy = y - y0; fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy)
    return (g[y0, x0] * (1 - fx) + g[y0, x0 + 1] * fx) * (1 - fy) + (g[y0 + 1, x0] * (1 - fx) + g[y0 + 1, x0 + 1] * fx) * fy

# ---------------------------------------------------------------- materials: f(w, h, face, rng) -> rgba array
def grid(w, h): return np.mgrid[0:h, 0:w].astype(float)
def _edges(k, w, h, top=0.12, bottom=-0.16, side=0.0):
    if h > 2: k[0] += top; k[-1] += bottom
    if w > 3 and side: k[:, 0] += side; k[:, -1] -= side
    return k
def plain(c, n=0.05, glow=False):
    c = rgb(c) if isinstance(c, int) else c
    def f(w, h, face, rng): return rgba(tones(c, _edges((rng.random((h, w)) - .5) * 2 * n + 0.05 - 0.1 * grid(w, h)[0] / max(1, h), w, h, .05, -.08)))
    return f
def cloth(c, fold=0.10, n=0.05, stripes=None):
    c = rgb(c)
    def f(w, h, face, rng):
        y, x = grid(w, h); ph = rng.random() * 6; k = 0.10 - 0.20 * y / max(1, h - 1) + fold * np.sin(x * 0.9 + ph + y * 0.25) + (rng.random((h, w)) - .5) * 2 * n + ((x + y) % 2) * 0.03
        col = tones(c, _edges(k, w, h, .08, -.14))
        if stripes:
            c2, per, axis = stripes; m = ((y if axis == 'y' else x) // per % 2 == 1); col[m] = tones(rgb(c2), k)[m]
        return rgba(col)
    return f
def fur(c, n=0.18, cell=2):
    c = rgb(c)
    def f(w, h, face, rng):
        k = (noise(w, h, rng, cell) - .45) * 2 * n + (rng.random((h, w)) - .5) * 0.12 + 0.04 - 0.14 * grid(w, h)[0] / max(1, h); return rgba(tones(c, _edges(k, w, h, .10, -.12)))
    return f
def metal(c, shine=0.42, n=0.03):
    c = rgb(c)
    def f(w, h, face, rng):
        y, x = grid(w, h); s = (0.25 + 0.5 * rng.random()) * (w + h * 0.7); d = x + 0.7 * y; k = shine * np.exp(-((d - s) / max(1.2, 0.16 * (w + h))) ** 2) - 0.10 - 0.12 * y / max(1, h) + (rng.random((h, w)) - .5) * 2 * n
        if h > 2: k[0] += .30; k[-1] -= .26
        if w > 2: k[:, 0] += .10; k[:, -1] -= .16
        return rgba(tones(c, k))
    return f
def gem(c, a=1.0):
    c = rgb(c)
    def f(w, h, face, rng):
        y, x = grid(w, h); u = (x + .5) / w; v = (y + .5) / h; k = np.where(v < u, np.where(v < 1 - u, .38, -.04), np.where(v < 1 - u, .16, -.30)) + (rng.random((h, w)) - .5) * .06
        col = tones(c, k)
        if w > 2 and h > 2: col[1 if h > 3 else 0, 1 if w > 3 else 0] = [1, 1, 1]
        return rgba(col, a)
    return f
def shard(c, a=1.0, tip=None):
    """Long crystal: bright ridge, dark side, light tip."""
    c = rgb(c); t = rgb(tip) if tip else None
    def f(w, h, face, rng):
        y, x = grid(w, h); u = (x + .5) / w; v = (y + .5) / h; r = 0.35 + 0.12 * np.sin(v * 5 + rng.random() * 6); k = np.where(np.abs(u - r) < .7 / w, .62, np.where(u < r, .20, -.20)) + (noise(w, h, rng, 3) - .5) * .24 + .16 * (1 - v)
        col = tones(c, k); col = col if t is None else mix(col, tones(t, k), (np.clip(1 - v * 1.5, 0, 1))[..., None]); return rgba(col, a)
    return f
def leather(c, stitch=None):
    c = rgb(c)
    def f(w, h, face, rng):
        k = (noise(w, h, rng, 3) - .5) * .30 + (rng.random((h, w)) - .5) * .10 - .08 * grid(w, h)[0] / max(1, h); k = _edges(k, w, h, .14, -.20, .05); col = tones(c, k)
        if stitch and w > 5 and h > 5:
            s = rgb(stitch); col[1, 1:-1:2] = s; col[-2, 1:-1:2] = s; col[1:-1:2, 1] = s; col[1:-1:2, -2] = s
        return rgba(col)
    return f
def wood(c, axis='y'):
    c = rgb(c)
    def f(w, h, face, rng):
        y, x = grid(w, h); q = x if axis == 'y' else y; l = y if axis == 'y' else x; k = .16 * np.sin(q * 2.1 + np.sin(l * .35 + rng.random() * 6) * 1.2) + (noise(w, h, rng, 2) - .5) * .22; return rgba(tones(c, _edges(k, w, h, .10, -.14)))
    return f
def scales(c, c2=None, size=4):
    c = rgb(c); e = rgb(c2) if c2 else None
    def f(w, h, face, rng):
        y, x = grid(w, h); row = y // (size - 1); xx = (x + (row % 2) * size / 2) % size - (size - 1) / 2; yy = y % (size - 1); d = np.abs(xx) / size * 2; k = .24 - .16 * yy - .30 * (d + yy / size > 1.15) + (rng.random((h, w)) - .5) * .08; col = tones(c, k)
        if e is not None: m = (yy == 0) & (np.abs(xx) < 1); col[m] = tones(e, k)[m]
        return rgba(col)
    return f
def knit(c, c2=None, per=6):
    c = rgb(c); e = rgb(c2) if c2 else c
    def f(w, h, face, rng):
        y, x = grid(w, h); q = (x % 4); v = (y + np.where(q < 2, q, 3 - q)) % 3; k = np.where(v == 0, -.22, np.where(v == 1, .10, .02)) + np.where(q == 0, -.12, 0) + (rng.random((h, w)) - .5) * .06; col = tones(c, k); m = (y // per % 2 == 1); col[m] = tones(e, k)[m]; return rgba(col)
    return f
def ribbed(c, step=2):
    c = rgb(c)
    def f(w, h, face, rng):
        y, x = grid(w, h); k = np.where(x % (step * 2) < step, .10, -.14) + (rng.random((h, w)) - .5) * .07 - .10 * y / max(1, h); return rgba(tones(c, _edges(k, w, h, .10, -.12)))
    return f
def neon(c, core=0.55):
    c = rgb(c)
    def f(w, h, face, rng):
        y, x = grid(w, h); d = np.minimum(np.minimum(x, w - 1 - x) / max(1, w), np.minimum(y, h - 1 - y) / max(1, h)); return rgba(mix(c, np.ones(3), (core * np.clip(d * 3, 0.15, 1))[..., None]))
    f.glow = 1; return f
def grad(c1, c2, axis='y', n=.04, base=None):
    a, b = rgb(c1), rgb(c2)
    def f(w, h, face, rng):
        y, x = grid(w, h); t = (y / max(1, h - 1)) if axis == 'y' else (x / max(1, w - 1)); t = np.clip(np.round((t + (rng.random((h, w)) - .5) * .14) * 7) / 7, 0, 1); col = mix(a, b, t[..., None]); return rgba(np.clip(col * (1 + (rng.random((h, w, 1)) - .5) * 2 * n), 0, 1))
    return f
def image(arr): 
    def f(w, h, face, rng):
        if arr.shape[:2] == (h, w): return arr
        yi = (np.arange(h) * arr.shape[0] / h).astype(int); xi = (np.arange(w) * arr.shape[1] / w).astype(int); return arr[yi][:, xi]
    return f
def fxmat(name, c1, c2, base=None, a=1.0):
    """Animated surface. The painted brightness of the base is kept, the color comes from the effect at run time."""
    def f(w, h, face, rng):
        if base is None: return rgba(np.ones((h, w, 3)) * .92, a)
        b = base(w, h, face, rng); l = b[..., :3].max(-1); return np.dstack([l, l, l, b[..., 3]])
    f.fx = (name, c1, c2); f.glow = 1; return f

# ---------------------------------------------------------------- effects (same idea as Paint.java, used for the preview only)
def fx_eval(name, x, y, t, c1, c2, seed=0):
    a, b = rgb(c1), rgb(c2); S = np.sin
    if name == 'galaxy':
        n = .5 + .25 * S(x * .31 + t + 2 * S(y * .17)) + .25 * S(y * .27 - t * .7 + 2 * S(x * .13 + 1)); col = mix(rgb(0x0B0420), mix(a, b, np.clip(.5 + .5 * S(x * .11 - y * .09 + t * .3), 0, 1)[..., None]), np.clip(n * 1.1 - .15, 0, 1)[..., None]); r = np.modf(S(x * 12.9898 + y * 78.233 + 3) * 43758.5453)[0]; st = np.abs(r) > .955; col[st] = [1, 1, 1]; return col
    if name == 'energy':
        n = np.abs(S(x * .28 + 2.2 * S(y * .19 + t * 1.6)) + S(y * .34 - t * 2.2)) * .5; return mix(mix(a * .45, a, np.clip(n * 1.6, 0, 1)[..., None]), mix(b, np.ones(3), .5), np.clip(1 - n * 5, 0, 1)[..., None])
    if name == 'flame':
        n = .5 + .5 * S(x * .8 + 3 * S(y * .3 + t * 5)); v = np.clip(y / max(1, y.max()), 0, 1); return mix(mix(a, b, np.clip(v + n * .4 - .2, 0, 1)[..., None]), np.array([1, .97, .7]), np.clip(v * 1.4 - .7 + n * .25, 0, 1)[..., None])
    if name == 'rainbow':
        h = (x + y) * .035 + t * .2; return np.stack([.5 + .5 * np.cos(6.2832 * (h + o)) for o in (0, .33, .67)], -1) * .8 + .2
    if name == 'aurora': return mix(a, b, np.clip(.5 + .5 * S(x * .2 + S(y * .1 + t) * 2), 0, 1)[..., None])
    if name == 'lights':
        i = (x // 1 * 7 + y // 1 * 13).astype(int) % 5; pal = np.array([rgb(q) for q in (0xFF4D5E, 0xFFD34D, 0x5CFF8A, 0x5CB8FF, 0xE879F9)]); return pal[i]
    if name == 'neon': return mix(a, b, np.clip(.5 + .5 * S(x * .16 + y * .16 - t * 3), 0, 1)[..., None])
    if name == 'visor':
        x0 = x - x.min(); y0 = y - y.min(); bar = np.clip(np.abs(S(x0 * .9 + t * 3) * S(x0 * .37 - t * 2)) * (np.ptp(y) + 1) * .5, .5, None); on = np.abs(y0 - np.ptp(y) / 2) <= bar; return np.where(on[..., None], mix(a, b, (x0 / max(1, np.ptp(x)))[..., None]), rgb(0x160A2A) + .05 * (y0 % 2)[..., None])
    if name == 'pulse': return mix(a, b, .5 + .5 * math.sin(t * 2)) * np.ones(x.shape + (1,))
    return a * np.ones(x.shape + (1,))

# ---------------------------------------------------------------- geometry
def R(rx=0, ry=0, rz=0):
    a, b, c = np.radians([rx, ry, rz]); X = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]]); Y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]]); Z = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return Z @ Y @ X
def euler(m):
    b = math.asin(max(-1, min(1, -m[2, 0])))
    if abs(m[2, 0]) < .99999: a = math.atan2(m[2, 1], m[2, 2]); c = math.atan2(m[1, 0], m[0, 0])
    else: a = 0; c = math.atan2(-m[0, 1], m[1, 1])
    return [round(math.degrees(v), 3) for v in (a, b, c)]
# corners of a face: top-left, top-right, bottom-right, bottom-left as seen from outside
FACES = {'n': ((0, 1, 0), (1, 1, 0), (1, 0, 0), (0, 0, 0)), 's': ((1, 1, 1), (0, 1, 1), (0, 0, 1), (1, 0, 1)), 'e': ((1, 1, 0), (1, 1, 1), (1, 0, 1), (1, 0, 0)),
         'w': ((0, 1, 1), (0, 1, 0), (0, 0, 0), (0, 0, 1)), 'u': ((0, 1, 1), (1, 1, 1), (1, 1, 0), (0, 1, 0)), 'd': ((0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1))}
NORMAL = {'n': (0, 0, -1), 's': (0, 0, 1), 'e': (1, 0, 0), 'w': (-1, 0, 0), 'u': (0, 1, 0), 'd': (0, -1, 0)}
DIM = {'n': (0, 1), 's': (0, 1), 'e': (2, 1), 'w': (2, 1), 'u': (0, 2), 'd': (0, 2)}

class Bone:
    def __init__(s, model, index, name, parent, pos, rot, anim): s.m = model; s.i = index; s.name = name; s.parent = parent; s.pos = list(pos); s.rot = list(rot); s.anim = anim or []
    def bone(s, name, pos=(0, 0, 0), rot=(0, 0, 0), anim=None): return s.m._bone(name, s, pos, rot, anim)
    def box(s, x, y, z, w, h, d, mat, rot=(0, 0, 0), pivot=None, faces='nsewud', glow=None, inflate=0.0, seed=None):
        s.m.cubes.append(dict(b=s.i, f=[x, y, z], s=[w, h, d], r=list(rot), o=list(pivot) if pivot else [x + w / 2, y + h / 2, z + d / 2], mat=mat, faces=faces, g=glow, inf=inflate, seed=seed)); return s
    def cbox(s, cx, cy, cz, w, h, d, mat, rot=(0, 0, 0), **k): return s.box(cx - w / 2, cy - h / 2, cz - d / 2, w, h, d, mat, rot, **k)
    def ring(s, cy, r, n, h, d, mat, start=0.0, over=1.06, skip=(), tilt=0, cx=0, cz=0, sx=1.0, sz=1.0, **k):
        w = 2 * r * math.tan(math.pi / n) * over
        for i in range(n):
            if i in skip: continue
            a = 2 * math.pi * i / n + start; s.cbox(cx + r * math.sin(a) * sx, cy, cz - r * math.cos(a) * sz, w * (sx if abs(math.cos(a)) > .7 else sz), h, d, mat[i % len(mat)] if isinstance(mat, (list, tuple)) else mat, (tilt, -math.degrees(a), 0), **k)
    def chain(s, pos, rot, segs, mat, over=.12, **k):
        """Boxes standing on each other, every one turned a bit more. segs: (w, h, d, (rx, ry, rz)[, mat])."""
        m = R(*rot); p = np.array(pos, float)
        for i, q in enumerate(segs):
            w, h, d, t = q[:4]; m = m @ R(*t); c = p + m @ np.array([0, h / 2, 0]); mm = q[4] if len(q) > 4 else (mat(i / max(1, len(segs) - 1)) if getattr(mat, 'ramp', False) else mat); s.cbox(*c, w, h * (1 + over), d, mm, euler(m), **k); p = p + m @ np.array([0, h, 0])
        return p, m
    def horn(s, pos, rot, length, base, tip, n, bend, mat, flat=1.0, power=1.0, **k):
        segs = []; 
        for i in range(n):
            t = i / max(1, n - 1); w = base + (tip - base) * t ** power; segs.append((w, length / n, w * flat, tuple(b / n if i else 0 for b in bend)))
        return s.chain(pos, rot, segs, mat, **k)

def ramped(f): f.ramp = True; return f

class Model:
    def __init__(s, id, slot, name, density=2, view=None, fit=None): s.id = id; s.slot = slot; s.name = name; s.d = density; s.bones = []; s.cubes = []; s.webs = []; s.fx = []; s.view = view; s.root = s._bone('root', None, (0, 0, 0), (0, 0, 0), None); s.extra = {}; s.fit = fit; s.scale = 1.0
    def _bone(s, name, parent, pos, rot, anim): b = Bone(s, len(s.bones), name, parent.i if parent else -1, pos, rot, anim); s.bones.append(b); return b
    def bone(s, name, pos=(0, 0, 0), rot=(0, 0, 0), anim=None): return s.root.bone(name, pos, rot, anim)
    def web(s, verts, mat, w, h, glow=None): s.webs.append(dict(v=verts, mat=mat, w=w, h=h, g=glow))
    def effect(s, **k): s.fx.append(k); return s

    def build(s):
        import zlib
        if s.scale != 1.0:
            z = s.scale
            for b in s.bones: b.pos = [v * z for v in b.pos] if b.parent > 0 or b.i == 0 else b.pos
            for c in s.cubes: c['px'] = list(c['s']); c['f'] = [v * z for v in c['f']]; c['s'] = [v * z for v in c['s']]; c['o'] = [v * z for v in c['o']]; c['inf'] *= z
            for w in s.webs: w['v'] = [(v[0], v[1] * z, v[2] * z, v[3] * z, v[4], v[5]) for v in w['v']]
        rects = []; cache = {}; dn = s.d
        def paint(mat, w, h, face, seed):
            key = (id(mat), w, h, face if getattr(mat, 'faced', False) else '*', seed)
            if key not in cache:
                arr = np.clip(mat(w, h, face, np.random.default_rng(zlib.crc32(repr((s.id, w, h, seed, len(cache) if seed is None else 0)).encode()))), 0, 1); cache[key] = len(rects); rects.append(dict(w=w, h=h, a=arr, fx=getattr(mat, 'fx', None)))
            return cache[key]
        out = []
        for i, c in enumerate(s.cubes):
            uv = {}
            for face in 'nsewud':
                if face not in c['faces']: continue
                a, b = DIM[face]; sw, sh = c.get('px', c['s'])[a], c.get('px', c['s'])[b]
                if sw < 1e-4 or sh < 1e-4: continue
                mat = c['mat'].get(face, c['mat'].get('*')) if isinstance(c['mat'], dict) else c['mat']
                if mat is None: continue
                k = getattr(mat, 'density', dn); variant = c['seed'] if c['seed'] is not None else i % 3
                uv[face] = (paint(mat, max(1, round(sw * k)), max(1, round(sh * k)), face, variant), getattr(mat, 'glow', 0) if c['g'] is None else c['g'])
            out.append(uv)
        wuv = [paint(w['mat'], w['w'], w['h'], 'web', i) for i, w in enumerate(s.webs)]
        # shelf packing
        size = 32
        while True:
            order = sorted(range(len(rects)), key=lambda q: (-rects[q]['h'], -rects[q]['w'])); x = y = sh = 0; ok = True
            for q in order:
                w, h = rects[q]['w'], rects[q]['h']
                if w > size or h > size: ok = False; break
                if x + w > size: x = 0; y += sh; sh = 0
                if y + h > size: ok = False; break
                rects[q]['p'] = (x, y); x += w; sh = max(sh, h)
            if ok: break
            size *= 2
        tex = np.zeros((size, size, 4)); regions = []
        for q in rects:
            x, y = q['p']; tex[y:y + q['h'], x:x + q['w']] = q['a']
            if q['fx']: regions.append(dict(r=[x, y, q['w'], q['h']], fx=q['fx'][0], c=["%06X" % q['fx'][1], "%06X" % q['fx'][2]]))
        used = max((q['p'][1] + q['h'] for q in rects), default=1); th = size
        while th // 2 >= used and th > 16: th //= 2
        tex = tex[:th]
        s.tex = tex; s.size = (size, th); r4 = lambda v: [round(float(n), 3) for n in v]
        def rect(q): x, y = rects[q]['p']; return [x, y, x + rects[q]['w'], y + rects[q]['h']]
        cubes = []
        for c, uv in zip(s.cubes, out):
            f = [c['f'][k] - c['inf'] for k in range(3)]; z = [c['s'][k] + 2 * c['inf'] for k in range(3)]; e = dict(b=c['b'], f=r4(f), s=r4(z), uv=[rect(uv[q][0]) if q in uv else None for q in 'nsewud'])
            if any(c['r']): e['r'] = r4(c['r']); e['o'] = r4(c['o'])
            gl = max([uv[q][1] for q in uv] or [0])
            if gl: e['g'] = gl
            cubes.append(e)
        webs = []
        for w, q in zip(s.webs, wuv):
            x, y = rects[q]['p']; e = dict(v=[[v[0].i] + r4(v[1:4]) + r4([x + v[4] * rects[q]['w'], y + v[5] * rects[q]['h']]) for v in w['v']]); g = getattr(w['mat'], 'glow', 0) if w['g'] is None else w['g']
            if g: e['g'] = g
            webs.append(e)
        s.json = dict(format=1, slot=s.slot, name=s.name, texture=s.id, size=list(s.size), bones=[{k: v for k, v in dict(n=b.name, p=b.parent, o=r4(b.pos), r=r4(b.rot), a=b.anim).items() if k in ('n', 'p') or (any(v) if k != 'a' else v)} for b in s.bones], cubes=cubes)
        if webs: s.json['webs'] = webs
        if regions: s.json['regions'] = regions
        if s.fx: s.json['fx'] = s.fx
        s.json.update(s.extra); return s
    def save(s):
        d = os.path.join(OUT, s.slot); os.makedirs(d, exist_ok=True); Image.fromarray((s.tex * 255 + .5).astype(np.uint8), 'RGBA').save(os.path.join(d, s.id + ".png"), optimize=True); json.dump(s.json, open(os.path.join(d, s.id + ".json"), "w"), separators=(',', ':'))

# ---------------------------------------------------------------- preview renderer (reads the exported data, like the game does)
def lit(tex, js, t=1.3):
    tex = tex.copy()
    for g in js.get('regions', []):
        x, y, w, h = g['r']; Y, X = np.mgrid[y:y + h, x:x + w].astype(float); b = tex[y:y + h, x:x + w]; yy = (Y - y) if g['fx'] in ('flame', 'lights') else Y; b[..., :3] = np.clip(fx_eval(g['fx'], X - (x if g['fx'] == 'lights' else 0), yy, t, int(g['c'][0], 16), int(g['c'][1], 16)) * b[..., :3], 0, 1)
    return tex
def quads(js, tex, base=None, pose=None):
    """List of (4x3 points, 4x2 uv, normal, glow, texture). base: function that places the whole model."""
    M = []
    for i, b in enumerate(js['bones']):
        rot = R(*b.get('r', (0, 0, 0))); pos = np.array(b.get('o', (0, 0, 0)), float)
        if pose and b['n'] in pose: rot = rot @ R(*pose[b['n']])
        if b['p'] >= 0: pr, pp = M[b['p']]; pos = pp + pr @ pos; rot = pr @ rot
        M.append((rot, pos))
    out = []; put = base or (lambda q: q); w, h = tex.shape[1], tex.shape[0]
    for c in js['cubes']:
        br, bp = M[c['b']]; f = np.array(c['f']); s = np.array(c['s']); cr = R(*c.get('r', (0, 0, 0))); o = np.array(c.get('o', (0, 0, 0)))
        for q, face in enumerate('nsewud'):
            uv = c['uv'][q]
            if uv is None: continue
            pts = np.array([bp + br @ (o + cr @ (f + s * np.array(k) - o)) for k in FACES[face]]); n = br @ cr @ np.array(NORMAL[face], float); u0, v0, u1, v1 = uv; out.append((put(pts), np.array([[u0, v0], [u1, v0], [u1, v1], [u0, v1]], float), put(np.array([n]) , True)[0] if base else n, c.get('g', 0), tex))
    for wq in js.get('webs', []):
        pts = np.array([M[v[0]][1] + M[v[0]][0] @ np.array(v[1:4]) for v in wq['v']]); n = np.cross(pts[1] - pts[0], pts[2] - pts[0]); n = n / (np.linalg.norm(n) + 1e-9); uv = np.array([v[4:6] for v in wq['v']], float)
        out.append((put(pts), uv, put(np.array([n]), True)[0] if base else n, wq.get('g', 0), tex))
    return out
def mirror(qs):
    r = []
    for p, uv, n, g, t in qs: p = p.copy(); p[:, 0] *= -1; n = n.copy(); n[0] *= -1; r.append((p, uv, n, g, t))
    return r
def render(qs, yaw, pitch, size, scale, center=(0, 0, 0), bg=(0.105, 0.075, 0.17)):
    W, H = size; img = np.ones((H, W, 3)) * np.array(bg); zb = np.full((H, W), 1e9); V = R(pitch, 0, 0) @ R(0, yaw, 0); C = np.array(center, float); soft = []
    L0 = np.array([-.35, .8, -.6]); L0 /= np.linalg.norm(L0); L1 = np.array([.6, .45, -.35]); L1 /= np.linalg.norm(L1)
    def draw(p, uv, n, g, tex, blend):
        q = (p - C) @ V.T; nn = V @ n; sx = W / 2 + q[:, 0] * scale; sy = H / 2 - q[:, 1] * scale; z = q[:, 2]
        light = 1.0 if g else min(1.0, .42 + .55 * max(0, nn @ L0) + .35 * max(0, nn @ L1))
        for tri in ((0, 1, 2), (0, 2, 3)):
            a, b, c = tri; x0 = max(0, int(min(sx[a], sx[b], sx[c]))); x1 = min(W - 1, int(max(sx[a], sx[b], sx[c])) + 1); y0 = max(0, int(min(sy[a], sy[b], sy[c]))); y1 = min(H - 1, int(max(sy[a], sy[b], sy[c])) + 1)
            if x1 < x0 or y1 < y0: continue
            den = (sy[b] - sy[c]) * (sx[a] - sx[c]) + (sx[c] - sx[b]) * (sy[a] - sy[c])
            if abs(den) < 1e-7: continue
            Y, X = np.mgrid[y0:y1 + 1, x0:x1 + 1] + .5; l0 = ((sy[b] - sy[c]) * (X - sx[c]) + (sx[c] - sx[b]) * (Y - sy[c])) / den; l1 = ((sy[c] - sy[a]) * (X - sx[c]) + (sx[a] - sx[c]) * (Y - sy[c])) / den; l2 = 1 - l0 - l1
            ins = (l0 >= -1e-6) & (l1 >= -1e-6) & (l2 >= -1e-6); zz = l0 * z[a] + l1 * z[b] + l2 * z[c]; zs = zb[y0:y1 + 1, x0:x1 + 1]; ins &= zz < zs - 1e-4
            if not ins.any(): continue
            u = np.clip((l0 * uv[a, 0] + l1 * uv[b, 0] + l2 * uv[c, 0]).astype(int), 0, tex.shape[1] - 1); v = np.clip((l0 * uv[a, 1] + l1 * uv[b, 1] + l2 * uv[c, 1]).astype(int), 0, tex.shape[0] - 1); s = tex[v, u]; al = s[..., 3]
            sub = img[y0:y1 + 1, x0:x1 + 1]
            if blend: m = ins & (al > .02); sub[m] = sub[m] * (1 - al[m][:, None]) + s[m][:, :3] * light * al[m][:, None]
            else:
                m = ins & (al > .9); sub[m] = s[m][:, :3] * light; zs[m] = zz[m]
                if (ins & (al > .02) & (al <= .9)).any() and tri == (0, 1, 2): soft.append((q[:, 2].mean(), p, uv, n, g, tex))
    for q in qs: draw(*q, False)
    for q in sorted(soft, key=lambda e: -e[0]): draw(*q[1:], True)
    return (np.clip(img, 0, 1) * 255).astype(np.uint8)

def mannequin(head=True):
    m = Model('man', 'x', 'x', 1); sk = plain(0x8A7F96, .03); sh = plain(0x4B4260, .04); pa = plain(0x332C45, .04); r = m.root
    r.box(-4, 0, -4, 8, 8, 8, sk); r.box(-4, -12, -2, 8, 12, 4, sh); r.box(-8, -12, -2, 4, 12, 4, sh); r.box(4, -12, -2, 4, 12, 4, sh); r.box(-4, -24, -2, 4, 12, 4, pa); r.box(0, -24, -2, 4, 12, 4, pa)
    r.box(-3, 3, -4.02, 2, 1, .02, plain(0xEDE6FF, 0), faces='n'); r.box(1, 3, -4.02, 2, 1, .02, plain(0xEDE6FF, 0), faces='n'); r.box(-2, 3, -4.03, 1, 1, .02, plain(0x3A2A5C, 0), faces='n'); r.box(1, 3, -4.03, 1, 1, .02, plain(0x3A2A5C, 0), faces='n')
    m.build(); return quads(m.json, m.tex)
_MAN = None
def flap_pose(js, spread, flap):
    """Pose of all wing bones: spread 1 = open, 0 = folded, flap = angle of the wing beat (radians)."""
    out = {}
    for b in js['bones']:
        for a in b.get('a', []):
            if a['d'] == 'flap': out[b['n']] = [a['fold'][k] * (1 - spread) + a['amp'][k] * math.sin(flap - a.get('lag', 0)) for k in range(3)]
    return out
def shot(model, size=(200, 200), view=None, body=True, scale=None, pose=None, center=None):
    global _MAN
    if _MAN is None: _MAN = mannequin()
    tex = lit(model.tex, model.json); qs = quads(model.json, tex, pose=pose); slot = model.slot
    if slot == 'wings' or model.json.get('mirror'): qs = qs + mirror(qs)
    if slot == 'pet':
        px, py, pz = 6, 0, 0
        for i, q in enumerate(qs): qs[i] = (q[0] + np.array([px, py, pz]),) + q[1:]
    yaw, pitch = view or model.view or {'wings': (180 + 24, -8), 'back': (180 - 30, -10)}.get(slot, (28, -12))
    pts = np.concatenate([q[0] for q in qs]); lo, hi = pts.min(0), pts.max(0)
    if body: lo = np.minimum(lo, [-4, 0, -4] if slot not in ('wings', 'back') else [-8, -12, -2]); hi = np.maximum(hi, [4, 8, 4] if slot not in ('wings', 'back') else [8, 0, 2])
    c = center or (lo + hi) / 2; corners = np.array([[x, y, z] for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])]) - c; v = corners @ (R(pitch, 0, 0) @ R(0, yaw, 0)).T; sc = scale or min(size[0] / (np.ptp(v[:, 0]) + 1), size[1] / (np.ptp(v[:, 1]) + 1))
    return render((_MAN if body else []) + qs, yaw, pitch, size, sc, c)
def sheet(models, path, cols=6, size=(190, 190), views=None, **k):
    from PIL import ImageDraw
    tiles = []
    for m in models:
        for v in (views or [None]):
            im = Image.fromarray(shot(m, size, v, **k)); ImageDraw.Draw(im).text((4, 3), m.id, fill=(230, 215, 255)); tiles.append(im)
    rows = (len(tiles) + cols - 1) // cols; out = Image.new('RGB', (cols * (size[0] + 3), rows * (size[1] + 3)), (8, 5, 14))
    for i, t in enumerate(tiles): out.paste(t, ((i % cols) * (size[0] + 3), (i // cols) * (size[1] + 3)))
    out.save(path, quality=90)
