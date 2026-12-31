"""Head accessories, masks and bandanas."""
from shapes import *
SHEET = dict(cols=7, size=(166, 166), views=[(30, -10)])
F = -4.62   # just in front of the second skin layer

def _temples(r, y, mat, w=.42, z0=F + .2, l=6.0, x=4.75): 
    for e in (-1, 1): r.box(e * x - w / 2, y - .25, z0, w, .5, l, mat); r.cbox(e * x, y - .7, z0 + l - .1, w, 1.2, .5, mat)
def _lens(r, cx, cy, w, h, c, a, frame, t=.42, fz=.5, z=F - .25, shine=True):
    """Glass in a frame."""
    k = max(2, round(w * 3)); q = max(2, round(h * 3)); arr = np.zeros((q, k, 4)); y, x = np.mgrid[0:q, 0:k]; arr[..., :3] = tones(rgb(c), .18 - .36 * y / q); arr[..., 3] = a
    if shine: m = np.abs((x - y * .8) - k * .30) < 1.0; arr[m, :3] = 1; arr[m, 3] = min(1, a + .35)
    r.cbox(cx, cy, z, w, h, .06, image(arr), faces='ns')
    if frame is not None:
        for s in (-1, 1): r.cbox(cx + s * (w / 2 + t / 2), cy, z, t, h + 2 * t, fz, frame); r.cbox(cx, cy + s * (h / 2 + t / 2), z, w, t, fz, frame)
def round_glasses():
    m = Model('round_glasses', 'head', 'Round Glasses', density=3); g = metal(0xE9B13A); r = m.root
    for e in (-1, 1):
        q = r.bone(f'g{e}', (e * 2.05, 3.7, F - .25), (90, 0, 0)); q.ring(0, 1.55, 14, .42, .34, g); _lens(r, e * 2.05, 3.7, 2.2, 2.2, 0xDDF0FF, .34, None); r.cbox(e * 3.95, 4.1, F - .2, .9, .4, .4, g)
    r.cbox(0, 4.0, F - .3, 1.1, .4, .4, g); _temples(r, 4.1, g); return m
def sunglasses():
    m = Model('sunglasses', 'head', 'Sunglasses', density=3); k = metal(0x231B33, .5); r = m.root
    for e in (-1, 1): _lens(r, e * 2.15, 3.75, 3.1, 1.7, 0x2B1648, .94, k, .34); r.cbox(e * 2.15, 2.72, F - .25, 2.0, .34, .5, k)
    r.cbox(0, 4.5, F - .3, 8.6, .55, .55, k); r.cbox(0, 3.9, F - .3, .8, .4, .5, k); _temples(r, 4.45, k, .5)
    for e in (-1, 1): r.cbox(e * 4.98, 4.5, F + 1.1, .1, .5, .9, neon(0xB26CFF)); 
    return m
def heart_glasses():
    m = Model('heart_glasses', 'head', 'Heart Glasses', density=3); r = m.root; h = pic([".fff.fff.", "fggfffggf", "fgwgfgggf", "fgwggggpf", "fgggggppf", ".fggggpf.", "..fggpf..", "...fpf...", "....f...."], {'f': 0xFF4FA0, 'g': 0xFF9CCB, 'w': 0xFFFFFF, 'p': 0xF472B6}); h[(np.abs(h[..., :3] - rgb(0xFF9CCB)).sum(-1) < .01), 3] = .80; h[(np.abs(h[..., :3] - rgb(0xF472B6)).sum(-1) < .01), 3] = .80; f = plain(0xFF4FA0, .04)
    for e in (-1, 1): r.cbox(e * 2.15, 3.7, F - .15, 3.7, 3.5, .34, {'n': image(h), 's': image(h[:, ::-1])}); 
    r.cbox(0, 4.3, F - .15, .9, .45, .4, f); _temples(r, 4.4, f); m.effect(t='heart', c=['FF7DB8', 'FFC2DF'], n=3, box=[-4, 4, -6, 4, 10, -4]); return m
def star_glasses():
    m = Model('star_glasses', 'head', 'Star Glasses', density=3); r = m.root; f = plain(0xF3BE3C, .05); a = poly_img(15, 15, star_pts(5, .55), 0xFFE27A, 0xE9A62B); b = poly_img(15, 15, [(x * .62, y * .62) for x, y in star_pts(5, .6)], 0x8B35FF); m1 = b[..., 3] > .5; a[m1, :3] = b[m1, :3]; a[m1, 3] = .86
    for e in (-1, 1): r.cbox(e * 2.2, 3.8, F - .2, 4.2, 4.2, .30, {'n': image(a), 's': image(a[:, ::-1])}, (0, 0, e * 8))
    r.cbox(0, 3.9, F - .2, 1.0, .45, .42, f); _temples(r, 4.2, f); m.effect(t='sparkle', c=['FFE27A', 'FFFFFF'], n=4, box=[-5, 2, -6, 5, 7, -4]); return m
def monocle():
    m = Model('monocle', 'head', 'Monocle', density=3); g = metal(0xE9B13A); r = m.root; q = r.bone('ring', (2.05, 3.7, F - .25), (90, 0, 0)); q.ring(0, 1.65, 14, .46, .4, g); _lens(r, 2.05, 3.7, 2.4, 2.4, 0xE9F5FF, .36, None); c = r.bone('chain', (3.7, 3.3, F - .2), (0, 0, 5), [SW(.7)])
    for i in range(9): c.cbox(0, -.35 - .62 * i, 0, .3 if i % 2 else .16, .52, .16 if i % 2 else .3, g)
    c.cbox(0, -6.0, 0, .6, .6, .6, gem(0xA855F7), (45, 0, 45), glow=.6); return m
def headset():
    from hats import _cup, headband
    m = Model('headset', 'head', 'Headset with Mic'); d = metal(0x2D2342, .2); neo = fxmat('neon', 0x8B35FF, 0xD946EF); r = m.root; headband(r, .1, 1.6, d, .4, .8, 5.0)
    for e in (-1, 1): _cup(r, e, neo, d)
    a = r.bone('mic', (5.8, 2.4, -1.2), (0, 0, 0), [SIN('x', 1.2, .3)]); p, _ = a.chain((0, 0, 0), (-104, 0, 0), [(.45, 1.9, .45, (0, 0, 0)), (.45, 1.9, .45, (-4, 0, 16)), (.45, 1.7, .45, (0, 0, 28)), (.45, 1.5, .45, (0, 0, 26))], metal(0x8E80B8)); a.cbox(p[0] - .4, p[1], p[2], 1.4, 1.0, 1.0, fur(0x1C1426)); a.cbox(p[0] + .45, p[1], p[2], .3, .8, .8, neon(0x7DF0C8)); m.effect(t='glow', c=['B26CFF'], r=3.2, at=[6.6, 3.6, .1], a=.28, both=1); return m
def hair_bow():
    m = Model('hair_bow', 'head', 'Hair Bow'); bow(m.root, (0, 9.0, .4), (-10, 0, 0), 1.25, cloth(0xB26CFF, .10), cloth(0x7C3AED, .06), True); m.effect(t='sparkle', c=['F5D0FE'], n=3, box=[-5, 8, -2, 5, 12, 2]); return m
def hair_flower():
    m = Model('hair_flower', 'head', 'Hair Flower'); r = m.root; g = cloth(0x5FAE45, .1); q = r.bone('set', (4.3, 6.2, -2.4), (0, -58, 0)); flower(q, (0, 0, -.4), (0, 0, 0), 2.5, cloth(0xD8B4FE, .10), cloth(0xFFE28A, .05), 5, 'big'); flower(q, (-2.0, 1.7, -.2), (0, 0, 30), 1.3, cloth(0xFBCFE8, .08), cloth(0xF472B6, .05), 5, 'small'); leaf(q, (1.2, -1.2, .1), (0, 0, -120), 2.6, 1.2, g, 'l1'); leaf(q, (-1.4, -1.4, .1), (0, 0, 140), 2.3, 1.1, g, 'l2'); t = q.bone('pearls', (.2, -2.2, 0), (0, 0, 0), [SW(.7)])
    for i in range(4): t.cbox(0, -.6 - .95 * i, 0, .55, .55, .55, gem((0xE9D5FF, 0xC084FC)[i % 2]), glow=.4)
    m.effect(t='petal', c=['E9D5FF', 'FBCFE8'], n=2, box=[2, 0, -6, 7, 6, 0]); return m
def goggles():
    m = Model('goggles', 'head', 'Explorer Goggles', density=3); l = leather(0x6E4324, 0xD9A06A); b = metal(0xC98A2B, .45); r = m.root; y = 6.6
    for z in (-4.78, 4.78): r.cbox(0, y, z, 10.1, 1.5, .5, l)
    for x in (-4.78, 4.78): r.cbox(x, y, 0, .5, 1.5, 9.1, l)
    for e in (-1, 1): q = r.bone(f'g{e}', (e * 2.15, y, -5.2), (90, 0, 0)); disc(q, 0, -.05, 0, 1.75, .9, plain(0x2A1B33), n=3); q.ring(-.5, 1.62, 12, .7, .5, b); disc(q, 0, -.42, 0, 1.3, .3, fxmat('energy', 0x7C3AED, 0x67E8F9), n=3); r.cbox(e * 4.1, y, -5.05, .6, 1.0, .5, b)
    r.cbox(0, y, -5.4, .9, .6, .6, b); return m

# ---------------------------------------------------------------- masks
def fox_mask():
    m = Model('fox_mask', 'mask', 'Fox Mask', density=3); w = plain(0xFBF7FF, .03); p = cloth(0x8B35FF, .05); r = m.root; face = pic(["wwwppwwwwwwwwwwwwppwww", "wwwwppwwwwwwwwwwppwwww", "wwwwwwwwwwppwwwwwwwwww", "wwwwwwwwwwppwwwwwwwwww", "wppwwwwwwwppwwwwwwwppw", "wwppppwwwwwwwwwwppppww", "wwkkkkpwwwwwwwwpkkkkww", "wwwkkkkpwwwwwwpkkkkwww", "wwwwwwkpwwwwwwpkwwwwww", "wwwwwwwwwwwwwwwwwwwwww", "pwwwwwwwwwwwwwwwwwwwwp", "ppwwwwwwwwwwwwwwwwwwpp", "wwwwwwwwwwwwwwwwwwwwww", "pppwwwwwwwwwwwwwwwwppp"], {'w': 0xFBF7FF, 'p': 0x8B35FF, 'k': 0x1C1230}); r.cbox(0, 4.4, F - .35, 8.6, 5.6, .7, {'n': image(face), '*': w}); r.cbox(0, 1.35, F - .35, 6.6, .9, .7, w); r.cbox(0, .75, F - .35, 4.4, .6, .7, w); r.cbox(0, 2.5, F - 1.2, 3.0, 2.2, 1.3, w); r.cbox(0, 2.2, F - 2.2, 2.0, 1.5, 1.2, w); r.cbox(0, 2.75, F - 2.85, .9, .6, .4, plain(0x1C1230)); r.cbox(0, 1.75, F - 2.85, .16, 1.0, .1, plain(0x1C1230))
    for e in (-1, 1): q = r.bone(f'ear{e}', (e * 2.9, 7.0, F - .2), (0, 0, e * -10)); q.cbox(0, .8, 0, 2.4, 1.8, .6, w); q.cbox(e * .15, 2.0, 0, 1.6, 1.0, .56, w); q.cbox(e * .25, 2.8, 0, .8, .8, .52, w); q.cbox(0, 1.0, -.32, 1.3, 1.8, .1, p); t = r.bone(f'cord{e}', (e * 4.5, 3.6, F + .1), (0, 0, 0), [SW(.7)]); t.cbox(0, -1.7, 0, .3, 3.4, .3, cloth(0xD946EF)); t.cbox(0, -3.8, 0, .8, 1.1, .8, fur(0xE879F9)); ball(t, 0, -3.0, 0, .45, metal(0xF3BE3C))
    r.box(-4.95, 3.3, F, .4, .7, 9.4, cloth(0xD946EF)); r.box(4.55, 3.3, F, .4, .7, 9.4, cloth(0xD946EF)); return m
def oni_mask():
    m = Model('oni_mask', 'mask', 'Oni Mask', density=3); c = leather(0xB5202F); d = leather(0x7E1322); g = metal(0xE9B13A); i = plain(0xFFF4DC, .04); k = plain(0x160E1E); r = m.root; r.cbox(0, 3.2, F - .4, 8.6, 5.4, .8, c); r.cbox(0, 6.3, F - .4, 7.4, 1.2, .75, c); r.cbox(0, 3.3, F - 1.05, 1.9, 1.7, 1.1, c); r.cbox(0, 2.75, F - 1.3, 2.4, .7, .8, d); r.cbox(0, .75, F - .45, 7.0, 1.0, .9, d)
    for e in (-1, 1):
        r.cbox(e * 2.2, 5.15, F - .95, 3.2, .95, .7, d, (0, 0, e * 20)); r.cbox(e * 2.15, 4.2, F - .82, 2.0, .85, .14, k, (0, 0, e * 14)); r.cbox(e * 1.95, 4.2, F - .92, .55, .55, .14, neon(0xFFC93D)); r.cbox(e * 3.1, 2.7, F - .9, 1.6, 1.5, .5, c, (0, 0, e * -14)); r.horn((e * 2.4, 6.6, F - .4), (-16, 0, e * -14), 4.6, 1.5, .4, 6, (-26, 0, e * 26), g); r.horn((e * 2.3, 1.2, F - 1.0), (-8, 0, e * 6), 2.2, .75, .25, 4, (0, 0, e * -20), i); r.cbox(e * .7, 1.35, F - .95, .7, .7, .3, i)
    r.cbox(0, 1.6, F - .82, 5.2, 1.3, .1, k); r.cbox(0, 6.4, F - .9, 1.0, 1.0, .3, gem(0xA855F7), (0, 0, 45), glow=.7); m.effect(t='smoke', c=['5B1140', '2A0F33'], n=5, box=[-4, 0, -7, 4, 3, -5]); return m
def skull_mask():
    m = Model('skull_mask', 'mask', 'Skull Mask', density=3); b = leather(0xEDE6DA); d = plain(0x120B1C); r = m.root; r.cbox(0, 5.2, F - .4, 8.6, 4.6, .8, b); r.cbox(0, 7.9, F - .3, 7.0, .9, .7, b); r.cbox(0, 2.3, F - .35, 7.0, 1.6, .75, b); r.cbox(0, .9, F - .3, 5.6, 1.5, .7, b)
    for e in (-1, 1): r.cbox(e * 2.0, 4.6, F - .82, 2.3, 2.1, .1, d); r.cbox(e * 2.0, 4.6, F - .9, .75, .75, .1, neon(0xB44DFF)); r.cbox(e * 2.1, 6.0, F - .95, 2.7, .6, .5, b, (0, 0, e * 10)); r.cbox(e * 3.4, 3.0, F - .75, 1.5, .9, .5, b, (0, 0, e * -18)); r.cbox(e * .3, 3.05, F - .78, .42, 1.0, .1, d, (0, 0, e * 14))
    for i in range(6): r.cbox(-2.0 + .8 * i, 1.55, F - .74, .62, .85, .3, plain(0xFFF9EC, .04)); r.cbox(-2.0 + .8 * i, .62, F - .70, .62, .7, .26, plain(0xF3EADB, .04))
    crack = pic(["#....", ".#...", ".##..", "...#.", "..#..", "...##"], {'#': 0x4A3F52}); r.cbox(2.0, 7.0, F - .84, 1.6, 1.9, .02, image(crack), faces='n'); m.effect(t='ember', c=['B44DFF', 'E9D5FF'], n=5, box=[-3, 4, -6, 3, 9, -5]); return m
def plague_mask():
    m = Model('plague_mask', 'mask', 'Plague Doctor'); l = leather(0x3B2F4A, 0x8D7BA8); d = leather(0x2A2138); g = metal(0xD9A038); r = m.root; r.cbox(0, 3.9, F - .3, 8.8, 7.4, .8, l); q = r.bone('beak', (0, 3.6, F - .5), (-90, 0, 0)); q.chain((0, 0, 0), (8, 0, 0), [(3.8, 2.0, 3.4, (0, 0, 0)), (3.0, 2.0, 2.8, (-9, 0, 0)), (2.3, 2.0, 2.2, (-10, 0, 0)), (1.6, 1.8, 1.6, (-11, 0, 0)), (.9, 1.5, 1.0, (-12, 0, 0))], l)
    for e in (-1, 1):
        u = r.bone(f'eye{e}', (e * 2.4, 5.1, F - .7), (90, 0, 0)); disc(u, 0, -.1, 0, 1.3, .7, g); disc(u, 0, -.42, 0, .92, .3, neon(0x9BFFB8, .35)); r.cbox(e * 4.75, 4.4, 0, .5, 1.2, 9.2, d)
        for i in range(3): r.cbox(e * 1.95, 3.9 - .2 * i, F - 1.6 - 1.7 * i, .3, .5, .5, g)
    r.cbox(0, 4.4, 4.75, 10, 1.2, .5, d); r.cbox(0, 7.8, F - .3, 8.4, .7, .7, d); m.effect(t='smoke', c=['86EFAC', '4ADE80'], n=5, box=[-1, 0, -14, 1, 2, -9]); return m
def gas_mask():
    m = Model('gas_mask', 'mask', 'Gas Mask', density=3); k = leather(0x2E2A3A); s = metal(0x8A83A3, .4); r = m.root; r.cbox(0, 3.4, F - .4, 8.0, 5.8, 1.0, k); r.cbox(0, 1.0, F - .5, 5.4, 1.6, 1.4, k); q = r.bone('filter', (0, 1.6, F - 1.0), (-62, 0, 0)); disc(q, 0, 1.0, 0, 1.6, 1.9, s); disc(q, 0, 1.9, 0, 1.75, .5, plain(0x46405C)); disc(q, 0, 2.2, 0, 1.2, .3, fxmat('energy', 0x7C3AED, 0xE879F9))
    for e in (-1, 1): u = r.bone(f'eye{e}', (e * 2.0, 4.6, F - .9), (90, 0, 0)); disc(u, 0, -.05, 0, 1.6, .7, s); disc(u, 0, -.40, 0, 1.18, .3, neon(0xB26CFF, .45)); v = r.bone(f'side{e}', (e * 3.7, 1.9, F - .4), (-40, 0, e * -62)); disc(v, 0, .9, 0, 1.15, 1.6, s); disc(v, 0, 1.7, 0, 1.25, .4, plain(0x46405C)); r.box(e * 4.75 - .25, 4.6, F, .5, .9, 9.4, k); r.box(e * 4.75 - .25, 1.8, F, .5, .8, 9.4, k)
    m.effect(t='steam', c=['D8CCF5'], n=4, box=[-2, -1, -9, 2, 2, -7]); return m
def cyber_visor():
    m = Model('cyber_visor', 'mask', 'Cyber Visor', density=3); d = metal(0x2A2142, .3); s = metal(0x8E80B8, .4); r = m.root; scr = fxmat('visor', 0xD946EF, 0x35E0FF); r.cbox(0, 4.1, F - .5, 9.4, 3.2, .8, d); r.cbox(0, 4.1, F - .95, 8.4, 2.1, .2, scr); r.cbox(0, 5.55, F - .9, 8.8, .28, .3, neon(0xD946EF)); r.cbox(0, 2.65, F - .9, 8.8, .28, .3, neon(0x35E0FF))
    for e in (-1, 1): r.cbox(e * 4.9, 4.1, -1.4, .6, 2.6, 6.4, d); r.cbox(e * 5.2, 4.1, -1.8, .2, .4, 4.4, neon(0xD946EF if e < 0 else 0x35E0FF)); q = r.bone(f'pod{e}', (e * 5.1, 4.1, 1.4), (0, 0, 90)); disc(q, 0, 0, 0, 1.5, 1.0, s); disc(q, 0, e * -.5, 0, .9, .3, neon(0xF0ABFC)); r.cbox(e * 5.0, 7.0, 1.4, .3, 4.0, .4, s); r.cbox(e * 5.0, 9.2, 1.4, .4, .5, .5, neon(0xD946EF if e < 0 else 0x35E0FF))
    m.effect(t='glow', c=['D946EF'], r=5.5, at=[0, 4, -6.2], a=.30); return m
def masquerade_mask():
    m = Model('masquerade_mask', 'mask', 'Masquerade Mask', density=3); p = cloth(0x6D28D9, .06); g = metal(0xF0B93A); r = m.root; half = pic(["gg..........gg", "gpgg......ggpp", "gpppggggggpppp", "gppppppppppppp", ".gppkkkkkppppp", ".gpkkkkkkkpppp", ".gppkkkkkkkppg", "..gppkkkkkppgg", "..gppppppppgg.", "...ggpppppgg..", ".....ggggg...."], {'g': 0xF0B93A, 'p': 0x7C3AED, 'k': 0x140C22}); art = np.concatenate([half, half[:, ::-1]], 1); q = r.bone('m', (0, 4.6, F - .3)); q.cbox(0, 0, 0, 9.33, 3.67, .5, {'n': image(art), 's': image(art), '*': None}); q.cbox(0, 0, -.12, 9.33, 3.67, .1, {'n': image(art), '*': None}); r.cbox(0, 5.2, F - .7, 1.2, 1.2, .5, gem(0xD946EF), (0, 0, 45), glow=.7); f = lambda c: cloth(c, .16)
    for i, (x, h, a, c) in enumerate(((3.2, 5.4, -24, 0x9333EA), (3.8, 4.6, -44, 0xD946EF), (2.6, 4.4, -8, 0xC084FC))): q = r.bone(f'f{i}', (x, 6.2, F + .1), (-8, 0, a), [SW(.5)]); q.cbox(0, h * .25, 0, .9, h * .5, .24, f(c)); q.cbox(0, h * .6, 0, 1.4, h * .5, .22, f(c)); q.cbox(0, h * .92, 0, .8, h * .22, .2, f(c)); q.cbox(0, h * .72, -.14, .7, .7, .1, g)
    for e in (-1, 1): r.box(e * 4.7 - .15, 4.2, F, .3, .5, 9.3, p)
    m.effect(t='sparkle', c=['FFE28A', 'F5D0FE'], n=5, box=[-5, 2, -6, 5, 10, -4]); return m
def ninja_mask():
    m = Model('ninja_mask', 'mask', 'Ninja Mask'); c = cloth(0x2B2340, .14); c2 = cloth(0x3B3058, .14); r = m.root; r.cbox(0, 1.6, 0, 9.5, 3.4, 9.5, {'n': c, 's': c, 'e': c, 'w': c, 'd': c, 'u': None}); r.cbox(0, 3.0, 0, 9.7, .7, 9.7, {'n': c2, 's': c2, 'e': c2, 'w': c2, 'u': None, 'd': None}); r.cbox(0, 7.4, 0, 9.5, 2.4, 9.5, {'*': c, 'd': None}); r.cbox(0, 6.3, 0, 9.7, .7, 9.7, {'n': c2, 's': c2, 'e': c2, 'w': c2, 'u': None, 'd': None}); r.cbox(0, 4.6, .9, 9.5, 3.2, 7.7, {'e': c, 'w': c, 's': c, '*': None}); r.cbox(0, 1.8, -4.95, 2.0, 2.2, .5, c2)
    for e in (-1, 1): t = r.bone(f't{e}', (e * .8, 4.9, 4.9), (-24, 0, e * -14), [SW(.8)]); t.cbox(0, -1.8, 0, 1.5, 3.8, .3, c2); u = t.bone(f'u{e}', (0, -3.6, 0), (0, 0, 0), [SW(1.0)]); u.cbox(0, -1.6, 0, 1.4, 3.4, .28, c)
    r.cbox(0, 4.9, 4.9, 1.7, 1.6, .8, c2); return m

# ---------------------------------------------------------------- bandanas
def _tile(rows, pal): return pic(rows, pal)
def _print(base, art, step=9, off=4, fold=.10):
    b = cloth(base, fold, .03)
    def f(w, h, face, rng):
        a = b(w, h, face, rng); ah, aw = art.shape[:2]
        for j, oy in enumerate(range(1, h, step)):
            for ox in range(-aw + (off if j % 2 else 0), w, step):
                for y in range(ah):
                    for x in range(aw):
                        if art[y, x, 3] > .5 and 0 <= oy + y < h and 0 <= ox + x < w: a[oy + y, ox + x, :3] = art[y, x, :3]
        return a
    return f
def face_bandana(id, name, mat, back=None, fx=None):
    """Cloth over nose and mouth with a pointed front and a knot in the back."""
    m = Model(id, 'bandana', name, density=3); r = m.root; b = back or mat; g = lambda *k: {q: mat for q in k} | {'*': None}
    r.cbox(0, 2.1, 0, 9.4, 3.4, 9.4, g('n', 'e', 'w', 's')); r.cbox(0, 3.55, -.02, 9.7, .6, 9.66, {'n': b, 'e': b, 'w': b, 's': b, 'u': b, 'd': b}); r.cbox(0, 2.6, -4.95, 2.2, 1.7, .7, {'*': mat}); t = r.bone('front', (0, .75, -4.78), (5, 0, 0), [SW(.45)]); c = cut(mat); t.cbox(0, -2.0, 0, 9.0, 4.6, 0, c, faces='n'); t.cbox(0, -2.0, .16, 9.0, 4.6, 0, c, faces='s')
    k = r.bone('knot', (0, 3.0, 4.9)); k.cbox(0, 0, .1, 1.6, 1.4, .9, b)
    for e in (-1, 1): q = k.bone(f'k{e}', (e * .5, -.4, .2), (-20, 0, e * -20), [SW(.8)]); q.cbox(0, -1.3, 0, 1.4, 2.8, .3, mat); u = q.bone(f'j{e}', (0, -2.6, 0), (0, 0, 0), [SW(1.0)]); u.cbox(0, -.8, 0, 1.2, 1.7, .28, mat); u.cbox(0, -1.8, 0, .7, .7, .26, mat)
    for e in (fx or []): m.effect(**e)
    return m
def head_bandana(id, name, mat, plate=None, fx=None, tails=3.4):
    """Band around the forehead with long tails."""
    m = Model(id, 'bandana', name); r = m.root; r.cbox(0, 6.4, 0, 9.5, 2.0, 9.5, {'n': mat, 's': mat, 'e': mat, 'w': mat, '*': mat}); k = r.bone('knot', (0, 6.3, 4.9)); k.cbox(0, 0, .1, 1.7, 1.7, 1.0, mat)
    if plate: plate(r)
    for e in (-1, 1):
        q = k.bone(f'k{e}', (e * .5, -.3, .3), (-34, 0, e * -13), [SW(.7)]); p = (0, 0, 0)
        for i in range(3): q.cbox(0, -tails / 2, 0, 1.5 - .1 * i, tails * 1.08, .3 - .02 * i, mat); q = q.bone(f'k{e}{i}', (0, -tails, 0), (6, 0, 0), [SW(.9 + .1 * i)]) if i < 2 else q
    for e in (fx or []): m.effect(**e)
    return m
def cut(mat, tip=.10, low=1.0):
    """Cuts a cloth into a pointed shape, the colour effect of the cloth stays."""
    def f(w, h, face, rng):
        a = np.array(mat(w, h, face, rng), float); y, x = grid(w, h); u = np.abs((x + .5) / w * 2 - 1); v = (y + .5) / h; lim = 1 - v * (1 - tip); a[..., 3] *= (u <= lim + .5 / w); hem = (u > lim - 2.6 / w) & (a[..., 3] > 0); a[hem, :3] *= .72; return a
    for k in ('fx', 'glow'):
        if hasattr(mat, k): setattr(f, k, getattr(mat, k))
    f.faced = True; return f
def _paisley(base, ink): return _print(base, _tile([".##..", "#..#.", "#.##.", "#...#", ".###."], {'#': ink}), 7, 3)
def purple_bandana(): return face_bandana('purple_bandana', 'Purple Bandana', _paisley(0x7C3AED, 0xF3E8FF), cloth(0x5B21B6, .1))
def galaxy_bandana(): return face_bandana('galaxy_bandana', 'Galaxy Bandana', fxmat('galaxy', 0x8B35FF, 0xFF6BD6), cloth(0x2A1650, .1), [dict(t='sparkle', c=['FFFFFF', 'F0ABFC'], n=6, box=[-5, -2, -7, 5, 4, -4])])
def skull_bandana():
    jaw = pic(["..ww...........ww..", ".wwww...kk.kk..wwww.", "wwwwwwwkk...kkwwwwww"[:20], "wwwwwwwwwwwwwwwwwwww", "kwwkwwkwwkwwkwwkwwkw", "kwwkwwkwwkwwkwwkwwkw", "kkkkkkkkkkkkkkkkkkkk", "kwwkwwkwwkwwkwwkwwkw", ".wwkwwkwwkwwkwwkwww.", "..wwwwwwwwwwwwwwww.."], {'w': 0xEDE6F7, 'k': 0x1A1226}); c = cloth(0x221A30, .10); mt = face_bandana('skull_bandana', 'Skull Bandana', c, cloth(0x33284A, .1)); mt.root.cbox(0, 1.75, -4.95, 6.67, 3.33, .1, image(jaw), faces='n'); mt.cubes = [q for q in mt.cubes if not (q['s'] == [2.2, 1.7, .7])]; return mt
def flame_bandana(): return face_bandana('flame_bandana', 'Flame Bandana', fxmat('flame', 0xFF4D1E, 0xFFD34D, cloth(0xFFFFFF, .10)), cloth(0x3A1016, .1), [dict(t='ember', c=['FFD34D', 'FF6A1E'], n=6, box=[-5, 0, -7, 5, 5, -4])])
def camo_bandana():
    def camo(w, h, face, rng): n = noise(w, h, rng, 4); q = noise(w, h, rng, 3); col = tones(rgb(0x6B4FA0), (rng.random((h, w)) - .5) * .08); col[n > .55] = rgb(0x3F2E66); col[q > .66] = rgb(0xA58BD6); col[(n < .28)] = rgb(0x241A3C); return rgba(col)
    return face_bandana('camo_bandana', 'Camo Bandana', camo, cloth(0x3F2E66, .1))
def ninja_headband():
    def plate(r): r.cbox(0, 6.4, -4.95, 5.0, 1.8, .4, metal(0xB9B4CF, .45)); star3(r, 0, 6.4, -5.2, .85, 0x7C3AED, t=.16, glow=.5, px=10); [r.cbox(e * 2.1, 6.4, -5.2, .4, .4, .2, metal(0x5C5478)) for e in (-1, 1)]
    return head_bandana('ninja_headband', 'Ninja Headband', cloth(0x33206B, .12), plate, tails=4.0)
def warrior_headband(): return head_bandana('warrior_headband', 'Warrior Headband', cloth(0xD3203F, .14), tails=4.6)
def checker_bandana():
    def ch(w, h, face, rng): y, x = grid(w, h); m = ((x // 3 + y // 3) % 2).astype(int); k = (rng.random((h, w)) - .5) * .08; col = tones(rgb(0xF3ECFF), k - .04); col[m == 1] = tones(rgb(0x7C3AED), k)[m == 1]; return rgba(col)
    return head_bandana('checker_bandana', 'Checker Headband', ch, tails=3.0)
ALL = [round_glasses, sunglasses, heart_glasses, star_glasses, monocle, headset, hair_bow, hair_flower, goggles,
       fox_mask, oni_mask, skull_mask, plague_mask, gas_mask, cyber_visor, masquerade_mask, ninja_mask,
       purple_bandana, galaxy_bandana, skull_bandana, flame_bandana, camo_bandana, ninja_headband, warrior_headband, checker_bandana]
