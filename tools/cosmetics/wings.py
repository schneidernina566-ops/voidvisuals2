from shapes import *
SHEET = dict(cols=5, size=(230, 190))

def feather(c, tip=None, edge=None, ragged=0.0, shaft=.35):
    """Painted feather, the quill is at the top."""
    c = rgb(c); t = rgb(tip) if tip else None; e = rgb(edge) if edge else None
    def f(w, h, face, rng):
        y, x = grid(w, h); u = (x + .5) / w * 2 - 1; v = (y + .5) / h; half = np.where(v > .78, np.sqrt(np.clip(1 - ((v - .78) / .24) ** 2, 0, 1)), np.clip(.62 + v * 1.4, 0, 1)); a = (np.abs(u) <= half + .12).astype(float)
        if ragged: a *= (noise(w, h, rng, 2) > ragged * np.clip(v * 1.8 - .5, 0, 1)); 
        k = .16 - .30 * np.abs(u) + .10 * (((y - np.abs(u) * w * .5).astype(int) % 3) == 0) + (rng.random((h, w)) - .5) * .08 - .10 * v; k[np.abs(u) < 1.1 / w] += shaft; col = tones(c, k)
        if t is not None: col = mix(col, tones(t, k), np.clip(np.round((v * 1.9 - .95 + (rng.random((h, w)) - .5) * .2) * 5) / 5, 0, 1)[..., None])
        if e is not None:
            p = np.pad(a, 1); inner = p[:-2, 1:-1] * p[2:, 1:-1] * p[1:-1, :-2] * p[1:-1, 2:]; q = (a > 0) & (inner == 0) & (v > .3); col[q] = e
        return rgba(col, a)
    return f
def FLAP(fold, amp, lag=0.0): return dict(d='flap', fold=list(fold), amp=list(amp), lag=lag)

def feather_wing(m, prim, sec, cov, arm, root=(1.0, -2.0, 2.6), yaw=-26, L=(6.0, 6.5, 3.4), ang=(68, 40, 14), P=(8, 15.5, 9.5, 22, -84), S=(6, 9.8, 7.6), T=(4, 7.0, 4.6), w=3.0, glow=None, cg=None, amp=1.0):
    """Wing with three joints and three rows of feathers."""
    b0 = m.bone('arm', root, (0, yaw, ang[0]), [FLAP((0, -34, -34), (0, 20 * amp, 7 * amp))]); b1 = b0.bone('fore', (L[0], 0, 0), (0, 0, ang[1] - ang[0]), [FLAP((0, 0, 66), (0, 9 * amp, -7 * amp), .7)]); b2 = b1.bone('hand', (L[1], 0, 0), (0, 0, ang[2] - ang[1]), [FLAP((0, 0, -62), (0, 12 * amp, -10 * amp), 1.3)])
    for b, l, t in ((b0, L[0], 1.5), (b1, L[1], 1.3), (b2, L[2], 1.0)): b.cbox(l / 2, .1, 0, l + .7, t, t * .85, arm, glow=glow)
    def put(b, base, x, y, a, l, ww, z, mat, g=None): r = math.radians(a - base); b.cbox(x + math.cos(r) * l * .5, y + math.sin(r) * l * .5, z, ww, l, 0, mat, (0, 0, a - base + 90), faces='ns', glow=g if g is not None else glow)
    n = P[0]
    for i in range(n): t = i / (n - 1); put(b2 if i < n * .6 else b1, ang[2] if i < n * .6 else ang[1], (L[2] * (1 - t * 1.55)) if i < n * .6 else L[1] * (1 - (t - .55) * .9), -.1, P[3] + (P[4] - P[3]) * t ** .85, P[1] + (P[2] - P[1]) * t, w, .05 + .07 * i, prim)
    for i in range(S[0]): t = i / max(1, S[0] - 1); put(b1, ang[1], L[1] * (.62 - .62 * t), -.1, -84 - 9 * t, S[1] + (S[2] - S[1]) * t, w, .62 + .06 * i, sec)
    for i in range(T[0]): t = i / max(1, T[0] - 1); put(b0, ang[0], L[0] * (.86 - .8 * t), -.1, -92 - 6 * t, T[1] + (T[2] - T[1]) * t, w * .95, 1.0 + .05 * i, sec)
    for side, z in ((1, 1.32), (-1, -.42)):
        for i in range(4): put(b2, ang[2], L[2] * (1.0 - i * .30), .25, 2 - 18 * i, 5.6 - .3 * i, w * .82, z * .8 - side * .05 * i, cov, cg)
        for i in range(5): put(b1, ang[1], L[1] * (.96 - i * .23), .35, -62 - 7 * i, 4.9 - .2 * i, w * .86, z * .9 - side * .045 * i, cov, cg)
        for i in range(4): put(b0, ang[0], L[0] * (.96 - i * .30), .35, -84 - 4 * i, 4.2 - .3 * i, w * .84, z - side * .045 * i, cov, cg)
    return b0, b1, b2

def angel_wings():
    m = Model('angel_wings', 'wings', 'Angel Wings'); feather_wing(m, feather(0xFBF8FF, 0xFFDF9A), feather(0xF6F1FF, 0xFFE9B8), feather(0xFFFFFF, None), fur(0xFFFFFF, .08), glow=.45, cg=.45); m.effect(t='sparkle', c=['FFE08A', 'FFF7D6'], n=12, box=[2, -14, 2, 18, 8, 9], both=1); m.effect(t='glow', c=['FFE9B8'], r=13, at=[0, -4, 4], a=.24); m.effect(t='feather', c=['FFFFFF', 'FFF1CC'], n=4, box=[2, -20, 2, 15, 0, 8], both=1); return m

def web_wing(m, bone, claw, mem, L=(7.0, 8.0), ang=(70, 44), F=((15.5, 34), (15.0, -2), (12.5, -38), (10.0, -72)), root=(1.0, -2.0, 2.6), yaw=-24, thick=1.6, gl=None, amp=1.0, spikes=None):
    """Bat or dragon wing. The skin hangs between the fingers and moves with them."""
    b0 = m.bone('arm', root, (0, yaw, ang[0]), [FLAP((0, -36, -30), (0, 20 * amp, 8 * amp))]); b1 = b0.bone('fore', (L[0], 0, 0), (0, 0, ang[1] - ang[0]), [FLAP((0, 0, 78), (0, 8 * amp, -7 * amp), .6)])
    b0.cbox(L[0] / 2, 0, 0, L[0] + .8, thick, thick * .9, bone); b1.cbox(L[1] / 2, 0, 0, L[1] + .6, thick * .84, thick * .8, bone); ball(b1, 0, 0, 0, thick * .62, bone); ball(b1, L[1], 0, 0, thick * .56, bone)
    fs = []
    for i, (l, a) in enumerate(F):
        q = b1.bone(f'f{i}', (L[1], 0, 0), (0, 0, a - 90 - ang[1]), [FLAP((0, 0, -96 + 20 * i), (0, 5 * amp, -5 * amp), .9 + .2 * i)]); q.chain((0, 0, 0), (0, 0, 0), [(thick * .56, l * .4, thick * .5, (0, 0, 0)), (thick * .42, l * .34, thick * .4, (0, 0, 0)), (thick * .28, l * .26, thick * .3, (0, 0, 0))], bone); q.chain((0, l, 0), (0, 0, 0), [(.42, .9, .42, (0, 0, -8)), (.24, .8, .24, (0, 0, -10))], claw, glow=gl); fs.append((q, l))
    b1.horn((L[1], .4, 0), (0, 0, 8), 3.0, .95, .3, 4, (0, 0, -60), claw, glow=gl)
    if spikes:
        for i in range(3): b1.horn((L[1] * (.2 + .28 * i), thick * .4, 0), (0, 0, 14), 1.7 - .2 * i, .7, .25, 3, (0, 0, -30), spikes)
    K = 4
    def strip(A, B, w, h, mat):
        for j in range(K):
            t0, t1 = j / K, (j + 1) / K; (ba, pa, qa), (bb, pb, qb) = A, B; L_ = lambda p, q, t: [p[k] + (q[k] - p[k]) * t for k in range(3)]
            yield [(ba, *L_(pa, qa, t0), 0, t0), (bb, *L_(pb, qb, t0), 1, t0), (bb, *L_(pb, qb, t1), 1, t1), (ba, *L_(pa, qa, t1), 0, t1)]
    def web(A, B, w, h, mat):
        for v in strip(A, B, w, h, mat): m.web(v, mat, w, h)
    for i in range(len(fs) - 1): (a, la), (b, lb) = fs[i], fs[i + 1]; web((a, (0, 0, 0), (0, la, 0)), (b, (0, 0, 0), (0, lb, 0)), 18, 30, mem(i))
    q, l = fs[-1]; web((q, (0, 0, 0), (0, l, 0)), (b1, (0, 0, 0), (.4, -9.0, 0)), 18, 26, mem(3)); web((b1, (0, 0, 0), (.4, -9.0, 0)), (b0, (0, 0, 0), (-1.2, -7.2, 0)), 16, 22, mem(4)); return b0, b1, fs
def membrane(c1, c2, vein, edge, scal=.24):
    def mk(i):
        def f(w, h, face, rng):
            y, x = grid(w, h); u = (x + .5) / w; v = (y + .5) / h; lim = 1 - scal * 4 * u * (1 - u) * (1 if i < 4 else .8); a = (v <= lim).astype(float); k = (noise(w, h, rng, 4) - .5) * .30 - .14 * (1 - np.abs(u - .5) * 2) + (rng.random((h, w)) - .5) * .06; col = mix(tones(rgb(c1), k), tones(rgb(c2), k), np.clip(np.round((v * 1.2 - .15) * 7) / 7, 0, 1)[..., None])
            for q in (.28, .52, .74): m = np.abs(u - (.5 + (q - .5) * (0.25 + v))) * w < .6; col[m & (rng.random((h, w)) > .12)] = rgb(vein)
            rim = (v > lim - 1.3 / h) & (v <= lim); col[rim] = rgb(edge); return rgba(col, a)
        return f
    cache = {}
    return lambda i: cache.setdefault(i, mk(i))
def demon_wings():
    m = Model('demon_wings', 'wings', 'Demon Wings'); web_wing(m, metal(0x2E1B36, .2), neon(0xE03CFF), membrane(0x4A0F2E, 0x8E1240, 0xC2185B, 0xFF3D9A, .30)); m.effect(t='smoke', c=['2A0F33', '5B1140'], n=8, box=[2, -14, 2, 18, 6, 8], both=1); m.effect(t='ember', c=['FF3D9A', 'C026FF'], n=9, box=[2, -14, 2, 18, 8, 8], both=1); return m
def dragon_wings():
    m = Model('dragon_wings', 'wings', 'Dragon Wings'); web_wing(m, scales(0x5B2FB8, 0x8D63F0), metal(0x5CE6D6, .4), membrane(0x3B1F86, 0x2FB9B4, 0x7A55E0, 0x8CF5E8, .16), L=(8.0, 9.5), F=((18.0, 32), (17.5, -2), (14.5, -36), (11.5, -70)), thick=2.0, amp=1.1, spikes=metal(0x5CE6D6, .4)); m.effect(t='ember', c=['5CE6D6', 'A78BFA'], n=6, box=[2, -14, 2, 20, 8, 8], both=1); return m

def curve(pts, n=10):
    """Closed smooth curve through the points."""
    p = np.array(pts, float); out = []
    for i in range(len(p)):
        a, b, c, d = p[i - 1], p[i], p[(i + 1) % len(p)], p[(i + 2) % len(p)]
        for t in np.linspace(0, 1, n, endpoint=False): out.append(.5 * ((2 * b) + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    return np.array(out)
def lobe(w, h, pts, root, cols, border, spots):
    """Painted butterfly wing. pts: outline in 0..1 (y up), root: where it is attached."""
    from PIL import ImageDraw
    from scipy.ndimage import distance_transform_edt as edt
    c = curve(pts); im = Image.new('L', (w * 4, h * 4)); ImageDraw.Draw(im).polygon([(x * w * 4, (1 - y) * h * 4) for x, y in c], fill=255); a = np.asarray(im.resize((w, h), Image.BOX), float) / 255 > .5; d = edt(np.pad(a, 1))[1:-1, 1:-1]
    y, x = grid(w, h); dx = (x + .5) / w - root[0]; dy = root[1] - (y + .5) / h; r = np.hypot(dx * w, dy * h); ang = np.arctan2(-dy * h, dx * w); rm = r[a].max(); q = np.clip(r / rm, 0, 1); k = np.clip(np.round(q * 9) / 9, 0, 1)[..., None]
    col = np.where(k < .5, mix(rgb(cols[0]), rgb(cols[1]), k * 2), mix(rgb(cols[1]), rgb(cols[2]), k * 2 - 1)); col = col * (1 + .10 * np.sin(q * 26)[..., None]); lo, hi = ang[a & (r > rm * .4)].min(), ang[a & (r > rm * .4)].max(); vein = np.zeros_like(a)
    for t in np.linspace(lo, hi, 8)[1:-1]: vein |= (np.abs(ang - t) * r < .75) & (q > .22)
    vein |= (np.abs(q - .46 - .05 * np.cos((ang - lo) / (hi - lo) * 6.28 * 3)) * rm < .7) & (d > 3); bo = d < 3.6 + 1.2 * np.sin(ang * 14); col[vein] = tone(rgb(border), .10); col[bo] = rgb(border); col[a & (d < 1.5)] = tone(rgb(border), .22); per = [(px, py) for px, py in c[::3] if math.hypot(px - root[0], py - root[1]) > .5]
    for px, py in per:
        vx, vy = root[0] - px, root[1] - py; n = math.hypot(vx, vy); sx, sy = (px + vx / n * .07) * w, (1 - py - vy / n * .07) * h; m = np.hypot(x + .5 - sx, y + .5 - sy) < 1.0; col[m & a] = rgb(spots)
    return rgba(np.clip(col, 0, 1), a.astype(float))
def butterfly_wings():
    m = Model('butterfly_wings', 'wings', 'Butterfly Wings'); up = lobe(40, 44, [(0, .10), (.10, .46), (.38, .86), (.72, .99), (.97, .93), (.93, .66), (.74, .40), (.42, .14), (.14, .02)], (0, .06), (0xFFD6FA, 0xB45CFF, 0x4FD8F5), 0x20123A, 0xFFF4FF); lo = lobe(34, 36, [(0, .90), (.22, .98), (.62, .96), (.92, .72), (.86, .42), (.66, .22), (.60, .02), (.46, .16), (.26, .44), (.08, .70)], (0, .92), (0xFFE1F3, 0xF45CCB, 0x8B5CF6), 0x20123A, 0xFFF4FF)
    a = m.bone('arm', (.5, -4.4, 2.7), (0, -30, 0), [FLAP((0, -42, 0), (0, 36, 0))]); b = m.bone('fore', (.5, -5.2, 2.9), (0, -37, 0), [FLAP((0, -34, 0), (0, 30, 0), .5)])
    for q, arr, box in ((a, up, (0, -2.0, 0, 20, 22, 0)), (b, lo, (0, -16.0, .2, 17, 18, 0))): mt = image(arr); q.box(*box, mt, faces='n'); q.box(*box, image(arr[:, ::-1]), faces='s')
    for q, (x, y, l, t) in ((a, (.2, .6, 13, -34)), (b, (.2, .4, 9, -108))): q.horn((x, y, 0), (0, 0, t), l, .55, .2, 5, (0, 0, -10), plain(0x20123A))
    m.effect(t='sparkle', c=['F5D0FE', 'A5F3FC'], n=12, box=[2, -14, 2, 14, 8, 10], both=1); return m
def energy_wings():
    m = Model('energy_wings', 'wings', 'Purple Energy Wings'); e = fxmat('energy', 0x8B35FF, 0xF0ABFC); d = metal(0x3A2A5C, .3); b0 = m.bone('arm', (.8, -3.6, 2.8), (0, -24, 0), [FLAP((0, -34, 0), (0, 16, 0))]); b0.cbox(1.2, 0, 0, 2.6, 2.6, 1.2, d, (0, 0, 45)); b0.cbox(1.2, 0, .3, 1.4, 1.4, 1.2, e, (0, 0, 45))
    for i, (l, a, o) in enumerate(((13.0, 62, 2.6), (16.0, 34, 3.0), (14.5, 6, 3.2), (11.5, -24, 3.0), (8.5, -54, 2.6))):
        q = b0.bone(f'b{i}', (1.2 + o * math.cos(math.radians(a)), o * math.sin(math.radians(a)), .15 * i), (0, 0, a - 90), [FLAP((0, 0, -26 + 16 * (i - 2) * -1), (0, 4, 3), .35 * i), dict(d='bob', a=.28, s=.33, p=.17 * i, ax='y')]); q.cbox(0, l * .16, 0, 1.5, l * .34, .55, e); q.cbox(0, l * .46, 0, 2.2, l * .34, .5, e); q.cbox(0, l * .75, 0, 1.4, l * .30, .42, e); q.cbox(0, l * .95, 0, .7, l * .16, .34, e); q.cbox(-1.35, l * .40, 0, .34, l * .36, .3, neon(0xF5D0FE)); q.cbox(1.35, l * .50, 0, .34, l * .30, .3, neon(0xF5D0FE)); q.cbox(0, -.5, 0, 1.2, .5, .9, d)
    m.effect(t='glow', c=['A855F7'], r=15, at=[0, -2, 4], a=.34); m.effect(t='ember', c=['E9D5FF', 'C084FC'], n=12, box=[2, -12, 2, 17, 11, 7], both=1); return m
def galaxy_wings():
    m = Model('galaxy_wings', 'wings', 'Galaxy Wings'); g = lambda a, b, base: fxmat('galaxy', a, b, base); F = feather(0xFFFFFF, None, 0xFFFFFF); feather_wing(m, g(0x7C3AED, 0xFF6BD6, F), g(0x5B4DFF, 0xE879F9, F), g(0x3B82F6, 0xA855F7, feather(0xFFFFFF)), fxmat('galaxy', 0x8B35FF, 0x38BDF8), P=(8, 16.5, 10.0, 26, -84)); m.effect(t='sparkle', c=['FFFFFF', 'F0ABFC', '93C5FD'], n=20, box=[2, -15, 2, 19, 10, 9], both=1); m.effect(t='glow', c=['7C3AED'], r=14, at=[0, -3, 4], a=.24); return m
def crystal_wings():
    m = Model('crystal_wings', 'wings', 'Crystal Wings'); b0 = m.bone('arm', (1.0, -2.6, 2.7), (0, -26, 0), [FLAP((0, -30, -18), (0, 13, 4))]); c = [shard(0x9F6BFF, 1, 0xF1E4FF), shard(0xC79BFF, 1, 0xFFFFFF), shard(0x7FB4FF, 1, 0xF1FBFF)]; b0.cbox(1.4, .2, 0, 3.0, 2.2, 2.0, c[0], (20, 0, 38), glow=.35)
    for i, (l, a, w) in enumerate(((15.5, 58, 2.5), (18.0, 38, 2.9), (16.5, 17, 2.8), (14.0, -5, 2.6), (11.5, -28, 2.4), (9.0, -52, 2.1), (7.0, -76, 1.8))):
        q = b0.bone(f's{i}', (1.6 + 1.5 * math.cos(math.radians(a)), .2 + 1.5 * math.sin(math.radians(a)), .10 * i), (0, 0, a - 90), [FLAP((0, 0, 20 - 14 * i * .5), (0, 3, 2), .3 * i)]); mm = c[i % 3]; q.cbox(0, l * .10, 0, w * .62, l * .22, .9, mm, (0, 45, 0), glow=.3); q.cbox(0, l * .42, 0, w * .82, l * .5, w * .55, mm, (0, 28, 0), glow=.3); q.cbox(0, l * .72, 0, w * .6, l * .3, w * .42, mm, (0, 28, 0), glow=.35); q.cbox(0, l * .92, 0, w * .32, l * .2, w * .24, mm, (0, 28, 0), glow=.45)
        if i % 2 == 0: q.cbox(w * .5, l * .30, .2, w * .36, l * .26, w * .3, c[(i + 1) % 3], (0, 20, -20), glow=.4)
    m.effect(t='sparkle', c=['FFFFFF', 'E9D5FF', 'BFDBFE'], n=14, box=[2, -12, 2, 18, 13, 7], both=1); return m
def neon_wings():
    m = Model('neon_wings', 'wings', 'Neon Wings'); n1 = fxmat('neon', 0xFF3DF2, 0x8B35FF); n2 = fxmat('neon', 0x35E0FF, 0x8B35FF); b0 = m.bone('arm', (.8, -2.6, 2.7), (0, -24, 0), [FLAP((0, -36, -16), (0, 18, 5))]); b1 = b0.bone('fore', (7.2, 6.4, 0), (0, 0, 0), [FLAP((0, 0, -30), (0, 9, -5), .7)])
    def line(b, pts, mat, t=.55, z=0):
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]): l = math.hypot(x1 - x0, y1 - y0); b.cbox((x0 + x1) / 2, (y0 + y1) / 2, z, t, l + t * .6, t, mat, (0, 0, math.degrees(math.atan2(y1 - y0, x1 - x0)) - 90))
    line(b0, [(0, 0), (2.4, 3.6), (4.8, 5.8), (7.2, 6.4)], n1, .7); line(b0, [(0, 0), (1.0, -4.0), (3.2, -7.8), (3.9, -5.2), (6.2, -8.8), (7.0, -5.4)], n1); line(b0, [(.9, .4), (3.4, -4.4)], n2, .4, .1); line(b0, [(2.0, 2.4), (6.2, -4.6)], n2, .4, .1); line(b0, [(4.6, 4.8), (7.6, -2.0)], n2, .4, .1)
    line(b1, [(0, 0), (4.0, -.2), (8.6, -2.6), (10.6, -5.6), (6.6, -5.6), (8.2, -9.6), (3.6, -8.4), (4.0, -12.2), (-.2, -11.8)], n1, .62); line(b1, [(0, 0), (7.0, -4.0)], n2, .4, .1); line(b1, [(0, 0), (5.2, -7.6)], n2, .4, .1); line(b1, [(0, 0), (2.4, -10.2)], n2, .4, .1); ball(b1, 0, 0, 0, .75, n2)
    m.effect(t='glow', c=['FF3DF2'], r=9, at=[9, -1, 4.5], a=.24, both=1); m.effect(t='glow', c=['35E0FF'], r=8, at=[5, -4, 4], a=.18, both=1); return m
def shadow_wings():
    m = Model('shadow_wings', 'wings', 'Shadow Wings'); feather_wing(m, feather(0x241634, 0x0E0818, 0x8B35FF, .52, .15), feather(0x2B1B3E, 0x120A1E, 0x6D28D9, .48, .12), feather(0x33214A, None, None, .30, .1), fur(0x1B1028, .2), P=(9, 16.0, 9.0, 26, -86), w=2.9); m.effect(t='smoke', c=['1A0F29', '3B1F63'], n=16, box=[2, -16, 2, 18, 8, 9], both=1); m.effect(t='ember', c=['A855F7', '7C3AED'], n=7, box=[2, -14, 2, 18, 8, 8], both=1); return m
def phoenix_wings():
    m = Model('phoenix_wings', 'wings', 'Phoenix Wings'); F = feather(0xFFFFFF, None); fl = lambda a, b: fxmat('flame', a, b, F); feather_wing(m, fl(0xE02A12, 0xFFC93D), fl(0xF0531B, 0xFFE27A), feather(0xC8202A, 0xFF9A2E), fur(0xB01824, .15), P=(9, 17.0, 9.5, 30, -86), cg=.4); m.effect(t='ember', c=['FFD34D', 'FF6A1E'], n=18, box=[2, -16, 2, 19, 11, 8], both=1); m.effect(t='glow', c=['FF7A1E'], r=14, at=[0, -3, 4], a=.28); return m
ALL = [angel_wings, demon_wings, dragon_wings, butterfly_wings, energy_wings, galaxy_wings, crystal_wings, neon_wings, shadow_wings, phoenix_wings]
_Z = dict(butterfly_wings=.80, energy_wings=.80, crystal_wings=.80, neon_wings=.92, dragon_wings=.80, demon_wings=.84)
def _scaled(f):
    def g(): m = f(); m.scale = _Z.get(m.id, .76); return m
    return g
ALL = [_scaled(f) for f in ALL]
