from shapes import *

def santa_hat():
    m = Model('santa_hat', 'hat', 'Santa Hat'); w = fur(0xF6F2FC); red = cloth(0xCE2140, .14); r = m.root
    disc(r, 0, 7.1, 0, 5.25, 2.5, w); 
    for i in range(12): a = i * math.pi / 6 + .2; r.cbox(4.9 * math.sin(a), 7.1 + (i % 3 - 1) * .5, -4.9 * math.cos(a), 1.6, 1.5, 1.2, w, (0, -math.degrees(a), (i * 37) % 40 - 20))
    tip, p = cone(r, (0, 8.0, 0), [(4.5, 1.9), (4.0, 1.9), (3.4, 1.8), (2.8, 1.8), (2.2, 1.7), (1.6, 1.7), (1.1, 1.5)], [(0, 0, 0), (6, 0, -8), (8, 0, -14), (8, 0, -20), (6, 0, -26), (0, 0, -24), (0, 0, -20)], red, (0, .5)); ball(tip.bone('pom', (0, 2.3, 0), (0, 0, 0), [SW(.5)]), 0, 0, 0, 1.65, w); return m
def crown():
    m = Model('crown', 'hat', 'Crown'); g = metal(0xF3B52C); g2 = metal(0xFFD766); r = m.root; v = cloth(0x9C1436, .16)
    for x, z, w, d in ((0, -4.75, 10.1, .9), (0, 4.75, 10.1, .9), (-4.75, 0, .9, 8.6), (4.75, 0, .9, 8.6)): r.cbox(x, 8.3, z, w, 2.2, d, g); r.cbox(x, 7.35, z, w + .3, .5, d + .3, g2); r.cbox(x, 9.35, z, w + .22, .42, d + .22, g2)
    for i in range(8):
        a = i * math.pi / 4; s = (1.0 if i % 2 == 0 else 1.0); x = 4.75 * (round(math.sin(a) * 1.4) if i % 2 else round(math.sin(a))); z = -4.75 * (round(math.cos(a) * 1.4) if i % 2 else round(math.cos(a))); ry = -math.degrees(a); h = 1.25 if i % 2 == 0 else .95
        q = r.bone(f's{i}', (x, 9.4, z), (0, ry, 0)); q.cbox(0, .6 * h, 0, 2.5, 1.3 * h, .86, g); q.cbox(0, 1.7 * h, 0, 1.6, 1.2 * h, .8, g); q.cbox(0, 2.6 * h, 0, .8, 1.0 * h, .74, g2); ball(q, 0, 3.4 * h, 0, .62, g2)
        q.cbox(0, .2, -.42, .8, .8, .4, gem((0xE0244E, 0x3E7BFF, 0x2FCB7A, 0x3E7BFF)[i % 4]), (0, 0, 45), glow=.35)
    r.cbox(0, 8.3, -5.25, 1.9, 1.5, .6, gem(0xE0244E), glow=.4)
    for x in (-3, 3): r.cbox(x, 8.3, -5.22, 1.1, 1.1, .5, gem(0x3E7BFF), (0, 0, 45), glow=.35)
    r.cbox(0, 9.1, 0, 8.6, 2.0, 8.6, v); r.cbox(0, 10.2, 0, 7.0, 1.4, 7.0, v); r.cbox(0, 11.0, 0, 4.6, .8, 4.6, v); m.effect(t='sparkle', c=['FFE9A8', 'FFFFFF'], n=5, box=[-5, 8, -5, 5, 14, 5]); return m
def purple_crown():
    m = Model('purple_crown', 'hat', 'Purple Crown'); s = metal(0x6E5BA8); s2 = metal(0xB9A6F0); ne = neon(0xB26CFF); r = m.root
    for x, z, w, d in ((0, -4.7, 10.0, .8), (0, 4.7, 10.0, .8), (-4.7, 0, .8, 8.6), (4.7, 0, .8, 8.6)): r.cbox(x, 8.1, z, w, 1.6, d, s); r.cbox(x, 8.9, z, w + .2, .36, d + .2, s2); r.cbox(x, 7.35, z, w + .2, .36, d + .2, s2); r.cbox(x, 8.12, z, w + .1, .34, d + .1, ne)
    H = {0: 5.4, 1: 3.6, 2: 3.0, 3: 2.6, 4: 3.0, 5: 2.6, 6: 3.0, 7: 3.6}
    for i in range(16):
        a = i * math.pi / 8; k = 1 / max(abs(math.sin(a)), abs(math.cos(a))); x = 4.7 * math.sin(a) * k; z = -4.7 * math.cos(a) * k
        if i % 2 == 0:
            h = H[i // 2]; q = r.bone(f's{i}', (x, 8.9, z), (0, -math.degrees(a), 0)); q.chain((0, 0, 0), (-10, 0, 0), [(1.5, h * .55, 1.1, (0, 0, 0)), (1.05, h * .3, .8, (0, 0, 0)), (.5, h * .22, .45, (0, 0, 0))], shard(0x9A4DFF, 1, 0xF0D8FF), glow=.55)
        else: r.chain((x, 8.9, z), (0, -math.degrees(a), 0), [(.7, 1.0, .6, (0, 0, 0)), (.4, .8, .4, (0, 0, 0))], s2)
    r.cbox(0, 8.5, -5.2, 2.0, 2.0, .7, gem(0xD946EF), (0, 0, 45), glow=.7); m.effect(t='sparkle', c=['E9D5FF', 'C084FC'], n=6, box=[-5, 8, -5, 5, 15, 5]); m.effect(t='glow', c=['A855F7'], r=6, at=[0, 10, 0], a=.22); return m
def galaxy_crown():
    m = Model('galaxy_crown', 'hat', 'Galaxy Crown'); gx = fxmat('galaxy', 0x8B35FF, 0xFF6BD6); g = metal(0xE9C8FF); f = m.root.bone('float', (0, 10.0, 0), (0, 0, 0), [dict(d='bob', a=.5, s=.22), SPIN('y', .035)])
    f.ring(0, 4.9, 12, 1.7, .8, gx); f.ring(.95, 4.95, 12, .3, 1.0, g); f.ring(-.95, 4.95, 12, .3, 1.0, g)
    for i in range(6):
        a = i * math.pi / 3; q = f.bone(f's{i}', (4.9 * math.sin(a), 1.0, -4.9 * math.cos(a)), (0, -math.degrees(a), 0)); h = 4.6 if i % 3 == 0 else 3.4; q.cbox(0, h * .24, 0, 2.1, h * .5, .7, gx); q.cbox(0, h * .60, 0, 1.4, h * .34, .62, gx); q.cbox(0, h * .88, 0, .7, h * .26, .54, gx); star3(q, 0, h + 1.1, 0, .95, 0xFFF1B8, t=.4, glow=1, px=10)
    o = m.root.bone('orbit', (0, 13, 0), (12, 0, 6), [SPIN('y', -.12)])
    for i in range(3): a = i * 2.094; ball(o, 7 * math.sin(a), 0, 7 * math.cos(a), .55, gem((0xFF8AE2, 0x8AD8FF, 0xFFE28A)[i]), glow=1)
    m.effect(t='sparkle', c=['FFFFFF', 'F0ABFC', '93C5FD'], n=12, box=[-7, 8, -7, 7, 17, 7]); m.effect(t='glow', c=['8B35FF'], r=8, at=[0, 11, 0], a=.25); return m
def wizard_hat():
    m = Model('wizard_hat', 'hat', 'Wizard Hat'); c = starry(0x35308F, dens=.05); d = cloth(0x272268); g = metal(0xF3BE3C); r = m.root; b = cloth(0x8B35FF, .05)
    disc(r, 0, 7.35, 0, 7.9, .8, {'u': c, '*': d}, n=3); disc(r, 0, 8.4, 0, 4.95, 1.7, b); r.cbox(0, 8.4, -5.1, 2.6, 2.1, .5, g); r.cbox(0, 8.4, -5.25, 1.3, 1.0, .5, b)
    tip, p = cone(r, (0, 7.9, 0), [(4.6, 2.2), (4.1, 2.1), (3.5, 2.1), (2.9, 2.0), (2.3, 2.0), (1.7, 1.9), (1.15, 1.8), (.65, 1.6)], [(0, 0, 0), (2, 0, 2), (4, 0, 2), (7, 0, 5), (11, 0, 8), (14, 0, 10), (14, 0, 12), (10, 0, 10)], c, (0, .28))
    star3(tip, 0, 2.2, 0, 1.0, 0xFFE27A, t=.5, glow=1, px=10); moon = pic(["..###...", ".####...", "####....", "####....", "####....", ".####..#", "..#####.", "...###.."], {'#': 0xFFE07A}); flat(r, 0, 12.4, -3.95, 3.4, 3.4, moon, (-4, 0, 0), glow=1); m.effect(t='sparkle', c=['FFE27A', 'C4B5FD'], n=8, box=[-7, 8, -7, 7, 22, 7]); return m
def witch_hat():
    m = Model('witch_hat', 'hat', 'Witch Hat'); c = cloth(0x33264A, .16); g = metal(0xE8A93A); b = cloth(0x9333EA, .06); r = m.root
    disc(r, 0, 7.45, 0, 5.8, .75, c, n=3)
    for i in range(10):
        a = i * math.pi / 5; q = r.bone(f'b{i}', (5.2 * math.sin(a), 7.5, -5.2 * math.cos(a)), (0, -math.degrees(a), 0)); q.cbox(0, 0, -1.8, 4.0, .62, 4.2, c, (10 if i % 2 else 16, 0, 0), pivot=(0, 0, 0))
    disc(r, 0, 8.45, 0, 4.9, 1.6, b); r.cbox(0, 8.45, -5.1, 2.5, 2.1, .5, g); r.cbox(0, 8.45, -5.25, 1.2, 1.0, .5, b)
    tip, p = cone(r, (0, 7.9, 0), [(4.5, 2.2), (4.0, 2.0), (3.5, 1.9), (3.0, 1.7), (2.4, 1.7), (1.9, 1.7), (1.35, 1.7), (.8, 1.6)], [(0, 0, 0), (0, 0, -8), (0, 0, -12), (10, 0, 22), (12, 0, 30), (6, 0, 24), (0, 0, -18), (0, 0, -34)], c, (0, .3))
    patch = pic(["yyyyyy", "ypyppy", "yppypy", "ypyppy", "yppppy", "yyyyyy"], {'y': 0xE8A93A, 'p': 0x7C3AED}); flat(r, 2.2, 11.6, -3.9, 2.4, 2.4, patch, (-3, 0, -12)); s = r.bone('sp', (-4.4, 7.0, -6.2), (0, 0, 0), [SW(.8)]); s.cbox(0, -1.6, 0, .16, 3.2, .16, plain(0xD8CDE8)); s.cbox(0, -3.6, 0, 1.4, 1.1, 1.4, fur(0x1C1426)); s.cbox(0, -3.4, -.9, .8, .7, .7, fur(0x2A1E3A))
    for e in (-1, 1):
        for k in range(3): s.cbox(e * 1.1, -3.5, -.5 + k * .5, 1.3, .22, .22, plain(0x1C1426), (0, 0, e * 28))
    s.cbox(-.2, -3.3, -1.27, .22, .22, .05, neon(0xD946EF)); s.cbox(.2, -3.3, -1.27, .22, .22, .05, neon(0xD946EF)); return m
def _band(r, mat, z=.2, w=1.3): headband(r, z, w, mat, .35, .7, 3.6)
def cat_ears():
    m = Model('cat_ears', 'hat', 'Cat Ears'); f = fur(0x4A3570); pk = cloth(0xF79AD3, .04); r = m.root; _band(r, plain(0x241A38))
    for e in (-1, 1):
        q = r.bone('ear_' + ('l' if e > 0 else 'r'), (e * 2.9, 7.6, .1), (-4, e * -10, e * -14), [dict(d='twitch', x='z', a=e * -16, s=.19 + .05 * e), SW(.12)])
        for i, (w, h) in enumerate(((4.0, 1.4), (3.4, 1.2), (2.7, 1.1), (1.9, 1.0), (1.1, .9))): y = sum(x[1] for x in ((4.0, 1.4), (3.4, 1.2), (2.7, 1.1), (1.9, 1.0), (1.1, .9))[:i]); q.cbox(e * .12 * i, y + h / 2, 0, w, h + .06, 1.5 - .12 * i, f); 
        for i, (w, y) in enumerate(((2.5, .9), (2.0, 1.9), (1.4, 2.9), (.8, 3.8))): q.cbox(e * .12 * i, y, -.72 + .05 * i, w, 1.05, .3, pk)
        q.cbox(e * .1, .8, -.9, 1.6, .8, .3, fur(0xE9DDFB))
    return m
def bunny_ears():
    m = Model('bunny_ears', 'hat', 'Bunny Ears'); f = fur(0xF7F3FD, .12); pk = cloth(0xF9A8D4, .05); r = m.root; _band(r, plain(0xE9DDFB))
    for e in (-1, 1):
        q = r.bone(f'e{e}', (e * 2.2, 7.9, .2), (-4, e * -6, e * -9), [SW(.35), dict(d='twitch', x='x', a=9, s=.13 + .03 * e)]); q.cbox(0, 1.0, 0, 2.2, 2.2, 1.3, f); q.cbox(0, 3.4, 0, 2.7, 3.2, 1.25, f); q.cbox(0, 3.0, -.62, 1.5, 4.0, .2, pk)
        t = q.bone(f't{e}', (0, 4.9, 0), (0, 0, 0) if e < 0 else (0, 0, -74), [SW(.5)]); t.cbox(0, 1.3, 0, 2.6, 3.0, 1.2, f); t.cbox(0, 3.2, 0, 2.0, 1.4, 1.1, f); t.cbox(0, 4.1, 0, 1.1, .8, 1.0, f); t.cbox(0, 1.5, -.60, 1.4, 3.4, .2, pk)
    return m
def demon_horns():
    m = Model('demon_horns', 'hat', 'Demon Horns'); r = m.root
    c = ramped(lambda t: {0: metal(0x2C1E38, .25)}.get(0) if t < .55 else (metal(0x5B2A8C, .3) if t < .8 else neon(0xC026FF)))
    for e in (-1, 1):
        r.cbox(e * 4.2, 6.6, -1.0, 1.4, 3.2, 3.2, metal(0x3B2A4C, .2)); q = r.bone(f'h{e}', (e * 4.4, 6.7, -1.0), (0, 0, e * -80))
        q.horn((0, 0, 0), (0, 0, 0), 13.5, 2.9, .5, 11, (-26, 0, e * 150), c, power=.9)
        q.horn((0, .6, 0), (0, 0, 0), 4.6, 3.3, 2.7, 3, (-8, 0, e * 40), metal(0x46305E, .22))
    m.effect(t='ember', c=['C026FF', '7C3AED'], n=8, box=[-9, 9, -4, 9, 16, 2]); return m
def devil_horns():
    m = Model('devil_horns', 'hat', 'Devil Horns'); r = m.root; c = ramped(lambda t: metal(0xD3152F, .5) if t < .7 else metal(0xFF5A4D, .6))
    for e in (-1, 1): r.cbox(e * 2.4, 8.0, -2.4, 2.2, .7, 2.2, metal(0x8E0F25, .3)); r.horn((e * 2.4, 8.1, -2.4), (-6, 0, e * -24), 5.0, 1.75, .45, 7, (-22, 0, e * 58), c, power=.8)
    return m
def angel_halo():
    m = Model('angel_halo', 'hat', 'Angel Halo'); f = m.root.bone('halo', (0, 12.0, .4), (9, 0, 0), [dict(d='bob', a=.45, s=.25)]); s = f.bone('turn', (0, 0, 0), (0, 0, 0), [SPIN('y', .06)]); s.ring(0, 4.5, 18, .85, .95, neon(0xFFD868, .5)); s.ring(0, 4.5, 18, .4, 1.25, neon(0xFFF2B8, .8)); m.effect(t='glow', c=['FFE08A'], r=8.5, at=[0, 12, .4], a=.34); m.effect(t='sparkle', c=['FFF3C4', 'FFD868'], n=9, box=[-6, 10, -6, 6, 14, 6]); return m
def top_hat():
    m = Model('top_hat', 'hat', 'Top Hat'); c = cloth(0x2B2440, .05, .02); r = m.root; b = cloth(0x8B35FF, .07); disc(r, 0, 7.4, 0, 7.0, .75, c, n=3)
    for e in (-1, 1): r.cbox(e * 6.8, 7.95, 0, .7, .9, 6.4, c); r.cbox(e * 6.2, 7.9, 0, .7, .7, 9.0, c)
    disc(r, 0, 10.2, 0, 4.7, 5.4, c, n=3); disc(r, 0, 14.6, 0, 5.0, 3.6, c, n=3); disc(r, 0, 8.7, 0, 4.95, 1.9, b, n=3); disc(r, 0, 16.45, 0, 5.15, .4, cloth(0x3D3459, .04), n=3)
    card = pic(["wwwwwwww", "wpwwwwww", "wwwwwwww", "wwwppwww", "wwppppww", "wppppppw", "wpppppPw", "wwwppwww", "wwppppww", "wwwwwwww", "wwwwwwpw", "wwwwwwww"], {'w': 0xFBF8FF, 'p': 0x7C3AED, 'P': 0x7C3AED}); r.cbox(3.0, 10.2, -5.1, 2.7, 4.0, .16, {'n': image(card), '*': plain(0xE4DAF5)}, (0, 0, -16)); ball(r, -3.2, 8.8, -4.9, .9, gem(0xD946EF), glow=.6); return m
def beanie():
    m = Model('beanie', 'hat', 'Beanie'); k = knit(0x8B4DE8, 0xC9A6FF, 5); r = m.root; disc(r, 0, 6.7, 0, 5.05, 2.7, ribbed(0x6D2FD0)); disc(r, 0, 8.6, 0, 4.75, 1.9, k); disc(r, 0, 9.9, 0, 4.2, 1.2, k); disc(r, 0, 10.7, 0, 3.2, .8, k); p = r.bone('pom', (0, 11.1, 0), (0, 0, 0), [SW(.5)]); f = fur(0xEBDCFF, .22); ball(p, 0, 1.6, 0, 2.0, f); p.cbox(0, 1.6, 0, 2.7, 2.7, 2.7, f, (45, 0, 45)); p.cbox(0, 1.6, 0, 2.7, 2.7, 2.7, f, (0, 45, 45)); tag = pic(["yyyyyyyy", "y......y", "y.p..p.y", "y.p..p.y", "y..pp..y", "yyyyyyyy"], {'y': 0xFFE9A8, 'p': 0x6D2FD0, '.': 0xFFF8E0}); r.cbox(2.4, 6.5, -5.1, 2.4, 1.7, .16, {'n': image(tag), '*': plain(0xE8D08A)}); return m
def cowboy_hat():
    m = Model('cowboy_hat', 'hat', 'Cowboy Hat'); l = leather(0x9A6236); d = leather(0x6E4324); r = m.root; r.cbox(0, 7.4, 0, 9.6, .7, 14.6, l); r.cbox(0, 7.42, 0, 11.4, .62, 12.6, l)
    for e in (-1, 1): q = r.bone(f'f{e}', (e * 5.4, 7.35, 0), (0, 0, e * 26)); q.cbox(e * 1.4, 0, 0, 3.2, .62, 11.4, l); q.cbox(e * 1.4, .02, 0, 2.6, .56, 13.0, l); u = q.bone(f'g{e}', (e * 2.8, 0, 0), (0, 0, e * 34)); u.cbox(e * .9, 0, 0, 2.2, .56, 9.6, l); u.cbox(e * .8, .02, 0, 1.8, .5, 11.2, l)
    r.cbox(0, 9.4, 0, 9.0, 3.6, 9.4, l); r.cbox(0, 11.3, .3, 8.4, 1.6, 8.6, l); r.cbox(0, 12.2, .6, 7.8, .8, 7.6, l)
    for e in (-1, 1): r.cbox(e * 2.5, 12.9, .7, 2.6, 1.5, 7.0, l, (0, 0, e * -8))
    r.cbox(0, 12.6, -2.9, 3.2, 1.2, 1.4, l, (18, 0, 0)); r.cbox(0, 8.4, 0, 9.3, 1.3, 9.7, d); star3(r, 0, 9.0, -5.1, 1.5, 0xF4C23C, t=.4, edge=0xB07A18, px=14); return m
def lamellar(c, lace):
    c = rgb(c); l = rgb(lace)
    def f(w, h, face, rng):
        y, x = grid(w, h); col = tones(c, .14 - .28 * (y % 4 == 3) + (rng.random((h, w)) - .5) * .08); m = ((x % 4) == 1) | ((x % 4) == 2) & (y % 4 < 2); col[m] = tones(l, .10 - .3 * (y % 4 == 3))[m]; return rgba(col)
    return f
def samurai_helmet():
    m = Model('samurai_helmet', 'hat', 'Samurai Helmet'); k = metal(0x352A4E, .24); g = metal(0xF0B636); l = lamellar(0x2A2140, 0x9A3DF0); r = m.root
    disc(r, 0, 8.2, 0, 5.3, 1.7, k); disc(r, 0, 9.6, 0, 4.9, 1.3, k); disc(r, 0, 10.6, 0, 4.1, 1.1, k); disc(r, 0, 11.4, 0, 2.9, .8, k); disc(r, 0, 12.0, 0, 1.2, .7, g)
    for i in range(8): a = i * math.pi / 4; r.cbox(4.4 * math.sin(a), 9.9, -4.4 * math.cos(a), .36, 3.0, .5, g, (24, -math.degrees(a), 0)) if i % 2 == 0 else r.cbox(4.3 * math.sin(a), 9.8, -4.3 * math.cos(a), .3, 2.8, .4, metal(0x5A4A80), (24, -math.degrees(a), 0))
    disc(r, 0, 7.3, 0, 5.55, .5, g); r.cbox(0, 7.2, -5.9, 8.4, .5, 2.2, k, (-16, 0, 0)); r.cbox(0, 6.95, -6.85, 8.6, .5, .4, g, (-16, 0, 0))
    for i, (o, y) in enumerate(((5.6, 6.2), (6.3, 4.6), (7.0, 3.0), (7.6, 1.4))):
        t = 14 + 3 * i; r.cbox(0, y, o, 10.6 + 1.2 * i, 1.8, .5, l, (-t, 0, 0))
        for e in (-1, 1): r.cbox(e * o, y, 1.5, .5, 1.8, 7.0 + .8 * i, l, (0, 0, e * t))
    for e in (-1, 1): r.cbox(e * 6.2, 6.6, -2.8, .5, 3.0, 2.6, {'*': g, 'n': g}, (0, e * 28, e * 10)); q = r.bone(f'c{e}', (e * .8, 8.9, -5.6), (-8, 0, e * -50)); q.horn((0, 0, 0), (0, 0, 0), 11.0, 1.7, .5, 9, (0, 0, e * 66), g, flat=.42, power=.8)
    r.cbox(0, 9.2, -5.7, 2.4, 2.4, .6, g); r.cbox(0, 9.2, -5.75, 2.4, 2.4, .6, g, (0, 0, 45)); r.cbox(0, 9.2, -6.0, 1.3, 1.3, .6, gem(0xB44DFF), (0, 0, 45), glow=.8); return m
def dragon_horns():
    m = Model('dragon_horns', 'hat', 'Dragon Horns'); s = scales(0x6D34CF, 0x9F6BFF); t = metal(0x57E0D2, .4); r = m.root; h = ramped(lambda q: metal(0x43257E, .25) if q < .35 else metal(0x5E3BB0, .3) if q < .7 else t)
    for e in (-1, 1):
        r.cbox(e * 3.3, 7.4, -.6, 2.6, 2.2, 4.2, s); r.horn((e * 3.2, 7.8, .4), (52, 0, e * -20), 12.5, 2.6, .55, 10, (-58, 0, e * -6), h, power=.9); r.horn((e * 4.3, 6.2, .6), (74, 0, e * -34), 6.4, 1.6, .4, 6, (-34, 0, 0), h)
        for i in range(3): r.horn((e * 4.4, 4.6 - 1.3 * i, 1.6 + .3 * i), (70, 0, e * -48), 2.6 - .4 * i, .9, .3, 3, (-20, 0, 0), t)
    for i in range(5): r.horn((0, 8.0 - .15 * i * (i > 2), -3.0 + 1.7 * i), (28 + 5 * i, 0, 0), 2.6 - .25 * abs(i - 1), 1.1, .3, 3, (14, 0, 0), t, flat=1.5)
    r.cbox(0, 8.0, 0, 3.0, .6, 7.4, s); return m
def _cup(r, e, neo, plate):
    q = r.bone(f'cup{e}', (e * 5.2, 3.6, .1), (0, 0, 90)); disc(q, 0, 0, 0, 2.7, 1.3, plain(0x1D162B, .03)); disc(q, 0, -e * .9, 0, 2.45, .9, plate); q.ring(-e * 1.35, 1.75, 10, .3, .45, neo); disc(q, 0, -e * 1.35, 0, .8, .36, neo); return q
def neon_headphones():
    m = Model('neon_headphones', 'hat', 'Neon Headphones'); d = metal(0x2D2342, .2); neo = fxmat('neon', 0xFF3DF2, 0x35E0FF); r = m.root; headband(r, .1, 1.8, d, .5, 1.0, 5.0); headband(r, .1, .7, neo, 1.45, .28, 5.4)
    for e in (-1, 1): _cup(r, e, neo, d); r.cbox(e * 5.75, 5.9, .1, .5, 1.4, 1.2, metal(0x9C8CC4))
    m.effect(t='glow', c=['FF3DF2'], r=3.6, at=[-6.4, 3.6, .1], a=.35); m.effect(t='glow', c=['35E0FF'], r=3.6, at=[6.4, 3.6, .1], a=.35); m.effect(t='note', c=['FF9AF5', '9AF0FF'], n=4, box=[-8, 5, -2, 8, 14, 3]); return m
def anime_ribbons():
    m = Model('anime_ribbons', 'hat', 'Anime Ribbons'); a = cloth(0xF472B6, .10); b = cloth(0x8B35FF, .06); r = m.root
    for e in (-1, 1): bow(r, (e * 4.6, 7.0, 1.0), (0, e * -62, e * -16), 1.15, a, b, name=f'b{e}')
    star3(r, -2.6, 6.6, -4.35, 1.05, 0xFFE36B, (0, 0, 14), t=.4, glow=.8, px=12); star3(r, -3.5, 5.0, -4.3, .65, 0xC4A1FF, (0, 0, -10), t=.35, glow=.8, px=8); r.cbox(2.6, 6.4, -4.2, 2.6, .45, .35, plain(0xF9A8D4), (0, 0, 34)); r.cbox(2.6, 6.4, -4.25, 2.6, .45, .35, plain(0xC084FC), (0, 0, -34)); return m
def flower_crown():
    m = Model('flower_crown', 'hat', 'Flower Crown'); g = leather(0x4E8A3E); g2 = cloth(0x72B552, .1); r = m.root
    for i in range(16):
        a = i * math.pi / 8; k = min(1.18, 1 / max(abs(math.sin(a)), abs(math.cos(a)))) ; x, z = 4.55 * math.sin(a) * k, -4.55 * math.cos(a) * k; r.cbox(x, 7.3 + .25 * math.sin(i * 2.4), z, 2.3, .75, .75, g, (0, -math.degrees(a), 14 * (-1) ** i))
        if i % 2: leaf(r, (x * 1.06, 7.4, z * 1.06), (-62 + 20 * (i % 4 == 1), -math.degrees(a), 30 * (-1) ** (i // 2)), 2.4, 1.3, g2, f'l{i}')
    P = [(cloth(0xFDFBFF, .05), cloth(0xFFC93D, .05)), (cloth(0xA855F7, .08), cloth(0xFFE28A, .05)), (cloth(0xF9A8D4, .08), cloth(0xDB2777, .05)), (cloth(0xC4A1FF, .06), cloth(0xFFF3C4, .05))]
    for i in range(12):
        a = i * math.pi / 6; k = min(1.2, 1 / max(abs(math.sin(a)), abs(math.cos(a)))); p, c = P[i % 4]; flower(r, (5.1 * math.sin(a) * k, 7.5 + .35 * (i % 2), -5.1 * math.cos(a) * k), (-24, -math.degrees(a), i * 23), 1.75 if i % 2 == 0 else 1.35, p, c, 5 if i % 3 else 6, f'f{i}')
    m.effect(t='petal', c=['F9A8D4', 'E9D5FF', 'FFFFFF'], n=5, box=[-6, 2, -6, 6, 9, 6]); return m
def christmas_hat():
    m = Model('christmas_hat', 'hat', 'Christmas Hat'); g = fur(0x2E8B4A, .24); g2 = fur(0x25703B, .24); sn = fur(0xF2F7FF, .08); r = m.root; disc(r, 0, 7.2, 0, 5.0, 1.6, leather(0x7A4B2A)); y = 8.0; b = r.bone('tree', (0, y, 0), (0, 0, 0), [SW(.10)]); y = 0; K = 0
    for t, (rr, hh) in enumerate((((6.4, 1.0), (5.5, 1.0), (4.6, .9)), ((5.3, 1.0), (4.4, 1.0), (3.5, .9)), ((4.1, 1.0), (3.1, 1.0), (2.1, 1.0), (1.1, 1.1)))[t] if False else ([6.4, 5.5, 4.6], [5.3, 4.4, 3.5], [4.1, 3.1, 2.1, 1.1])[t] and (([6.4, 5.5, 4.6], [5.3, 4.4, 3.5], [4.1, 3.1, 2.1, 1.1])[t], 1.0) for t in range(3)):
        for i, q in enumerate(rr): disc(b, 0, y + .5, 0, q, 1.04, g if i % 2 == 0 else g2, n=3); y += 1.0
        for i in range(8 - t):
            a = 2 * math.pi * i / (8 - t) + t * .5; R0 = rr[0] * .98; x, z = R0 * math.sin(a), -R0 * math.cos(a); b.cbox(x, y - len(rr) + .1, z, 1.1, .9, 1.1, sn if i % 2 else g, (0, -math.degrees(a), 0)); K += 1
            b.cbox(x * .86, y - len(rr) + 1.35, z * .86, .85, .85, .85, fxmat('lights', 0xFF4D5E, 0x5CFF8A), (0, 45, 0), seed=K)
        for i in range(4): a = 2 * math.pi * i / 4 + t * .9 + .4; ball(b, rr[0] * .93 * math.sin(a), y - len(rr) + .6, -rr[0] * .93 * math.cos(a), .72, metal((0xE0304E, 0xFFC93D, 0xA855F7, 0x4DB8FF)[i], .6))
    star3(b, 0, y + 1.3, 0, 1.7, 0xFFE36B, t=.7, glow=1, px=16); m.effect(t='glow', c=['FFE9A0'], r=4.5, at=[0, 19.3, 0], a=.4); m.effect(t='snow', c=['FFFFFF'], n=7, box=[-8, 6, -8, 8, 20, 8]); return m
def pumpkin_hat():
    m = Model('pumpkin_hat', 'hat', 'Pumpkin Hat'); o = leather(0xEE7F22); o2 = leather(0xC85F14); r = m.root; b = r.bone('pump', (0, 7.4, 0), (-5, 0, 5), [SW(.06)])
    for i in range(8): a = i * math.pi / 4; b.cbox(3.0 * math.sin(a), 3.4, -3.0 * math.cos(a), 3.5, 6.6 - .5 * (i % 2), 3.6, o if i % 2 == 0 else o2, (0, -math.degrees(a), 0))
    b.cbox(0, 3.4, 0, 6, 6.2, 6, o2); face = pic(["..............", "..##......##..", ".####....####.", ".####....####.", "..............", "......##......", "..............", "#..#..#..#..##", "##############", ".####.##.####.", "..##..##..##.."], {'#': 0xFFF0A0})
    fc = fxmat('flame', 0xFF8A1E, 0xFFE36B, image(face)); b.cbox(0, 3.2, -4.93, 7.0, 5.0, .02, fc, faces='n'); b.chain((0, 6.4, 0), (0, 0, 0), [(1.7, 1.0, 1.7, (0, 0, 0)), (1.3, 1.0, 1.3, (6, 0, 14)), (1.1, .9, 1.1, (8, 0, 22))], wood(0x5E7A2E)); leaf(b, (.8, 6.6, -.4), (-70, -40, 0), 3.4, 2.4, cloth(0x4E9A3A, .12)); 
    for i in range(6): b.cbox(-1.6 - .55 * i, 6.7 + .45 * math.sin(i * 1.6), -.2 + .5 * math.cos(i * 1.6), .8, .32, .32, cloth(0x5FAE45), (0, 0, 30 * (-1) ** i))
    m.effect(t='glow', c=['FFB03D'], r=5, at=[0, 10.6, -5.2], a=.35); return m
def snowman_hat():
    m = Model('snowman_hat', 'hat', 'Snowman Hat'); s = fur(0xF3F8FF, .07); k = plain(0x241C33); r = m.root; b = r.bone('man', (0, 7.9, 0), (0, 0, 0), [SW(.07)]); ball(b, 0, 3.4, 0, 4.2, s); h = b.bone('head', (0, 6.7, 0), (0, 0, 0), [SW(.10), dict(d='look', a=10)]); ball(h, 0, 2.2, 0, 2.9, s)
    for e in (-1, 1): h.cbox(e * 1.15, 2.9, -2.85, .75, .85, .4, k); 
    for i in range(5): h.cbox((i - 2) * .62, 1.05 + .16 * abs(i - 2), -2.84, .4, .4, .4, k)
    h.chain((0, 2.1, -2.7), (-90, 0, 0), [(.95, .9, .95, (0, 0, 0)), (.65, .8, .65, (0, 0, 0)), (.35, .7, .35, (0, 0, 0))], cloth(0xF28A2E, .08)); disc(h, 0, 4.75, 0, 2.7, .45, cloth(0x2B2440)); disc(h, 0, 6.1, 0, 1.8, 2.5, cloth(0x2B2440)); disc(h, 0, 5.3, 0, 1.92, .8, cloth(0x8B35FF))
    sc = knit(0x8B35FF, 0xE9D5FF, 3); b.ring(6.5, 2.75, 10, 1.3, 1.3, sc); t = b.bone('scarf', (1.6, 6.2, -2.8), (-8, 0, -8), [SW(.6)]); t.cbox(0, -1.8, 0, 1.6, 3.8, .6, sc)
    for i in range(3): b.cbox(0, 4.9 - 1.5 * i, -4.05 - (.12 if i == 1 else 0), .7, .7, .4, k)
    w = wood(0x7A5230)
    for e in (-1, 1): p, _ = b.chain((e * 3.6, 4.2, -.3), (0, 0, e * -62), [(.5, 2.0, .5, (0, 0, 0)), (.45, 1.8, .45, (0, 0, e * 14))], w); b.chain(tuple(p - np.array([0, .3, 0])), (0, 0, e * -10), [(.36, 1.3, .36, (0, 0, 0))], w)
    m.effect(t='snow', c=['FFFFFF'], n=6, box=[-7, 6, -7, 7, 20, 7]); return m
ALL = [santa_hat, crown, purple_crown, wizard_hat, witch_hat, cat_ears, bunny_ears, demon_horns, angel_halo, devil_horns, top_hat, beanie, cowboy_hat, samurai_helmet, dragon_horns, galaxy_crown, neon_headphones, anime_ribbons, flower_crown, christmas_hat, pumpkin_hat, snowman_hat]
