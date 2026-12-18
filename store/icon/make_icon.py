"""Run: python3 store/icon/make_icon.py <out dir> (needs pip install cairosvg).
Builds the launcher icon: SVG previews, Play PNG and Android vector drawables from one shape list."""
import math, sys, os
OUT = sys.argv[1] if len(sys.argv) > 1 else '/home/claude/icon-gen/out'
os.makedirs(OUT, exist_ok=True)

ORANGE = '#FF8A2B'
# ---- 7-segment geometry (slanted, DSEG-like) -------------------------------------------
SLANT = math.tan(math.radians(8))
def seg_polys(x, y, w, h, t, g=0.9):
    """Hexagon segments of one digit cell, top-left (x,y). Returns dict name->points."""
    m = y + h / 2
    def hseg(cy, x0, x1):
        return [(x0 + g, cy), (x0 + g + t / 2, cy - t / 2), (x1 - g - t / 2, cy - t / 2), (x1 - g, cy), (x1 - g - t / 2, cy + t / 2), (x0 + g + t / 2, cy + t / 2)]
    def vseg(cx, y0, y1):
        return [(cx, y0 + g), (cx + t / 2, y0 + g + t / 2), (cx + t / 2, y1 - g - t / 2), (cx, y1 - g), (cx - t / 2, y1 - g - t / 2), (cx - t / 2, y0 + g + t / 2)]
    L, R = x + t / 2, x + w - t / 2
    T, B = y + t / 2, y + h - t / 2
    s = {
        'a': hseg(T, L, R), 'g': hseg(m, L, R), 'd': hseg(B, L, R),
        'f': vseg(L, T, m), 'b': vseg(R, T, m), 'e': vseg(L, m, B), 'c': vseg(R, m, B),
    }
    # slant around the cell's vertical middle
    def sl(p):
        return (p[0] + (m - p[1]) * SLANT, p[1])
    return {k: [sl(p) for p in v] for k, v in s.items()}

DIGITS = {'9': 'abcdfg', '8': 'abcdefg'}
def path_of(points):
    return 'M' + ' L'.join(f'{px:.2f},{py:.2f}' for px, py in points) + ' Z'

W, H, T = 18.5, 33.0, 5.0
GAP = 4.5
TICK_W = 4.6
total = TICK_W + 3.4 + W + GAP + W
x0 = 54 - total / 2 - 0.5
y0 = 54 - H / 2 + 2.0
lit, ghost = [], []
# year tick: a slanted bar, top-left
tx, ty = x0, y0
tk = 11.0
mid = y0 + H / 2
def _sl(px, py):
    return (px + (mid - py) * SLANT * 1.9, py)
tick = [_sl(tx + 0.6, ty + 0.9), _sl(tx + TICK_W, ty + 0.9), _sl(tx + TICK_W - 1.6, ty + tk), _sl(tx + 0.6, ty + tk)]
lit.append(path_of(tick))
cx = x0 + TICK_W + 3.4
for ch in "98":
    segs = seg_polys(cx, y0, W, H, T)
    for k, pts in segs.items():
        (lit if k in DIGITS[ch] else ghost).append(path_of(pts))
    cx += W + GAP
LIT = ' '.join(lit)
GHOST = ' '.join(ghost)

# viewfinder corner brackets (digicam screen OSD)
def brackets(a=30.5, b=77.5, l=7.5):
    return [
        f'M{a},{a + l} L{a},{a} L{a + l},{a}',
        f'M{b - l},{a} L{b},{a} L{b},{a + l}',
        f'M{a},{b - l} L{a},{b} L{a + l},{b}',
        f'M{b - l},{b} L{b},{b} L{b},{b - l}',
    ]
BR = ' '.join(brackets())

HILLS = 'M0,84 C14,79 24,77 36,79.5 C48,82 56,76.5 70,75.5 C84,74.6 96,78.5 108,80.5 L108,108 L0,108 Z'

# ---- layers as (kind, data) ------------------------------------------------------------
background = [
    ('rect_lin', dict(stops=[(0, '#FF221A2B'), (0.55, '#FF2B1C24'), (1, '#FF120E0D')], y0=0, y1=108)),
    ('ellipse_rad', dict(cx=50, cy=82, r=52, stops=[(0, '#E6C9622E'), (0.35, '#8A9A4128'), (0.7, '#2E4A2230'), (1, '#00000000')])),
    ('path', dict(d=HILLS, fill='#FF0D0B0A')),
]
foreground = [
    ('ellipse_rad', dict(cx=54, cy=56, r=32, stops=[(0, '#73FF7A1F'), (0.5, '#2EFF7A1F'), (1, '#00FF7A1F')])),
    ('path', dict(d=LIT, fill='#00000000', stroke='#26FF8A2B', sw=6.5)),
    ('path', dict(d=GHOST, fill='#1FFF8A2B')),
    ('path', dict(d=LIT, fill='#00000000', stroke='#4DFF8A2B', sw=3.2)),
    ('path', dict(d=LIT, fill='#FFFF8A2B')),
    ('path', dict(d=LIT, fill='#00000000', stroke='#80FFC58A', sw=0.9, inner=True)),
    ('path', dict(d=BR, fill='#00000000', stroke='#E6F2EEE6', sw=2.4, cap='round')),
]
mono = [
    ('path', dict(d=LIT, fill='#FFFFFFFF')),
    ('path', dict(d=BR, fill='#00000000', stroke='#FFFFFFFF', sw=2.4, cap='round')),
]

def argb_to_svg(c):
    a = int(c[1:3], 16) / 255
    return '#' + c[3:], a

def svg_layer(shapes, gid):
    defs, body = [], []
    for i, (kind, d) in enumerate(shapes):
        if kind in ('rect_lin', 'ellipse_rad'):
            gidn = f'{gid}{i}'
            stops = ''.join(f'<stop offset="{o}" stop-color="{argb_to_svg(c)[0]}" stop-opacity="{argb_to_svg(c)[1]:.3f}"/>' for o, c in d['stops'])
            if kind == 'rect_lin':
                defs.append(f'<linearGradient id="{gidn}" gradientUnits="userSpaceOnUse" x1="0" y1="{d["y0"]}" x2="0" y2="{d["y1"]}">{stops}</linearGradient>')
                body.append(f'<rect width="108" height="108" fill="url(#{gidn})"/>')
            else:
                defs.append(f'<radialGradient id="{gidn}" gradientUnits="userSpaceOnUse" cx="{d["cx"]}" cy="{d["cy"]}" r="{d["r"]}">{stops}</radialGradient>')
                body.append(f'<circle cx="{d["cx"]}" cy="{d["cy"]}" r="{d["r"]}" fill="url(#{gidn})"/>')
        else:
            fc, fa = argb_to_svg(d['fill'])
            attrs = f'd="{d["d"]}" fill="{fc}" fill-opacity="{fa:.3f}"'
            if 'stroke' in d:
                sc, sa = argb_to_svg(d['stroke'])
                attrs += f' stroke="{sc}" stroke-opacity="{sa:.3f}" stroke-width="{d["sw"]}" stroke-linejoin="round" stroke-linecap="{d.get("cap", "butt")}"'
            body.append(f'<path {attrs}/>')
    return '<defs>' + ''.join(defs) + '</defs>' + ''.join(body)

def svg(layers, size=108, mask=None):
    inner = ''.join(svg_layer(l, f'g{j}_') for j, l in enumerate(layers))
    clip = ''
    if mask == 'circle':
        clip = '<clipPath id="m"><circle cx="54" cy="54" r="36"/></clipPath>'
        inner = f'<g clip-path="url(#m)">{inner}</g>'
        vb = '18 18 72 72'
    elif mask == 'squircle':
        clip = '<clipPath id="m"><rect x="18" y="18" width="72" height="72" rx="22"/></clipPath>'
        inner = f'<g clip-path="url(#m)">{inner}</g>'
        vb = '18 18 72 72'
    else:
        vb = '0 0 108 108'
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="{vb}"><defs>{clip}</defs>{inner}</svg>'

def vd_layer(shapes):
    out = []
    for kind, d in shapes:
        if kind in ('rect_lin', 'ellipse_rad'):
            items = ''.join(f'\n                    <item android:color="{c}" android:offset="{o}" />' for o, c in d['stops'])
            if kind == 'rect_lin':
                pd = 'M0,0 L108,0 L108,108 L0,108 Z'
                grad = f'<gradient android:type="linear" android:startX="0" android:startY="{d["y0"]}" android:endX="0" android:endY="{d["y1"]}">{items}\n                </gradient>'
            else:
                cx, cy, r = d['cx'], d['cy'], d['r']
                pd = f'M{cx - r},{cy} a{r},{r} 0 1,0 {2 * r},0 a{r},{r} 0 1,0 {-2 * r},0 Z'
                grad = f'<gradient android:type="radial" android:centerX="{cx}" android:centerY="{cy}" android:gradientRadius="{r}">{items}\n                </gradient>'
            out.append(f'''    <path android:pathData="{pd}">
        <aapt:attr name="android:fillColor">
                {grad}
        </aapt:attr>
    </path>''')
        else:
            a = [f'android:pathData="{d["d"]}"']
            if d['fill'] != '#00000000':
                a.append(f'android:fillColor="{d["fill"]}"')
            if 'stroke' in d:
                a += [f'android:strokeColor="{d["stroke"]}"', f'android:strokeWidth="{d["sw"]}"', 'android:strokeLineJoin="round"', f'android:strokeLineCap="{d.get("cap", "butt")}"']
            out.append('    <path\n        ' + '\n        '.join(a) + ' />')
    return '\n'.join(out)

def vd(shapes, comment):
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- {comment} -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
{vd_layer(shapes)}
</vector>
'''

import cairosvg
cairosvg.svg2png(bytestring=svg([background, foreground], 432).encode(), write_to=f'{OUT}/full.png')
for m in ('circle', 'squircle'):
    for s in (48, 96, 192):
        cairosvg.svg2png(bytestring=svg([background, foreground], s, m).encode(), write_to=f'{OUT}/{m}_{s}.png')
cairosvg.svg2png(bytestring=svg([mono], 192, 'circle').encode(), write_to=f'{OUT}/mono.png', background_color='#3A5A40')
# Play icon: full bleed square, 512 px (Play applies its own corner mask).
play = f'<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="18 18 72 72">' + svg_layer(background, 'pb') + svg_layer(foreground, 'pf') + '</svg>'
cairosvg.svg2png(bytestring=play.encode(), write_to=f'{OUT}/play_icon_512.png')
open(f'{OUT}/ic_launcher_background.xml', 'w').write(vd(background, 'A dusk photo: warm sky over dark hills, the scene the date is burned into.'))
open(f'{OUT}/ic_launcher_foreground.xml', 'w').write(vd(foreground, "The orange LED date of a film camera's date back ('98), inside a digicam viewfinder's corner marks."))
open(f'{OUT}/ic_launcher_monochrome.xml', 'w').write(vd(mono, 'Themed icon: the date and the viewfinder marks in one colour.'))
print('ok')
