"""Reusable parts: discs, balls, cones, bows, flowers, stars, painted pictures."""
from kit import *

SW = lambda k=.5: dict(d='swing', k=k)
def SIN(axis, a, s=.25, p=0.0): return dict(d='sin', x=axis, a=a, s=s, p=p)
def SPIN(axis, s): return dict(d='spin', x=axis, s=s)

def disc(b, cx, cy, cz, r, h, mat, rz=None, n=2, **k):
    """Round plate made of crossing boxes, tiny height steps so no two faces lie in the same plane."""
    rz = r if rz is None else rz; f = {2: ((1, .72), (.72, 1)), 3: ((1, .42), (.84, .80), (.42, 1))}[n]
    for i, (a, c) in enumerate(f): b.cbox(cx, cy, cz, 2 * r * a, h - .07 * i, 2 * rz * c, mat, **k)
def ball(b, cx, cy, cz, r, mat, **k):
    b.cbox(cx, cy, cz, 2 * r, 1.36 * r, 1.36 * r, mat, **k); b.cbox(cx, cy, cz, 1.36 * r, 2 * r, 1.30 * r, mat, **k); b.cbox(cx, cy, cz, 1.30 * r, 1.30 * r, 2 * r, mat, **k); b.cbox(cx, cy, cz, 1.62 * r, 1.58 * r, 1.54 * r, mat, **k)
def cone(b, pos, levels, bends, mat, swing=(0, 0), n=2, name='c'):
    """Stack of discs, each on its own bone, so the tip can swing. levels: (radius, height)."""
    cur = b; p = pos
    for i, ((r, h), t) in enumerate(zip(levels, bends)):
        k = swing[0] + (swing[1] - swing[0]) * i / max(1, len(levels) - 1); cur = cur.bone(f'{name}{i}', p, t, [SW(round(k, 3))] if k else None); disc(cur, 0, h / 2, 0, r, h * 1.10, mat[i] if isinstance(mat, list) else mat, n=n); p = (0, h, 0)
    return cur, p
def star_pts(n=5, r=.45):
    return [((1 if i % 2 == 0 else r) * math.sin(math.pi * i / n), (1 if i % 2 == 0 else r) * math.cos(math.pi * i / n)) for i in range(2 * n)]
def poly_img(w, h, pts, c, edge=None, ss=4):
    """Filled polygon, points in -1..1 (y up)."""
    from PIL import ImageDraw
    im = Image.new('L', (w * ss, h * ss)); ImageDraw.Draw(im).polygon([((x * .5 + .5) * w * ss, (.5 - y * .5) * h * ss) for x, y in pts], fill=255); a = np.asarray(im.resize((w, h), Image.BOX), float) / 255; a = (a > .45).astype(float); c = rgb(c); y, x = grid(w, h); col = tones(c, .28 - .5 * y / h + .12 * ((x + y) % 3 == 0))
    if edge is not None:
        p = np.pad(a, 1); inner = p[1:-1, 1:-1] * p[:-2, 1:-1] * p[2:, 1:-1] * p[1:-1, :-2] * p[1:-1, 2:]; col[(a > 0) & (inner == 0)] = rgb(edge)
    return rgba(col, a)
def pic(rows, pal):
    """Pixel picture from text rows. pal: char -> color or None."""
    h, w = len(rows), max(len(r) for r in rows); a = np.zeros((h, w, 4))
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            c = pal.get(ch)
            if c is not None: a[y, x, :3] = rgb(c); a[y, x, 3] = 1
    return a
def flat(b, cx, cy, cz, w, h, arr, rot=(0, 0, 0), t=.0, glow=None, both=True, side='n', **k):
    """Picture on a thin plate that faces the front."""
    m = image(arr); b.cbox(cx, cy, cz, w, h, t, m, rot, faces='ns' if both else side, glow=glow, **k)
def star3(b, cx, cy, cz, r, c, rot=(0, 0, 0), t=.7, glow=0, edge=None, px=14):
    """Thick star from two pictures and small boxes in between."""
    arr = poly_img(px, px, star_pts(), c, edge); 
    for q in (-t / 2, t / 2): flat(b, cx, cy, cz + q, 2 * r, 2 * r, arr, rot, glow=glow, pivot=(cx, cy, cz))
    side = plain(c, .02)
    for i in range(5):
        a = 2 * math.pi * i / 5
        b.cbox(cx + .42 * r * math.sin(a), cy + .42 * r * math.cos(a), cz, .34 * r, .72 * r, t * .92, side, (0, 0, -math.degrees(a)) if not any(rot) else rot, glow=glow)
def bow(b, pos, rot, s, m1, m2, tails=True, name='bow'):
    q = b.bone(name, pos, rot)
    for e in (-1, 1):
        q.cbox(e * 1.75 * s, .55 * s, 0, 2.6 * s, 1.0 * s, 1.5 * s, m1, (0, 0, e * 24)); q.cbox(e * 1.75 * s, -.55 * s, 0, 2.6 * s, 1.0 * s, 1.44 * s, m1, (0, 0, -e * 24)); q.cbox(e * 3.0 * s, 0, 0, .9 * s, 2.5 * s, 1.56 * s, m1); q.cbox(e * 2.0 * s, 0, -.1 * s, 1.5 * s, .8 * s, 1.3 * s, m2)
        if tails: t = q.bone(f'{name}t{e}', (e * .5 * s, -.5 * s, 0), (0, 0, e * 16), [SW(.7)]); t.cbox(0, -1.7 * s, 0, 1.1 * s, 3.2 * s, .5 * s, m1); t.cbox(e * .1 * s, -3.5 * s, 0, 1.2 * s, .8 * s, .44 * s, m2)
    q.cbox(0, 0, 0, 1.3 * s, 1.5 * s, 1.8 * s, m2); return q
def flower(b, pos, rot, r, petal, center, n=5, name='fl'):
    q = b.bone(name, pos, rot)
    for i in range(n):
        a = 360 * i / n; m = R(0, 0, a); c = m @ np.array([0, .62 * r, 0]); q.cbox(*c, .72 * r, .95 * r, .34, petal, (0, 0, a))
        c = m @ np.array([0, .34 * r, -.12]); q.cbox(*c, .5 * r, .5 * r, .3, center if n > 7 else petal, (0, 0, a))
    q.cbox(0, 0, -.22, .62 * r, .62 * r, .5, center); return q
def leaf(b, pos, rot, l, w, mat, name='lf'):
    q = b.bone(name, pos, rot); q.cbox(0, l * .30, 0, w * .7, l * .5, .22, mat); q.cbox(0, l * .52, .02, w, l * .4, .22, mat); q.cbox(0, l * .82, 0, w * .5, l * .34, .22, mat); return q
def starry(c, star=0xFFD86B, dens=.035, fold=.08):
    base = cloth(c, fold); s = rgb(star)
    def f(w, h, face, rng):
        a = base(w, h, face, rng); n = rng.poisson(w * h * dens)
        for _ in range(n):
            x, y = rng.integers(0, w), rng.integers(0, h); a[y, x, :3] = mix(s, np.ones(3), .4)
            if rng.random() < .45 and w > 4 and h > 4:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if 0 <= x + dx < w and 0 <= y + dy < h: a[y + dy, x + dx, :3] = s * .85
        return a
    return f
def headband(b, z, w, mat, off=.3, th=.7, low=3.2):
    """Band over the square head: top, two slanted corners, two sides."""
    t = 8 + off + th / 2; e = 4 + off + th / 2; b.cbox(0, t, z, 6.6, th, w, mat)
    for q in (-1, 1): b.cbox(q * (e - .72), t - .72, z, 2.6, th * .98, w * .98, mat, (0, 0, q * -45)); b.cbox(q * e, (low + 6.7) / 2, z, th, 6.7 - low, w, mat)
