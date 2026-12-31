from shapes import *
SHEET = dict(cols=6, size=(190, 220))

def _wrap(c, c2):
    """Handle with the crossed cord of a japanese sword."""
    a, b = rgb(c), rgb(c2)
    def f(w, h, face, rng):
        y, x = grid(w, h); m = np.abs((x + .5) / w - .5) * 2 + np.abs(((y % 6) + .5) / 6 - .5) * 2 < .78; k = (rng.random((h, w)) - .5) * .08 + .06 - .14 * ((y % 3) == 2); col = tones(a, k); col[m] = tones(b, k)[m]; return rgba(col)
    return f
def _blade(c, edge, rune=None, rows=None):
    """Blade with a fuller, bright edges and optional rune picture."""
    c = rgb(c); e = rgb(edge)
    def f(w, h, face, rng):
        y, x = grid(w, h); u = np.abs((x + .5) / w - .5) * 2; k = .10 - .26 * (u < .28) + .18 * (u > .62) + .10 * np.sin((x + y) * .5) * (u > .28) + (rng.random((h, w)) - .5) * .05; col = tones(c, k); col[u > 1 - 2.2 / w] = e
        if rune is not None and w > 5:
            r = rgb(rune); n = len(rows)
            for i in range(h // 8):
                g = rows[i % n]; oy = 2 + i * 8
                for yy, line in enumerate(g):
                    for xx, ch in enumerate(line):
                        px = w // 2 - len(line) // 2 + xx
                        if ch == '#' and oy + yy < h and 0 <= px < w: col[oy + yy, px] = r
        return rgba(col)
    return f
RUNES = [["#..", "##.", "#.#", "#..", "#.."], ["#.#", ".#.", ".#.", "#.#"], ["###", "#..", "##.", "#..", "###"], [".#.", "###", ".#.", "#.#"], ["#.#", "###", "#.#", "#.#"]]

def katana():
    m = Model('katana', 'back', 'Katana'); q = m.root.bone('sword', (0, -5.6, 3.3), (0, 0, 40), [SIN('z', 1.0, .22)]); ly = metal(0x2B1D44, .34); g = metal(0xE9B13A); w = _wrap(0x5B21B6, 0xEDE4FF)
    q.cbox(0, -6.2, 0, 1.55, 17.0, 1.05, ly); q.cbox(0, -14.7, 0, 1.75, .9, 1.25, g); q.cbox(0, 2.0, 0, 1.75, .8, 1.25, g); q.cbox(0, -1.2, 0, 1.75, .55, 1.25, g); q.cbox(.0, -3.4, -.0, 1.66, .9, 1.16, cloth(0x8B35FF, .1)); q.cbox(0, -4.7, 0, 1.66, .5, 1.16, cloth(0x8B35FF, .1))
    disc(q, 0, 2.8, 0, 1.75, .55, g, n=3); q.cbox(0, 6.6, 0, 1.25, 7.0, 1.0, w); q.cbox(0, 10.3, 0, 1.45, .8, 1.2, g); q.cbox(0, 3.35, 0, 1.4, .5, 1.12, g)
    t = q.bone('cord', (-.75, -1.2, .2), (0, 0, -40), [SW(.8)]); t.cbox(-.2, -1.6, .2, .34, 3.4, .34, cloth(0xC084FC, .05)); t.cbox(.45, -1.3, .2, .34, 2.8, .34, cloth(0xC084FC, .05)); t.cbox(-.2, -3.9, .2, .8, 1.5, .8, fur(0xB26CFF)); t.cbox(.45, -3.3, .2, .8, 1.4, .8, fur(0xB26CFF)); m.effect(t='sparkle', c=['E9D5FF'], n=3, box=[-7, -14, 3, 7, 4, 5]); return m
def sword():
    m = Model('sword', 'back', 'Sword'); q = m.root.bone('sword', (0, -4.6, 3.2), (0, 0, 38), [SIN('z', .8, .2)]); st = _blade(0xB9BDD6, 0xF7F8FF); g = metal(0xE2AE3E); l = leather(0x6B3F2A, 0xD9B48A)
    q.cbox(0, -7.0, 0, 2.3, 15.0, .62, st); q.cbox(0, -15.0, 0, 1.6, 1.3, .56, st); q.cbox(0, -15.9, 0, .8, .9, .5, st); q.cbox(0, -4.6, 0, 2.9, 3.0, 1.2, l); q.cbox(0, -10.6, 0, 2.8, 1.6, 1.1, l)
    q.cbox(0, 1.0, 0, 6.6, 1.1, 1.3, g); 
    for e in (-1, 1): q.cbox(e * 3.5, .75, 0, 1.0, 1.9, 1.5, g); q.cbox(e * 3.5, -.2, 0, .7, .6, 1.1, g)
    q.cbox(0, 1.0, 0, 1.7, 1.7, 1.75, gem(0xA855F7), (0, 0, 45), glow=.6); q.cbox(0, 3.7, 0, 1.05, 4.5, 1.0, _wrap(0x4A2A1C, 0x8C5A38)); q.cbox(0, 6.4, 0, 1.9, 1.3, 1.6, g); q.cbox(0, 7.2, 0, 1.0, .7, .9, g); q.cbox(0, 6.4, .5, .9, .8, .9, gem(0xA855F7), glow=.5); m.effect(t='sparkle', c=['FFFFFF', 'E9D5FF'], n=4, box=[-7, -14, 3, 7, 2, 5]); return m
def giant_sword():
    m = Model('giant_sword', 'back', 'Giant Sword'); q = m.root.bone('sword', (.6, -4.2, 3.7), (0, 0, 33), [SIN('z', .7, .16)]); d = _blade(0x3E3560, 0xC9A6FF, 0xD98BFF, RUNES); s = metal(0x7C6CB0, .4); cr = shard(0xA25BFF, 1, 0xF3E3FF)
    q.cbox(0, -8.4, 0, 5.6, 17.4, 1.0, {'n': d, 's': d, '*': metal(0x55487F)}); q.cbox(.55, -18.0, 0, 4.4, 2.4, .94, d); q.cbox(1.15, -20.0, 0, 3.0, 2.0, .88, d); q.cbox(1.75, -21.7, 0, 1.6, 1.8, .8, d)
    for i in range(5): q.cbox(2.95, -2.4 - 3.2 * i, 0, 1.3, 2.5, .8, cr, (0, 0, 18 - 4 * i), glow=.55)
    for i in range(3): q.cbox(-3.0, -4.2 - 4.6 * i, 0, 1.2, 1.9, .7, cr, (0, 0, -22), glow=.55)
    q.cbox(0, .9, 0, 8.6, 1.6, 1.9, s); q.cbox(0, 1.9, 0, 5.4, .9, 1.6, s)
    for e in (-1, 1): q.chain((e * 4.0, .9, 0), (0, 0, e * -78), [(1.6, 1.5, 1.6, (0, 0, 0)), (1.1, 1.4, 1.2, (0, 0, e * -26)), (.6, 1.2, .8, (0, 0, e * -30))], s)
    q.cbox(0, .9, 0, 2.2, 2.2, 2.3, gem(0xD946EF), (0, 0, 45), glow=.8); q.cbox(0, 5.4, 0, 1.4, 6.4, 1.3, _wrap(0x2A1B45, 0x9B6BFF)); q.cbox(0, 9.0, 0, 2.0, 1.2, 1.8, s); q.cbox(0, 10.0, 0, 1.2, 1.4, 1.2, cr, (0, 45, 0), glow=.6); m.effect(t='ember', c=['C084FC', 'E9D5FF'], n=8, box=[-8, -18, 3, 8, 6, 6]); m.effect(t='glow', c=['8B35FF'], r=9, at=[1, -9, 4.4], a=.24); return m
def magic_staff():
    m = Model('magic_staff', 'back', 'Magic Staff'); q = m.root.bone('staff', (.4, -4.0, 3.3), (0, 0, 28), [SIN('z', 1.0, .2)]); w = wood(0x7B4A2B); g = metal(0xE9B13A); e = fxmat('energy', 0x8B35FF, 0xF5C2FF)
    q.chain((0, -17.0, 0), (0, 0, 2), [(1.0, 5.2, 1.0, (0, 0, 0)), (1.15, 5.2, 1.15, (0, 0, -3)), (1.05, 5.2, 1.05, (0, 0, 3)), (1.2, 5.4, 1.2, (0, 0, -2))], w); q.cbox(0, -17.2, 0, 1.4, 1.2, 1.4, g); q.cbox(0, 1.8, 0, 1.6, .7, 1.6, g); q.cbox(0, -6.0, 0, 1.45, 2.6, 1.45, cloth(0x7C3AED, .12))
    for k in (-1, 1): q.chain((k * .4, 3.6, 0), (0, 0, k * -52), [(1.05, 2.4, 1.0, (0, 0, 0)), (.95, 2.2, .95, (0, 0, k * 34)), (.85, 2.2, .85, (0, 0, k * 42)), (.7, 1.9, .7, (0, 0, k * 40)), (.5, 1.3, .5, (0, 0, k * 30))], w)
    c = q.bone('crystal', (0, 7.2, 0), (0, 0, 0), [dict(d='bob', a=.35, s=.35), SPIN('y', .16)]); c.cbox(0, 0, 0, 1.7, 2.4, 1.7, e, (0, 45, 0)); c.cbox(0, 1.6, 0, 1.0, 1.4, 1.0, e, (0, 45, 0)); c.cbox(0, -1.6, 0, 1.0, 1.4, 1.0, e, (0, 45, 0)); o = q.bone('ring', (0, 7.2, 0), (24, 0, 0), [SPIN('y', -.22)]); 
    for i in range(3): a = i * 2.0944; o.cbox(3.0 * math.sin(a), 0, 3.0 * math.cos(a), .6, .6, .6, gem(0xF5C2FF), (45, 0, 45), glow=1)
    t = q.bone('charm', (.5, 1.9, .5), (0, 0, -28), [SW(.9)]); t.cbox(.4, -1.6, 0, .24, 3.2, .24, plain(0xE9B13A)); star3(t, .4, -4.1, 0, 1.0, 0xFFE27A, t=.4, glow=.7, px=10); m.effect(t='glow', c=['A855F7'], r=6, at=[-3.0, 2.4, 3.4], a=.42); m.effect(t='sparkle', c=['F5C2FF', 'C084FC'], n=10, box=[-8, -3, 1, 2, 8, 6]); return m
def _strap(r, mat, z=2.45):
    """Two shoulder straps that also run over the chest."""
    for e in (-1, 1): r.cbox(e * 2.6, .28, 0, 1.3, .5, 5.0, mat); r.cbox(e * 2.6, -4.0, -2.42, 1.3, 8.6, .4, mat); r.cbox(e * 3.2, -8.2, 0, 1.7, 1.1, 4.95, mat)
def energy_core():
    m = Model('energy_core', 'back', 'Energy Core'); r = m.root; d = metal(0x39305A, .3); s = metal(0x8D7FC0, .4); e = fxmat('energy', 0x8B35FF, 0xF0ABFC); _strap(r, metal(0x2A2342, .15))
    r.cbox(0, -5.6, 2.7, 6.0, 7.6, 1.0, d); r.cbox(0, -5.6, 2.75, 7.6, 5.6, .9, d); q = r.bone('core', (0, -5.6, 3.6), (90, 0, 0)); disc(q, 0, .2, 0, 3.0, 1.2, s, n=3); disc(q, 0, .75, 0, 2.2, .9, e, n=3); disc(q, 0, 1.2, 0, 1.2, .9, neon(0xF7DDFF), n=2)
    a = r.bone('r1', (0, -5.6, 4.9), (90, 0, 0), [SPIN('y', .25)]); a.ring(0, 3.7, 12, .5, .6, s, skip=(2, 3, 8, 9)); a.ring(0, 3.7, 12, .3, .75, neon(0xC084FC), skip=(0, 1, 4, 5, 6, 7, 10, 11)); b = r.bone('r2', (0, -5.6, 5.4), (90, 0, 0), [SPIN('y', -.4)]); b.ring(0, 2.5, 10, .4, .5, neon(0xE879F9), skip=(1, 4, 6, 9))
    for x in (-1, 1):
        for y in (-1, 1): r.cbox(x * 3.2, -5.6 + y * 3.0, 3.2, 1.5, 1.5, 1.3, s); r.cbox(x * 3.2, -5.6 + y * 3.0, 3.75, .7, .7, .5, neon(0xD946EF))
    m.effect(t='glow', c=['A855F7'], r=8, at=[0, -5.6, 5.6], a=.45); m.effect(t='ember', c=['E9D5FF', 'C084FC'], n=8, box=[-4, -10, 4, 4, -1, 7]); return m
def crystal_backpack():
    m = Model('crystal_backpack', 'back', 'Crystal Backpack'); r = m.root; l = leather(0x4B3A6E, 0xB79BEA); d = leather(0x33264D); g = metal(0xE9B13A); _strap(r, d)
    r.cbox(0, -5.8, 4.0, 7.4, 8.4, 3.8, l); r.cbox(0, -1.9, 4.0, 7.8, 1.6, 4.3, d); r.cbox(0, -7.6, 6.2, 5.2, 3.6, 1.0, l); r.cbox(0, -5.9, 6.3, 5.5, 1.0, 1.2, d); r.cbox(0, -6.6, 6.95, 1.1, 1.1, .3, g)
    for e in (-1, 1): r.cbox(e * 4.2, -7.6, 4.2, 1.2, 3.6, 2.6, l); r.cbox(e * 4.2, -5.9, 4.2, 1.35, .7, 2.8, d); r.cbox(e * 1.8, -3.2, 6.2, .9, 2.2, .3, d); r.cbox(e * 1.8, -3.9, 6.35, 1.1, .8, .3, g)
    cs = [shard(0x9F5BFF, 1, 0xF3E3FF), shard(0xD16BFF, 1, 0xFFE9FF), shard(0x7F8BFF, 1, 0xEEF2FF)]
    for i, (x, z, h, w, rx, rz) in enumerate(((0, 4.0, 7.2, 2.0, -6, 4), (-2.1, 3.6, 5.0, 1.6, -4, 22), (2.2, 3.9, 5.6, 1.7, -8, -20), (-1.0, 5.2, 4.0, 1.4, -26, 10), (1.3, 5.4, 3.4, 1.3, -30, -14), (-3.2, 4.8, 3.0, 1.1, -14, 38), (3.3, 4.4, 2.8, 1.0, -6, -42))):
        q = r.bone(f'c{i}', (x, -1.3, z), (-rx, 0, rz)); q.cbox(0, h * .38, 0, w, h * .76, w, cs[i % 3], (0, 45, 0), glow=.45); q.cbox(0, h * .84, 0, w * .62, h * .34, w * .62, cs[i % 3], (0, 45, 0), glow=.55); q.cbox(0, h * 1.02, 0, w * .3, h * .16, w * .3, cs[i % 3], (0, 45, 0), glow=.7)
    m.effect(t='sparkle', c=['FFFFFF', 'E9D5FF', 'C084FC'], n=9, box=[-5, -2, 2, 5, 8, 7]); m.effect(t='glow', c=['A855F7'], r=7, at=[0, 2, 4.4], a=.3); return m
def mini_wings():
    from wings import feather_wing, feather
    m = Model('mini_wings', 'back', 'Mini Wings'); feather_wing(m, feather(0xFBF8FF, 0xD9B8FF), feather(0xF3ECFF, 0xE4CCFF), feather(0xFFFFFF, None), fur(0xFFFFFF, .08), root=(1.4, -4.4, 4.2), P=(6, 13.0, 8.6, 26, -80), S=(4, 8.4, 6.8), T=(3, 6.2, 4.4), w=3.4, amp=1.7, glow=.45, cg=.45); m.scale = .46; m.extra = dict(mirror=1); m.effect(t='sparkle', c=['F5D0FE', 'FFFFFF'], n=6, box=[1, -6, 2, 8, 3, 5], both=1); return m
def floating_orb():
    m = Model('floating_orb', 'back', 'Floating Orb'); f = m.root.bone('orb', (0, -1.0, 9.0), (0, 0, 0), [dict(d='bob', a=1.0, s=.18), dict(d='drift', a=1.2, s=.09)]); g = fxmat('galaxy', 0x8B35FF, 0x38BDF8); q = f.bone('ball', (0, 0, 0), (14, 0, 8), [SPIN('y', .08)]); ball(q, 0, 0, 0, 2.9, g)
    a = f.bone('ra', (0, 0, 0), (22, 0, 18), [SPIN('y', .2)]); a.ring(0, 4.5, 16, .5, .5, metal(0xE9B13A)); a.cbox(0, 0, -4.5, 1.1, 1.1, 1.1, gem(0xD946EF), (0, 0, 45), glow=.8); a.cbox(0, 0, 4.5, 1.1, 1.1, 1.1, gem(0x38BDF8), (0, 0, 45), glow=.8); b = f.bone('rb', (0, 0, 0), (78, 0, -24), [SPIN('y', -.14)]); b.ring(0, 5.4, 18, .34, .34, neon(0xC084FC)); m.effect(t='glow', c=['8B35FF'], r=8.5, at=[0, -1, 9], a=.42); m.effect(t='sparkle', c=['FFFFFF', 'C4B5FD', '7DD3FC'], n=9, box=[-6, -7, 3, 6, 5, 15]); return m
def galaxy_ring():
    m = Model('galaxy_ring', 'back', 'Galaxy Ring'); f = m.root.bone('float', (0, -1.0, 5.4), (84, 0, 0), [dict(d='bob', a=.6, s=.16, ax='z')]); g = fxmat('galaxy', 0x8B35FF, 0xFF6BD6); g2 = fxmat('galaxy', 0x3B82F6, 0xA855F7); a = f.bone('big', (0, 0, 0), (0, 0, 0), [SPIN('y', .05)]); a.ring(0, 10.6, 24, .8, 1.7, g); a.ring(0, 11.7, 24, .5, .4, neon(0xE9D5FF, .4)); a.ring(0, 9.5, 24, .5, .4, neon(0xC084FC, .4))
    for i in range(6): t = i * math.pi / 3; a.chain((12.0 * math.sin(t), 0, -12.0 * math.cos(t)), (-90, -math.degrees(t), 0), [(1.5, 1.1, .7, (0, 0, 0)), (.9, 1.0, .6, (0, 0, 0)), (.4, .8, .5, (0, 0, 0))], g if i % 2 else neon(0xF0ABFC))
    b = f.bone('small', (0, -.5, 0), (0, 0, 0), [SPIN('y', -.11)]); b.ring(0, 7.0, 18, .5, .7, g2, skip=(0, 1, 6, 7, 12, 13)); o = f.bone('planets', (0, 0, 0), (0, 0, 0), [SPIN('y', .16)])
    for i, c in enumerate((0xFF8AE2, 0x8AD8FF, 0xFFE28A)): t = i * 2.0944; ball(o, 8.4 * math.sin(t), -.3, 8.4 * math.cos(t), .85 - .12 * i, gem(c), glow=.9)
    m.effect(t='sparkle', c=['FFFFFF', 'F0ABFC', '93C5FD'], n=18, box=[-12, -13, 3, 12, 11, 8]); m.effect(t='glow', c=['7C3AED'], r=13, at=[0, -1, 5.6], a=.26); return m
def dragon_tail():
    m = Model('dragon_tail', 'back', 'Dragon Tail'); s = scales(0x6D34CF, 0x9F6BFF); be = cloth(0xCBB4F5, .06); t = metal(0x57E0D2, .4); cur = m.root; pos = (0, -11.0, 1.8); L = [3.1] * 9; W = [4.2, 3.9, 3.6, 3.2, 2.8, 2.4, 2.0, 1.6, 1.2]
    for i, (l, w) in enumerate(zip(L, W)):
        rot = (118 if i == 0 else (9, 8, 4, -4, -9, -12, -12, -10)[i - 1], 0, 0); cur = cur.bone(f't{i}', pos, rot, [SW(round(.10 + .07 * i, 2)), dict(d='sin', x='z', a=4 + 1.1 * i, s=.24, p=-.09 * i)]); cur.cbox(0, l / 2, 0, w, l * 1.14, w * .92, {'*': s, 's': be}); cur.cbox(0, l / 2, -w * .10, w * .72, l * 1.1, w * .92, {'*': s, 's': be}); 
        if i < 8: cur.horn((0, l * .35, -w * .50), (-48, 0, 0), 2.6 - .19 * i, 1.0 - .06 * i, .25, 3, (24, 0, 0), t, flat=1.4)
        pos = (0, l, 0)
    cur.horn((0, 2.9, 0), (0, 0, 0), 3.6, 1.3, .25, 4, (0, 0, 0), t)
    for e in (-1, 1): cur.horn((e * .3, 2.6, 0), (0, 0, e * -48), 3.0, 1.0, .25, 3, (0, 0, e * 30), t)
    m.effect(t='ember', c=['5CE6D6', 'A78BFA'], n=5, box=[-3, -22, 6, 3, -10, 22]); return m
def mechanical_backpack():
    m = Model('mechanical_backpack', 'back', 'Mechanical Backpack'); r = m.root; d = metal(0x474060, .3); s = metal(0xA39BC4, .42); o = metal(0xE59A2E, .4); _strap(r, leather(0x3A2F52)); r.cbox(0, -5.4, 3.6, 6.6, 8.6, 3.0, d); r.cbox(0, -5.4, 5.3, 5.0, 6.8, .8, s); r.cbox(0, -.9, 3.7, 5.2, 1.0, 2.4, s)
    for e in (-1, 1):
        q = r.bone(f'tank{e}', (e * 4.7, -5.2, 4.2)); disc(q, 0, 0, 0, 1.55, 7.4, s); disc(q, 0, 4.0, 0, 1.15, 1.0, o); disc(q, 0, -3.95, 0, 1.2, .9, d); disc(q, 0, 1.9, 0, 1.68, .6, o); disc(q, 0, -1.9, 0, 1.68, .6, o); q.cbox(0, 4.9, 0, .7, 1.0, .7, d); q.chain((0, 5.1, 0), (0, 0, e * 62), [(.6, 1.6, .6, (0, 0, 0)), (.6, 1.6, .6, (0, 0, e * 34))], o); disc(q, 0, -4.7, 0, .85, .9, fxmat('flame', 0x7C3AED, 0xF0ABFC))
    def gear(name, x, y, z, rr, n, sp, mat): 
        q = r.bone(name, (x, y, z), (90, 0, 0), [SPIN('y', sp)]); disc(q, 0, 0, 0, rr, .6, mat, n=3); disc(q, 0, .3, 0, rr * .42, .6, d)
        for i in range(n): a = 2 * math.pi * i / n; q.cbox(rr * 1.10 * math.sin(a), 0, -rr * 1.10 * math.cos(a), rr * .36, .5, rr * .42, mat, (0, -math.degrees(a), 0))
    gear('g1', -.95, -4.0, 6.1, 1.65, 8, .18, o); gear('g2', 1.35, -5.75, 6.05, 1.15, 6, -.24, s); disc(r.bone('gauge', (1.45, -3.0, 5.9), (90, 0, 0)), 0, 0, 0, .95, .5, neon(0xD7B8FF, .5)); p = r.bone('needle', (1.45, -3.0, 6.3), (0, 0, 0), [dict(d='sin', x='z', a=60, s=.31)]); p.cbox(0, .35, 0, .22, .9, .16, plain(0xE0244E)); r.cbox(-.2, -7.7, 5.9, 3.8, 1.1, .5, d)
    for i in range(4): r.cbox(-1.6 + .95 * i, -7.7, 6.2, .55, .55, .24, fxmat('lights', 0xFF4D5E, 0x5CFF8A), seed=i)
    a = r.bone('ant', (2.4, -.4, 3.4), (0, 0, -10), [SW(.35)]); a.cbox(0, 2.4, 0, .3, 5.0, .3, s); ball(a, 0, 5.1, 0, .55, neon(0xF472B6)); m.effect(t='steam', c=['E9E2FF', 'B9AEDC'], n=6, box=[-7, 0, 3, 7, 5, 6]); m.effect(t='ember', c=['C084FC', 'F0ABFC'], n=8, box=[-6, -14, 3, 6, -9, 6]); return m
def energy_reactor():
    m = Model('energy_reactor', 'back', 'Purple Energy Reactor'); r = m.root; d = metal(0x2D2446, .26); s = metal(0x9184C4, .42); e = fxmat('energy', 0x9333EA, 0xF5D0FE); n1 = neon(0xD946EF); _strap(r, d); r.cbox(0, -5.6, 2.9, 7.0, 9.4, 1.6, d); q = r.bone('tube', (0, -5.4, 5.6)); disc(q, 0, 0, 0, 1.75, 7.0, e, n=3)
    for y, rr in ((-4.4, 2.6), (4.4, 2.6)): disc(q, 0, y, 0, rr, 1.7, d, n=3); disc(q, 0, y * .84, 0, rr * .94, .5, s, n=3); disc(q, 0, y * 1.2, 0, rr * .7, .6, s, n=3); disc(q, 0, y, 0, rr * 1.04, .34, n1, n=3)
    for i in range(4): a = math.pi / 4 + i * math.pi / 2; q.cbox(2.15 * math.sin(a), 0, 2.15 * math.cos(a), .55, 7.6, .55, s, (0, 45, 0))
    for i, (sp, ph) in enumerate(((.2, 0), (-.26, .5))): u = q.bone(f'ring{i}', (0, -1.4 + 2.8 * i, 0), (0, 0, 0), [SPIN('y', sp), dict(d='bob', a=1.1, s=.24, p=ph)]); u.ring(0, 2.65, 12, .5, .5, s, skip=(0, 6)); u.ring(0, 2.65, 12, .5, .62, n1, skip=(1, 2, 3, 4, 5, 7, 8, 9, 10, 11))
    for x in (-1, 1):
        r.cbox(x * 3.9, -5.4, 3.6, 1.2, 6.2, 2.0, s)
        for i in range(4): r.cbox(x * 4.35, -7.6 + 1.5 * i, 3.7, .8, .6, 1.7, n1 if i % 2 else d)
        q.chain((x * 2.0, 5.0, -1.4), (0, 0, x * -40), [(.7, 1.5, .7, (0, 0, 0)), (.7, 1.6, .7, (0, 0, x * -50)), (.7, 1.6, .7, (0, 0, x * -60))], s); v = r.bone(f'fin{x}', (x * 2.6, -.2, 3.4), (0, 0, x * -24), [dict(d='sin', x='z', a=x * -5, s=.24)]); v.cbox(0, 1.6, 0, 1.4, 3.6, .5, d); v.cbox(x * .5, 1.8, 0, .4, 3.4, .62, n1); v.cbox(0, 3.7, 0, .8, 1.0, .44, s)
    m.effect(t='glow', c=['A21CFF'], r=9.5, at=[0, -5.4, 6.6], a=.48); m.effect(t='bolt', c=['F5D0FE', 'D946EF'], n=5, at=[0, -5.4, 6], r=6.5); m.effect(t='ember', c=['F0ABFC', 'C084FC'], n=8, box=[-4, -12, 4, 4, 2, 8]); return m
ALL = [katana, sword, giant_sword, magic_staff, energy_core, crystal_backpack, mini_wings, floating_orb, galaxy_ring, dragon_tail, mechanical_backpack, energy_reactor]
