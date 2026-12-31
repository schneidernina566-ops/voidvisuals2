"""Icons of the cosmetics menu and the sprite sheet of all cosmetic effects. Run: python3 tools/cosmetics/make_sprites.py"""
import os, sys, math
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
from make_assets import draw, save, poly, circ, rr_, star, spark, soft, heart, bolt, petal, snow, BLUR, ICO, ROOT

def fillp(c, *p): poly(c, list(p), True, True)
def cv(c, start, *segs, close=False, fill=False):
    c.move_to(*start); [c.curve_to(*s) if len(s) == 6 else c.line_to(*s) for s in segs]
    if close: c.close_path()
    c.fill() if fill else c.stroke()
def cape(c): cv(c, (8, 3.5), (9.5, 5.6, 14.5, 5.6, 16, 3.5), (18.5, 5), (17.8, 12, 19.6, 17, 20.5, 19.2), (18.5, 21.6, 15.8, 21.4, 14.2, 19.6), (12.8, 21.6, 10.8, 21.6, 9.6, 19.6), (8, 21.4, 5.4, 21.6, 3.5, 19.2), (4.6, 17, 6.2, 12, 5.5, 5), close=True); poly(c, [(9.6, 9.5), (9.2, 15.5)]); poly(c, [(14.4, 9.5), (14.9, 15.5)])
def hat(c): cv(c, (6.6, 15.4), (7, 10, 7, 7, 8, 4.6), (10, 3.4, 14, 3.4, 16, 4.6), (17, 7, 17, 10, 17.4, 15.4)); cv(c, (2.6, 15.6), (5, 20.6, 19, 20.6, 21.4, 15.6), (18, 17, 6, 17, 2.6, 15.6), close=True); cv(c, (7, 11.8), (9.6, 13, 14.4, 13, 17, 11.8))
def wings(c):
    for s in (1, -1):
        X = lambda x: 12 + s * x; cv(c, (X(1.4), 19), (X(1), 12, X(3), 6, X(9.6), 4.2), (X(9.8), 7, X(9.2), 8.6, X(8.2), 9.6), (X(8.2), 11.6, X(7.4), 13, X(6), 13.8), (X(5.6), 16.6, X(3.6), 18.4, X(1.4), 19), close=True)
def backpack(c): rr_(c, 5, 7.5, 14, 13, 3); cv(c, (8.6, 7.4), (8.6, 2.6, 15.4, 2.6, 15.4, 7.4)); rr_(c, 8, 13.2, 8, 4.6, 1.2); poly(c, [(8.4, 10.4), (15.6, 10.4)])
def paw(c):
    cv(c, (12, 12), (15, 12, 18.4, 17.4, 16.6, 19.6), (15.2, 21.2, 13.6, 19.8, 12, 19.8), (10.4, 19.8, 8.8, 21.2, 7.4, 19.6), (5.6, 17.4, 9, 12, 12, 12), close=True, fill=True)
    for x, y, r in ((5.2, 11.6, 2.1), (9.2, 6.6, 2.3), (14.8, 6.6, 2.3), (18.8, 11.6, 2.1)): circ(c, x, y, r, True)
def glasses(c): circ(c, 6.8, 13.4, 4); circ(c, 17.2, 13.4, 4); cv(c, (10.6, 12.6), (11.4, 11.6, 12.6, 11.6, 13.4, 12.6)); poly(c, [(3, 11.8), (4.6, 6.4)]); poly(c, [(21, 11.8), (19.4, 6.4)])
def mask(c): cv(c, (3, 6.4), (8, 4.4, 9.6, 6.4, 12, 6.4), (14.4, 6.4, 16, 4.4, 21, 6.4), (21.4, 13, 18.6, 19.4, 12, 20.4), (5.4, 19.4, 2.6, 13, 3, 6.4), close=True); cv(c, (6.6, 10.6), (7.8, 9.4, 9.4, 9.8, 10, 11.4), (8.6, 12.2, 7.2, 12, 6.6, 10.6), close=True, fill=True); cv(c, (17.4, 10.6), (16.2, 9.4, 14.6, 9.8, 14, 11.4), (15.4, 12.2, 16.8, 12, 17.4, 10.6), close=True, fill=True); cv(c, (9, 15.6), (10.6, 17, 13.4, 17, 15, 15.6))
def bandana(c): cv(c, (3, 6), (8, 8.6, 16, 8.6, 21, 6), (20, 11, 16.6, 17.4, 12, 21), (7.4, 17.4, 4, 11, 3, 6), close=True); circ(c, 9, 11.4, .9, True); circ(c, 15, 11.4, .9, True); circ(c, 12, 14.8, .9, True)
def trail(c): star(c, 17, 7, 5.6, 2.5, 5); cv(c, (12.6, 10.4), (10, 12.4, 6.6, 13.2, 3, 13)); cv(c, (14.4, 13), (11.4, 16, 8, 17.4, 4.4, 17.6)); cv(c, (17.4, 14), (15.6, 17.4, 13, 19.8, 9.6, 21))
def aura(c): circ(c, 12, 8.4, 2.6, True); cv(c, (7.6, 19.6), (7.6, 15, 9.4, 12.8, 12, 12.8), (14.6, 12.8, 16.4, 15, 16.4, 19.6), close=True, fill=True); cv(c, (6.2, 17.4), (1.4, 11, 4, 3, 12, 2.4), (20, 3, 22.6, 11, 17.8, 17.4))
def film(c): rr_(c, 3.5, 5, 17, 14, 2.2); poly(c, [(10, 9), (15, 12), (10, 15)], True, True)
def brush(c): cv(c, (20.6, 3.4), (16, 5, 11.6, 9.4, 10, 12.6), (11.4, 14), (14.6, 12.4, 19, 8, 20.6, 3.4), close=True); cv(c, (9, 13.8), (5.6, 13.6, 6.6, 18.4, 3.4, 19.6), (6.6, 21.6, 11.8, 20.4, 10.6, 15.4), close=True, fill=True)
def folder(c): cv(c, (3.5, 6), (9.4, 6), (11.4, 8.4), (20.5, 8.4), (20.5, 19), (3.5, 19), close=True); poly(c, [(12, 16.4), (12, 11.4)]); poly(c, [(9.8, 13.4), (12, 11.2), (14.2, 13.4)])
def hanger(c): cv(c, (9.8, 6.4), (9.8, 2.8, 15, 3, 14.4, 6.6), (14, 8.4, 12, 8.2, 12, 10.2)); cv(c, (12, 10.4), (21, 16.6), (21.4, 18.8, 19.8, 18.8, 19.4, 18.8), (4.6, 18.8), (4.2, 18.8, 2.6, 18.8, 3, 16.6), close=True)
def heartline(c): c.scale(1, 1); c.move_to(12, 19.5); c.curve_to(2, 13, 4, 5, 8.4, 5); c.curve_to(10.6, 5, 11.6, 6.4, 12, 7.6); c.curve_to(12.4, 6.4, 13.4, 5, 15.6, 5); c.curve_to(20, 5, 22, 13, 12, 19.5); c.stroke()
def eye(c): cv(c, (2.6, 12), (6.6, 5, 17.4, 5, 21.4, 12), (17.4, 19, 6.6, 19, 2.6, 12), close=True); circ(c, 12, 12, 3, True)
def play(c): poly(c, [(8, 5), (18.6, 12), (8, 19)], True, True)
def pause(c): rr_(c, 6.6, 5, 3.6, 14, 1, True); rr_(c, 13.8, 5, 3.6, 14, 1, True)
def undo(c): cv(c, (5, 9.5), (14.6, 9.5), (21, 9.5, 21, 18.6, 14.6, 18.6), (9, 18.6)); poly(c, [(9, 5), (4.6, 9.5), (9, 14)])
def redo(c): cv(c, (19, 9.5), (9.4, 9.5), (3, 9.5, 3, 18.6, 9.4, 18.6), (15, 18.6)); poly(c, [(15, 5), (19.4, 9.5), (15, 14)])
def pencil(c): poly(c, [(4, 20), (5.2, 15.4), (16.4, 4.2), (19.8, 7.6), (8.6, 18.8)], True); poly(c, [(14, 6.6), (17.4, 10)])
def eraser(c): poly(c, [(8.6, 19.6), (3.6, 14.6), (13.6, 4.6), (20.4, 11.4), (12.2, 19.6)], True); poly(c, [(8.6, 9.6), (15.4, 16.4)]); poly(c, [(8.6, 19.8), (20.5, 19.8)])
def bucket(c): poly(c, [(11, 3.6), (18.6, 11.2), (10.6, 19.2), (3, 11.6)], True); poly(c, [(3.6, 11.4), (18, 11.4)]); cv(c, (20.4, 14.4), (22.6, 17.8, 22, 20.4, 20.4, 20.4), (18.8, 20.4, 18.2, 17.8, 20.4, 14.4), close=True, fill=True)
def picker(c): cv(c, (14, 6.6), (16.6, 3.6), (18.8, 2.4, 21.6, 5.2, 20.4, 7.4), (17.4, 10), close=True, fill=True); poly(c, [(12.4, 6.2), (17.8, 11.6)]); poly(c, [(13.4, 7.6), (5, 16), (4, 20), (8, 19), (16.4, 10.6)])
def mirror(c): poly(c, [(12, 3), (12, 21)]); poly(c, [(9, 7), (3.4, 17.6), (9, 17.6)], True); poly(c, [(15, 7), (20.6, 17.6), (15, 17.6)], True, True)
def copy(c): rr_(c, 8.4, 8.4, 12, 12, 2); cv(c, (5.2, 15.4), (3.6, 15.4), (3.6, 3.6), (15.4, 3.6), (15.4, 5.2))
def download(c): poly(c, [(12, 3.6), (12, 15)]); poly(c, [(7.4, 10.8), (12, 15.4), (16.6, 10.8)]); poly(c, [(4, 16.6), (4, 20.4), (20, 20.4), (20, 16.6)])
def upload(c): poly(c, [(12, 15.4), (12, 4)]); poly(c, [(7.4, 8.4), (12, 3.8), (16.6, 8.4)]); poly(c, [(4, 16.6), (4, 20.4), (20, 20.4), (20, 16.6)])
def check(c): poly(c, [(4.6, 12.6), (9.8, 17.8), (19.6, 6.8)])
def stamp(c): spark(c, 12, 9.6, 7.4); poly(c, [(4, 20), (20, 20)])
def rotate(c): c.save(); c.translate(12, 12); c.scale(1, .42); c.new_sub_path(); c.arc(0, 0, 9, -math.pi * .25, math.pi * 1.35); c.restore(); c.stroke(); poly(c, [(12, 4), (12, 20)]); poly(c, [(14.6, 6.6), (18.2, 8.6), (15.4, 11.6)])
icons = dict(cape=cape, hat=hat, wings=wings, backpack=backpack, paw=paw, glasses=glasses, mask=mask, bandana=bandana, trail=trail, aura=aura, film=film, brush=brush, folder=folder, hanger=hanger, heart=heart, heartline=heartline, eye=eye, play=play, pause=pause, undo=undo, redo=redo, pencil=pencil, eraser=eraser, bucket=bucket, picker=picker, mirror=mirror, copy=copy, download=download, upload=upload, check=check, stamp=stamp, rotate=rotate)
for n, f in icons.items(): save(f"{ICO}/{n}.png", draw(64, f), BLUR)

# ---- sprite sheet: 8 x 8 cells of 32 px on the left, four ground circles of 128 px on the right and four more below
S = np.zeros((512, 512)); n = 32; u = (np.arange(n) + .5) / n * 2 - 1; X, Y = np.meshgrid(u, u); rr = np.hypot(X, Y); rng = np.random.default_rng(5)
def vnoise(size, cells, seed):
    r = np.random.default_rng(seed); g = r.random((cells + 2, cells + 2)); y, x = np.mgrid[0:size, 0:size] / size * cells; a, b = x.astype(int), y.astype(int); fx, fy = x - a, y - b; fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy); return (g[b, a] * (1 - fx) + g[b, a + 1] * fx) * (1 - fy) + (g[b + 1, a] * (1 - fx) + g[b + 1, a + 1] * fx) * fy
def smoke(seed):
    v = .6 * vnoise(n, 4, seed) + .4 * vnoise(n, 8, seed + 9); return np.clip((1.02 - rr - .5 * (1 - v)) * 1.9, 0, 1) * .85
def feather(c): c.translate(12, 12); c.rotate(.6); c.translate(-12, -12); cv(c, (12, 2.4), (17.4, 6, 17, 14.6, 12, 18.6), (7, 14.6, 6.6, 6, 12, 2.4), close=True, fill=True); poly(c, [(12, 17), (12, 22)])
def note(c): c.save(); c.translate(8, 17.6); c.scale(1.25, .95); c.arc(0, 0, 3.4, 0, 7); c.fill(); c.restore(); c.set_line_width(2); poly(c, [(11.4, 17.4), (11.4, 4)]); cv(c, (11.4, 3.6), (12.6, 7.4, 18.4, 7.4, 17, 13.4), (16.6, 9.8, 13, 9.4, 11.4, 9.6), close=True, fill=True)
def shard(c): fillp(c, (12, 2), (15.6, 7.6), (14.4, 18), (12, 22), (9, 17), (8.4, 8))
def flame(c): cv(c, (12, 2), (13, 7, 18.6, 9.4, 18, 15.4), (17.6, 20, 14.6, 22, 12, 22), (9.4, 22, 6.4, 20, 6, 15.4), (5.8, 12, 8.4, 11, 8.6, 8.4), (10.6, 8.6, 11.6, 6, 12, 2), close=True, fill=True)
def leaf(c): cv(c, (4, 20), (4, 9, 11, 4, 20, 4), (20, 13, 15, 20, 4, 20), close=True, fill=True)
def rune(k):
    P = [[(8, 4), (8, 20)], [(8, 6), (16, 10), (8, 13)], [(8, 12), (16, 20)]], [[(6, 5), (18, 19)], [(18, 5), (6, 19)], [(12, 3), (12, 21)]], [[(7, 20), (7, 4), (17, 12), (17, 4)], [(17, 12), (17, 20)]], [[(12, 3), (19, 10), (12, 17), (5, 10), (12, 3)], [(12, 17), (12, 21)]]
    return lambda c: [poly(c, q) for q in P[k]]
glow = np.clip(1 - rr, 0, 1); glow = glow * glow * (3 - 2 * glow); hard = np.clip(1 - rr * 1.02, 0, 1)
sm = lambda f, k=.35: soft(draw(32, f), k)
bub = np.clip((.86 - np.abs(rr - .74) * 9), 0, 1) * .9 + np.clip(1 - np.hypot(X + .34, Y + .38) * 4.4, 0, 1) + (rr < .74) * .10
beam = np.exp(-(X / .28) ** 2) * np.clip(1 - np.abs(Y) ** 3, 0, 1); band = np.exp(-(X / .5) ** 2)
def crackle(seed):
    r = np.random.default_rng(seed); pts = [(16 + (0 if i in (0, 8) else r.uniform(-7, 7)), i * 4) for i in range(9)]; a = np.zeros((n, n)); yy, xx = np.mgrid[0:n, 0:n] + .5
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]): d = np.array([x1 - x0, y1 - y0]); t = np.clip(((xx - x0) * d[0] + (yy - y0) * d[1]) / (d @ d), 0, 1); q = np.hypot(xx - x0 - t * d[0], yy - y0 - t * d[1]); a = np.maximum(a, np.clip(1.6 - q, 0, 1) + np.exp(-(q / 2.6) ** 2) * .5)
    return np.clip(a, 0, 1)
cells = dict(glow=glow, sparkle=sm(lambda c: spark(c, 12, 12, 11)), ember=np.clip(hard ** 1.2 * 1.7, 0, 1), petal=sm(petal, .2), snow=sm(snow), note=sm(note, .2), smoke=smoke(1), feather=sm(feather, .2),
             steam=smoke(7), star=sm(lambda c: star(c, 12, 12.8, 10.4, 4.8, 5)), bubble=np.clip(bub, 0, 1), heart=sm(heart), bolt=crackle(3), shard=sm(shard, .3), flame=sm(flame, .4), ring=np.clip(1 - np.abs(rr - .82) * 9, 0, 1),
             rune0=sm(rune(0)), rune1=sm(rune(1)), rune2=sm(rune(2)), rune3=sm(rune(3)), bolt2=crackle(11), bolt3=crackle(23), beam=beam, band=band,
             smoke2=smoke(17), smoke3=smoke(29), leaf=sm(leaf, .2), dot=np.clip((.8 - rr) * 8, 0, 1), square=np.clip((.62 - np.maximum(abs(X), abs(Y))) * 12, 0, 1), cross=sm(lambda c: (poly(c, [(12, 4), (12, 20)]), poly(c, [(4, 12), (20, 12)]))), moon=sm(lambda c: (c.arc(12, 12, 9, .35, 2 * math.pi - 1.4), c.curve_to(9, 7, 11, 16, 20.4, 15), c.close_path(), c.fill())), comet=np.clip(1 - np.hypot(X * 2.2, np.where(Y > .45, (Y - .45) * 2.2, (Y - .45) * .72)), 0, 1) ** 1.3)
def hole(f, *cut):
    """Shape with parts taken out, so that small details stay visible in one color."""
    a = draw(32, f)
    for g, k in cut: a = a * (1 - k * draw(32, g))
    return a
def butterfly(c):
    for e in (1, -1):
        X = lambda x: 12 + e * x; cv(c, (X(.6), 11), (X(3), 3, X(10), 1.6, X(10.6), 5.4), (X(11), 9.6, X(6.4), 12.4, X(.6), 12.4), close=True, fill=True); cv(c, (X(.6), 12.6), (X(6.4), 12.6, X(9), 15.6, X(7.8), 18.6), (X(6.4), 22, X(2), 19, X(.6), 14.6), close=True, fill=True)
def clover(c):
    for i in range(4): c.save(); c.translate(12, 11); c.rotate(i * math.pi / 2 + math.pi / 4); c.translate(-12, -11); c.move_to(12, 11); c.curve_to(5.4, 8, 7, 1.6, 10.2, 1.8); c.curve_to(11.4, 2, 12, 3, 12, 3.8); c.curve_to(12, 3, 12.6, 2, 13.8, 1.8); c.curve_to(17, 1.6, 18.6, 8, 12, 11); c.fill(); c.restore()
    cv(c, (12, 11), (12.6, 16, 14, 19.4, 16.6, 21.6))
def blossom(c):
    for i in range(5): a = i * 2 * math.pi / 5 - math.pi / 2; circ(c, 12 + 5.6 * math.cos(a), 12 + 5.6 * math.sin(a), 4.5, True)
def drop(c): cv(c, (12, 2), (13.4, 7.4, 18.4, 10.8, 18.4, 15.4), (18.4, 19.4, 15.4, 22, 12, 22), (8.6, 22, 5.6, 19.4, 5.6, 15.4), (5.6, 10.8, 10.6, 7.4, 12, 2), close=True, fill=True)
def gear(c):
    for i in range(8): c.save(); c.translate(12, 12); c.rotate(i * math.pi / 4); c.rectangle(-2, -10.6, 4, 5); c.fill(); c.restore()
    circ(c, 12, 12, 7.8, True)
def hexagon(c): poly(c, [(12 + 9.6 * math.sin(i * math.pi / 3), 12 - 9.6 * math.cos(i * math.pi / 3)) for i in range(6)], True)
def saturn(c): circ(c, 12, 12, 6, True)
def orbit(c): c.save(); c.translate(12, 12); c.rotate(-.35); c.scale(1, .32); c.set_line_width(2.2); circ(c, 0, 0, 10.4); c.restore()
streak = np.exp(-(X / .22) ** 2) * np.clip((Y + 1) / 1.7, 0, 1) ** 1.5 * np.clip((1 - Y) * 5, 0, 1); planet = np.maximum(hole(saturn, (orbit, .55)), draw(32, orbit) * .9)
cells.update(butterfly=soft(hole(butterfly, (lambda c: (circ(c, 6.6, 6.6, 1.3, True), circ(c, 17.4, 6.6, 1.3, True)), .55)), .25), coin=soft(hole(lambda c: circ(c, 12, 12, 10, True), (lambda c: circ(c, 12, 12, 7.8), .5), (lambda c: star(c, 12, 12.4, 5, 2.3, 5), .5)), .2), clover=sm(clover, .2), paw=sm(paw, .2), blossom=soft(hole(blossom, (lambda c: circ(c, 12, 12, 2.2, True), .6)), .2), drop=sm(drop, .3),
             gear=soft(hole(gear, (lambda c: circ(c, 12, 12, 3.2, True), 1)), .2), hexagon=sm(hexagon, .5), streak=streak, planet=soft(planet, .3), rune=sm(rune(0)))
for i, (k, a) in enumerate(cells.items()): S[i // 8 * 32:i // 8 * 32 + 32, i % 8 * 32:i % 8 * 32 + 32] = a * np.clip((1 - np.maximum(np.abs(X), np.abs(Y))) * 16, 0, 1)
N = 128; v = (np.arange(N) + .5) / N * 2 - 1; GX, GY = np.meshgrid(v, v); R_ = np.hypot(GX, GY); A_ = np.arctan2(GY, GX); ringl = lambda r, w: np.clip(1 - np.abs(R_ - r) * N / 2 / w, 0, 1)
def circle_rune(c):
    k = 24 / 128; c.set_line_width(1.6 * k)
    for r in (60, 54, 38): circ(c, 12, 12, r * k)
    for t in range(2): poly(c, [(12 + 38 * k * math.cos(t * math.pi / 3 - math.pi / 2 + j * 2 * math.pi / 3), 12 + 38 * k * math.sin(t * math.pi / 3 - math.pi / 2 + j * 2 * math.pi / 3)) for j in range(3)], True)
    circ(c, 12, 12, 19 * k)
    for i in range(12):
        a = i * math.pi / 6; c.save(); c.translate(12 + 46 * k * math.cos(a), 12 + 46 * k * math.sin(a)); c.rotate(a + math.pi / 2); c.scale(.42 * k * 24 / 12, .42 * k * 24 / 12); c.translate(-12 * .5, -12 * .5); c.scale(.5, .5); c.set_line_width(4.2); rune(i % 4)(c); c.restore()
def circle_star(c):
    k = 24 / 128; c.set_line_width(1.5 * k); circ(c, 12, 12, 58 * k); star(c, 12, 12, 56 * k, 24 * k, 8, fill=False); star(c, 12, 12, 34 * k, 17 * k, 5, fill=False)
    for i in range(8): a = i * math.pi / 4 + math.pi / 8; star(c, 12 + 46 * k * math.cos(a), 12 + 46 * k * math.sin(a), 5 * k, 2.3 * k, 5)
swirl = np.clip(np.sin(A_ * 3 + np.log(R_ + .05) * 5.2) * .5 + .5, 0, 1) ** 2 * np.clip((1 - R_) * 3, 0, 1) * np.clip(R_ * 2.4 - .25, 0, 1); grain = np.random.default_rng(3).random((N, N)); swirl = np.clip(swirl * .8 + (grain > .985) * (R_ < .92) * .9 + np.exp(-(R_ / .22) ** 2) * .4, 0, 1)
frost = np.zeros((N, N))
for i in range(12): a = i * math.pi / 6; d = np.abs(np.sin(A_ - a)) * R_ * (np.cos(A_ - a) > 0) + (np.cos(A_ - a) <= 0) * 9; L = .95 if i % 2 == 0 else .72; frost = np.maximum(frost, np.clip(1 - d * N / 2 / (2.6 * (1 - R_ / L) + .8), 0, 1) * (R_ < L)); 
for i in range(6):
    for q in (.42, .62, .80):
        for s in (-1, 1): a = i * math.pi / 3; px, py = q * math.cos(a), q * math.sin(a); b = a + s * .95; l = .16 * (1.25 - q); t = np.clip(((GX - px) * math.cos(b) + (GY - py) * math.sin(b)) / l, 0, 1); dd = np.hypot(GX - px - t * l * math.cos(b), GY - py - t * l * math.sin(b)); frost = np.maximum(frost, np.clip(1.3 - dd * N / 2, 0, 1))
for (ox, oy), a in zip(((256, 0), (384, 0), (256, 128), (384, 128)), (soft(draw(N, circle_rune), .5), np.clip(swirl + ringl(.93, 1.2) * .5, 0, 1), np.clip(frost + ringl(.96, 1.0) * .4, 0, 1), soft(draw(N, circle_star), .5))): S[oy:oy + N, ox:ox + N] = a
def circle_flower(c):
    k = 24 / 128; c.set_line_width(1.5 * k)
    for r in (60, 20): circ(c, 12, 12, r * k)
    for n, r0, r1, w, off in ((8, 20, 56, 15, 0), (8, 20, 42, 10, math.pi / 8)):
        for i in range(n):
            c.save(); c.translate(12, 12); c.rotate(i * 2 * math.pi / n + off); c.move_to(0, -r0 * k); c.curve_to(-w * k, -(r0 + (r1 - r0) * .5) * k, -w * .6 * k, -(r1 - 4) * k, 0, -r1 * k); c.curve_to(w * .6 * k, -(r1 - 4) * k, w * k, -(r0 + (r1 - r0) * .5) * k, 0, -r0 * k); c.stroke(); c.restore()
    for i in range(5): a = i * 2 * math.pi / 5; circ(c, 12 + 8 * k * math.cos(a), 12 + 8 * k * math.sin(a), 6 * k)
def circle_tech(c):
    k = 24 / 128; c.set_line_width(1.6 * k); circ(c, 12, 12, 60 * k)
    for i in range(8): a = i * math.pi / 4; c.new_sub_path(); c.set_line_width(5 * k); c.arc(12, 12, 52 * k, a + .08, a + (.62 if i % 2 else .30)); c.stroke()
    c.set_line_width(1.6 * k); hx = lambda r: [(12 + r * k * math.sin(i * math.pi / 3), 12 - r * k * math.cos(i * math.pi / 3)) for i in range(6)]
    for r in (42, 24): poly(c, hx(r), True)
    for (x0, y0), (x1, y1) in zip(hx(42), hx(24)): poly(c, [(x0, y0), (x1, y1)]); circ(c, x0, y0, 2.6 * k, True)
    for i in range(24): a = i * math.pi / 12; poly(c, [(12 + 55 * k * math.cos(a), 12 + 55 * k * math.sin(a)), (12 + 59 * k * math.cos(a), 12 + 59 * k * math.sin(a))])
def circle_sun(c):
    k = 24 / 128; c.set_line_width(1.6 * k)
    for r in (30, 26, 60): circ(c, 12, 12, r * k)
    for i in range(24): a = i * math.pi / 12; r = 57 if i % 2 == 0 else 46; d = .075; poly(c, [(12 + 33 * k * math.cos(a - d), 12 + 33 * k * math.sin(a - d)), (12 + r * k * math.cos(a), 12 + r * k * math.sin(a)), (12 + 33 * k * math.cos(a + d), 12 + 33 * k * math.sin(a + d))], True, i % 2 == 0)
    spark(c, 12, 12, 22 * k, .3)
wav = R_ + .022 * np.sin(A_ * 9) + .012 * np.sin(A_ * 5 + 1); water = np.zeros((N, N))
for r0, w0, q in ((.90, 1.6, 1), (.72, 1.3, .8), (.52, 1.2, .65), (.30, 1.0, .5)): water = np.maximum(water, np.clip(1 - np.abs(wav - r0) * N / 2 / w0, 0, 1) * q)
caustic = np.abs(np.sin(GX * 9 + 2 * np.sin(GY * 7)) + np.sin(GY * 10 + 2 * np.sin(GX * 6 + 1))); water = np.clip(np.maximum(water, np.clip(1 - caustic * 3.4, 0, 1) * .55 * (R_ < .88)), 0, 1)
for i, a in enumerate((soft(draw(N, circle_flower), .5), water, soft(draw(N, circle_tech), .5), soft(draw(N, circle_sun), .5))): S[256:256 + N, i * N:i * N + N] = a
os.makedirs(f"{ROOT}/cosmetic", exist_ok=True); save(f"{ROOT}/cosmetic/fx.png", S, {"texture": {"blur": True, "clamp": True}})
print({k: i for i, k in enumerate(cells)})
PART_DIR = f"{ROOT}/particle"
for k in ("flame", "note", "smoke", "bubble", "leaf", "feather", "square", "comet", "dot", "butterfly", "coin", "clover", "paw", "planet", "rune"): save(f"{PART_DIR}/{k}.png", cells[k])
