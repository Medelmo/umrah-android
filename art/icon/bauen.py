"""Setzt Nachthimmel, leuchtenden Bogen, Marmor und Kaaba zusammen. Aufruf: python bauen.py [schreiben]"""
import sys, os, math, numpy as np
from PIL import Image, ImageDraw, ImageFilter
H = os.path.dirname(os.path.abspath(__file__)); O = os.path.join(H, 'out'); RES = os.path.join(H, '..', '..', 'app', 'src', 'main', 'res')
N = 1024; Q = 3   # Q: Kantenglaettung

def verlauf(n, stops):
    y = np.linspace(0, 1, n); return Image.fromarray(np.stack([np.interp(y, [s[0] for s in stops], [s[1][i] for s in stops]) for i in range(3)], 1)[:, None, :].repeat(n, 1).astype('uint8')).convert('RGBA')
def bogen(w, spring, boden, n=N * Q):
    """Spitzbogen um die Mitte; Masse in Anteilen des Bildes."""
    r = w / 2; R = r * 1.36; cx = R - r; top = math.acos(cx / R)
    l = [(.5 + cx - R * math.cos(top * i / 60), spring - R * math.sin(top * i / 60)) for i in range(61)]
    pts = [(.5 - r, boden)] + l + [(1 - x, y) for x, y in l[::-1]] + [(.5 + r, boden)]
    m = Image.new('L', (n, n), 0); ImageDraw.Draw(m).polygon([(x * n, y * n) for x, y in pts], 255); return m.resize((N, N), Image.LANCZOS)
def leucht(m, blur, k):
    q = m.resize((N // 4, N // 4)).filter(ImageFilter.GaussianBlur(blur / 4)).resize((N, N), Image.BICUBIC); return q.point(lambda v: int(v * k))
def flaeche(col, m):
    i = Image.new('RGBA', (N, N), col + (0,)); i.putalpha(m); return i
def stern(d, x, y, r):
    p = []; n = N * Q
    for i in range(8): a = math.pi / 4 * i; q = r if i % 2 == 0 else r * .28; p.append(((x + q * math.sin(a)) * n, (y - q * math.cos(a)) * n))
    d.polygon(p, 255)
def hinten():
    b = verlauf(N, [(0, (7, 20, 58)), (.35, (14, 42, 98)), (.62, (24, 78, 130)), (1, (9, 34, 78))])
    aussen, gold, innen = bogen(.500, .535, .70), bogen(.480, .535, .70), bogen(.440, .535, .70)
    b.alpha_composite(flaeche((255, 176, 70), leucht(aussen, 60, .55)))
    s = Image.new('L', (N * Q, N * Q), 0); d = ImageDraw.Draw(s)
    for x, y, r in ((.255, .325, .016), (.735, .300, .013), (.300, .245, .008), (.672, .215, .008), (.222, .430, .007), (.775, .415, .008)): stern(d, x, y, r)
    b.alpha_composite(flaeche((255, 232, 176), s.resize((N, N), Image.LANCZOS)))
    b.paste(verlauf(N, [(.2, (255, 232, 160)), (.45, (240, 170, 60)), (.72, (176, 98, 22))]), (0, 0), aussen)
    b.paste((74, 34, 20, 255), (0, 0), gold)
    b.paste(verlauf(N, [(.20, (88, 168, 214)), (.40, (255, 226, 160)), (.58, (255, 190, 96)), (.74, (246, 150, 70))]), (0, 0), innen)
    e = Image.new('L', (N, N), 0); ImageDraw.Draw(e).ellipse((.24 * N, .62 * N, .76 * N, .86 * N), 255); b.alpha_composite(flaeche((90, 170, 220), leucht(e, 80, .45)))
    b.alpha_composite(Image.open(f'{O}/hinten.png').convert('RGBA').resize((N, N), Image.LANCZOS)); return b
def vorn(): return Image.open(f'{O}/vorn.png').convert('RGBA').resize((N, N), Image.LANCZOS)
def maske(n, k):
    m = Image.new('L', (n * 4, n * 4), 0); d = ImageDraw.Draw(m); b = (0, 0, n * 4 - 1, n * 4 - 1)
    d.ellipse(b, 255) if k == 'kreis' else d.rounded_rectangle(b, n * 4 * .30, 255); return m.resize((n, n), Image.LANCZOS)
if __name__ == '__main__':
    h, f = hinten(), vorn(); ganz = Image.alpha_composite(h, f); a = N // 6; c = ganz.crop((a, a, N - a, N - a))   # sichtbare 72 von 108 dp
    P = Image.new('RGB', (1180, 400), (120, 130, 140)); x = 10
    for k, n in (('kreis', 360), ('squircle', 360), ('squircle', 144), ('kreis', 96), ('kreis', 48), ('squircle', 48)): P.paste(c.resize((n, n), Image.LANCZOS).convert('RGB'), (x, 20), maske(n, k)); x += n + 14
    P.save(f'{O}/vorschau.png')
    if 'schreiben' in sys.argv:
        for q, n in (('mdpi', 108), ('hdpi', 162), ('xhdpi', 216), ('xxhdpi', 324), ('xxxhdpi', 432)):
            os.makedirs(f'{RES}/mipmap-{q}', exist_ok=True)
            h.convert('RGB').resize((n, n), Image.LANCZOS).save(f'{RES}/mipmap-{q}/ic_launcher_back.webp', quality=92, method=6)
            f.resize((n, n), Image.LANCZOS).save(f'{RES}/mipmap-{q}/ic_launcher_front.webp', quality=92, method=6)
        c.resize((512, 512), Image.LANCZOS).convert('RGB').save(f'{H}/icon_store_512.png')
