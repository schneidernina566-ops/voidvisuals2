"""Pets that came with version 2.2."""
from shapes import *
from pets import eyes, BLINK, wing_pair, skin
SHEET = dict(cols=5, size=(200, 190), views=[(28, -14)])
K = 0x1C1230
def cheeks(b, x, y, z, c=0xFF9ACB, w=.6): [b.cbox(e * x, y, z, w, .36, .05, plain(c, 0), faces='n') for e in (-1, 1)]
def P(id, name): return Model(id, 'pet', name, density=3)
def tail(r, p, bends, mat, tip, w=1.0, l=1.3, name='t', a=8, s=.45):
    cur = r
    for i, t in enumerate(bends): cur = cur.bone(f'{name}{i}', p, t, [SW(.1 + .05 * i), dict(d='sin', x='z', a=a, s=s, p=-.1 * i)]); q = w[i] if isinstance(w, tuple) else w; cur.cbox(0, l * .5, 0, q, l * 1.15, q, tip if i >= len(bends) - 2 else mat); p = (0, l * .95, 0)
    return cur

def mini_fox():
    m = P('mini_fox', 'Mini Fox'); o = fur(0xEE7D2E, .16); w = fur(0xFFF5E6, .08); d = fur(0x4A2A2A, .12); r = m.root; b = r.bone('body', (0, 0, 0), (0, 0, 0), [dict(d='breath', a=.03, s=.3)]); b.cbox(0, 1.9, .8, 2.7, 3.4, 2.7, o, (12, 0, 0)); b.cbox(0, 1.2, 1.1, 3.2, 2.3, 2.7, o); b.cbox(0, 2.4, -.5, 1.8, 2.3, .9, w, (8, 0, 0))
    for e in (-1, 1): r.cbox(e * .8, 1.2, -1.0, .9, 2.4, .95, o); r.cbox(e * .8, .4, -1.15, 1.0, .85, 1.2, d); r.cbox(e * 1.5, .4, .8, 1.0, .8, 2.3, o)
    h = b.bone('head', (0, 3.6, -.4), (0, 0, 0), [dict(d='look', a=18), SIN('z', 5, .15)]); h.cbox(0, 1.4, -.1, 3.6, 2.7, 2.9, o); h.cbox(0, .7, -1.8, 1.5, 1.1, 1.5, w); h.cbox(0, 1.1, -2.1, 1.3, .6, 1.2, o); h.cbox(0, 1.15, -2.75, .55, .45, .3, plain(K)); eyes(h, 1.0, 1.65, -1.58, .75, 1.0, 0x2A1430)
    for e in (-1, 1):
        h.cbox(e * 1.65, .7, -.9, .8, 1.1, 1.5, w); t = h.bone(f'ear{e}', (e * 1.2, 2.6, .1), (0, e * -8, e * -10), [dict(d='twitch', x='z', a=e * -18, s=.2 + .05 * e)])
        for i, (ww, hh) in enumerate(((1.5, .8), (1.15, .7), (.75, .6), (.4, .5))): t.cbox(e * .06 * i, .3 + .65 * i, 0, ww, hh + .1, .7 - .06 * i, d if i > 1 else o)
        t.cbox(0, .6, -.4, .75, 1.0, .1, w)
    tail(r, (0, .9, 2.2), ((68, 0, 0), (-16, 0, -16), (-22, 0, -14), (-24, 0, -4), (-16, 0, 10)), o, w, (1.1, 1.7, 2.0, 1.8, 1.1), 1.35); return m
def mini_penguin():
    m = P('mini_penguin', 'Mini Penguin'); k = fur(0x2B2A4A, .12); w = fur(0xF8F6FF, .06); o = plain(0xFFA62E); sc = knit(0x8B35FF, 0xE9D5FF, 3); r = m.root.bone('rock', (0, 0, 0), (0, 0, 0), [SIN('z', 6, .5)]); b = r.bone('body', (0, .4, 0), (0, 0, 0), [dict(d='breath', a=.03, s=.4)]); b.cbox(0, 2.2, 0, 3.7, 4.0, 3.2, k); b.cbox(0, 1.7, .05, 4.0, 2.6, 3.5, k); b.cbox(0, 1.9, -.55, 2.9, 3.2, 2.6, w)
    h = b.bone('head', (0, 4.1, 0), (0, 0, 0), [dict(d='look', a=20)]); h.cbox(0, 1.3, 0, 3.3, 2.7, 3.0, k); h.cbox(0, 1.1, -.4, 2.7, 1.8, 2.4, w); h.cbox(0, 2.0, -.5, .8, .9, 2.2, k); h.cbox(0, .85, -1.85, .9, .5, .7, o); eyes(h, .82, 1.4, -1.64, .6, .8, K); cheeks(h, 1.05, .65, -1.64, w=.5); h.cbox(0, 2.9, .2, .4, .6, .4, k, (0, 0, 20)); b.ring(3.95, 1.75, 8, .9, .8, sc, sz=.95); t = b.bone('scarf', (1.1, 3.7, -1.7), (-6, 0, -8), [SW(.7)]); t.cbox(0, -1.0, 0, 1.0, 2.2, .4, sc)
    for e in (-1, 1): q = b.bone(f'w{e}', (e * 1.85, 3.3, 0), (0, 0, e * 16), [SIN('z', e * 18, 1.0)]); q.cbox(e * .2, -1.2, 0, .5, 2.7, 1.6, k); r.cbox(e * .95, .2, -.8, 1.4, .4, 2.0, o)
    m.effect(t='snow', c=['FFFFFF'], n=3, box=[-3, 2, -3, 3, 9, 3]); return m
def mini_owl():
    m = P('mini_owl', 'Mini Owl'); f = fur(0x7A5BB0, .2); d = fur(0x543B85, .2); l = fur(0xE6D8FA, .12); g = plain(0xF7B733); r = m.root.bone('hover', (0, 1.6, 0), (0, 0, 0), [dict(d='bob', a=.5, s=.6)]); b = r.bone('body', (0, 0, 0), (0, 0, 0), [dict(d='breath', a=.03, s=.4)]); b.cbox(0, 2.0, 0, 3.6, 3.8, 3.1, f); b.cbox(0, 1.7, -.25, 2.6, 2.6, 2.9, l)
    for y in range(3):
        for x in range(-1, 2): b.cbox(x * .8 + .3 * (y % 2), 2.6 - .75 * y, -1.72, .5, .4, .1, d)
    h = b.bone('head', (0, 3.8, 0), (0, 0, 0), [dict(d='look', a=44), SIN('z', 7, .12)]); h.cbox(0, 1.3, 0, 3.9, 2.7, 3.2, f)
    for e in (-1, 1): h.cbox(e * .98, 1.35, -1.62, 1.75, 1.75, .2, l); h.cbox(e * .98, 1.35, -1.74, 1.35, 1.35, .1, neon(0xFFD24A, .3)); t = h.bone(f'tuft{e}', (e * 1.5, 2.5, -.3), (0, 0, e * -24), [SW(.3)]); t.cbox(0, .5, 0, .9, 1.2, .7, d); t.cbox(0, 1.3, 0, .5, .7, .5, d); q = b.bone(f'w{e}', (e * 1.8, 3.2, .2), (0, 0, e * 10), [SIN('z', e * 34, 1.3)]); q.cbox(e * .3, -1.2, 0, .6, 2.8, 2.4, d); q.cbox(e * .3, -2.7, .4, .5, .7, 1.5, f); r.cbox(e * .8, -.05, -.4, .9, .4, 1.2, g)
    q = h.bone('eyes', (0, 1.35, 0), (0, 0, 0), [BLINK(.18)]); [q.cbox(e * .98, 0, -1.80, .72, .85, .06, plain(K, 0), faces='n') for e in (-1, 1)]; [q.cbox(e * .98 - .2, .22, -1.84, .25, .25, .05, plain(0xFFFFFF, 0), faces='n') for e in (-1, 1)]; h.cbox(0, .8, -1.85, .55, .85, .5, g); m.effect(t='feather', c=['E6D8FA', '7A5BB0'], n=2, box=[-3, 0, -2, 3, 4, 3]); return m
def baby_turtle():
    m = P('baby_turtle', 'Baby Turtle'); g = leather(0x7CC85A); l = leather(0xD9F2A6); r = m.root
    def shell(w, h, face, rng): y, x = grid(w, h); c = tones(rgb(0x3E8E5A), (rng.random((h, w)) - .5) * .12); line = ((x + 3 * (y // 5 % 2)) % 6 < 1) | (y % 5 < 1); c[line] = tones(rgb(0xA9E07E), (rng.random((h, w)) - .5) * .1)[line]; return rgba(c)
    b = r.bone('body', (0, .8, 0), (0, 0, 0), [dict(d='bob', a=.12, s=.6), SIN('z', 3, .3)]); disc(b, 0, .4, .2, 3.0, .9, l, n=3); disc(b, 0, 1.2, .2, 3.1, 1.0, shell, n=3); disc(b, 0, 2.0, .2, 2.6, .9, shell, n=3); disc(b, 0, 2.7, .2, 1.7, .7, shell); h = b.bone('head', (0, 1.0, -2.8), (0, 0, 0), [dict(d='look', a=18), SIN('x', 5, .3)]); h.cbox(0, .1, .3, 1.3, 1.2, 1.6, g); h.cbox(0, 1.0, -.7, 2.5, 2.1, 2.1, g); eyes(h, .72, 1.25, -1.78, .6, .85, K); h.cbox(0, .45, -1.78, .8, .16, .05, plain(0x2E5A2A, 0), faces='n'); cheeks(h, .95, .6, -1.78, w=.4)
    for i, (x, z, a) in enumerate(((-2.4, -1.5, 40), (2.4, -1.5, -40), (-2.2, 2.0, 140), (2.2, 2.0, -140))): q = b.bone(f'l{i}', (x, .1, z), (0, a, 0), [SIN('y', 18, .6, .25 * (i in (1, 2)))]); q.cbox(0, 0, -.5, 1.3, .7, 1.9, g)
    b.cbox(0, .3, 3.3, .6, .5, 1.0, g); flower(b, (1.0, 3.0, -.4), (60, 0, 0), .95, cloth(0xF9A8D4, .05), cloth(0xFFE28A, .05), 5, 'fl'); return m
def honey_bee():
    m = P('honey_bee', 'Honey Bee'); y = fur(0xFFC93D, .14); k = fur(0x33223A, .12); r = m.root.bone('hover', (0, 3.6, 0), (0, 0, 0), [dict(d='bob', a=.7, s=.9), dict(d='drift', a=.5, s=.2)]); gl = np.zeros((12, 12, 4)); gl[..., :3] = rgb(0xE9F7FF); gl[..., 3] = .62; gl[0, :, :3] = gl[-1, :, :3] = gl[:, 0, :3] = gl[:, -1, :3] = rgb(0x9CCBE8)
    for i, (z, w, mt) in enumerate(((-.9, 3.2, y), (.15, 3.4, k), (1.2, 3.3, y), (2.2, 2.7, k), (3.0, 1.9, y))): r.cbox(0, 0, z, w, w * .94, 1.12, mt)
    r.chain((0, 0, 3.4), (90, 0, 0), [(.5, .5, .5, (0, 0, 0)), (.24, .5, .24, (0, 0, 0))], plain(K)); r.cbox(0, .1, -1.6, 2.9, 2.7, .9, y); eyes(r, .8, .3, -2.08, .7, 1.0, K); r.cbox(0, -.62, -2.08, .7, .18, .05, plain(K, 0), faces='n'); cheeks(r, 1.1, -.4, -2.08, w=.5)
    for e in (-1, 1): r.chain((e * .6, 1.3, -1.6), (-24, 0, e * -14), [(.2, .9, .2, (0, 0, 0)), (.2, .7, .2, (-24, 0, 0)), (.45, .45, .45, (0, 0, 0))], plain(K)); q = r.bone(f'w{e}', (e * .6, 1.5, .2), (0, e * -24, e * 24), [SIN('z', e * 30, 5.0)]); q.box(0 if e > 0 else -3.2, -.05, -1.1, 3.2, .1, 2.4, image(gl)); q.box(0 if e > 0 else -2.2, -.02, 1.0, 2.2, .1, 1.7, image(gl)); [r.cbox(e * .8, -1.7, -.6 + .9 * i, .3, .6, .3, k) for i in range(3)]
    m.effect(t='sparkle', c=['FFE28A', 'FFC93D'], n=4, box=[-3, 0, -2, 3, 4, 4]); return m
def puppy():
    m = P('puppy', 'Puppy'); f = fur(0xD9A05B, .16); w = fur(0xFFF6E9, .08); d = fur(0x8A5A34, .14); r = m.root; b = r.bone('body', (0, 0, 0), (0, 0, 0), [dict(d='breath', a=.03, s=.6)]); b.cbox(0, 1.9, .9, 3.0, 3.3, 2.8, f, (14, 0, 0)); b.cbox(0, 1.2, 1.2, 3.4, 2.3, 2.7, f); b.cbox(0, 2.3, -.45, 2.0, 2.4, .9, w, (8, 0, 0))
    for e in (-1, 1): r.cbox(e * .85, 1.2, -1.0, 1.05, 2.4, 1.05, f); r.cbox(e * .85, .35, -1.2, 1.15, .75, 1.35, w); r.cbox(e * 1.6, .45, .8, 1.1, .9, 2.4, f)
    h = b.bone('head', (0, 3.6, -.3), (0, 0, 0), [dict(d='look', a=16), SIN('z', 9, .2)]); h.cbox(0, 1.5, -.1, 3.6, 2.9, 3.0, f); h.cbox(0, 2.0, -.45, 1.0, 2.1, 2.5, w); h.cbox(0, .8, -1.9, 1.9, 1.3, 1.1, w); h.cbox(0, 1.3, -2.5, .75, .5, .25, plain(K)); eyes(h, 1.0, 1.8, -1.64, .7, .95, 0x2A1810); t = h.bone('tongue', (.2, .25, -2.2), (16, 0, 0), [dict(d='chew', a=.12, s=2.4)]); t.cbox(0, -.35, 0, .7, .8, .2, plain(0xF472A6))
    for e in (-1, 1): q = h.bone(f'ear{e}', (e * 1.7, 2.5, 0), (0, 0, e * 24), [SW(.8), dict(d='twitch', x='z', a=e * 14, s=.18 + .04 * e)]); q.cbox(e * .25, -.8, 0, .6, 2.2, 1.6, d); q.cbox(e * .25, -1.9, 0, .55, .6, 1.2, d)
    b.cbox(0, 3.5, -.3, 2.6, .55, 2.5, leather(0xD9263F)); q = b.bone('tag', (0, 3.2, -1.65), (0, 0, 0), [SW(.6)]); q.cbox(0, -.3, 0, .7, .7, .2, metal(0xF3BE3C), (0, 0, 45)); t = r.bone('tail', (0, 1.6, 2.4), (44, 0, 0), [SIN('z', 32, 1.8)]); t.chain((0, 0, 0), (0, 0, 0), [(.9, 1.2, .9, (0, 0, 0)), (.8, 1.0, .8, (-16, 0, 0)), (.6, .8, .6, (-16, 0, 0))], f); return m
def mini_bunny():
    m = P('mini_bunny', 'Mini Bunny'); f = fur(0xF4EEFB, .1); p = cloth(0xF9A8D4, .05); g = fur(0xD9CCEB, .1); r = m.root.bone('hop', (0, 0, 0), (0, 0, 0), [dict(d='squash', a=.05, s=.9)]); b = r.bone('body', (0, 0, 0)); b.cbox(0, 1.7, .6, 3.2, 3.0, 3.4, f); b.cbox(0, 1.4, .8, 3.6, 2.2, 3.0, f); b.cbox(0, 1.6, 2.7, 1.5, 1.5, 1.2, fur(0xFFFFFF, .1))
    for e in (-1, 1): r.cbox(e * 1.3, .4, -.8, 1.2, .8, 2.8, g); r.cbox(e * .7, 1.1, -1.4, .85, 1.7, .9, f)
    h = b.bone('head', (0, 2.9, -.5), (0, 0, 0), [dict(d='look', a=16)]); h.cbox(0, 1.3, -.2, 3.2, 2.7, 2.8, f); h.cbox(0, .7, -1.7, 1.5, .9, .5, f); h.cbox(0, 1.05, -1.98, .5, .34, .12, p); eyes(h, .95, 1.55, -1.64, .7, .95, 0x4A1840); cheeks(h, 1.25, .75, -1.64, w=.5); h.cbox(0, .28, -1.75, .5, .45, .2, plain(0xFFFFFF))
    for e in (-1, 1): q = h.bone(f'e{e}', (e * .8, 2.5, .1), (-8, e * -6, e * -9), [SW(.4), dict(d='twitch', x='x', a=12, s=.16 + .05 * e)]); q.cbox(0, 1.3, 0, 1.1, 2.8, .7, f); q.cbox(0, 2.9, 0, .7, .6, .6, f); q.cbox(0, 1.4, -.38, .6, 2.4, .1, p)
    c = r.bone('carrot', (0, 1.0, -2.2), (0, 0, 74), [SIN('z', 5, .8)]); c.chain((0, 1.1, 0), (180, 0, 0), [(.9, .8, .9, (0, 0, 0)), (.7, .7, .7, (0, 0, 0)), (.42, .6, .42, (0, 0, 0))], cloth(0xF28A2E, .1)); [leaf(c, (0, 1.0, 0), (20 * e, 0, 24 * e), 1.2, .5, cloth(0x5FAE45), f'l{e}') for e in (-1, 0, 1)]; return m
def jellyfish():
    m = P('jellyfish', 'Jellyfish')
    def j(c, a0, a1):
        def f(w, h, face, rng): y, x = grid(w, h); k = .18 - .30 * y / h + (noise(w, h, rng, 4) - .5) * .16; col = tones(rgb(c), k); col[1:3, 2:4] = 1; return rgba(col, a0 + (a1 - a0) * y / h)
        return f
    r = m.root.bone('hover', (0, 4.2, 0), (0, 0, 0), [dict(d='bob', a=.9, s=.35), dict(d='drift', a=.5, s=.12)]); q = r.bone('bell', (0, 0, 0), (0, 0, 0), [dict(d='squash', a=.12, s=.7)]); q.cbox(0, 1.5, 0, 2.2, 1.6, 2.2, neon(0xF472E6)); a = j(0xB26CFF, .72, .82); q.cbox(0, 1.1, 0, 5.0, 2.6, 5.0, a); q.cbox(0, 2.7, 0, 3.9, .8, 3.9, a); q.cbox(0, 3.3, 0, 2.4, .5, 2.4, a); q.ring(-.35, 2.5, 8, .6, .5, neon(0xF0ABFC)); eyes(q, 1.0, .9, -2.56, .7, 1.0, 0x2A1048, glow=.6); q.cbox(0, .2, -2.56, .6, .2, .05, plain(0x2A1048, 0), faces='n'); cheeks(q, 1.6, .25, -2.56)
    for i in range(8):
        a = i * math.pi / 4; cur = r; p = (1.8 * math.sin(a), -.4, -1.8 * math.cos(a)); mt = neon(0xF0ABFC, .3) if i % 2 else neon(0xB26CFF, .35)
        for k in range(3): cur = cur.bone(f'a{i}{k}', p, (0, 0, 0), [SIN('x', 12, .4, -.13 * k + .1 * i), SIN('z', 10, .33, -.15 * k), SW(.3)]); cur.cbox(0, -.75, 0, .5 - .1 * k, 1.6, .5 - .1 * k, mt); p = (0, -1.45, 0)
    m.effect(t='bubble', c=['F0ABFC', 'BAE6FD'], n=5, box=[-3, 0, -3, 3, 9, 3]); m.effect(t='glow', c=['C084FC'], r=6.5, at=[0, 5, 0], a=.34); return m
def mini_robot():
    m = P('mini_robot', 'Mini Robot'); s = metal(0xC9C4DE, .45); d = metal(0x4A4168, .3); v = metal(0x8B35FF, .4); c = neon(0x6FF5FF, .5); r = m.root.bone('hover', (0, 1.6, 0), (0, 0, 0), [dict(d='bob', a=.5, s=.5)]); r.cbox(0, 1.9, 0, 3.0, 2.6, 2.4, s); r.cbox(0, .5, 0, 2.2, .7, 1.8, d); r.cbox(0, 2.0, -1.22, 1.5, 1.2, .2, d); 
    for i in range(3): r.cbox(-.45 + .45 * i, 2.0, -1.36, .28, .28 + .28 * i, .06, (neon(0xFF6FA8), neon(0xFFE36B), neon(0x7CFFB0))[i])
    j = r.bone('jet', (0, .1, 0), (0, 0, 0), [dict(d='squash', a=.3, s=2.4)]); j.cbox(0, -.45, 0, 1.3, .8, 1.3, fxmat('energy', 0x3BA6FF, 0xE0FBFF)); j.cbox(0, -1.1, 0, .7, .7, .7, fxmat('energy', 0x3BA6FF, 0xE0FBFF))
    h = r.bone('head', (0, 3.4, 0), (0, 0, 0), [dict(d='look', a=30), SIN('z', 5, .2)]); h.cbox(0, 1.4, 0, 4.2, 2.8, 3.0, s); h.cbox(0, 1.4, -1.45, 3.5, 2.1, .3, plain(0x140C22)); q = h.bone('eyes', (0, 1.55, 0), (0, 0, 0), [BLINK(.25)])
    for e in (-1, 1): q.cbox(e * .85, 0, -1.64, .7, .9, .06, c, faces='n'); disc(h.bone(f'c{e}', (e * 2.2, 1.4, 0), (0, 0, 90)), 0, 0, 0, .85, .6, v); a = r.bone(f'arm{e}', (e * 1.7, 2.7, 0), (0, 0, e * 20), [SIN('x', 18 * e, .5), SIN('z', e * 8, .4)]); a.cbox(0, -.6, 0, .6, 1.3, .6, d); a.cbox(0, -1.6, 0, .9, .9, .9, v)
    [h.cbox(x, .75 + .12 * abs(x) * 2, -1.62, .26, .22, .05, c, faces='n') for x in (-.5, -.25, 0, .25, .5)]; h.cbox(0, 3.3, 0, .3, 1.2, .3, d); ball(h.bone('an', (0, 4.1, 0), (0, 0, 0), [SW(.4)]), 0, 0, 0, .5, neon(0xFF6FA8)); m.effect(t='glow', c=['6FF5FF'], r=5, at=[0, 1, 0], a=.3); return m
def mushroom_buddy():
    m = P('mushroom_buddy', 'Mushroom Buddy'); s = cloth(0xFFF0DC, .06); c = leather(0xD83A56); w = plain(0xFFF7EE); r = m.root.bone('sway', (0, 0, 0), (0, 0, 0), [SIN('z', 6, .4), dict(d='squash', a=.05, s=.8)]); r.cbox(0, 1.9, 0, 2.7, 3.2, 2.5, s); r.cbox(0, 1.2, 0, 3.1, 1.9, 2.9, s); eyes(r, .75, 2.1, -1.47, .6, .95, K); r.cbox(0, 1.35, -1.47, .6, .3, .05, plain(0x7A2038, 0), faces='n'); cheeks(r, 1.1, 1.4, -1.47, w=.5)
    for e in (-1, 1): r.cbox(e * .8, .25, -.2, 1.1, .5, 1.5, s); a = r.bone(f'a{e}', (e * 1.4, 2.0, -.2), (0, 0, e * 40), [SIN('z', e * 22, .9)]); a.cbox(0, -.5, 0, .7, 1.3, .7, s)
    h = r.bone('cap', (0, 3.5, 0), (0, 0, 0), [SW(.12)]); disc(h, 0, -.1, 0, 3.0, .3, ribbed(0xF3D9C2, 1), n=3); disc(h, 0, .5, 0, 3.5, 1.1, c, n=3); disc(h, 0, 1.5, 0, 3.0, 1.0, c, n=3); disc(h, 0, 2.3, 0, 2.1, .8, c)
    for i, (a, rr, y, q) in enumerate(((.3, 2.9, .9, 1.0), (1.5, 3.1, .6, .8), (2.7, 2.8, 1.0, 1.0), (3.9, 3.1, .7, .7), (5.2, 2.9, .9, .9), (.9, 1.5, 2.3, .9), (3.3, 1.4, 2.4, .8))): h.cbox(rr * math.sin(a), y, -rr * math.cos(a), q, q, q, w, (14, -math.degrees(a), 10))
    m.effect(t='ember', c=['FFD9A0', 'F9A8D4'], n=4, box=[-3, 1, -3, 3, 7, 3]); return m
def cloud_buddy():
    m = P('cloud_buddy', 'Cloud Buddy'); w = fur(0xF6F9FF, .06); g = fur(0xD6E4FA, .06); r = m.root.bone('hover', (0, 4.6, 0), (0, 0, 0), [dict(d='bob', a=.6, s=.35), dict(d='drift', a=.8, s=.12)])
    for x, y, z, q, mt in ((0, .3, 0, 2.4, w), (-2.4, -.3, .1, 1.8, w), (2.4, -.2, .1, 1.7, w), (-1.1, 1.3, .2, 1.6, w), (1.2, 1.5, .1, 1.4, w), (0, -.9, .3, 1.9, g), (-1.8, -.9, .2, 1.3, g), (1.8, -.9, .3, 1.3, g)): ball(r, x, y, z, q, mt)
    eyes(r, .85, .2, -2.44, .65, .95, 0x3A4A78); r.cbox(0, -.6, -2.44, .8, .2, .06, plain(0x3A4A78, 0), faces='n'); cheeks(r, 1.45, -.45, -2.44); rb = (0xFF6B8A, 0xFFB057, 0xFFE36B, 0x6FE08A, 0x5CB8FF, 0xA47BFF)
    for i in range(9):
        a = math.radians(8 + 20.5 * i)
        for k, c in enumerate(rb): R0 = 5.2 - .42 * k; r.cbox(R0 * math.cos(a), -1.2 + R0 * math.sin(a), 1.6, .44, R0 * .40, .4, plain(c, .03), (0, 0, 8 + 20.5 * i), glow=.35)
    for i, (x, z) in enumerate(((-1.6, -.4), (0, .6), (1.5, -.2), (-.6, -1.0), (.9, 1.0))): d = r.bone(f'd{i}', (x, -2.6, z), (0, 0, 0), [dict(d='bob', a=.5, s=.9, p=.21 * i)]); d.cbox(0, -.3, 0, .34, .8, .34, neon(0x7CC8FF, .5))
    m.effect(t='sparkle', c=['FFFFFF', 'BAE6FD'], n=4, box=[-5, 1, -3, 5, 9, 3]); return m
def candy_snail():
    m = P('candy_snail', 'Candy Snail'); b = cloth(0xFFD9B8, .05); l = cloth(0xFFEBD8, .05); r = m.root; q = r.bone('body', (0, 0, 0), (0, 0, 0), [dict(d='breath', a=.03, s=.4)]); q.cbox(0, .6, .6, 2.2, 1.2, 6.6, b); q.cbox(0, .25, .4, 2.7, .5, 7.2, l); q.cbox(0, 1.5, -2.3, 2.0, 2.6, 1.7, b); s = q.bone('shell', (0, 1.0, 1.1), (-6, 0, 0), [SIN('x', 4, .3)])
    h, w = 34, 34; y, x = grid(w, h); X, Y = x - 16.5, y - 16.5; rr = np.hypot(X, Y); an = np.arctan2(Y, X); t = ((rr / 4.4 - an / (2 * math.pi)) % 1); col = np.where((t < .5)[..., None], rgb(0xF472B6), rgb(0xFFF1FA)); col = col * (1.06 - .22 * (rr / 17)[..., None]); col[rr > 15.4] = rgb(0xC0408A); arr = rgba(np.clip(col, 0, 1), (rr < 16.9).astype(float))
    for e in (-1, 1): s.cbox(e * 1.25, 2.4, 0, 0, 5.6, 5.6, image(arr), faces='ew')
    for i, (yy, zz) in enumerate(((5.3, 2.2), (4.5, 4.4), (2.2, 5.3))): s.cbox(0, 2.4, 0, 2.44, yy, zz, cloth(0xE85FA8, .06))
    h = q.bone('head', (0, 2.6, -2.4), (0, 0, 0), [dict(d='look', a=14)]); h.cbox(0, .5, -.1, 2.3, 1.7, 2.0, b); eyes(h, .6, .65, -1.12, .5, .75, K); h.cbox(0, .1, -1.12, .5, .16, .05, plain(K, 0), faces='n'); cheeks(h, .9, .15, -1.12, w=.4)
    for e in (-1, 1): a = h.bone(f'f{e}', (e * .6, 1.3, 0), (-10, 0, e * -16), [SIN('z', 10 * e, .4), SW(.4)]); a.cbox(0, .7, 0, .34, 1.5, .34, b); ball(a, 0, 1.6, 0, .45, plain(0xA855F7))
    m.effect(t='sparkle', c=['F9A8D4', 'FFFFFF'], n=3, box=[-2, 1, -3, 2, 6, 4]); return m
def baby_unicorn():
    m = P('baby_unicorn', 'Baby Unicorn'); w = fur(0xFBF7FF, .07); hf = metal(0xE9C2FF, .4); hr = [cloth(c, .1) for c in (0xFF9ACB, 0xC4A1FF, 0x8AD8FF)]; r = m.root.bone('trot', (0, 0, 0), (0, 0, 0), [dict(d='bob', a=.15, s=.9)]); r.cbox(0, 2.9, .8, 2.6, 2.4, 4.0, w)
    for i, (x, z) in enumerate(((-.8, -.7), (.8, -.7), (-.8, 2.3), (.8, 2.3))): q = r.bone(f'l{i}', (x, 2.0, z), (0, 0, 0), [SIN('x', 14, .9, .5 * (i in (1, 2)))]); q.cbox(0, -.6, 0, .85, 1.7, .85, w); q.cbox(0, -1.6, 0, .98, .6, .98, hf)
    n = r.bone('neck', (0, 3.6, -.9), (22, 0, 0)); n.cbox(0, .9, 0, 1.5, 2.4, 1.5, w); h = n.bone('head', (0, 2.0, 0), (-22, 0, 0), [dict(d='look', a=18), SIN('x', 5, .3)]); h.cbox(0, .9, -.3, 2.4, 2.2, 2.4, w); h.cbox(0, .4, -1.8, 1.7, 1.3, 1.2, cloth(0xFFE3F0, .04)); eyes(h, .78, 1.15, -1.54, .6, .9, 0x3A1A60); 
    for i in range(5): h.cbox(0, 2.3 + .48 * i, -.95 - .12 * i, .7 - .12 * i, .55, .7 - .12 * i, metal(0xFFE08A, .5) if i % 2 == 0 else metal(0xFFC2E2, .5), (-14, 24 * i, 0), glow=.35)
    for e in (-1, 1): t = h.bone(f'ear{e}', (e * .8, 1.9, .3), (0, 0, e * -14), [dict(d='twitch', x='z', a=e * -16, s=.2 + .05 * e)]); t.cbox(0, .5, 0, .6, 1.1, .4, w); t.cbox(0, .5, -.22, .3, .7, .06, plain(0xFFC2E2)); h.cbox(e * .45, .5, -2.42, .2, .2, .05, plain(0xD977A8, 0), faces='n')
    for i in range(5): q = n.bone(f'm{i}', (0, 3.4 - .75 * i, .8 + .06 * i), (30, 0, 14 * (-1) ** i), [SW(.5)]); q.cbox(0, -.5, .3, .9, 1.7, .8, hr[i % 3])
    tl = r.bone('tail', (0, 3.7, 2.8), (-40, 0, 0), [SIN('z', 14, .5), SW(.6)]); [tl.cbox(.4 * (i - 1), -1.2, .1 * i, .6, 2.9 - .4 * abs(i - 1), .7, hr[i]) for i in range(3)]; m.effect(t='sparkle', c=['FF9ACB', 'C4A1FF', '8AD8FF', 'FFE08A'], n=6, box=[-3, 1, -4, 3, 9, 4]); return m
def baby_axolotl():
    m = P('baby_axolotl', 'Baby Axolotl'); p = cloth(0xF9B4D9, .05); l = cloth(0xFFE1F0, .04); g = cloth(0xE2559A, .1); r = m.root.bone('hover', (0, 2.4, 0), (0, 0, 0), [dict(d='bob', a=.6, s=.4), SIN('x', 5, .3)]); r.cbox(0, 1.0, 1.0, 2.4, 1.9, 3.6, {'*': p, 'd': l}); h = r.bone('head', (0, 1.0, -.7), (0, 0, 0), [dict(d='look', a=14), SIN('z', 5, .25)]); h.cbox(0, .5, -1.0, 4.2, 2.5, 2.6, {'*': p, 'd': l}); eyes(h, 1.35, .75, -2.34, .55, .75, K); h.cbox(0, .1, -2.34, 1.1, .18, .05, plain(0x8A2A5A, 0), faces='n'); cheeks(h, 1.5, .0, -2.34, 0xFF7FB8, .5)
    for e in (-1, 1):
        for i, (y, a) in enumerate(((1.3, 34), (.6, 4), (-.1, -26))): q = h.bone(f'g{e}{i}', (e * 2.0, y, -.4), (0, e * 24, e * (a - 90) ), [SIN('z', e * 9, .5, .15 * i), SW(.4)]); q.chain((0, 0, 0), (0, 0, 0), [(.45, 1.2, .4, (0, 0, 0)), (.36, .9, .36, (0, 0, e * 14))], p); [q.cbox(0, .5 + .5 * k, .25, .95 - .15 * k, .22, .5, g) for k in range(4)]
        for i, z in enumerate((-.1, 2.2)): q = r.bone(f'l{e}{i}', (e * 1.2, .5, z), (0, e * 20, e * 50), [SIN('z', e * 14, .6, .3 * i)]); q.cbox(0, -.6, 0, .55, 1.3, .55, p)
    cur = r; pz = (0, 1.1, 2.7)
    for i in range(4): cur = cur.bone(f't{i}', pz, (0, 0, 0), [SIN('y', 14, .5, -.13 * i)]); cur.cbox(0, 0, .6, 1.3 - .3 * i, 1.4 - .2 * i, 1.3, p); cur.cbox(0, .5, .6, .2, 1.8 - .15 * i, 1.3, g); pz = (0, 0, 1.2)
    m.effect(t='bubble', c=['FFE1F0', 'BAE6FD'], n=5, box=[-3, 1, -4, 3, 8, 4]); return m
def hedgehog():
    m = P('hedgehog', 'Hedgehog'); s = fur(0x7A5638, .24); s2 = fur(0x5A3D28, .22); f = fur(0xF3D9B4, .08); r = m.root; b = r.bone('body', (0, .5, 0), (0, 0, 0), [dict(d='breath', a=.03, s=.4), SIN('z', 3, .5)]); b.cbox(0, 1.6, .7, 3.9, 3.0, 4.2, s2); b.cbox(0, 2.0, .7, 3.2, 3.2, 3.6, s2); b.cbox(0, .7, -.2, 3.0, 1.4, 4.0, f)
    n = 0
    for i, z in enumerate((-.9, .2, 1.3, 2.4)):
        for k in range(7): a = -78 + 26 * k + 9 * (i % 2); x, y = 1.9 * math.sin(math.radians(a)), 1.5 + 1.75 * math.cos(math.radians(a)); b.chain((x, y, z), (38 + 9 * i, 0, -a), [(.72, .9, .72, (0, 0, 0)), (.38, .8, .38, (0, 0, 0))], s if (i + k) % 2 else fur(0xB58A5E, .2)); n += 1
    h = b.bone('head', (0, 1.4, -1.5), (0, 0, 0), [dict(d='look', a=16), SIN('x', 5, .5)]); h.cbox(0, .2, -.5, 2.7, 2.2, 1.7, f); h.cbox(0, -.2, -1.7, 1.4, 1.1, 1.0, f); h.cbox(0, .1, -2.35, .6, .5, .4, plain(K)); eyes(h, .75, .5, -1.38, .5, .75, K); cheeks(h, 1.0, -.15, -1.38, w=.4)
    for e in (-1, 1): h.cbox(e * 1.15, 1.2, -.2, .8, .8, .4, f); r.cbox(e * 1.0, .25, -.9, .9, .6, 1.1, f); r.cbox(e * 1.0, .25, 1.9, .9, .6, 1.1, f)
    a = b.bone('apple', (.3, 3.9, .8), (0, 0, 8), [SW(.1)]); ball(a, 0, .7, 0, .95, leather(0xD9263F)); a.cbox(0, 1.8, 0, .22, .7, .22, wood(0x5A3D28)); leaf(a, (.1, 1.7, 0), (0, 0, -60), 1.0, .5, cloth(0x5FAE45)); return m
ALL = [mini_fox, mini_penguin, mini_owl, baby_turtle, honey_bee, puppy, mini_bunny, jellyfish, mini_robot, mushroom_buddy, cloud_buddy, candy_snail, baby_unicorn, baby_axolotl, hedgehog]
