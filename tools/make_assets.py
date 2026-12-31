"""Draws all textures of Void Visuals (own artwork). Run: python3 tools/make_assets.py"""
import json, math, os
import cairocffi as cairo
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/client/resources/assets/voidvisuals/textures")
SPR = os.path.join(ROOT, "gui/sprites"); GUI = os.path.join(ROOT, "gui"); PART = os.path.join(ROOT, "particle"); ICO = os.path.join(ROOT, "gui/icon")
for d in (SPR, GUI, PART, ICO): os.makedirs(d, exist_ok=True)

def save(path, a, meta=None):
    a = np.clip(a, 0, 1); h, w = a.shape
    img = np.full((h, w, 4), 255, np.uint8); img[..., 3] = np.round(a * 255)
    Image.fromarray(img, "RGBA").save(path)
    if meta: json.dump(meta, open(path + ".mcmeta", "w"))

def sdf(n, r, inset=0.0):
    c = (np.arange(n) + .5) - n / 2; x, y = np.meshgrid(c, c)
    qx = np.abs(x) - (n / 2 - inset - r); qy = np.abs(y) - (n / 2 - inset - r)
    return np.hypot(np.maximum(qx, 0), np.maximum(qy, 0)) + np.minimum(np.maximum(qx, qy), 0) - r

def nine(n, b): return {"gui": {"scaling": {"type": "nine_slice", "width": n, "height": n, "border": b, "stretch_inner": True}}}

for r in (4, 6, 8, 10, 12, 16, 18, 20, 24, 32):
    n = 2 * r + 4; d = sdf(n, r); fill = np.clip(.5 - d, 0, 1); b = r
    save(f"{SPR}/fill_{r}.png", fill, nine(n, b))
    for t in (1, 2): save(f"{SPR}/line{t}_{r}.png", fill * np.clip(d + t + .5, 0, 1), nine(n, b))
    ramp = np.linspace(1, 0, n)
    save(f"{SPR}/fadev_{r}.png", fill * ramp[:, None], nine(n, b))
    save(f"{SPR}/fadeh_{r}.png", fill * ramp[None, ::-1], nine(n, b))
# soft shadow / glow around rounded boxes
n, sp = 96, 32; d = sdf(n, 10, sp); g = np.where(d <= 0, 1, np.exp(-(np.maximum(d, 0) / 13.0) ** 1.25)); edge = np.clip(-sdf(n, 1) / 6, 0, 1)
save(f"{SPR}/glow.png", g * edge, nine(n, 44))
BLUR = {"texture": {"blur": True, "clamp": True}}
n = 256; c = (np.arange(n) + .5) / n * 2 - 1; x, y = np.meshgrid(c, c); rr = np.hypot(x, y); rng = np.random.default_rng(7)
o = np.clip(1 - rr, 0, 1); o = o * o * (3 - 2 * o); save(f"{GUI}/orb.png", o + (rng.random(o.shape) - .5) / 90 * (o > .01), BLUR)
save(f"{GUI}/disc.png", np.clip((1 - rr) * n / 2, 0, 1), BLUR)
save(f"{GUI}/ring.png", np.clip((1 - rr) * n / 2, 0, 1) * np.clip((rr - .88) * n / 2, 0, 1), BLUR)
b = np.exp(-((np.linspace(-1, 1, 64)) / .38) ** 2); save(f"{GUI}/band.png", np.tile(b, (8, 1)), BLUR)
beam = np.exp(-((np.linspace(-1, 1, 64)) / .42) ** 2)[None, :] * (np.linspace(1, 0, 128) ** 1.6)[:, None]; save(f"{GUI}/beam.png", beam, BLUR)
save(f"{GUI}/ramph.png", np.tile(np.linspace(1, 0, 128), (4, 1)), BLUR)

def draw(size, fn, scale=4):
    s = size * scale; surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, s, s); c = cairo.Context(surf); c.scale(s / 24, s / 24)
    c.set_source_rgba(1, 1, 1, 1); c.set_line_width(1.9); c.set_line_cap(cairo.LINE_CAP_ROUND); c.set_line_join(cairo.LINE_JOIN_ROUND); fn(c)
    a = np.ndarray((s, s, 4), np.uint8, surf.get_data())[..., 3].astype(float) / 255
    return a.reshape(size, scale, size, scale).mean((1, 3))

def poly(c, pts, close=False, fill=False):
    c.move_to(*pts[0]); [c.line_to(*p) for p in pts[1:]]
    if close: c.close_path()
    c.fill() if fill else c.stroke()
def circ(c, x, y, r, fill=False): c.new_sub_path(); c.arc(x, y, r, 0, 2 * math.pi); c.fill() if fill else c.stroke()
def rr_(c, x, y, w, h, r=1.6, fill=False):
    c.new_sub_path(); c.arc(x + w - r, y + r, r, -math.pi / 2, 0); c.arc(x + w - r, y + h - r, r, 0, math.pi / 2); c.arc(x + r, y + h - r, r, math.pi / 2, math.pi); c.arc(x + r, y + r, r, math.pi, 1.5 * math.pi); c.close_path()
    c.fill() if fill else c.stroke()
def star(c, x, y, R, r, n, rot=-math.pi / 2, fill=True):
    poly(c, [(x + (R if i % 2 == 0 else r) * math.cos(rot + i * math.pi / n), y + (R if i % 2 == 0 else r) * math.sin(rot + i * math.pi / n)) for i in range(2 * n)], True, fill)
def spark(c, x, y, R, k=.16):
    c.move_to(x, y - R)
    for i in range(4):
        a = -math.pi / 2 + (i + 1) * math.pi / 2; m = a - math.pi / 4
        c.curve_to(x + R * k * math.cos(m), y + R * k * math.sin(m), x + R * k * math.cos(m), y + R * k * math.sin(m), x + R * math.cos(a), y + R * math.sin(a))
    c.close_path(); c.fill()

def home(c): poly(c, [(3, 11), (12, 3.5), (21, 11)]); poly(c, [(5.5, 9.5), (5.5, 20.5), (18.5, 20.5), (18.5, 9.5)]); poly(c, [(10, 20), (10, 14.5), (14, 14.5), (14, 20)])
def grid(c): [rr_(c, x, y, 7, 7) for x in (3.5, 13.5) for y in (3.5, 13.5)]
def sword(c): poly(c, [(20.5, 3.5), (9.5, 14.5)]); poly(c, [(20.5, 3.5), (20, 7.8), (11.2, 16.4)]); poly(c, [(20.5, 3.5), (16.2, 4), (7.6, 12.8)]); poly(c, [(5.5, 12.5), (11.5, 18.5)]); poly(c, [(7.6, 16.4), (3.5, 20.5)])
def layout(c): rr_(c, 3.5, 4, 17, 16, 2); poly(c, [(3.5, 9), (20.5, 9)]); poly(c, [(10, 9), (10, 20)])
def globe(c):
    circ(c, 12, 12, 8.7); poly(c, [(3.5, 12), (20.5, 12)]); c.save(); c.translate(12, 12); c.scale(.45, 1); c.new_sub_path(); c.arc(0, 0, 8.7, 0, 2 * math.pi); c.restore(); c.stroke()
def cube(c): poly(c, [(12, 3), (20, 7.5), (20, 16.5), (12, 21), (4, 16.5), (4, 7.5)], True); poly(c, [(4, 7.5), (12, 12), (20, 7.5)]); poly(c, [(12, 12), (12, 21)])
def wrench(c):
    c.new_sub_path(); c.arc(16, 8, 4.8, -.25, 1.25 * math.pi + .55); c.stroke(); poly(c, [(20.6, 6.8), (17.4, 9.2), (15, 6.8), (17.2, 3.4)]); poly(c, [(12.4, 11.4), (4.5, 19.3)]); c.set_line_width(3.4); poly(c, [(11.6, 12.4), (5, 19)])
def sparkles(c): spark(c, 10, 13, 8); spark(c, 19, 5.5, 3.8); spark(c, 19.5, 18.5, 2.6)
def palette(c):
    c.move_to(12, 3.3); c.curve_to(6.5, 3.3, 3.3, 7.4, 3.3, 12); c.curve_to(3.3, 17, 7.4, 20.7, 12, 20.7); c.curve_to(14.6, 20.7, 14.4, 18.6, 13.6, 17.4); c.curve_to(12.6, 15.7, 13.8, 14.4, 15.4, 14.4); c.line_to(17.6, 14.4); c.curve_to(19.7, 14.4, 20.7, 13.2, 20.7, 11.2); c.curve_to(20.7, 6.6, 16.8, 3.3, 12, 3.3); c.stroke()
    [circ(c, x, y, 1.35, True) for x, y in ((7.4, 11.6), (9.4, 7.6), (13.6, 6.8), (17, 9.6))]
def move(c):
    poly(c, [(12, 3), (12, 21)]); poly(c, [(3, 12), (21, 12)])
    for a in range(4):
        c.save(); c.translate(12, 12); c.rotate(a * math.pi / 2); poly(c, [(-2.6, -6.4), (0, -9), (2.6, -6.4)]); c.restore()
def layers(c): poly(c, [(12, 3.5), (21, 8), (12, 12.5), (3, 8)], True); poly(c, [(3, 12), (12, 16.5), (21, 12)]); poly(c, [(3, 16), (12, 20.5), (21, 16)])
def user(c): circ(c, 12, 8, 4.2); c.new_sub_path(); c.arc(12, 21, 8, math.pi, 2 * math.pi); c.stroke()
def gear(c):
    circ(c, 12, 12, 3.1); n = 8; pts = []
    for i in range(n):
        a = i * 2 * math.pi / n
        for off, r in ((-.27, 6.9), (-.17, 9.3), (.17, 9.3), (.27, 6.9)): pts.append((12 + r * math.cos(a + off), 12 + r * math.sin(a + off)))
    poly(c, pts, True)
def search(c): circ(c, 10.5, 10.5, 6.5); poly(c, [(15.4, 15.4), (20.5, 20.5)])
def close(c): poly(c, [(6, 6), (18, 18)]); poly(c, [(18, 6), (6, 18)])
def back(c): poly(c, [(14.5, 5.5), (8, 12), (14.5, 18.5)])
def right(c): poly(c, [(9.5, 5.5), (16, 12), (9.5, 18.5)])
def up(c): poly(c, [(5.5, 14.5), (12, 8), (18.5, 14.5)])
def down(c): poly(c, [(5.5, 9.5), (12, 16), (18.5, 9.5)])
def plus(c): poly(c, [(12, 5), (12, 19)]); poly(c, [(5, 12), (19, 12)])
def trash(c): poly(c, [(4, 6.5), (20, 6.5)]); poly(c, [(6.3, 6.5), (7.2, 20.5), (16.8, 20.5), (17.7, 6.5)]); poly(c, [(9, 6), (9.6, 3.5), (14.4, 3.5), (15, 6)])
def gauge(c): c.new_sub_path(); c.arc(12, 14, 8.6, math.pi * .85, math.pi * 2.15); c.stroke(); poly(c, [(12, 14), (16, 9.2)]); circ(c, 12, 14, 1.5, True)
def reset(c): c.new_sub_path(); c.arc(12, 12.5, 7.6, -math.pi * .8, math.pi * .85); c.stroke(); poly(c, [(4.6, 4), (5.2, 9), (10.2, 8.4)])
def logo(c): star(c, 12, 12.8, 11, 4.9, 5)
def cursor(c): poly(c, [(5, 3.5), (19, 11.5), (12.6, 13.2), (9.6, 19.4)], True)
def badge(c): star(c, 12, 12, 10, 8.3, 12, fill=False); poly(c, [(8, 12.4), (11, 15.2), (16.2, 9.4)])
def info(c): circ(c, 12, 12, 8.8); circ(c, 12, 7.8, 1.25, True); poly(c, [(12, 11.4), (12, 16.8)])
def bell(c):
    c.move_to(5, 17); c.curve_to(7, 15, 6.6, 12, 7, 9.6); c.curve_to(7.6, 3.6, 16.4, 3.6, 17, 9.6); c.curve_to(17.4, 12, 17, 15, 19, 17); c.close_path(); c.stroke(); c.new_sub_path(); c.arc(12, 18.4, 2.3, .15, math.pi - .15); c.stroke()
def share(c): circ(c, 6, 12, 2.6); circ(c, 17.5, 5.8, 2.6); circ(c, 17.5, 18.2, 2.6); poly(c, [(8.3, 10.8), (15.2, 7)]); poly(c, [(8.3, 13.2), (15.2, 17)])
def disk(c): poly(c, [(4, 4), (16.5, 4), (20, 7.5), (20, 20), (4, 20)], True); rr_(c, 7.6, 12.5, 8.8, 7.5, .6); poly(c, [(8, 4), (8, 8.4), (14.6, 8.4), (14.6, 4)])
def clock(c): circ(c, 12, 12, 8.8); poly(c, [(12, 6.8), (12, 12), (15.8, 14)])
def lock(c): rr_(c, 5, 10.5, 14, 10, 2); c.new_sub_path(); c.arc(12, 9.5, 4.4, math.pi, 2 * math.pi); c.stroke(); poly(c, [(12, 14), (12, 17)])
def warn(c): poly(c, [(12, 3.6), (21, 19.6), (3, 19.6)], True); poly(c, [(12, 9.4), (12, 13.8)]); circ(c, 12, 16.7, 1.1, True)
def chart(c): poly(c, [(4, 4), (4, 20), (20.5, 20)]); poly(c, [(7, 15.6), (10.6, 10.6), (13.8, 13.2), (19.4, 6.4)])
def bolticon(c): poly(c, [(13.4, 3), (5.8, 13.2), (11.2, 13.2), (10, 21), (18.2, 10.4), (12.8, 10.4)], True)
def line(c): poly(c, [(4, 18), (9, 8), (14, 14), (20, 5)]); circ(c, 4, 18, 1.5, True); circ(c, 9, 8, 1.5, True); circ(c, 14, 14, 1.5, True); circ(c, 20, 5, 1.5, True)
def keyboard(c): rr_(c, 2.6, 6, 18.8, 12, 2); [circ(c, x, 10, .9, True) for x in (6.6, 10.2, 13.8, 17.4)]; poly(c, [(8, 14.4), (16, 14.4)])
def image(c): rr_(c, 3.4, 4.6, 17.2, 14.8, 2); circ(c, 8.6, 9.4, 1.6); poly(c, [(4.4, 17.4), (9.6, 13), (12.4, 15.4), (15.8, 11.4), (19.8, 15.4)])
def font(c): poly(c, [(5, 19.5), (11.6, 4.5), (12.4, 4.5), (19, 19.5)]); poly(c, [(7.6, 14), (16.4, 14)])
for name, f in dict(badge=badge, info=info, bell=bell, share=share, disk=disk, clock=clock, lock=lock, warn=warn, chart=chart, bolt=bolticon, line=line, keyboard=keyboard, image=image, font=font, home=home, grid=grid, sword=sword, layout=layout, globe=globe, cube=cube, wrench=wrench, sparkles=sparkles, palette=palette, move=move, layers=layers, user=user, gear=gear, search=search, close=close, back=back, right=right, up=up, down=down, plus=plus, trash=trash, gauge=gauge, reset=reset, logo=logo, cursor=cursor).items():
    save(f"{ICO}/{name}.png", draw(64, f), BLUR)

def soft(a, k=.35):
    s = a.shape[0]; f = np.fft.fft2(a, (s * 2, s * 2)); g = np.exp(-((np.arange(s * 2) - s) / 2.4) ** 2 / 2); g /= g.sum(); G = np.fft.fft2(np.outer(g, g)); b = np.real(np.fft.ifft2(f * G)); b = np.roll(b, (-s, -s), (0, 1))[:s, :s]
    return np.clip(a + b * k, 0, 1)
def heart(c): c.move_to(12, 19.5); c.curve_to(2, 13, 4, 5, 8.4, 5); c.curve_to(10.6, 5, 11.6, 6.4, 12, 7.6); c.curve_to(12.4, 6.4, 13.4, 5, 15.6, 5); c.curve_to(20, 5, 22, 13, 12, 19.5); c.fill()
def bolt(c): poly(c, [(13.5, 2.5), (5.5, 13), (11, 13), (9, 21.5), (18.5, 10), (12.6, 10), (15.5, 2.5)], True, True)
def petal(c): c.move_to(12, 3); c.curve_to(20, 8, 18, 17, 12, 21); c.curve_to(6, 17, 4, 8, 12, 3); c.fill()
def snow(c):
    for i in range(6):
        c.save(); c.translate(12, 12); c.rotate(i * math.pi / 3); poly(c, [(0, 0), (0, -9)]); poly(c, [(-2.6, -8.4), (0, -5.8), (2.6, -8.4)]); c.restore()
def moon(c): c.new_sub_path(); c.arc(12, 12, 8.5, .35, 2 * math.pi - 1.4); c.curve_to(9, 7, 11, 16, 20, 15); c.close_path(); c.fill()
def diamond(c): poly(c, [(12, 3), (18.5, 12), (12, 21), (5.5, 12)], True, True)
parts = dict(sparkle=lambda c: spark(c, 12, 12, 10.5), star=lambda c: star(c, 12, 12.6, 9.6, 4.4, 5), heart=heart, diamond=diamond, bolt=bolt, petal=petal, snow=snow, moon=moon, circle=lambda c: circ(c, 12, 12, 8.4))
for name, f in parts.items(): save(f"{PART}/{name}.png", soft(draw(32, f)))
n = 32; c = (np.arange(n) + .5) / n * 2 - 1; x, y = np.meshgrid(c, c); o = np.clip(1 - np.hypot(x, y), 0, 1); save(f"{PART}/orb.png", np.clip(o * o * 1.7, 0, 1)); save(f"{PART}/soft.png", o ** 2 * .8)
print("ok", sum(len(f) for _, _, f in os.walk(ROOT)))
