"""
Builds the Dateback icon ("Stamped print"): a dusk photo print, tilted, with the orange
LED date burned into its corner.

Writes:
  store/icon/play_icon_512.png                     Play listing icon (full bleed, 32-bit)
  app/src/main/res/mipmap-*/ic_launcher_*.png      adaptive icon layers per density
Run from the repo root: python3 store/icon/make_icon.py   (needs cairosvg and Pillow)
"""
import math, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from seg import *

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))

def date_polys(x, y, h, t, tc=None):
    w = h*0.56
    polys = [] if tc else tick(x, y, t*0.62, h*0.30)
    gx = x + t*1.25
    for ch in '98':
        polys += digit_polys(ch, gx, y, w, h, t, tc=tc, gap=t*0.22)
        gx += w + t*1.6
    return polys

def background():
    return render('''
<rect width="512" height="512" fill="url(#bg)"/>
<circle cx="380" cy="420" r="300" fill="url(#warm)"/>''', '''
<linearGradient id="bg" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#1E1A22"/><stop offset="1" stop-color="#0C0A09"/></linearGradient>
<radialGradient id="warm"><stop offset="0" stop-color="#FF7A1A" stop-opacity="0.22"/><stop offset="1" stop-color="#FF7A1A" stop-opacity="0"/></radialGradient>''')

cx, cy, W, H = 256, 250, 336, 376
x0, y0 = cx - W/2, cy - H/2
border = 20
px0, py0, pw, ph = x0+border, y0+border, W-2*border, H-2*border
ROT = -7
rot = f'rotate({ROT} {cx} {cy})'

def rot_pts(polys):
    a = math.radians(ROT); c, s = math.cos(a), math.sin(a)
    return [[(cx + (x-cx)*c - (y-cy)*s, cy + (x-cx)*s + (y-cy)*c) for x, y in p] for p in polys]

H_D, T_D = 108, 14
DX, DY = px0 + pw - 2*(H_D*0.56) - T_D*3.2 - 30, py0 + ph - H_D - 26

def foreground():
    """The print with its shadow and the lit date, on a clear layer."""
    shadow = glow(render(f'<g transform="{rot}"><rect x="{x0}" y="{y0+14}" width="{W}" height="{H}" rx="10" fill="#000" fill-opacity="0.75"/></g>'), 16)
    stars = ''.join(f'<circle cx="{px0+pw*x}" cy="{py0+ph*y}" r="{r}" fill="#FFF6E6" fill-opacity="{o}"/>' for x, y, r, o in
                    [(0.18,0.12,1.6,0.8),(0.42,0.07,1.2,0.6),(0.7,0.16,1.8,0.85),(0.86,0.08,1.2,0.55),(0.58,0.26,1.1,0.5),(0.12,0.3,1.1,0.45),(0.9,0.33,1.3,0.5)])
    printl = render(f'''
<g transform="{rot}">
  <rect x="{x0}" y="{y0}" width="{W}" height="{H}" rx="10" fill="url(#paper)"/>
  <clipPath id="ph"><rect x="{px0}" y="{py0}" width="{pw}" height="{ph}" rx="3"/></clipPath>
  <g clip-path="url(#ph)">
    <rect x="{px0}" y="{py0}" width="{pw}" height="{ph}" fill="url(#sky)"/>
    {stars}
    <circle cx="{px0+pw*0.34}" cy="{py0+ph*0.58}" r="58" fill="url(#sun)"/>
    <path d="M{px0} {py0+ph*0.66} C {px0+pw*0.18} {py0+ph*0.57}, {px0+pw*0.36} {py0+ph*0.62}, {px0+pw*0.52} {py0+ph*0.60} S {px0+pw*0.86} {py0+ph*0.52}, {px0+pw} {py0+ph*0.57} L {px0+pw} {py0+ph} L {px0} {py0+ph} Z" fill="#2A1A22"/>
    <path d="M{px0} {py0+ph*0.76} C {px0+pw*0.3} {py0+ph*0.68}, {px0+pw*0.6} {py0+ph*0.80}, {px0+pw} {py0+ph*0.70} L {px0+pw} {py0+ph} L {px0} {py0+ph} Z" fill="#140D10"/>
    <rect x="{px0}" y="{py0}" width="{pw}" height="{ph}" fill="url(#vig)"/>
  </g>
  <rect x="{px0}" y="{py0}" width="{pw}" height="{ph}" rx="3" fill="none" stroke="#000" stroke-opacity="0.18" stroke-width="2"/>
</g>''', '''
<linearGradient id="paper" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FBF7EF"/><stop offset="1" stop-color="#E9E2D4"/></linearGradient>
<linearGradient id="sky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#2D3570"/><stop offset="0.38" stop-color="#7A4A86"/><stop offset="0.6" stop-color="#E8795A"/><stop offset="0.75" stop-color="#F6B76A"/></linearGradient>
<radialGradient id="sun"><stop offset="0" stop-color="#FFF1C9"/><stop offset="0.45" stop-color="#FFD08A"/><stop offset="1" stop-color="#FFB060" stop-opacity="0"/></radialGradient>
<radialGradient id="vig" cx="0.5" cy="0.45" r="0.75"><stop offset="0.6" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity="0.35"/></radialGradient>''')
    lit = rot_pts(date_polys(DX, DY, H_D, T_D))
    core = rot_pts(date_polys(DX, DY, H_D, T_D, tc=T_D*0.5))
    clear = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    leds = comp(clear, *led_layers(lit, core))
    # The date glow stays on the print: clip it to the print's outline.
    mask = render(f'<g transform="{rot}"><rect x="{x0}" y="{y0}" width="{W}" height="{H}" rx="10" fill="#fff"/></g>').getchannel('A')
    leds.putalpha(ImageChops.multiply(leds.getchannel('A'), mask))
    return comp(clear, shadow, printl, leds)

def monochrome():
    """One-colour layer for themed icons: the print's frame, the sun and a bold date."""
    h, t = H_D*1.38, T_D*1.6
    x, y = px0 + pw - 2*(h*0.56) - t*3.2 - 14, py0 + ph - h - 18
    lit = rot_pts(date_polys(x, y, h, t))
    return render(f'''
<g transform="{rot}">
  <rect x="{x0+12}" y="{y0+12}" width="{W-24}" height="{H-24}" rx="14" fill="none" stroke="#fff" stroke-width="24"/>
  <circle cx="{px0+pw*0.28}" cy="{py0+ph*0.30}" r="34" fill="#fff"/>
</g>{poly_svg(lit, "#fff")}''')

def scaled(layer, k):
    """Shrink a 512 layer about its centre, for the adaptive icon's safe zone."""
    n = round(S*k)
    small = layer.resize((n, n), Image.LANCZOS)
    out = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    out.alpha_composite(small, ((S-n)//2, (S-n)//2))
    return out

if __name__ == '__main__':
    bg, fg = background(), foreground()
    play = comp(bg, fg).convert('RGBA')
    play.save(os.path.join(ROOT, 'store/icon/play_icon_512.png'))
    # Adaptive layers are 108 dp; launchers show about the middle 72 dp, so the print
    # is shrunk until its corners sit inside that circle.
    K = 0.6
    fg_a, mono_a = scaled(fg, K), scaled(monochrome(), K)
    big = 432 * 2  # supersample, then step down per density
    for dpi, px in {'mdpi': 108, 'hdpi': 162, 'xhdpi': 216, 'xxhdpi': 324, 'xxxhdpi': 432}.items():
        d = os.path.join(ROOT, f'app/src/main/res/mipmap-{dpi}')
        os.makedirs(d, exist_ok=True)
        for name, layer in (('background', bg), ('foreground', fg_a), ('monochrome', mono_a)):
            layer.resize((px, px), Image.LANCZOS).save(os.path.join(d, f'ic_launcher_{name}.png'), optimize=True)
    print('ok')
