"""Hats that came with version 2.2."""
from shapes import *
from hats import _band
SHEET = dict(cols=5, size=(190, 190))
S, C = math.sin, math.cos

def viking_helmet():
    m = Model('viking_helmet', 'hat', 'Viking Helmet'); s = metal(0x8D86A8, .4); d = metal(0x5B5478, .3); g = metal(0xE9B13A); r = m.root; bone = ramped(lambda t: leather(0xE9DFC8) if t < .7 else leather(0xB79B72))
    disc(r, 0, 7.8, 0, 5.2, 2.2, s); disc(r, 0, 9.5, 0, 4.7, 1.5, s); disc(r, 0, 10.7, 0, 3.7, 1.1, s); disc(r, 0, 11.4, 0, 2.2, .6, s); disc(r, 0, 7.0, 0, 5.45, .9, d); r.cbox(0, 9.6, 0, 1.1, 3.6, 9.9, d); r.cbox(0, 9.6, 0, 9.9, 3.6, 1.1, d); ball(r, 0, 12.0, 0, .8, g)
    for i in range(12): a = i * math.pi / 6; ball(r, 5.4 * S(a), 7.0, -5.4 * C(a), .34, g)
    r.cbox(0, 5.4, -5.1, 1.3, 3.2, .6, d); r.cbox(0, 7.2, -5.5, 2.6, 1.3, .5, g)
    for e in (-1, 1): q = r.bone(f'h{e}', (e * 4.9, 8.6, 0), (0, 0, e * -78)); disc(q, 0, .5, 0, 1.5, 1.2, g); q.horn((0, .8, 0), (0, 0, 0), 8.6, 2.2, .5, 8, (0, 0, e * 96), bone, power=.9)
    return m
def knight_helmet():
    m = Model('knight_helmet', 'hat', 'Knight Helmet'); s = metal(0xA8A3C4, .45); d = metal(0x6A6488, .3); g = metal(0xE9B13A); v = cloth(0x7C3AED, .14); r = m.root
    for x, z, w, dd in ((0, 4.7, 9.6, .6), (-4.7, .6, .6, 8.6), (4.7, .6, .6, 8.6)): r.cbox(x, 4.4, z, w, 6.2, dd, s)
    disc(r, 0, 8.3, 0, 5.05, 1.9, s); disc(r, 0, 9.7, 0, 4.4, 1.2, s); disc(r, 0, 10.6, 0, 3.0, .8, s); disc(r, 0, 7.3, 0, 5.25, .5, g)
    q = r.bone('visor', (0, 7.3, -1.5), (-26, 0, 0)); q.cbox(0, -.4, -3.9, 9.2, 2.6, .7, s); q.cbox(0, -1.9, -3.8, 8.6, .8, .8, d); q.cbox(0, -.5, -4.4, .9, 3.0, .8, g)
    for i in range(3):
        for e in (-1, 1): q.cbox(e * 2.4, .2 - .75 * i, -4.3, 2.6, .28, .1, plain(0x1C1430))
    for e in (-1, 1): ball(r, e * 5.0, 6.9, -1.5, .8, g)
    p = r.bone('plume', (0, 10.8, 1.0), (22, 0, 0), [SW(.25)]); cur = p; y = 0
    for i in range(6): cur = cur.bone(f'p{i}', (0, 0 if i == 0 else 1.5, 0), (0 if i == 0 else 20, 0, 0), [SW(.18 + .08 * i)]); cur.cbox(0, .8, 0, 1.0 + .5 * (i in (1, 2, 3)), 1.9, 2.2 + .5 * (i in (1, 2, 3)) - .3 * (i > 4), v if i % 2 else cloth(0x9A5BFF, .14))
    return m
def pirate_hat():
    m = Model('pirate_hat', 'hat', 'Pirate Hat'); k = cloth(0x2A2036, .12); g = metal(0xEDB73C); r = m.root; disc(r, 0, 8.4, 0, 4.9, 2.4, k); disc(r, 0, 10.0, 0, 4.2, 1.4, k)
    for ry, z in ((0, -1), (125, -1), (-125, -1)):
        q = r.bone(f'f{ry}', (0, 7.4, 0), (0, ry, 0)); b = q.bone(f'g{ry}', (0, 0, -4.8), (14, 0, 0))
        for i, (w, y) in enumerate(((12.4, .6), (11.2, 1.8), (9.2, 3.0), (6.4, 4.1))): b.cbox(0, y, .1 * i, w, 1.3, .8, k); 
        for i, (w, y) in enumerate(((6.4, 4.8),)): b.cbox(0, y, .35, w, .5, 1.0, g)
        for e in (-1, 1): b.cbox(e * 5.0, 3.0, .3, 3.6, .5, 1.0, g, (0, 0, e * -38)); b.cbox(e * 6.4, 1.3, .1, 1.0, 1.4, 1.0, g)
    sk = pic([".wwwwww.", "wwwwwwww", "wkkwwkkw", "wkkwwkkw", "wwwkkwww", ".wwwwww.", ".wkwwkw.", "b.wwww.b", ".bb..bb.", "...bb...", ".bb..bb.", "b......b"], {'w': 0xF3ECFF, 'k': 0x2A2036, 'b': 0xD8CDEE}); flat(r, 0, 10.0, -5.45, 3.6, 5.0, sk, (14, 0, 0), t=.12)
    q = r.bone('fe', (4.4, 9.6, 1.5), (30, 0, -28), [SW(.5)]); pu = fur(0xA855F7, .16)
    for i in range(5): q.cbox(.1 * i * i * .4, 1.2 + 1.5 * i, 0, 1.5 - .16 * i, 1.7, .5, pu, (0, 0, -7 * i))
    return m
def chef_hat():
    m = Model('chef_hat', 'hat', 'Chef Hat'); w = cloth(0xFBF8FF, .09); r = m.root; disc(r, 0, 8.6, 0, 4.95, 3.2, ribbed(0xF1EBFA)); disc(r, 0, 7.3, 0, 5.1, .6, cloth(0x8B35FF, .05)); q = r.bone('puff', (0, 10.0, 0), (0, 0, 4), [SW(.12)])
    for i in range(8): a = i * math.pi / 4 + .2; ball(q, 3.5 * S(a), 1.9 + .3 * (i % 2), -3.5 * C(a), 2.5, w)
    ball(q, 0, 3.4, 0, 3.7, w); return m
def graduation_cap():
    m = Model('graduation_cap', 'hat', 'Graduation Cap'); k = cloth(0x2B2142, .06); g = cloth(0xF0B93A, .1); r = m.root; disc(r, 0, 7.9, 0, 4.9, 2.2, k); q = r.bone('board', (0, 9.2, 0), (-5, 45, 0)); q.cbox(0, 0, 0, 11.4, .7, 11.4, k); q.cbox(0, -.1, 0, 11.7, .3, 11.7, cloth(0x4A3A70, .04)); ball(q, 0, .6, 0, .6, g)
    q.cbox(-2.8, .5, 0, 5.8, .26, .26, g); t = q.bone('tassel', (-5.7, .4, 0), (0, 0, 0), [SW(.9)]); t.cbox(0, -1.6, 0, .26, 3.4, .26, g); t.cbox(0, -3.4, 0, .8, .6, .8, metal(0xF0B93A)); t.cbox(0, -4.8, 0, .95, 2.4, .95, ribbed(0xF0B93A, 1)); return m
def propeller_cap():
    m = Model('propeller_cap', 'hat', 'Propeller Cap'); cs = [cloth(c, .06) for c in (0x8B35FF, 0xF9C846, 0x35C9E0, 0xF472B6)]; r = m.root
    for i in range(8):
        a = i * math.pi / 4; 
        for rr, y, h, w in ((4.55, 7.9, 1.8, 3.9), (3.9, 9.3, 1.2, 3.3), (2.6, 10.3, .9, 2.3)): r.cbox(rr * S(a) * .82, y, -rr * C(a) * .82, w, h, 2.2, cs[i % 4], (0, -math.degrees(a), 0))
    disc(r, 0, 9.0, 0, 3.4, 2.6, cs[0]); r.cbox(0, 7.25, -6.2, 7.0, .5, 3.6, cs[0], (8, 0, 0)); r.cbox(0, 7.0, -7.9, 5.4, .46, 1.2, cs[0], (8, 0, 0)); r.cbox(0, 11.6, 0, .5, 2.0, .5, metal(0xC9C2DE)); p = r.bone('prop', (0, 12.6, 0), (0, 0, 0), [SPIN('y', 1.3)]); ball(p, 0, 0, 0, .6, metal(0xF9C846))
    for e in (-1, 1): p.cbox(e * 2.4, 0, 0, 4.2, .3, 1.5, plain((0xF472B6, 0, 0x35C9E0)[e + 1]), (e * 18, 0, 0))
    return m
def baseball_cap():
    m = Model('baseball_cap', 'hat', 'Baseball Cap'); a = cloth(0x3A2370, .07); b = cloth(0x8B35FF, .06); r = m.root; disc(r, 0, 7.9, 0, 4.95, 2.4, a); disc(r, 0, 9.5, 0, 4.4, 1.3, a); disc(r, 0, 10.4, 0, 3.1, .8, a); ball(r, 0, 10.9, 0, .5, b)
    q = r.bone('brim', (0, 7.2, -4.6), (7, 0, 0)); q.cbox(0, 0, -1.6, 8.4, .5, 3.6, b); q.cbox(0, 0, -3.6, 7.0, .48, 1.0, b); q.cbox(0, 0, -4.3, 5.0, .46, .7, b); star3(r, 0, 8.7, -4.95, 1.5, 0xE9D5FF, t=.35, edge=0xB794FF); 
    for e in (-1, 1): r.cbox(e * 3.2, 9.6, -2.6, .5, .5, .5, b)
    return m
def party_hat():
    m = Model('party_hat', 'hat', 'Party Hat'); r = m.root
    def dots(w, h, face, rng):
        a = tones(rgb(0x8B35FF), (rng.random((h, w)) - .5) * .06); y, x = grid(w, h); pal = [0xFFE36B, 0x5CE0F0, 0xFF8AC8, 0xFFFFFF]
        for j in range(0, h, 4):
            for i in range((j // 4 % 2) * 2, w, 5): a[j:j + 2, i:i + 2] = rgb(pal[(i // 5 + j // 4) % 4])
        return rgba(a)
    q = r.bone('c', (0, 7.6, 0), (0, 0, -6), [SW(.08)])
    for i in range(7): disc(q, 0, .8 + 1.35 * i, 0, 4.2 - .56 * i, 1.42, dots)
    p = q.bone('pom', (0, 9.8, 0), (0, 0, 0), [SW(.5)]); f = fur(0xFFE36B, .2); ball(p, 0, .6, 0, 1.3, f); p.cbox(0, .6, 0, 1.8, 1.8, 1.8, f, (45, 0, 45))
    for i in range(12): a = i * math.pi / 6; ball(q, 4.1 * S(a), .35, -4.1 * C(a), .85, fur((0xFF8AC8, 0x5CE0F0)[i % 2], .18))
    m.effect(t='square', c=['FFE36B', '5CE0F0', 'FF8AC8'], n=6, box=[-6, 8, -6, 6, 19, 6]); return m
def jester_hat():
    m = Model('jester_hat', 'hat', 'Jester Hat'); a = cloth(0x7C3AED, .1); b = cloth(0xF3BE3C, .1); g = metal(0xFFE07A); r = m.root; disc(r, 0, 7.5, 0, 5.1, 1.4, b); disc(r, 0, 8.7, 0, 4.7, 1.4, a)
    for i in range(3):
        ry = i * 120 + 60; q = r.bone(f'a{i}', (2.0 * S(math.radians(ry)), 9.0, 2.0 * C(math.radians(ry))), (0, ry, 0)); cur = q.bone(f'b{i}', (0, 0, 0), (40, 0, 0), [SW(.2)]); mt = a if i % 2 == 0 else b
        for k, (w, rot) in enumerate(((4.4, 0), (3.7, 20), (3.0, 28), (2.3, 30), (1.6, 28))): cur = cur.bone(f'c{i}{k}', (0, 0 if k == 0 else 1.7, 0), (rot, 0, 0), [SW(.2 + .12 * k)]); cur.cbox(0, .9, 0, w, 2.1, w * .85, mt if k % 2 == 0 else (b if mt is a else a))
        ball(cur, 0, 2.6, 0, 1.0, g)
    return m
def glow_mushroom():
    m = Model('glow_mushroom', 'hat', 'Glow Mushroom'); c = leather(0x6D28D9); c2 = leather(0x8B45F0); gl = neon(0x7DF9FF, .4); r = m.root; q = r.bone('cap', (0, 7.4, 0), (-3, 0, 4), [SW(.06)]); disc(q, 0, .5, 0, 6.6, 1.5, c, n=3); disc(q, 0, 1.9, 0, 6.0, 1.5, c, n=3); disc(q, 0, 3.2, 0, 4.9, 1.3, c2, n=3); disc(q, 0, 4.2, 0, 3.4, .9, c2, n=3); disc(q, 0, 4.9, 0, 1.8, .6, c2); disc(q, 0, -.4, 0, 5.9, .4, ribbed(0xE9D5FF, 1), n=3)
    for i, (a, rr, y, s) in enumerate(((.2, 5.6, 1.9, 1.7), (1.3, 5.9, 1.2, 1.2), (2.4, 5.5, 2.2, 1.5), (3.6, 5.9, 1.4, 1.7), (4.7, 5.4, 2.0, 1.3), (5.6, 6.0, 1.0, 1.1), (.8, 3.4, 3.9, 1.5), (2.9, 3.5, 3.9, 1.3), (5.0, 3.2, 4.0, 1.4))): q.cbox(rr * S(a), y, -rr * C(a), s, s, s, gl, (20, -math.degrees(a), 10))
    for i, (x, z) in enumerate(((-4.6, 4.0), (4.9, 3.6))): t = r.bone(f'b{i}', (x, 7.0, z), (12, 0, -10 + 20 * i)); t.cbox(0, 1.0, 0, .8, 2.0, .8, cloth(0xE9D5FF)); disc(t, 0, 2.2, 0, 1.3, .9, c2); disc(t, 0, 2.8, 0, .8, .4, gl)
    m.effect(t='ember', c=['7DF9FF', 'C084FC'], n=9, box=[-7, 6, -7, 7, 13, 7]); m.effect(t='glow', c=['7DF9FF'], r=7, at=[0, 10, 0], a=.2); return m
def frog_hat():
    m = Model('frog_hat', 'hat', 'Frog Hat'); g = knit(0x6CC04A, 0x5CAB3E, 4); l = cloth(0xD8F5B8, .05); r = m.root; disc(r, 0, 7.5, 0, 5.1, 2.4, g); disc(r, 0, 9.2, 0, 4.7, 1.5, g); disc(r, 0, 10.2, 0, 3.7, .9, g)
    for e in (-1, 1): q = r.bone(f'e{e}', (e * 2.9, 10.0, -1.8), (0, e * -8, 0), [dict(d='blink', s=.2)]); ball(q, 0, .9, 0, 1.75, g); q.cbox(0, 1.0, -1.7, 1.9, 1.9, .3, plain(0xFFFFFF)); q.cbox(0, .9, -1.9, 1.0, 1.2, .2, plain(0x1E1430)); q.cbox(-.25, 1.25, -2.02, .4, .4, .1, plain(0xFFFFFF)); r.cbox(e * 3.4, 7.7, -4.9, 1.1, .7, .3, plain(0xFF9ACB))
    r.cbox(0, 7.6, -5.15, 4.4, .34, .2, plain(0x2C5A22)); 
    for e in (-1, 1): r.cbox(e * 2.4, 7.85, -5.15, .5, .5, .2, plain(0x2C5A22)); q = r.bone(f's{e}', (e * 4.9, 6.9, 0), (0, 0, 0), [SW(.7)]); q.cbox(0, -2.0, 0, .5, 4.2, .5, g); ball(q, 0, -4.6, 0, .95, l)
    return m
def unicorn_horn():
    m = Model('unicorn_horn', 'hat', 'Unicorn Horn'); r = m.root; _band(r, cloth(0xF6F0FF, .05)); q = r.bone('horn', (0, 8.6, -2.6), (-20, 0, 0)); a = metal(0xFFE9B0, .5); b = metal(0xE9C2FF, .5)
    for i in range(9): w = 2.0 * (1 - i / 9.6); q.cbox(0, .5 + .95 * i, 0, w, 1.05, w, a if i % 2 == 0 else b, (0, 24 * i, 0), glow=.35)
    for e in (-1, 1): t = r.bone(f'ear{e}', (e * 3.3, 8.3, -.6), (0, e * -14, e * -12), [dict(d='twitch', x='z', a=e * -14, s=.2 + .04 * e)]); t.cbox(0, .8, 0, 2.0, 1.8, .9, fur(0xFBF8FF, .08)); t.cbox(0, 2.2, 0, 1.3, 1.2, .8, fur(0xFBF8FF, .08)); t.cbox(0, 1.1, -.5, 1.0, 1.8, .1, plain(0xFFC2E2))
    for i, c in enumerate((0xFF9ACB, 0xC4A1FF, 0x8AD8FF, 0xFFE28A, 0xFF9ACB)): t = r.bone(f'm{i}', (.4 * (-1) ** i, 8.6 - .5 * i, 1.0 + 1.0 * i), (24 + 16 * i, 0, 8 * (-1) ** i), [SW(.35)]); t.cbox(0, .9, 0, 1.3, 2.8, 1.5, cloth(c, .08)); t.cbox(0, 2.6, 0, .8, 1.0, 1.0, cloth(c, .08))
    m.effect(t='sparkle', c=['FFE9B0', 'F5D0FE', 'BAE6FD'], n=8, box=[-4, 8, -7, 4, 18, 2]); return m
def deer_antlers():
    m = Model('deer_antlers', 'hat', 'Deer Antlers'); w = leather(0x8A6240); t = leather(0xC9A57A); f = fur(0xA97B4F, .16); r = m.root; _band(r, leather(0x5A3D26)); k = ramped(lambda q: w if q < .65 else t)
    for e in (-1, 1):
        p, mm = r.horn((e * 2.4, 8.3, 0), (6, 0, e * -34), 9.0, 1.3, .55, 8, (8, 0, e * 62), k); r.horn((e * 4.3, 11.4, -.1), (-22, 0, e * -62), 3.6, .95, .4, 4, (0, 0, e * 50), k); r.horn((e * 5.2, 14.0, 0), (6, 0, e * -48), 3.2, .85, .35, 4, (0, 0, e * 40), k); r.horn((e * 3.4, 10.0, -.4), (-58, 0, e * -20), 3.0, .85, .35, 4, (40, 0, 0), k)
        q = r.bone(f'ear{e}', (e * 4.4, 7.5, .4), (0, e * -20, e * -64), [dict(d='twitch', x='z', a=e * -16, s=.2 + .05 * e)]); q.cbox(0, 1.3, 0, 1.8, 2.8, .8, f); q.cbox(0, 3.0, 0, 1.1, 1.0, .7, f); q.cbox(0, 1.4, -.46, .9, 2.4, .1, cloth(0xF3D9C2))
        leaf(r, (e * 2.6, 8.7, -1.0), (-40, 0, e * 60), 2.0, 1.0, cloth(0x4E9A3A, .1), f'l{e}'); ball(r, e * 1.5, 8.9, -1.2, .5, metal(0xD9263F))
    return m
def ice_crown():
    m = Model('ice_crown', 'hat', 'Ice Crown'); c = shard(0x7FC8FF, 1, 0xFFFFFF); c2 = shard(0xB7E6FF, 1, 0xFFFFFF); r = m.root; b = metal(0xCFEBFF, .5)
    r.ring(8.0, 4.9, 12, 1.5, .8, b, glow=.25); H = (5.6, 3.0, 4.2, 2.6, 3.6, 2.4, 3.6, 2.6, 4.2, 3.0)
    for i in range(10): a = i * math.pi / 5; h = H[i]; q = r.bone(f's{i}', (4.9 * S(a), 8.5, -4.9 * C(a)), (0, -math.degrees(a), 0)); q.chain((0, 0, 0), (-12, 0, (i * 37) % 13 - 6), [(1.7, h * .5, 1.2, (0, 0, 0)), (1.2, h * .34, .9, (0, 0, 0)), (.55, h * .26, .5, (0, 0, 0))], c if i % 2 == 0 else c2, glow=.4); q.chain((.9, -.2, 0), (-6, 0, -18), [(.8, h * .3, .7, (0, 0, 0)), (.4, h * .2, .4, (0, 0, 0))], c2, glow=.4)
    for i in range(12): a = i * math.pi / 6 + .15; h = .9 + (i * 5 % 4) * .35; r.cbox(5.1 * S(a), 7.3 - h / 2, -5.1 * C(a), .5, h, .5, c2, (0, -math.degrees(a), 0), glow=.3)
    r.cbox(0, 8.4, -5.4, 1.7, 1.7, .6, gem(0x4DB8FF), (0, 0, 45), glow=.6); m.effect(t='snow', c=['FFFFFF', 'CFEFFF'], n=9, box=[-7, 6, -7, 7, 15, 7]); m.effect(t='glow', c=['8AD8FF'], r=6.5, at=[0, 10, 0], a=.22); return m
def flame_crown():
    m = Model('flame_crown', 'hat', 'Flame Crown'); r = m.root; b = metal(0x3A1C20, .3); g = metal(0xF0A03A); r.ring(7.9, 4.9, 12, 1.6, .9, b); r.ring(8.75, 4.95, 12, .3, 1.05, g); r.ring(7.1, 4.95, 12, .3, 1.05, g); fl = fxmat('flame', 0xFF3D14, 0xFFE05C)
    for i in range(10):
        a = i * math.pi / 5; h = 4.6 if i % 5 == 0 else 3.2 if i % 2 else 3.8; q = r.bone(f'f{i}', (4.8 * S(a), 8.8, -4.8 * C(a)), (0, -math.degrees(a), 0), [SIN('z', 7, .9, .17 * i), SW(.3)]); u = q.bone(f'g{i}', (0, h * .5, 0), (0, 0, 0), [SIN('z', 12, 1.1, .17 * i + .1)]); q.cbox(0, h * .22, 0, 2.4, h * .5, 1.1, fl); u.cbox(0, h * .14, 0, 1.7, h * .36, .95, fl); u.cbox(0, h * .40, 0, .8, h * .30, .6, fl)
    r.cbox(0, 7.95, -5.4, 1.6, 1.6, .5, gem(0xFF5A1E), (0, 0, 45), glow=.8); m.effect(t='ember', c=['FFD34D', 'FF6A1E'], n=12, box=[-6, 9, -6, 6, 15, 6]); m.effect(t='glow', c=['FF7A2E'], r=7.5, at=[0, 10.5, 0], a=.34); return m
def planet_hat():
    m = Model('planet_hat', 'hat', 'Tiny Planet'); f = m.root.bone('float', (0, 13.0, 0), (0, 0, 0), [dict(d='bob', a=.6, s=.2)]); t = f.bone('tilt', (0, 0, 0), (0, 0, 22)); p = t.bone('spin', (0, 0, 0), (0, 0, 0), [SPIN('y', .07)])
    def gas(w, h, face, rng): y, x = grid(w, h); n = noise(w, h, rng, 3); k = np.sin(y * 1.1 + n * 2.4); col = mix(rgb(0x6D34CF), rgb(0xF0ABFC), np.clip(.5 + .5 * k, 0, 1)[..., None]); return rgba(np.clip(col * (1 + (rng.random((h, w, 1)) - .5) * .08), 0, 1))
    ball(p, 0, 0, 0, 3.4, gas); g = metal(0xFFE0A3, .4); g2 = metal(0xC9A6FF, .4); t.ring(0, 5.4, 18, .24, 1.1, g, glow=.35); t.ring(0, 6.6, 18, .2, .7, g2, glow=.35); o = f.bone('moon', (0, 0, 0), (0, 0, -14), [SPIN('y', -.16)]); ball(o, 8.4, 0, 0, .95, leather(0xD9D2EA)); ball(o, -7.8, .8, 0, .5, gem(0x8AD8FF), glow=1)
    m.effect(t='sparkle', c=['FFFFFF', 'E9D5FF'], n=9, box=[-9, 9, -9, 9, 18, 9]); m.effect(t='glow', c=['A855F7'], r=8, at=[0, 13, 0], a=.28); return m
def ufo_hat():
    m = Model('ufo_hat', 'hat', 'Little UFO'); s = metal(0xA39CC4, .5); d = metal(0x5B4E8A, .3); f = m.root.bone('float', (0, 13.4, 0), (0, 0, 0), [dict(d='bob', a=.7, s=.28), SIN('z', 5, .2), SIN('x', 4, .27)]); disc(f, 0, 0, 0, 5.6, .8, s, n=3); disc(f, 0, .7, 0, 4.4, .8, s, n=3); disc(f, 0, -.7, 0, 4.0, .8, d, n=3); disc(f, 0, -1.3, 0, 2.2, .5, neon(0x7CFFB0)); l = f.bone('l', (0, 0, 0), (0, 0, 0), [SPIN('y', .2)])
    for i in range(10): a = i * math.pi / 5; l.cbox(5.3 * S(a), -.1, -5.3 * C(a), .8, .8, .8, fxmat('lights', 0xFF4D5E, 0x5CFF8A), (0, -math.degrees(a), 0), seed=i)
    gl = np.zeros((14, 14, 4)); gl[..., :3] = rgb(0x9FF5D8); gl[..., 3] = .34; gl[2:4, 2:7, :3] = 1; gl[2:4, 2:7, 3] = .7; f.cbox(0, 2.6, 0, 4.4, 3.0, 4.4, image(gl)); f.cbox(0, 4.3, 0, 3.2, .5, 3.2, image(gl)); a = f.bone('alien', (0, 1.1, 0), (0, 0, 0), [dict(d='look', a=30)]); a.cbox(0, 1.3, 0, 2.0, 1.8, 1.7, plain(0x7BE07A)); a.cbox(0, .3, 0, 1.0, .7, .9, plain(0x5DBE62))
    for e in (-1, 1): a.cbox(e * .5, 1.35, -.88, .62, .8, .06, plain(0x140C22), (0, 0, e * -14))
    beam = np.zeros((20, 10, 4)); beam[..., :3] = rgb(0x9CFFC9); beam[..., 3] = np.linspace(.42, .04, 20)[:, None]
    for i in range(8): a = i * math.pi / 4; m.root.cbox(2.5 * S(a), 9.9, -2.5 * C(a), 2.3, 3.8, 0, image(beam), (-9, -math.degrees(a), 0), faces='ns', glow=1)
    m.effect(t='glow', c=['7CFFB0'], r=6, at=[0, 11, 0], a=.26); m.effect(t='sparkle', c=['B9FFD6'], n=6, box=[-3, 8, -3, 3, 12, 3]); return m
def straw_hat():
    m = Model('straw_hat', 'hat', 'Straw Hat')
    def weave(w, h, face, rng): y, x = grid(w, h); k = .12 * ((x // 2 + y // 2) % 2) - .06 + (rng.random((h, w)) - .5) * .16; return rgba(tones(rgb(0xE5C36A), k))
    r = m.root; disc(r, 0, 7.4, 0, 8.4, .6, weave, n=3); disc(r, 0, 9.0, 0, 4.8, 2.8, weave, n=3); disc(r, 0, 10.6, 0, 4.2, .9, weave, n=3); disc(r, 0, 8.3, 0, 4.95, 1.2, cloth(0x8B35FF, .08), n=3)
    for i in range(20): a = i * math.pi / 10; r.cbox(8.2 * S(a), 7.35 - .1 * (i % 3), -8.2 * C(a), 1.0, .16, 1.6, weave, (0, -math.degrees(a) + (i * 31) % 30 - 15, 0))
    flower(r, (3.0, 8.6, -4.6), (-10, -30, 10), 1.8, cloth(0xFBF8FF, .05), cloth(0xFFC93D, .05), 7, 'f1'); flower(r, (4.4, 8.3, -3.2), (-10, -56, 40), 1.3, cloth(0xF9A8D4, .06), cloth(0xDB2777, .05), 5, 'f2'); leaf(r, (1.6, 8.0, -4.9), (-10, 0, 80), 2.2, 1.0, cloth(0x5FAE45), 'l1'); return m
def fox_ears():
    m = Model('fox_ears', 'hat', 'Fox Ears'); f = fur(0xE8772E, .16); w = fur(0xFFF3E4, .08); d = fur(0x3A2230, .12); r = m.root; _band(r, plain(0x4A2616))
    for e in (-1, 1):
        q = r.bone(f'e{e}', (e * 2.9, 7.7, .1), (-4, e * -12, e * -12), [dict(d='twitch', x='z', a=e * -18, s=.2 + .05 * e), SW(.12)]); y = 0
        for i, (ww, h) in enumerate(((3.9, 1.3), (3.4, 1.2), (2.8, 1.2), (2.1, 1.1), (1.4, 1.0), (.8, .8))): q.cbox(e * .14 * i, y + h / 2, 0, ww, h + .06, 1.6 - .12 * i, d if i > 3 else f); y += h
        for i, (ww, yy) in enumerate(((2.5, .8), (2.0, 1.8), (1.4, 2.8))): q.cbox(e * .14 * i, yy, -.78 + .05 * i, ww, 1.1, .3, w)
        for k in range(3): q.cbox(e * (.9 - .6 * k), .7, -.95, .4, 1.5, .3, w, (0, 0, 14 * (k - 1)))
    return m
def sprout():
    m = Model('sprout', 'hat', 'Happy Sprout'); g = cloth(0x5DBB46, .08); g2 = cloth(0x7ED45F, .08); r = m.root; disc(r, 0, 8.1, 0, 2.5, .8, leather(0x7A4E2C)); disc(r, 0, 8.5, 0, 1.7, .5, leather(0x5F3B20)); s = r.bone('stem', (0, 8.6, 0), (0, 0, 0), [SW(.3), SIN('z', 6, .3)]); p, _ = s.chain((0, 0, 0), (0, 0, -4), [(.75, 1.4, .75, (0, 0, 0)), (.65, 1.4, .65, (0, 0, 6)), (.6, 1.2, .6, (0, 0, 6))], g)
    for e in (-1, 1): q = s.bone(f'l{e}', tuple(p), (0, e * 12, e * -52), [SW(.6), SIN('z', e * 8, .45, .1)]); q.cbox(0, .8, 0, 1.1, 1.8, .4, g2); q.cbox(0, 2.4, 0, 2.5, 2.4, .42, g2); q.cbox(0, 3.9, 0, 1.6, 1.0, .4, g2); q.cbox(0, 4.6, 0, .7, .6, .38, g2); q.cbox(0, 2.3, -.24, .26, 3.8, .1, g)
    m.effect(t='leaf', c=['7ED45F', 'BEF264'], n=3, box=[-3, 9, -3, 3, 14, 3]); return m
ALL = [viking_helmet, knight_helmet, pirate_hat, chef_hat, graduation_cap, propeller_cap, baseball_cap, party_hat, jester_hat, glow_mushroom, frog_hat, unicorn_horn, deer_antlers, ice_crown, flame_crown, planet_hat, ufo_hat, straw_hat, fox_ears, sprout]
