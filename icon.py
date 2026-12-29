"""Draws the app icon: a black leather wallet carrying res/drawable/mark.xml. Needs Pillow. Run: python icon.py"""
import math
import re
from PIL import Image, ImageChops, ImageDraw, ImageFilter
S = 16                      # 1 dp = 16 px, reduced to 4 at the end
N = 108 * S
MARK = re.search(r'pathData="([^"]+)"', open('res/drawable/mark.xml').read()).group(1)

def polygons(d):
    out, x, y = [], 0, 0
    for c, a in re.findall(r'([MLHVCZ])([^MLHVCZ]*)', d):
        v = [float(t) for t in re.findall(r'-?[\d.]+', a)]
        if c == 'M': x, y = v[:2]; out.append([(x, y)]); v = v[2:]; c = 'L'
        if c == 'H': x = v[0]; out[-1].append((x, y))
        elif c == 'V': y = v[0]; out[-1].append((x, y))
        elif c == 'L':
            for i in range(0, len(v), 2): x, y = v[i:i+2]; out[-1].append((x, y))
        elif c == 'C':
            for i in range(0, len(v), 6):
                a, b, c2, d2, e, f = v[i:i+6]
                for k in range(1, 13):
                    t = k / 12; u = 1 - t
                    out[-1].append((u**3*x+3*u*u*t*a+3*u*t*t*c2+t**3*e, u**3*y+3*u*u*t*b+3*u*t*t*d2+t**3*f))
                x, y = e, f
    return out

def rr(box, r):
    m = Image.new('L', (N, N)); ImageDraw.Draw(m).rounded_rectangle([v * S for v in box], r * S, 255); return m

def skin(gain):
    t = Image.open('res/drawable-nodpi/leather_tile.png').convert('RGB')
    t = t.resize((t.width * S // 4, t.height * S // 4), Image.LANCZOS)
    b = Image.new('RGB', (N, N))
    for x in range(0, N, t.width):
        for y in range(0, N, t.height): b.paste(t, (x, y))
    return b.point(lambda v: min(255, int(v * gain)))

def shade(img, mask, dy, blur, a):
    s = ImageChops.offset(mask, 0, int(dy * S)).filter(ImageFilter.GaussianBlur(blur * S)).point(lambda v: v * a // 255)
    layer = Image.new('RGBA', (N, N), (0, 0, 0, 0)); layer.putalpha(s); img.alpha_composite(layer)

def put(img, mask, fill):
    layer = (fill if isinstance(fill, Image.Image) else Image.new('RGB', (N, N), fill)).convert('RGBA')
    layer.putalpha(mask); img.alpha_composite(layer)

def rim(img, mask, a):
    """Light catching the top edge."""
    top = ImageChops.subtract(mask, ImageChops.offset(mask, 0, int(.7 * S))).point(lambda v: v * a // 255)
    put(img, top, (255, 255, 255))

img = Image.new('RGBA', (N, N), (0, 0, 0, 0))
body = (23, 36, 85, 78)
back = rr((23, 33, 85, 76), 6)
shade(img, rr(body, 7), 2.2, 2.2, 120)
put(img, back, skin(1.0)); rim(img, back, 90)
for box, color in (((28, 28.5, 80, 60), '#9FD8B4'), ((28, 32.5, 80, 60), '#F4A9C4')):   # two cards
    m = rr(box, 3.5); shade(img, m, -.3, .8, 110); put(img, m, color)
front = rr((23, 38, 85, 78), 7)
shade(img, front, -.8, 1.1, 170)
put(img, front, skin(1.55)); rim(img, front, 120)
d = ImageDraw.Draw(img)                                                                  # stitching
x0, y0, x1, y1, r = 26, 41, 82, 75, 4.6
pts = []
for cx, cy, a0 in ((x1-r, y0+r, -90), (x1-r, y1-r, 0), (x0+r, y1-r, 90), (x0+r, y0+r, 180)):
    pts += [(cx+r*math.cos(math.radians(a0+k*6)), cy+r*math.sin(math.radians(a0+k*6))) for k in range(16)]
pts.append(pts[0])
fine = []
for (ax, ay), (bx, by) in zip(pts, pts[1:]):
    n = max(1, int(math.hypot(bx-ax, by-ay) / .05)); fine += [(ax+(bx-ax)*k/n, ay+(by-ay)*k/n) for k in range(n)]
total = len(fine) * .05; count = round(total / 4); step = len(fine) / count
for i in range(count):
    seg = fine[int(i*step):int((i+.6)*step)]
    d.line([(x*S, y*S) for x, y in seg], fill='#B5AEA5', width=int(.85*S), joint='curve')
m = Image.new('L', (N, N)); md = ImageDraw.Draw(m); k = 27 / 24
for p in polygons(MARK): md.polygon([((54+(x-12)*k)*S, (58+(y-12)*k)*S) for x, y in p], fill=255)
shade(img, m, .5, .5, 200); put(img, m, (255, 255, 255))
img.resize((432, 432), Image.LANCZOS).save('res/drawable-nodpi/icon_wallet.png', optimize=True)

# Themed (single colour) icon: the wallet silhouette with the mark cut out.
def moved(d):
    out = ''
    for c, a in re.findall(r'([MLHVCZ])([^MLHVCZ]*)', d):
        v = [float(t) for t in re.findall(r'-?[\d.]+', a)]
        fx, fy = (lambda x: 54 + (x - 12) * k), (lambda y: 58 + (y - 12) * k)
        w = [fx(q) for q in v] if c == 'H' else [fy(q) for q in v] if c == 'V' else \
            [fy(q) if i % 2 else fx(q) for i, q in enumerate(v)]
        out += c + ' '.join('%.2f' % q for q in w)
    return out

open('res/drawable/icon_fg.xml', 'w', newline='\n').write(f'''<!-- Written by icon.py -->
<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#FFFFFF" android:pathData="M32,30h44a4,4 0,0 1,4 4v2h-52v-2a4,4 0,0 1,4 -4z"/>
    <path android:fillColor="#FFFFFF" android:fillType="evenOdd" android:pathData="M30,38h48a7,7 0,0 1,7 7v26a7,7 0,0 1,-7 7h-48a7,7 0,0 1,-7 -7v-26a7,7 0,0 1,7 -7z{moved(MARK)}"/>
</vector>
''')
