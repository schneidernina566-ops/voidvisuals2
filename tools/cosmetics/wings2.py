"""Wings that came with version 2.2."""
from shapes import *
from wings import feather, feather_wing, web_wing, membrane, lobe, FLAP
from PIL import ImageDraw
SHEET = dict(cols=5, size=(230, 190))
def deg(a): return math.cos(math.radians(a)), math.sin(math.radians(a))
def two(q, x, y, z, w, h, arr, glow=None):
    """Picture that is seen from both sides."""
    q.box(x, y, z, w, h, 0, image(arr), faces='n', glow=glow); q.box(x, y, z, w, h, 0, image(arr[:, ::-1]), faces='s', glow=glow)
def lined(b, pts, mat, t=.55, z=0, **k):
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]): l = math.hypot(x1 - x0, y1 - y0); b.cbox((x0 + x1) / 2, (y0 + y1) / 2, z, t, l + t * .6, t, mat, (0, 0, math.degrees(math.atan2(y1 - y0, x1 - x0)) - 90), **k)
UP = [(0, .10), (.10, .46), (.38, .86), (.72, .99), (.97, .93), (.93, .66), (.74, .40), (.42, .14), (.14, .02)]
LONG = [(0, .42), (.10, .62), (.40, .82), (.74, .95), (.97, .86), (.98, .62), (.80, .42), (.45, .30), (.12, .30)]
DROP = [(0, .92), (.20, .99), (.52, .86), (.78, .58), (.90, .28), (.82, .04), (.62, .06), (.38, .30), (.14, .66)]

def fairy_wings():
    m = Model('fairy_wings', 'wings', 'Fairy Wings'); up = lobe(42, 40, UP, (0, .06), (0xFFFFFF, 0xB9F6E4, 0x8AD8FF), 0xE9FFF9, 0xFFFFFF); lo = lobe(28, 40, DROP, (0, .95), (0xFFFFFF, 0xFFD0F2, 0xB9A6FF), 0xFFF4FF, 0xFFFFFF)
    for arr in (up, lo): bright = arr[..., :3].min(-1) > .86; arr[..., 3] = np.where(arr[..., 3] > .5, np.where(bright, .95, .58), 0)
    a = m.bone('arm', (.5, -3.6, 2.7), (0, -30, 0), [FLAP((0, -44, 0), (0, 34, 0))]); b = m.bone('fore', (.5, -4.8, 2.9), (0, -38, 0), [FLAP((0, -36, 0), (0, 28, 0), .5)]); two(a, 0, -2.0, 0, 21, 20, up, .55); two(b, 0, -18, .2, 14, 19, lo, .55)
    a.horn((.2, .4, 0), (0, 0, -36), 13, .45, .16, 5, (0, 0, -10), neon(0xE9FFF9)); b.horn((.2, .2, 0), (0, 0, -140), 10, .4, .16, 4, (0, 0, 8), neon(0xFFE9FB))
    m.effect(t='sparkle', c=['FFFFFF', 'B9F6E4', 'FFD0F2'], n=16, box=[2, -15, 2, 15, 9, 10], both=1); m.effect(t='glow', c=['B9F6E4'], r=11, at=[0, -3, 4], a=.2); return m
def clockwork_wings():
    m = Model('clockwork_wings', 'wings', 'Clockwork Wings'); br = metal(0xC98A3A, .45); dk = metal(0x5A4030, .3); st = metal(0xD9C29A, .5); cu = metal(0xB0603A, .4); b0 = m.bone('arm', (.8, -2.4, 2.8), (0, -24, 0), [FLAP((0, -34, -20), (0, 18, 6))]); b1 = b0.bone('fore', (7.6, 5.6, 0), (0, 0, 0), [FLAP((0, 0, -30), (0, 9, -6), .7)])
    def gear(b, x, y, z, r, mat, s, n=8):
        g = b.bone(f'g{x}{y}', (x, y, z), (0, 0, 0), [SPIN('z', s)]); g.ring  # wheel around the z axis
        for i in range(n): c, q = deg(360 * i / n); g.cbox(r * c, r * q, 0, r * .5, r * .36, .7, mat, (0, 0, 360 * i / n)); g.cbox(r * .72 * c, r * .72 * q, 0, r * .66, r * .34, .6, mat, (0, 0, 360 * i / n + 90))
        for i in range(2): g.cbox(0, 0, 0, r * 1.5, r * .22, .5, dk, (0, 0, 90 * i + 20))
        g.cbox(0, 0, 0, r * .5, r * .5, 1.0, st, (0, 0, 45))
    lined(b0, [(0, 0), (7.6, 5.6)], dk, 1.2); lined(b1, [(0, 0), (8.8, -.6)], dk, 1.0); gear(b0, 0.9, .6, .4, 2.3, br, .12); gear(b1, 0, 0, .5, 1.9, cu, -.18); gear(b0, 4.0, 1.9, .9, 1.3, st, -.3, 6); gear(b1, 8.8, -.6, .4, 1.2, br, .3, 6)
    for i in range(5):
        t = i / 4; l = 14.5 - 5.5 * t; a = 8 - 66 * t; q = b1.bone(f'p{i}', (8.6 - 7.2 * t, -.5, .1 + .14 * i), (0, 0, a - 90), [FLAP((0, 0, 0), (0, 0, 3), .3 * i)]); q.cbox(0, l * .42, 0, 2.1, l * .84, .35, br if i % 2 == 0 else cu); q.cbox(0, l * .9, 0, 1.3, l * .16, .32, st); q.cbox(0, l * .45, -.2, .5, l * .7, .3, dk)
        for k in (.2, .7): q.cbox(0, l * k, -.38, .6, .6, .2, st)
    for i in range(4): t = i / 3; l = 8.8 - 1.8 * t; q = b0.bone(f's{i}', (6.6 - 5.4 * t, 4.4 - 3.8 * t, .5 + .14 * i), (0, 0, 186 - 6 * i)); q.cbox(0, l * .45, 0, 1.9, l * .9, .35, cu if i % 2 == 0 else br); q.cbox(0, l * .94, 0, 1.1, l * .14, .32, st); q.cbox(0, l * .4, -.2, .45, l * .6, .3, dk)
    m.effect(t='steam', c=['E9DDCB'], n=6, box=[2, -6, 2, 12, 6, 7], both=1); return m
def frost_wings():
    m = Model('frost_wings', 'wings', 'Frost Wings'); F = feather(0xD9F1FF, 0x6FC4FF, 0xFFFFFF, .22, .25); feather_wing(m, F, feather(0xEAF8FF, 0x9AD8FF, 0xFFFFFF, .15, .2), feather(0xFFFFFF, 0xCDEBFF), shard(0xBFE6FF, 1, 0xFFFFFF), P=(8, 16.0, 9.0, 24, -86), glow=.35, cg=.35)
    b = m.bones[2]; s = shard(0x9AD8FF, 1, 0xFFFFFF)
    for i in range(5): b.horn((6.0 - 1.2 * i, .5, .2), (0, 0, -16 + 7 * i), 3.6 - .4 * abs(i - 1), .9, .2, 3, (0, 0, 0), s, glow=.4)
    m.effect(t='snow', c=['FFFFFF', 'D9F1FF'], n=12, box=[2, -16, 2, 18, 8, 9], both=1); m.effect(t='glow', c=['8AD8FF'], r=12, at=[0, -3, 4], a=.2); return m
def _leafimg(w, h, c1, c2, vein):
    y, x = grid(w, h); u = np.abs((x + .5) / w * 2 - 1); v = (y + .5) / h; half = np.sin(np.clip(v, 0, 1) ** .75 * math.pi) * .98 + .06; a = (u <= half).astype(float); rng = np.random.default_rng(5); k = (rng.random((h, w)) - .5) * .14; col = mix(tones(rgb(c1), k), tones(rgb(c2), k), v[..., None]); col[(((y - u * w * .5) % 5) < 1)] = rgb(vein); col[u < 1.3 / w] = rgb(vein); col[(u > half - 2.2 / w)] *= .72; return rgba(col, a)
def leaf_wings():
    m = Model('leaf_wings', 'wings', 'Leaf Wings'); w = wood(0x7A5230); A = [_leafimg(14, 30, 0x8EDB5A, 0x3F9A3A, 0xC9F29A), _leafimg(14, 30, 0x5FBF4A, 0x2C7A36, 0xA9E07E), _leafimg(14, 30, 0xB8E86A, 0x66B544, 0xE4FFB8)]; b0 = m.bone('arm', (.8, -3.0, 2.7), (0, -26, 0), [FLAP((0, -36, -12), (0, 22, 5))]); b1 = b0.bone('fore', (6.8, 6.6, 0), (0, 0, 0), [FLAP((0, 0, -34), (0, 9, -6), .7)]); lined(b0, [(0, 0), (3.0, 4.2), (6.8, 6.6)], w, .9); lined(b1, [(0, 0), (4.6, .4), (8.4, -1.6)], w, .7)
    for i, (b, x, y, l, a) in enumerate(((b1, 8.4, -1.6, 12.5, -12), (b1, 7.0, -.8, 13.5, -34), (b1, 5.0, .2, 13.0, -54), (b1, 2.8, .3, 12.0, -70), (b1, .4, 0, 11.0, -84), (b0, 4.8, 5.4, 9.5, -94), (b0, 2.8, 3.8, 8.0, -100), (b0, 1.2, 1.6, 6.5, -106), (b1, 6.4, -.2, 7.0, 34), (b1, 2.2, .4, 6.0, 58), (b0, 4.4, 5.0, 5.0, 96))):
        q = b.bone(f'l{i}', (x, y, .12 * i), (0, 0, a + 90), [FLAP((0, 0, 0), (0, 6, 3), .4 * i), SW(.12)]); arr = A[i % 3]; two(q, -l * .23, -l, 0, l * .46, l, arr)
    m.effect(t='leaf', c=['8EDB5A', 'C9F29A'], n=6, box=[2, -16, 2, 16, 6, 9], both=1); return m
def raven_wings():
    m = Model('raven_wings', 'wings', 'Raven Wings'); feather_wing(m, feather(0x30304C, 0x4F6BD0, 0x7F93E8, .08, .3), feather(0x2A2A44, 0x4257A8, 0x5E72C8, 0, .28), feather(0x3C3C62, 0x6A58C4), fur(0x2A2A42, .2), P=(9, 17.0, 9.5, 24, -86), w=3.1); m.effect(t='feather', c=['23233A', '3B4F9A'], n=5, box=[2, -20, 2, 16, 2, 8], both=1); return m
def golden_wings():
    m = Model('golden_wings', 'wings', 'Golden Wings'); g = lambda a, b: feather(a, b, 0xFFF3C4, 0, .5); feather_wing(m, g(0xF0B436, 0xC97F1C), g(0xFFD15A, 0xE09A28), g(0xFFE28A, 0xF0B436), metal(0xF3BE3C, .5), P=(8, 16.0, 9.5, 20, -84), cg=.25, glow=.15); b = m.bones[1]; ball(b, 0, 0, .6, 1.5, metal(0xFFD766, .5)); b.cbox(0, 0, 1.9, 1.3, 1.3, .8, gem(0xA855F7), (0, 0, 45), glow=.6); m.effect(t='sparkle', c=['FFF3C4', 'FFD766'], n=16, box=[2, -14, 2, 18, 8, 9], both=1); return m
def bat_wings():
    m = Model('bat_wings', 'wings', 'Bat Wings'); web_wing(m, fur(0x4B2590, .16), plain(0xE9DDFB), membrane(0x5B2BB5, 0x8E55E8, 0x43208A, 0x35186E, .34), L=(5.2, 6.0), ang=(58, 30), F=((12.0, 20), (12.5, -16), (10.5, -48), (8.5, -78)), thick=1.3, amp=1.4); return m
def dragonfly_wings():
    m = Model('dragonfly_wings', 'wings', 'Dragonfly Wings')
    def cell(w, h, c1, c2, pts, root):
        arr = lobe(w, h, pts, root, (0xFFFFFF, c1, c2), 0x4FA9C0, 0xFFFFFF); y, x = grid(w, h); net = ((x + 2 * (y // 4 % 2)) % 5 < 1) | (y % 4 < 1); a = arr[..., 3] > .5; arr[a & net, :3] = mix(arr[a & net, :3], rgb(0x5FB8CC), .55); arr[..., 3] = np.where(a, np.where(net, .92, .62), 0); return arr
    up = cell(54, 16, 0x9CF0FF, 0x6FB8FF, LONG, (0, .40)); lo = cell(48, 16, 0xB8FFE4, 0x7DE0C8, LONG, (0, .40))
    for i, (y, a, L, arr, lag) in enumerate(((-2.2, 22, 22, up, 0), (-4.2, -8, 20, lo, .6))): b = m.bone(f'w{i}', (.5, y, 2.6 + .2 * i), (0, -22, a), [FLAP((0, -58, -40 + 20 * i), (0, 16, 14), lag)]); two(b, 0, -2.7, 0, L, 6.6, arr, .45); b.cbox(L * .45, 1.0 - .1, 0, L * .9, .34, .34, neon(0x9CF0FF, .3), (0, 0, 6)); b.cbox(L * .86, 2.0, 0, 1.6, .7, .3, plain(0x2B5C6E))
    m.effect(t='sparkle', c=['FFFFFF', '9CF0FF'], n=10, box=[2, -10, 2, 18, 6, 10], both=1); return m
def jet_wings():
    m = Model('jet_wings', 'wings', 'Jet Wings'); s = metal(0xB9B4D0, .4); d = metal(0x3A3252, .3); v = metal(0x7C3AED, .35); fl = fxmat('flame', 0x5B8CFF, 0xE9F4FF); b0 = m.bone('arm', (1.2, -3.4, 2.8), (0, -14, 8), [FLAP((0, -30, 58), (0, 5, 4))])
    for i, (x0, x1, y0, y1) in enumerate(((0, 5, 3.2, -4.2), (5, 9.5, 2.2, -4.2), (9.5, 13.4, 1.0, -4.0), (13.4, 16.4, -.4, -3.6))): b0.box(x0, y1, -.35 + .02 * i, x1 - x0 + .1, y0 - y1, .7 - .04 * i, s); b0.box(x0, y0 - .4, -.42, x1 - x0 + .15, .8, .84, v); b0.box(x0, y1 - .3, -.3, x1 - x0 + .1, .5, .6, d)
    b0.cbox(16.6, -1.2, 0, .6, 5.6, .9, v); b0.cbox(16.6, 1.9, 0, .4, .8, .5, neon(0xFF4D6E)); b0.cbox(7.0, -1.4, -.4, 6.0, .3, .2, neon(0xC084FC)); star3(b0, 11.0, -1.6, -.45, 1.3, 0xE9D5FF, t=.12, glow=.4, px=12)
    for i, x in enumerate((3.4, 9.0)):
        q = b0.bone(f'e{i}', (x, -1.8, 1.4), (0, 0, 0)); disc(q, 0, 0, 0, 1.55 - .25 * i, 5.4 - i, d); disc(q, 0, 2.7 - .5 * i, 0, 1.75 - .25 * i, .7, s); disc(q, 0, -2.8 + .5 * i, 0, 1.7 - .25 * i, .7, v); f = q.bone(f'fl{i}', (0, -3.1 + .5 * i, 0), (0, 0, 0), [dict(d='squash', a=.18, s=2.2 + .3 * i)])
        for k, (w, h) in enumerate(((2.1, 1.7), (1.5, 1.7), (.8, 1.6))): f.cbox(0, -.8 - 1.5 * k, 0, w - .3 * i, h, w - .3 * i, fl)
    m.effect(t='smoke', c=['8E86A8', 'C9C2DE'], n=6, box=[2, -14, 2, 12, -7, 7], both=1); m.effect(t='glow', c=['5B8CFF'], r=5, at=[5, -8.5, 4.6], a=.3, both=1); return m
def bloom(b, x, y, z, a, r, petal, center):
    """Small flat blossom that needs six boxes only."""
    for i in range(5): q = a + 72 * i; b.cbox(x + .56 * r * math.sin(math.radians(q)), y + .56 * r * math.cos(math.radians(q)), z + .03 * i, .82 * r, 1.0 * r, .34, petal, (0, 0, -q))
    b.cbox(x, y, z - .2, .6 * r, .6 * r, .4, center, (0, 0, a))
def sakura_wings():
    m = Model('sakura_wings', 'wings', 'Sakura Wings'); w = wood(0x5B3A34); P = [cloth(0xFFC2DD, .06), cloth(0xFF9AC6, .06), cloth(0xFFE3F0, .05)]; c = cloth(0xE2407F, .05); b0 = m.bone('arm', (.8, -3.0, 2.7), (0, -24, 0), [FLAP((0, -38, -14), (0, 20, 6))]); b1 = b0.bone('fore', (6.4, 6.4, 0), (0, 0, 0), [FLAP((0, 0, -32), (0, 9, -6), .7)])
    lined(b0, [(0, 0), (2.6, 3.6), (6.4, 6.4)], w, 1.0); lined(b1, [(0, 0), (4.4, 1.0), (8.6, -.4), (12.0, -3.2)], w, .75)
    tw = [(b1, (8.6, -.4), (12.8, 2.4)), (b1, (4.4, 1.0), (6.6, 5.0)), (b1, (8.6, -.4), (9.2, -6.6)), (b1, (4.4, 1.0), (4.8, -8.0)), (b1, (.6, 0), (.4, -8.6)), (b0, (4.4, 5.0), (3.4, -3.8)), (b0, (2.2, 3.0), (1.2, -3.6))]
    for i, (b, p, q) in enumerate(tw):
        lined(b, [p, q], w, .45, .06 * i); n = 5
        for k in range(n):
            t = (k + .6) / n; x = p[0] + (q[0] - p[0]) * t + .7 * (-1) ** k; y = p[1] + (q[1] - p[1]) * t + .3 * (-1) ** k; bloom(b, x, y, -.5 - .1 * (k % 3) + (1.3 if (k + i) % 3 == 0 else 0), 40 * k + 17 * i, 1.75 - .22 * ((k + i) % 3), P[(i + k) % 3], c)
    for i, (x, y) in enumerate(((3, .4), (6.6, 1.0), (10.2, -1.2), (11.8, -3.2))): bloom(b1, x, y, -.8, 30 * i, 2.0, P[i % 3], c)
    m.effect(t='petal', c=['FFC2DD', 'FF9AC6', 'FFFFFF'], n=12, box=[2, -18, 2, 17, 6, 9], both=1); return m
def bone_wings():
    m = Model('bone_wings', 'wings', 'Bone Wings'); b = leather(0xEDE4D0); d = leather(0xCDBF9F); b0 = m.bone('arm', (1.0, -2.0, 2.6), (0, -24, 66), [FLAP((0, -36, -30), (0, 20, 8))]); b1 = b0.bone('fore', (7.2, 0, 0), (0, 0, -34), [FLAP((0, 0, 72), (0, 8, -7), .6)]); b2 = b1.bone('hand', (8.0, 0, 0), (0, 0, -24), [FLAP((0, 0, -50), (0, 9, -8), 1.2)])
    def bone(q, l, t): q.cbox(l / 2, 0, 0, l * .86, t, t, b); [(q.cbox(x, t * .42, 0, t * 1.2, t * .9, t * 1.2, b), q.cbox(x, -t * .42, 0, t * 1.2, t * .9, t * 1.2, d)) for x in (l * .06, l * .94)]
    bone(b0, 7.2, 1.3); bone(b1, 8.0, 1.05); bone(b2, 5.0, .85)
    for i in range(12):
        q, x, base = (b2, 5.0 - 1.5 * i, 8) if i < 4 else (b1, 7.4 - 1.5 * (i - 4), 32) if i < 9 else (b0, 5.6 - 1.9 * (i - 9), 66); a = -4 - 9.0 * i + (0 if i < 9 else 8); l = 14.0 - .75 * i; k = q.bone(f'r{i}', (x, -.2, .1 * (i % 3)), (0, 0, a - base - 90 + 0), [FLAP((0, 0, 0), (0, 3, 3), .3 * i)]); k.chain((0, 0, 0), (0, 0, 0), [(.75, l * .42, .6, (0, 0, 0)), (.6, l * .36, .5, (0, 0, -7)), (.36, l * .26, .34, (0, 0, -8))], b if i % 2 == 0 else d)
    s = b0.bone('skull', (.4, .3, .9), (0, 0, -66)); s.cbox(0, 0, 0, 2.4, 2.1, 1.6, b); s.cbox(0, -1.2, 0, 1.5, .8, 1.4, d)
    for e in (-1, 1): s.cbox(e * .6, .05, .82, .7, .7, .1, neon(0x9FFF6B))
    m.effect(t='smoke', c=['9FFF6B', '4B8F3A'], n=6, box=[2, -12, 2, 17, 8, 8], both=1); return m
def storm_wings():
    m = Model('storm_wings', 'wings', 'Storm Wings'); y = neon(0xFFE45C, .7); bl = fxmat('energy', 0x3B82F6, 0xE0F2FF); cl = fur(0x5B6485, .14); cl2 = fur(0x7E88AC, .14); b0 = m.bone('arm', (.8, -2.4, 2.8), (0, -24, 0), [FLAP((0, -34, -14), (0, 18, 6))]); b1 = b0.bone('fore', (7.4, 5.8, 0), (0, 0, 0), [FLAP((0, 0, -30), (0, 9, -6), .7)])
    for i, (b, x, yy, r) in enumerate(((b0, .8, .4, 1.9), (b0, 3.0, 2.6, 2.3), (b0, 5.6, 4.8, 2.5), (b1, .8, .2, 2.7), (b1, 3.8, .6, 2.4), (b1, 6.6, -.2, 2.1), (b1, 9.2, -1.4, 1.7))): ball(b, x, yy, .1 * (i % 2), r, cl if i % 2 else cl2)
    for i, (b, x, yy, l, a) in enumerate(((b1, 9.6, -2.0, 12.0, -28), (b1, 7.0, -1.4, 13.5, -48), (b1, 4.2, -.8, 13.0, -66), (b1, 1.2, -1.0, 11.5, -80), (b0, 5.6, 3.4, 9.5, -92), (b0, 3.0, 1.2, 7.5, -98))):
        q = b.bone(f'z{i}', (x, yy, .1 * i), (0, 0, a + 90), [FLAP((0, 0, 0), (0, 4, 3), .4 * i)]); mt = y if i % 2 == 0 else bl; s = l / 12; lined(q, [(0, 0), (-1.0 * s, -4.4 * s), (1.2 * s, -4.9 * s), (-.6 * s, -8.8 * s), (.9 * s, -9.0 * s), (-.2 * s, -12 * s)], mt, .95 * s)
    m.effect(t='bolt', c=['FFE45C', 'BAE6FD'], n=5, box=[3, -14, 2, 17, 6, 8], both=1); m.effect(t='glow', c=['60A5FA'], r=12, at=[0, -3, 4], a=.26); return m
def aurora_wings():
    m = Model('aurora_wings', 'wings', 'Aurora Wings'); F = feather(0xFFFFFF, None); a = lambda p, q: fxmat('aurora', p, q, F); feather_wing(m, a(0x34E3A0, 0x8B5CF6), a(0x35C9E0, 0xF472B6), a(0x9CF5D0, 0x60A5FA), fxmat('aurora', 0x34E3A0, 0x60A5FA), P=(9, 17.5, 10.0, 28, -86), glow=.4, cg=.5); m.effect(t='sparkle', c=['9CF5D0', 'C4B5FD', 'FFFFFF'], n=16, box=[2, -15, 2, 19, 10, 9], both=1); m.effect(t='glow', c=['34E3A0'], r=13, at=[0, -3, 4], a=.24); return m
def pixel_wings():
    m = Model('pixel_wings', 'wings', 'Pixel Wings'); rows = ["......kkkk......", "....kkwwwwkk....", "...kwwwwwwwwk...", "..kwwwwwwwwwwk..", ".kwwllwwwwwwwwk.", ".kwlkkllwwwwwwwk", "kwwk..kklllwwwwk", "kwk.kkwwwkkkllwk", "kwkkwwwwwwwwkkk.", "kkkwwwwwwwwwwk..", "k.kwlllwwwwwwk..", "...kkkkllwwwwk..", "....kwwwkkllk...", "....kwwwwwkk....", "....kllwwwk.....", ".....kkkkk......"]; arr = pic(rows, {'k': 0x2A1550, 'w': 0xF6EFFF, 'l': 0xB794FF}); h, w = arr.shape[:2]; b = m.bone('arm', (.6, -2.0, 2.8), (0, -24, 0), [FLAP((0, -44, 0), (0, 26, 6))]); s = 1.12; cols = {(42, 21, 80): plain(0x2A1550, .02), (246, 239, 255): plain(0xF6EFFF, .02), (183, 148, 255): plain(0xB794FF, .02)}
    for y in range(h):
        x = 0
        while x < w:
            if arr[y, x, 3] < .5: x += 1; continue
            x1 = x
            while x1 < w and arr[y, x1, 3] > .5 and (arr[y, x1, :3] == arr[y, x, :3]).all(): x1 += 1
            key = tuple(int(round(v * 255)) for v in arr[y, x, :3]); t = 1.3 if key == (42, 21, 80) else 1.0; b.box(x * s, (h / 2 - y) * s - 3.4, -t / 2, (x1 - x) * s, s, t, cols[key]); x = x1
    m.effect(t='square', c=['B794FF', 'F6EFFF', '7C3AED'], n=8, box=[2, -12, 2, 18, 7, 9], both=1); return m
def void_wings():
    m = Model('void_wings', 'wings', 'Void Wings'); K = plain(0x07040F, .02); r = fxmat('energy', 0x8B35FF, 0xF0ABFC); b0 = m.bone('arm', (.8, -2.6, 2.8), (0, -24, 0), [FLAP((0, -36, -16), (0, 18, 6))])
    for i, (l, a, w, o) in enumerate(((17.5, 52, 2.7, 1.8), (19.0, 29, 3.0, 2.2), (17.0, 6, 2.9, 2.4), (14.0, -18, 2.7, 2.4), (11.0, -43, 2.4, 2.2), (8.0, -68, 2.1, 1.8))):
        c, s = deg(a); q = b0.bone(f'b{i}', (1.4 + o * c, o * s, .22 * i), (0, 0, a - 90), [FLAP((0, 0, 22 - 9 * i), (0, 4, 3), .3 * i)])
        for x, y0, ww, h in ((0, 0, .7, .22), (0, .2, 1.0, .5), (0, .68, .72, .2), (0, .86, .4, .14)): q.cbox(x, l * (y0 + h / 2), 0, w * ww, l * h, .5, K); q.cbox(x, l * (y0 + h / 2) + .12, .02, w * ww + .62, l * h + .3, .3, r)
    d = b0.bone('core', (1.4, 0, .2), (0, 0, 0), [SPIN('z', .1)]); d.cbox(0, 0, 0, 3.0, 3.0, 1.3, K, (0, 0, 45)); d.cbox(0, 0, 0, 3.6, 3.6, .8, r); m.effect(t='smoke', c=['0B0616', '3B1A78'], n=12, box=[2, -14, 2, 18, 11, 8], both=1); m.effect(t='sparkle', c=['E9D5FF', 'FFFFFF'], n=10, box=[2, -14, 2, 18, 12, 8], both=1); m.effect(t='glow', c=['7C3AED'], r=13, at=[0, -2, 4], a=.28); return m
def _scaled(f, z):
    def g(): m = f(); m.scale = z; return m
    g.__name__ = f.__name__; return g
_Z = dict(fairy_wings=.74, clockwork_wings=.84, leaf_wings=.86, bat_wings=.92, dragonfly_wings=.86, jet_wings=.90, sakura_wings=.90, bone_wings=.82, storm_wings=.86, pixel_wings=.86, void_wings=.78)
ALL = [_scaled(f, _Z.get(f.__name__, .76)) for f in (fairy_wings, clockwork_wings, frost_wings, leaf_wings, raven_wings, golden_wings, bat_wings, dragonfly_wings, jet_wings, sakura_wings, bone_wings, storm_wings, aurora_wings, pixel_wings, void_wings)]
