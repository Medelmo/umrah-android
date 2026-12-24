"""Wandelt die fertigen Bilder in kleine WebP-Dateien fuer die App um: python pack.py <app/src/main>"""
import sys, os
from PIL import Image
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out', '')
R = sys.argv[1]; os.makedirs(f'{R}/res/drawable-nodpi', exist_ok=True); os.makedirs(f'{R}/assets/kaaba', exist_ok=True)
total = 0
def save(im, p, q):
    global total
    im.save(p, 'WEBP', quality=q, alpha_quality=85, method=6); total += os.path.getsize(p)
for n in ('tawaf', 'sai', 'ihram', 'miqat', 'zamzam', 'hair'):
    im = Image.open(f'{OUT}{n}_final.png').convert('RGBA')
    if n == 'sai': im = im.crop((0, 120, 1080, 520))
    if n not in ('sai', 'tawaf'): im = im.crop(im.getbbox())  # die beiden haben Wege mit festen Koordinaten
    save(im, f'{R}/res/drawable-nodpi/guide_{n}.webp', 82)
for i in range(36):
    save(Image.open(f'{OUT}spin/{i:02d}.png').convert('RGBA').crop((0, 30, 480, 447)), f'{R}/assets/kaaba/{i:02d}.webp', 74)
print(total // 1024, 'KB')
