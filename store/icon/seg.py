import math, io, cairosvg
from PIL import Image, ImageFilter, ImageChops

S = 512
SEGS = {'0':'abcdef','1':'bc','2':'abged','3':'abgcd','4':'fgbc','5':'afgcd','6':'afgedc','7':'abc','8':'abcdefg','9':'abcfgd'}

def hseg(x1, x2, y, t):
    return [(x1, y), (x1+t/2, y-t/2), (x2-t/2, y-t/2), (x2, y), (x2-t/2, y+t/2), (x1+t/2, y+t/2)]
def vseg(x, y1, y2, t):
    return [(x, y1), (x+t/2, y1+t/2), (x+t/2, y2-t/2), (x, y2), (x-t/2, y2-t/2), (x-t/2, y1+t/2)]

def digit_polys(ch, x0, y0, w, h, t, slant=8, gap=None, which=None, tc=None):
    gp = t*0.18 if gap is None else gap
    L, R, T, M, B = t/2, w-t/2, t/2, h/2, h-t/2
    d = t if tc is None else tc
    segs = {
        'a': hseg(L+gp, R-gp, T, d), 'd': hseg(L+gp, R-gp, B, d), 'g': hseg(L+gp, R-gp, M, d),
        'f': vseg(L, T+gp, M-gp, d), 'b': vseg(R, T+gp, M-gp, d),
        'e': vseg(L, M+gp, B-gp, d), 'c': vseg(R, M+gp, B-gp, d),
    }
    k = math.tan(math.radians(slant))
    out = []
    for s in (which if which is not None else SEGS[ch]):
        out.append([(x0 + x + (h - y)*k, y0 + y) for x, y in segs[s]])
    return out

def tick(x0, y0, w, h, slant=8):
    k = math.tan(math.radians(slant))
    pts = [(0,0),(w,0),(w*0.55,h),(-w*0.1,h)]
    return [[(x0+x+(h-y)*k, y0+y) for x,y in pts]]

def poly_svg(polys, fill, opacity=1, extra=''):
    return ''.join(f'<polygon points="{" ".join(f"{x:.2f},{y:.2f}" for x,y in p)}" fill="{fill}" fill-opacity="{opacity}" {extra}/>' for p in polys)

def svg(body, defs=''):
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="{S}" height="{S}" viewBox="0 0 {S} {S}"><defs>{defs}</defs>{body}</svg>'

def render(body, defs='', size=S):
    png = cairosvg.svg2png(bytestring=svg(body, defs).encode(), output_width=size, output_height=size)
    return Image.open(io.BytesIO(png)).convert('RGBA')

def glow(layer, radius, strength=1.0):
    g = layer.filter(ImageFilter.GaussianBlur(radius))
    if strength != 1.0:
        a = g.getchannel('A').point(lambda v: min(255, int(v*strength)))
        g.putalpha(a)
    return g

def comp(*layers):
    base = layers[0].copy()
    for l in layers[1:]:
        base = Image.alpha_composite(base, l)
    return base

def led_layers(polys, core_polys=None, color='#FF9334', glow_color='#FF6A10', wide_r=28, wide_s=4.5, tight_r=8, tight_s=3.0):
    """Lit LED: wide soft bloom, tight halo, body with a soft hot centre."""
    gl = render(poly_svg(polys, glow_color))
    wide = glow(gl, wide_r, wide_s)
    tight = glow(gl, tight_r, tight_s)
    body = glow(render(poly_svg(polys, color)), 0.9, 1.15)
    layers = [wide, tight, body]
    if core_polys:
        core = render(poly_svg(core_polys, '#FFD7A6', 0.55))
        layers.append(glow(core, 4.0, 1.3))
    return layers
