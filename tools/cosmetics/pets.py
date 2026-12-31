from shapes import *
SHEET = dict(cols=5, size=(200, 190), views=[(28, -14)])
BLINK = lambda s=.22: dict(d='blink', s=s)

def eyes(b, x, y, z, w, h, c, white=0xFFFFFF, glow=0, name='eyes', s=.22):
    """Two shiny eyes that blink."""
    q = b.bone(name, (0, y, 0), (0, 0, 0), [BLINK(s)]); W = max(2, round(w * 4)); H = max(3, round(h * 4)); a = np.zeros((H, W, 4)); a[..., :3] = rgb(c); a[..., 3] = 1; big = W > 3 and H > 4; a[-1, :, :3] = mix(rgb(c), rgb(white), .30)
    if big: a[0, 0, 3] = a[0, -1, 3] = a[-1, 0, 3] = a[-1, -1, 3] = 0; a[1:3, 1, :3] = rgb(white); a[1, 1:3, :3] = rgb(white)
    else: a[0:2 if H > 3 else 1, 0, :3] = rgb(white)
    for e in (-1, 1): q.cbox(e * x, 0, z, w, h, .06, image(a), faces='n', glow=glow)
    return q
def wing_pair(m, parent, pos, spans, h, mem, bone, amp=38, sp=1.6, yaw=20, roll=16, claw=None, glow=None):
    """Two small skin wings with two joints each."""
    for e in (-1, 1):
        a = parent.bone(f'wa{e}', (e * pos[0], pos[1], pos[2]), (0, e * -yaw, e * roll), [SIN('z', e * amp * .55, sp), SIN('y', e * -amp * .35, sp, .12)]); b = a.bone(f'wb{e}', (e * spans[0], 0, 0), (0, 0, e * -12), [SIN('z', e * -amp * .55, sp, .18)]); a.cbox(e * spans[0] / 2, 0, 0, spans[0], .5, .45, bone); b.cbox(e * spans[1] / 2, 0, 0, spans[1], .4, .38, bone)
        if claw is not None: b.cbox(0, .45, 0, .32, .8, .32, claw)
        l0, l1 = spans; m.web([(a, 0, 0, 0, 0, 0), (a, e * l0, 0, 0, 1, 0), (a, e * l0, -h, 0, 1, 1), (a, e * .3, -h * .72, 0, 0, 1)], mem, 12, 14, glow); m.web([(b, 0, 0, 0, 0, 0), (b, e * l1, 0, 0, 1, 0), (b, e * l1 * .9, -h * .55, 0, 1, 1), (b, 0, -h, 0, 0, 1)], mem, 12, 14, glow)
def skin(c1, c2, edge, scal=.28):
    def f(w, h, face, rng):
        y, x = grid(w, h); u = (x + .5) / w; v = (y + .5) / h; lim = 1 - scal * np.abs(np.sin(u * math.pi * 2)); a = (v <= lim).astype(float); k = (rng.random((h, w)) - .5) * .12 + .05; col = mix(tones(rgb(c1), k), tones(rgb(c2), k), v[..., None]); col[np.abs((u * 3) % 1 - .5) < .10] = tone(rgb(c1), -.2); col[(v > lim - 1.3 / h) & (v <= lim)] = rgb(edge); return rgba(col, a)
    return f

def mini_dragon():
    m = Model('mini_dragon', 'pet', 'Mini Dragon', density=3); s = scales(0x7C3AED, 0xB794FF, 3); b = cloth(0xE9D8FF, .05); t = metal(0x57E0D2, .4); r = m.root; body = r.bone('body', (0, 1.0, 0), (0, 0, 0), [dict(d='breath', a=.03, s=.35)]); body.cbox(0, 1.6, .3, 3.0, 3.3, 2.7, {'*': s, 'n': b}); body.cbox(0, 1.2, .5, 3.4, 2.0, 2.4, s)
    for e in (-1, 1): r.cbox(e * 1.35, .55, -.75, 1.25, 1.1, 1.9, s); r.cbox(e * 1.35, .22, -1.8, 1.0, .4, .5, t); body.cbox(e * 1.45, 1.8, -1.1, .75, 1.6, .75, s, (30, 0, e * -8)); body.cbox(e * 1.5, 1.05, -1.55, .7, .5, .6, t)
    h = body.bone('head', (0, 3.2, -.2), (4, 0, 0), [dict(d='look', a=16)]); h.cbox(0, 1.6, -.2, 3.3, 2.8, 3.0, s); h.cbox(0, 1.0, -2.1, 2.3, 1.5, 1.5, {'*': s, 'd': b}); h.cbox(0, .42, -1.9, 2.1, .5, 1.5, b); 
    for e in (-1, 1): h.cbox(e * .6, 1.65, -2.7, .3, .24, .4, plain(0x2A1550)); h.horn((e * 1.0, 2.9, .5), (42, 0, e * -14), 2.6, .8, .25, 4, (-34, 0, 0), t); h.cbox(e * 1.85, 1.5, .7, .9, 1.3, .35, s, (0, e * 34, e * -20))
    eyes(h, 1.05, 1.95, -1.74, .85, 1.05, 0x2A1048); 
    for i in range(3): body.horn((0, 3.1 - 1.0 * i, 1.6 - .05 * i), (62, 0, 0), 1.0, .6, .25, 2, (0, 0, 0), t)
    wing_pair(m, body, (1.2, 2.7, 1.3), (2.6, 3.2), 3.4, skin(0x9F6BFF, 0x57E0D2, 0xC9FFF6), s, 40, .9, 30, 30, t); cur = r; p = (0, 1.2, 1.5)
    for i in range(6): cur = cur.bone(f't{i}', p, ((96, 0, -26), (4, 0, -26), (4, 0, -24), (0, 0, -20), (-6, 0, -16), (-14, 0, -12))[i], [SW(.12 + .06 * i), dict(d='sin', x='z', a=7, s=.4, p=-.1 * i)]); w = 1.7 - .22 * i; cur.cbox(0, .75, 0, w, 1.7, w, s); p = (0, 1.45, 0)
    cur.cbox(0, 1.9, 0, 1.3, 1.3, .4, t, (0, 0, 45)); m.effect(t='ember', c=['C084FC', '57E0D2'], n=3, box=[-2, 3, -5, 2, 6, -2]); return m
def purple_bat():
    m = Model('purple_bat', 'pet', 'Purple Bat', density=3); f = fur(0x7A3FD6, .2); d = fur(0x4B2590, .16); pk = cloth(0xF6A6E8, .05); r = m.root.bone('hover', (0, 3.4, 0), (0, 0, 0), [dict(d='bob', a=.6, s=1.5)]); r.cbox(0, 0, 0, 3.4, 3.2, 3.0, f); r.cbox(0, -.3, -.25, 2.5, 2.3, 3.0, fur(0xA678F2, .14))
    for e in (-1, 1):
        q = r.bone(f'ear{e}', (e * 1.05, 1.4, -.2), (0, e * -14, e * -16), [dict(d='twitch', x='z', a=e * -14, s=.23 + .05 * e)]); q.cbox(0, .7, 0, 1.6, 1.5, .6, f); q.cbox(0, 1.7, 0, 1.05, 1.0, .55, f); q.cbox(0, 2.4, 0, .5, .7, .5, f); q.cbox(0, .8, -.32, .9, 1.4, .12, pk); r.cbox(e * .55, -1.75, -.2, .45, .55, .6, d); r.cbox(e * .42, -.72, -1.85, .24, .42, .16, plain(0xFFFFFF, 0))
    r.cbox(0, -.18, -1.82, .5, .32, .2, pk); r.cbox(0, -.52, -1.80, 1.3, .16, .1, plain(0x2A1048)); eyes(r, .82, .45, -1.80, .85, 1.0, 0x241040); wing_pair(m, r, (1.5, .7, .5), (2.8, 3.4), 3.3, skin(0x5B2BB5, 0xB26CFF, 0x3A1A78, .34), d, 58, 2.6, 8, 10, d); m.effect(t='ember', c=['C084FC', 'E9D5FF'], n=3, box=[-4, 0, -2, 4, 6, 3]); return m
def baby_slime():
    m = Model('baby_slime', 'pet', 'Baby Slime', density=3); g = rgb(0x7CE86B); r = m.root.bone('jelly', (0, 0, 0), (0, 0, 0), [dict(d='squash', a=.10, s=.8)])
    def jelly(w, h, face, rng):
        y, x = grid(w, h); e = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y)); k = .16 - .30 * y / h + (e < 1) * .22 + (noise(w, h, rng, 4) - .5) * .14; col = tones(g, k); col[2:4, 2:5] = [1, 1, 1]; return rgba(col, np.where(e < 1, .88, .60))
    r.cbox(0, 1.9, 0, 3.0, 2.6, 3.0, cloth(0x3FAE4A, .06)); r.cbox(0, 2.5, 0, 5.0, 4.8, 5.0, jelly); f = r.bone('face', (0, 2.6, 0), (0, 0, 0), [dict(d='look', a=6)]); eyes(f, 1.15, .35, -2.56, 1.0, 1.25, 0x1C3A24); f.cbox(0, -.75, -2.56, .9, .36, .05, plain(0x1C3A24, 0), faces='n'); f.cbox(-.35, -.55, -2.56, .24, .24, .05, plain(0x1C3A24, 0), faces='n'); f.cbox(.35, -.55, -2.56, .24, .24, .05, plain(0x1C3A24, 0), faces='n')
    for e in (-1, 1): f.cbox(e * 1.95, -.5, -2.56, .6, .36, .05, plain(0xFF9ACB, 0), faces='n')
    q = r.bone('bow', (1.4, 5.0, -.6), (0, 0, -14), [SW(.4)]); bow(q, (0, .5, 0), (0, 0, 0), .52, cloth(0xB26CFF, .06), cloth(0x7C3AED, .05), False); m.effect(t='bubble', c=['BFFFB0', 'FFFFFF'], n=3, box=[-2, 4, -2, 2, 9, 2]); return m
def mini_ghost():
    m = Model('mini_ghost', 'pet', 'Mini Ghost', density=3); a = .86
    def veil(w, h, face, rng):
        y, x = grid(w, h); col = tones(rgb(0xF1E9FF), .10 - .42 * y / h * .8 + (noise(w, h, rng, 4) - .5) * .12); return rgba(col, np.clip(1.0 - (y / h) ** 2 * .35, .5, 1) * a)
    r = m.root.bone('hover', (0, 1.6, 0), (0, 0, 0), [dict(d='bob', a=.8, s=.35), SIN('z', 5, .22)]); r.cbox(0, 2.9, 0, 4.0, 3.4, 3.6, veil); r.cbox(0, 4.7, 0, 3.0, .7, 2.7, plain(0xF8F3FF)); r.cbox(0, 1.0, .05, 4.3, 1.5, 3.9, veil)
    for i, (x, z) in enumerate(((-1.55, -1.3), (0, -1.45), (1.55, -1.3), (-1.55, .1), (1.55, .1), (-1.55, 1.4), (0, 1.5), (1.55, 1.4))): q = r.bone(f'h{i}', (x, .4, z), (0, 0, 0), [SIN('x', 12, .5, .13 * i), SW(.4)]); q.cbox(0, -.6, 0, 1.25, 1.5 + .4 * (i % 2), 1.1, veil)
    for e in (-1, 1): q = r.bone(f'arm{e}', (e * 2.0, 2.2, -.5), (0, 0, e * 40), [SIN('z', e * 14, .5, .2 * e)]); q.cbox(0, -.9, 0, .9, 1.9, .9, veil)
    eyes(r, .92, 3.25, -1.86, .85, 1.25, 0x2C1650); r.cbox(0, 2.05, -1.86, .62, .74, .05, plain(0x2C1650, 0), faces='n')
    for e in (-1, 1): r.cbox(e * 1.45, 2.35, -1.86, .55, .32, .05, plain(0xFFA6DC, 0), faces='n')
    m.effect(t='glow', c=['C9A6FF'], r=5.5, at=[0, 4.4, 0], a=.28); m.effect(t='smoke', c=['E9DDFF', 'C4A8F5'], n=4, box=[-2, -1, -2, 2, 2, 2]); return m
def floating_star():
    m = Model('floating_star', 'pet', 'Floating Star', density=3); r = m.root.bone('hover', (0, 4.0, 0), (0, 0, 0), [dict(d='bob', a=.6, s=.4), SIN('y', 24, .16), SIN('z', 8, .3)]); arr = poly_img(30, 30, star_pts(5, .52), 0xFFE06B, 0xE9A62B)
    for q in (-.75, .75): r.cbox(0, 0, q, 7.4, 7.4, 0, image(arr), faces='ns', glow=.8)
    side = plain(0xF3BE3C, .05)
    for i in range(5):
        a = 2 * math.pi * i / 5
        for k, (d, w, h) in enumerate(((1.15, 2.2, 1.7), (2.15, 1.3, 1.5), (2.95, .66, 1.0))): r.cbox(d * math.sin(a), d * math.cos(a), 0, w, h, 1.44 - .04 * k, side, (0, 0, -math.degrees(a)), glow=.8)
    eyes(r, .72, .25, -.80, .55, .95, 0x4A2A10, glow=1); mouth = pic(["#....#", ".####.", "..pp.."], {'#': 0x4A2A10, 'p': 0xF472B6}); r.cbox(0, -.62, -.80, .9, .5, .05, image(mouth), faces='n', glow=1)
    for e in (-1, 1): r.cbox(e * 1.35, -.35, -.80, .55, .32, .05, plain(0xFF9ACB, 0), faces='n', glow=1)
    m.effect(t='glow', c=['FFE27A'], r=6.5, at=[0, 4, 0], a=.4); m.effect(t='star', c=['FFE27A', 'FFF6D0'], n=6, box=[-4, 0, -3, 4, 8, 3]); return m
def crystal_butterfly():
    m = Model('crystal_butterfly', 'pet', 'Crystal Butterfly', density=3); from wings import lobe
    r = m.root.bone('hover', (0, 4.0, 0), (-28, 0, 0), [dict(d='bob', a=.8, s=.5), dict(d='drift', a=.6, s=.15)]); c = shard(0xB794FF, 1, 0xFFFFFF); r.cbox(0, .1, 0, .75, 2.8, .75, c, (0, 45, 0), glow=.6); r.cbox(0, 1.7, 0, .9, .9, .9, c, (0, 45, 0), glow=.6); r.cbox(0, -1.7, 0, .5, 1.2, .5, c, (0, 45, 0), glow=.6)
    for e in (-1, 1): r.chain((e * .2, 2.0, -.1), (-14, 0, e * -22), [(.16, 1.0, .16, (0, 0, 0)), (.16, .9, .16, (-10, 0, e * -20)), (.4, .4, .4, (0, 0, 0))], neon(0xF0ABFC))
    pal = (0xFFFFFF, 0xC4A1FF, 0x7DD3FC); up = lobe(26, 28, [(0, .10), (.10, .46), (.38, .86), (.72, .99), (.97, .93), (.93, .66), (.74, .40), (.42, .14), (.14, .02)], (0, .06), pal, 0x8B5CF6, 0xFFFFFF); lo = lobe(22, 24, [(0, .90), (.22, .98), (.62, .96), (.92, .72), (.86, .42), (.66, .22), (.60, .02), (.46, .16), (.26, .44), (.08, .70)], (0, .92), (0xFFFFFF, 0xF0ABFC, 0xA78BFA), 0x8B5CF6, 0xFFFFFF)
    for arr in (up, lo): arr[..., 3] = np.where(arr[..., 3] > .5, np.where(arr[..., :3].min(-1) > .92, .95, .80), 0)
    for e in (-1, 1):
        A = r.bone(f'u{e}', (e * .3, .5, .1), (0, 0, 0), [SIN('y', e * -52, 1.9)]); B = r.bone(f'l{e}', (e * .3, -.2, .15), (0, 0, 0), [SIN('y', e * -46, 1.9, .08)]); U, L = (up, lo) if e > 0 else (up[:, ::-1], lo[:, ::-1])
        for q, arr, (x, y, w, h) in ((A, U, (0, -.5, 5.6, 6.0)), (B, L, (0, -4.2, 4.6, 4.8))): x0 = x if e > 0 else -w; q.box(x0, y, 0, w, h, 0, image(arr), faces='n', glow=.7); q.box(x0, y, 0, w, h, 0, image(arr[:, ::-1]), faces='s', glow=.7)
    m.effect(t='sparkle', c=['FFFFFF', 'E9D5FF', '7DD3FC'], n=8, box=[-5, 0, -3, 5, 8, 3]); return m
def baby_phoenix():
    m = Model('baby_phoenix', 'pet', 'Baby Phoenix', density=3); o = fur(0xF2662B, .2); y = fur(0xFFC23D, .16); rd = fur(0xD6321F, .18); fl = fxmat('flame', 0xFF5A1E, 0xFFE36B); bk = plain(0xFFD34D); r = m.root; b = r.bone('body', (0, 1.1, 0), (0, 0, 0), [dict(d='bob', a=.18, s=.7), dict(d='breath', a=.03, s=.6)]); b.cbox(0, 1.7, .1, 3.3, 3.2, 3.2, {'*': o, 'n': y}); b.cbox(0, 1.3, .2, 3.7, 2.0, 3.0, o)
    h = b.bone('head', (0, 3.1, -.1), (0, 0, 0), [dict(d='look', a=24)]); h.cbox(0, 1.2, 0, 2.8, 2.5, 2.7, o); h.cbox(0, .55, -.35, 2.3, 1.2, 2.3, y); h.cbox(0, .95, -1.75, .9, .6, .95, bk); h.cbox(0, .58, -1.6, .7, .3, .6, plain(0xE79A1E)); eyes(h, .82, 1.45, -1.40, .7, .95, 0x3A0F10)
    for i, (rx, rz, l) in enumerate(((-6, 0, 2.6), (8, 26, 2.0), (8, -26, 2.0), (28, 0, 2.0))): h.chain((0, 2.3, .1), (rx, 0, rz), [(.95, l * .5, .7, (0, 0, 0)), (.6, l * .4, .5, (10, 0, 0)), (.3, l * .3, .3, (10, 0, 0))], fl)
    for e in (-1, 1):
        q = b.bone(f'w{e}', (e * 1.7, 2.6, .2), (0, 0, e * 14), [SIN('z', e * 26, 1.6), dict(d='twitch', x='z', a=e * 40, s=.3)])
        for i, (l, z) in enumerate(((2.9, -.7), (3.3, 0), (2.9, .7), (2.3, 1.3))): q.cbox(e * .3, -l * .42, z, .6, l * .8, .95, rd if i % 2 == 0 else o); q.cbox(e * .32, -l * .9, z, .5, l * .32, .8, fl)
        r.cbox(e * .75, .55, 0, .34, 1.2, .34, bk); r.cbox(e * .75, .14, -.4, .9, .28, 1.2, bk)
    for i in range(3): q = b.bone(f'tail{i}', (.7 * (i - 1), 1.0, 1.6), (118 - 6 * abs(i - 1), 0, -16 * (i - 1)), [SW(.4), SIN('z', 6, .5, .2 * i)]); q.chain((0, 0, 0), (0, 0, 0), [(.9, 1.6, .4, (0, 0, 0)), (.75, 1.5, .35, (-10, 0, 0)), (.55, 1.3, .3, (-12, 0, 0)), (.3, .9, .25, (-12, 0, 0))], fl)
    m.effect(t='ember', c=['FFD34D', 'FF6A1E'], n=7, box=[-2, 1, -2, 2, 9, 4]); m.effect(t='glow', c=['FF8A2E'], r=6, at=[0, 4, 0], a=.26); return m
def mini_cat():
    m = Model('mini_cat', 'pet', 'Mini Cat', density=3); f = fur(0x4B3B66, .18); w = fur(0xF3ECFF, .10); pk = cloth(0xF9A8D4, .05); r = m.root; b = r.bone('body', (0, 0, 0), (0, 0, 0), [dict(d='breath', a=.025, s=.3)]); b.cbox(0, 1.9, .8, 2.8, 3.6, 2.8, f, (14, 0, 0)); b.cbox(0, 1.2, 1.2, 3.3, 2.4, 2.7, f); b.cbox(0, 2.4, -.45, 1.7, 2.2, .8, w, (8, 0, 0))
    for e in (-1, 1): r.cbox(e * .78, 1.2, -1.0, .95, 2.5, 1.0, f); r.cbox(e * .78, .3, -1.25, 1.1, .7, 1.3, w); r.cbox(e * 1.55, .4, .7, 1.0, .8, 2.4, f)
    h = b.bone('head', (0, 3.7, -.4), (0, 0, 0), [dict(d='look', a=20), SIN('z', 4, .13)]); h.cbox(0, 1.5, -.2, 3.7, 3.0, 3.1, f); h.cbox(0, .75, -1.85, 1.9, 1.1, .7, w); h.cbox(0, 1.15, -2.24, .5, .34, .12, pk); h.cbox(0, 2.7, -1.75, .7, .7, .1, w); eyes(h, 1.02, 1.75, -1.78, .85, 1.05, 0x7DF0C8, 0xFFFFFF, .4); q = h.bone('pupil', (0, 1.75, 0), (0, 0, 0), [BLINK()])
    for e in (-1, 1):
        q.cbox(e * 1.02, 0, -1.82, .3, .85, .06, plain(0x1C1230, 0), faces='n'); t = h.bone(f'ear{e}', (e * 1.2, 2.8, -.1), (0, e * -8, e * -8), [dict(d='twitch', x='z', a=e * -18, s=.21 + .06 * e)]); t.cbox(0, .5, 0, 1.3, 1.1, .7, f); t.cbox(e * .1, 1.2, 0, .8, .7, .6, f); t.cbox(e * .1, 1.7, 0, .4, .5, .5, f); t.cbox(0, .55, -.38, .7, .8, .1, pk)
        for k in (-1, 1): h.cbox(e * 1.75, .85 + .2 * k, -2.0, 1.3, .07, .07, plain(0xE9DDFB), (0, e * 14, e * 8 * k))
    b.cbox(0, 3.55, -.5, 2.3, .5, 2.3, leather(0x8B35FF)); ball(b, 0, 3.1, -1.75, .42, metal(0xF3BE3C)); cur = r; p = (0, .8, 2.3)
    for i in range(6): cur = cur.bone(f't{i}', p, ((74, 0, 0), (-10, 0, -14), (-20, 0, -14), (-26, 0, -6), (-20, 0, 8), (10, 0, 14))[i], [SW(.1 + .05 * i), dict(d='sin', x='z', a=9, s=.45, p=-.11 * i)]); cur.cbox(0, .65, 0, .85 - .04 * i, 1.5, .85 - .04 * i, f if i < 5 else w); p = (0, 1.25, 0)
    return m
def mini_panda():
    m = Model('mini_panda', 'pet', 'Mini Panda', density=3); w = fur(0xF7F4FB, .10); k = fur(0x2A2233, .16); r = m.root; b = r.bone('body', (0, 0, 0), (0, 0, 0), [dict(d='breath', a=.03, s=.28)]); b.cbox(0, 2.0, .5, 3.7, 3.6, 3.1, w); b.cbox(0, 3.2, .5, 3.8, 1.5, 3.2, k)
    for e in (-1, 1): r.cbox(e * 1.45, .8, -1.3, 1.5, 1.5, 2.4, k); r.cbox(e * 1.45, .85, -2.55, 1.1, 1.1, .12, cloth(0xF2B6D2, .05)); 
    h = b.bone('head', (0, 4.0, 0), (0, 0, 0), [dict(d='look', a=10), SIN('z', 5, .17)]); h.cbox(0, 1.6, -.1, 4.4, 3.3, 3.5, w); h.cbox(0, 1.0, -2.0, 1.9, 1.2, .7, w); h.cbox(0, 1.42, -2.38, .62, .4, .14, plain(0x1C1426))
    for e in (-1, 1): h.cbox(e * 1.18, 1.85, -1.87, 1.25, 1.35, .1, k, (0, 0, e * -20)); q = h.bone(f'ear{e}', (e * 1.75, 3.0, .1), (0, 0, e * -20), [dict(d='twitch', x='z', a=e * -14, s=.17 + .04 * e)]); q.cbox(0, .45, 0, 1.4, 1.3, .8, k)
    eyes(h, 1.1, 1.85, -1.96, .55, .7, 0x0F0A18); j = h.bone('jaw', (0, .6, -2.0), (0, 0, 0), [dict(d='chew', a=.16, s=1.6)]); j.cbox(0, 0, 0, 1.5, .4, .6, w); a = b.bone('arms', (0, 3.0, -.8), (-58, 0, 0), [SIN('x', 7, .8)])
    for e in (-1, 1): a.cbox(e * 1.3, -1.1, 0, 1.05, 2.8, 1.1, k, (0, 0, e * -26))
    g = a.bone('bamboo', (0, -2.5, -.2), (58, 0, 62)); 
    for i in range(3): g.cbox(0, -1.6 + 1.6 * i, 0, .62, 1.5, .62, cloth(0x7CC04A, .05)); g.cbox(0, -.8 + 1.6 * i, 0, .74, .2, .74, plain(0x9FDC63))
    leaf(g, (.2, 1.6, 0), (0, 0, -50), 1.8, .8, cloth(0x5FAE45)); leaf(g, (-.2, .4, 0), (0, 0, 56), 1.5, .7, cloth(0x6FBF4F)); r.cbox(0, 1.0, 2.2, 1.1, 1.1, .8, w); return m
ALL = [mini_dragon, purple_bat, baby_slime, mini_ghost, floating_star, crystal_butterfly, baby_phoenix, mini_cat, mini_panda]
