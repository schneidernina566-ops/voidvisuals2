"""Draws the badges (own artwork). Run: python3 tools/make_badges.py [preview.png]
Every badge is one picture in grey tones that gets its color in the game: bright plate, dark symbol. Eight frames = light that runs over it.
Only the creator badge has its own colors and its own frame."""
import json, math, os, sys
import cairocffi as cairo
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/client/resources/assets/voidvisuals")
GUI = os.path.join(ROOT, "textures/gui/badge"); TXT = os.path.join(ROOT, "textures/badge"); FONT = os.path.join(ROOT, "font")
for d in (GUI, TXT, FONT): os.makedirs(d, exist_ok=True)
FRAMES = 8; N = 64; SS = 4
BLUR = {"texture": {"blur": True, "clamp": True}}

def mask(fn, size=N):
    s = size * SS; surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, s, s); c = cairo.Context(surf); c.scale(s / 24, s / 24)
    c.set_source_rgba(1, 1, 1, 1); c.set_line_width(2); c.set_line_cap(cairo.LINE_CAP_ROUND); c.set_line_join(cairo.LINE_JOIN_ROUND); fn(c)
    return (np.ndarray((s, s, 4), np.uint8, surf.get_data())[..., 3].astype(float) / 255).reshape(size, SS, size, SS).mean((1, 3))
def poly(c, pts, close=True, fill=True):
    c.move_to(*pts[0]); [c.line_to(*p) for p in pts[1:]]
    if close: c.close_path()
    c.fill() if fill else c.stroke()
def circ(c, x, y, r, fill=True): c.new_sub_path(); c.arc(x, y, r, 0, 2 * math.pi); c.fill() if fill else c.stroke()
def star(c, x, y, R, r, n, rot=-math.pi / 2): poly(c, [(x + (R if i % 2 == 0 else r) * math.cos(rot + i * math.pi / n), y + (R if i % 2 == 0 else r) * math.sin(rot + i * math.pi / n)) for i in range(2 * n)])
def smooth(c, pts):
    n = len(pts); m = [((pts[i][0] + pts[(i + 1) % n][0]) / 2, (pts[i][1] + pts[(i + 1) % n][1]) / 2) for i in range(n)]; c.move_to(*m[-1])
    for i in range(n): x0, y0 = c.get_current_point(); px, py = pts[i]; x1, y1 = m[i]; c.curve_to(x0 + (px - x0) * .67, y0 + (py - y0) * .67, x1 + (px - x1) * .67, y1 + (py - y1) * .67, x1, y1)
    c.close_path(); c.fill()

# ---- plates
def hexagon(c): c.set_line_width(3); poly(c, [(12 + 9.6 * math.cos(math.radians(a)), 12 + 9.6 * math.sin(math.radians(a))) for a in range(-90, 270, 60)], True, True); poly(c, [(12 + 9.6 * math.cos(math.radians(a)), 12 + 9.6 * math.sin(math.radians(a))) for a in range(-90, 270, 60)], True, False)
def shield(c): c.move_to(12, .9); c.curve_to(15, 3, 18.6, 3.6, 21.6, 3.6); c.curve_to(22.2, 13, 18.6, 19.6, 12, 23.1); c.curve_to(5.4, 19.6, 1.8, 13, 2.4, 3.6); c.curve_to(5.4, 3.6, 9, 3, 12, .9); c.fill()
def round_(c): circ(c, 12, 12, 11.1)
def seal(c): star(c, 12, 12, 11.4, 9.4, 12); circ(c, 12, 12, 9.8)
def square(c):
    r = 5; c.new_sub_path(); c.arc(22.4 - r, 1.6 + r, r, -math.pi / 2, 0); c.arc(22.4 - r, 22.4 - r, r, 0, math.pi / 2); c.arc(1.6 + r, 22.4 - r, r, math.pi / 2, math.pi); c.arc(1.6 + r, 1.6 + r, r, math.pi, 1.5 * math.pi); c.close_path(); c.fill()
def diamond_(c): c.set_line_width(2.4); p = [(12, 1.9), (22.1, 12), (12, 22.1), (1.9, 12)]; poly(c, p); poly(c, p, True, False)
# ---- symbols
def code(c): c.set_line_width(2.5); poly(c, [(8.6, 7.6), (4.9, 12), (8.6, 16.4)], False, False); poly(c, [(15.4, 7.6), (19.1, 12), (15.4, 16.4)], False, False); poly(c, [(13.3, 6.6), (10.7, 17.4)], False, False)
def sword(c): c.set_line_width(2.4); poly(c, [(12, 4.2), (13.9, 7), (13.9, 14), (10.1, 14), (10.1, 7)]); poly(c, [(7.4, 14.9), (16.6, 14.9)], False, False); poly(c, [(12, 15), (12, 18.6)], False, False)
def gem(c): poly(c, [(8, 6.8), (16, 6.8), (19.2, 11), (12, 18.8), (4.8, 11)])
def heart(c): c.move_to(12, 18.6); c.curve_to(3.4, 12.8, 5.2, 6.4, 8.9, 6.4); c.curve_to(10.7, 6.4, 11.6, 7.5, 12, 8.6); c.curve_to(12.4, 7.5, 13.3, 6.4, 15.1, 6.4); c.curve_to(18.8, 6.4, 20.6, 12.8, 12, 18.6); c.fill()
def link(c): c.set_line_width(2.5); circ(c, 8.6, 12, 3.7, False); circ(c, 15.4, 12, 3.7, False)
def rocket(c): c.move_to(12, 3.6); c.curve_to(16.6, 7, 16.4, 12, 15, 15.6); c.line_to(9, 15.6); c.curve_to(7.6, 12, 7.4, 7, 12, 3.6); c.fill(); poly(c, [(8, 11.6), (5.2, 15.4), (5.6, 18.2), (9, 15.6)]); poly(c, [(16, 11.6), (18.8, 15.4), (18.4, 18.2), (15, 15.6)]); poly(c, [(10.2, 16.8), (13.8, 16.8), (12, 20.8)])
def star5(c): star(c, 12, 12.5, 8.4, 3.7, 5)
def bolt(c): poly(c, [(13.8, 3.6), (6.6, 13.2), (11.2, 13.2), (9.8, 20.6), (17.6, 10.4), (12.9, 10.4)])
def flame(c): smooth(c, [(12.6, 2.6), (15.4, 8), (18.4, 11.6), (17.4, 17.6), (12, 20.6), (6.6, 17.6), (5.8, 11.8), (8.4, 9.8), (10, 11.2)])
def moon(c): c.new_sub_path(); c.arc(12.4, 12, 7.6, .55, 2 * math.pi - 1.35); c.curve_to(9.6, 8, 11.6, 16.4, 18.8, 16); c.close_path(); c.fill()
def paw(c): smooth(c, [(12, 11), (17, 15.4), (15.6, 19), (12, 17.8), (8.4, 19), (7, 15.4)]); [circ(c, x, y, 1.9) for x, y in ((6.2, 11.4), (9.7, 7.4), (14.3, 7.4), (17.8, 11.4))]
def skull(c): circ(c, 12, 10.6, 6.6); poly(c, [(8.6, 14), (15.4, 14), (15.4, 19), (8.6, 19)])
def skull_cut(c): circ(c, 9.4, 10.8, 1.8); circ(c, 14.6, 10.8, 1.8); poly(c, [(12, 13), (13, 15), (11, 15)])
def note(c): circ(c, 8.4, 16.6, 2.6); circ(c, 16, 15, 2.6); c.set_line_width(2); poly(c, [(10.2, 16.4), (10.2, 6.8), (17.8, 5.2), (17.8, 14.8)], False, False)
def leaf(c): c.move_to(5.4, 18.8); c.curve_to(3.6, 9, 10, 4.6, 19, 5); c.curve_to(19.6, 14, 14.6, 19.8, 7.4, 17.4); c.line_to(5.4, 18.8); c.fill()
def eye(c): c.move_to(3.8, 12); c.curve_to(7.6, 5.6, 16.4, 5.6, 20.2, 12); c.curve_to(16.4, 18.4, 7.6, 18.4, 3.8, 12); c.fill()
def eye_cut(c): circ(c, 12, 12, 2.7)
def crown(c): poly(c, [(4.2, 7.6), (8.2, 11.4), (12, 5.2), (15.8, 11.4), (19.8, 7.6), (18.2, 17.4), (5.8, 17.4)])

ICONS = {  # name: (plate, symbol, cut out of the symbol)
    "developer": (hexagon, code, None), "admin": (shield, sword, None), "premium": (diamond_, gem, None), "supporter": (round_, heart, None), "partner": (seal, link, None), "early": (hexagon, rocket, None),
    "star": (round_, star5, None), "bolt": (hexagon, bolt, None), "flame": (shield, flame, None), "moon": (round_, moon, None), "paw": (round_, paw, None), "skull": (shield, skull, skull_cut), "note": (square, note, None), "leaf": (seal, leaf, None), "eye": (diamond_, eye, eye_cut)}

def light(i):
    """Diagonal band of light of frame i. Frame 0 has none."""
    y, x = np.mgrid[0:N, 0:N] / N; p = (i / FRAMES) * 2.6 - .5
    return np.zeros((N, N)) if i == 0 else np.exp(-((x + y * .55 - p) / .13) ** 2)
def grey(icon):
    plate, sym, cut = icon; a = mask(plate); s = mask(sym); s = s * (1 - mask(cut)) if cut else s
    from scipy.ndimage import distance_transform_edt as edt
    d = edt(np.pad(a > .5, 1))[1:-1, 1:-1]; y, x = np.mgrid[0:N, 0:N] / N; base = 1.0 - .34 * y; base = np.where(d < 3.4, 1.0, base); base = np.where((d >= 3.4) & (d < 5.2), base * .72, base)
    k = np.where(plate is diamond_, .74, .80); from PIL import Image as I
    m = int(N * float(k)); q = np.asarray(I.fromarray((s * 255).astype(np.uint8)).resize((m, m), I.LANCZOS), float) / 255; S = np.zeros((N, N)); o = (N - m) // 2; S[o:o + m, o:o + m] = q
    out = []
    for i in range(FRAMES): v = base * (1 - S) + .13 * S; v = np.clip(v + light(i) * .55 * (1 - S * .55), 0, 1); out.append(np.dstack([v, v, v, a]))
    return out
def creator():
    """The one badge that nobody else can have: violet star plate with a golden crown, in full color."""
    from scipy.ndimage import distance_transform_edt as edt, gaussian_filter as blur
    outer = mask(lambda c: star(c, 12, 12, 11.8, 9.3, 8)); inner = mask(lambda c: circ(c, 12, 12, 8.9)); cr = mask(lambda c: (c.translate(12, 12), c.scale(.76, .76), c.translate(-12, -11.4), crown(c))); jew = mask(lambda c: [circ(c, x, y, 1.05) for x, y in ((8.6, 9.0), (12, 7.0), (15.4, 9.0))])
    y, x = np.mgrid[0:N, 0:N] / N; col = lambda h: np.array([(h >> 16) & 255, (h >> 8) & 255, h & 255]) / 255; mix = lambda a, b, t: a + (b - a) * t[..., None]; out = []
    for i in range(FRAMES):
        ph = 2 * math.pi * i / FRAMES; ang = np.arctan2(y - .5, x - .5); gold = mix(col(0xB8741A), col(0xFFF0A8), np.clip(.55 + .45 * np.sin(ang * 2 + ph) - .25 * (y - .5), 0, 1)); r = np.hypot(x - .5, y - .5)
        neb = mix(col(0x2A0B57), col(0xA32BFF), np.clip(1.15 - r * 2.3 + .22 * np.sin(ang * 3 - ph + r * 14), 0, 1)); neb = mix(neb, col(0xFF6BE8), np.clip(.55 * np.sin(ang * 2 + ph + r * 9) - .1, 0, 1) * np.clip(r * 2.4, 0, 1))
        img = gold * (1 - inner[..., None]) + neb * inner[..., None]; rim = np.clip(1 - np.abs(edt(inner > .5) - 1.2) / 1.6, 0, 1) * (inner > .5); img = img * (1 - .55 * rim[..., None])
        sh = blur(np.roll(cr, 2, 0), 1.6); img = img * (1 - .55 * sh[..., None] * inner[..., None]); cg = mix(col(0xFFC22E), col(0xFFF8CF), np.clip(1.25 - 1.7 * y, 0, 1)); img = img * (1 - cr[..., None]) + cg * cr[..., None]; img = img * (1 - jew[..., None]) + col(0xFFFFFF) * jew[..., None]
        img = np.clip(img + (light(i) * .6)[..., None], 0, 1); out.append(np.dstack([img, outer]))
    return out

def sheet(frames, size):
    ims = [Image.fromarray((np.clip(f, 0, 1) * 255 + .5).astype(np.uint8), "RGBA") for f in frames]
    if size != N:
        # colors without the transparent surroundings, otherwise the edge gets dark
        small = []
        for im in ims:
            a = np.asarray(im, float); al = a[..., 3:] / 255; k = N // size; rgb = (a[..., :3] * al).reshape(size, k, size, k, 3).mean((1, 3)); q = al.reshape(size, k, size, k, 1).mean((1, 3)); small.append(Image.fromarray(np.dstack([rgb / np.maximum(q, 1e-4), q * 255]).clip(0, 255).astype(np.uint8), "RGBA"))
        ims = small
    out = Image.new("RGBA", (size * len(ims), size))
    for i, im in enumerate(ims): out.paste(im, (i * size, 0))
    return out

all_ = {"creator": creator(), **{n: grey(i) for n, i in ICONS.items()}}
chars = []
for k, (n, fr) in enumerate(all_.items()):
    sheet(fr, 64).save(f"{GUI}/{n}.png", optimize=True); json.dump(BLUR, open(f"{GUI}/{n}.png.mcmeta", "w")); sheet(fr, 32).save(f"{TXT}/{n}.png", optimize=True); chars.append((n, "".join(chr(0xE000 + k * 16 + i) for i in range(FRAMES))))
for h in range(6, 13):  # one font per size, middle of the picture = middle of a line of text
    json.dump({"providers": [{"type": "bitmap", "file": f"voidvisuals:badge/{n}.png", "ascent": min(h, round(h / 2 + 3.5)), "height": h, "chars": [c]} for n, c in chars] + [{"type": "space", "advances": {" ": 2}}]}, open(f"{FONT}/badge_{h}.json", "w"), ensure_ascii=True)
print("badges", len(all_), [n for n, _ in chars])
if len(sys.argv) > 1:
    tint = [0xFFFFFF, 0x38BDF8, 0xF43F5E, 0xC084FC, 0xF472B6, 0x34D399, 0xFBBF24, 0xFDE047, 0x818CF8, 0xFB923C, 0xA5B4FC, 0xF0ABFC, 0xE5E7EB, 0x67E8F9, 0x86EFAC, 0xD946EF]; W = Image.new("RGB", (8 * 72, len(all_) * 72), (28, 20, 44))
    for r, (n, fr) in enumerate(all_.items()):
        t = np.array([(tint[r] >> 16) & 255, (tint[r] >> 8) & 255, tint[r] & 255, 255]) / 255; im = Image.fromarray((np.asarray(sheet(fr, 64), float) * t).astype(np.uint8), "RGBA")
        W.paste(im.resize((8 * 72, 72)), (0, r * 72), im.resize((8 * 72, 72)))
    W.save(sys.argv[1])
