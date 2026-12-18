"""«Әуен каталогы» иконкасы: Montserrat Bold «Ә» + превью сақинасы.
Шығарады: adaptive-icon векторлары (foreground, background, monochrome) және API 24–25 үшін webp."""
import sys, os
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.boundsPen import BoundsPen
from PIL import Image, ImageDraw, ImageFont

FONT, RES, PREVIEW = sys.argv[1], sys.argv[2], sys.argv[3]
INK, PAPER, TRACK = "#121212", "#F2EFEA", "#3A3835"   # DESIGN.md: Ink(light)=фон, Ink(dark)=әріп
GLYPH_H = 30.0                                        # dp, 108 dp кенепте
R, STROKE = 27.0, 3.5                                 # сақина: 66 dp қауіпсіз аймақтың ішінде

f = TTFont(FONT)
gname = f.getBestCmap()[0x04D8]  # Ә
gs = f.getGlyphSet()
bp = BoundsPen(gs); gs[gname].draw(bp)
xmin, ymin, xmax, ymax = bp.bounds
s = GLYPH_H / (ymax - ymin)
w = (xmax - xmin) * s
dx = 54 - w / 2 - xmin * s
dy = 54 + GLYPH_H / 2 + ymin * s          # y төмен қарай: шрифт координатын аударамыз
sp = SVGPathPen(gs, ntos=lambda v: f"{v:.2f}")
gs[gname].draw(TransformPen(sp, (s, 0, 0, -s, dx, dy)))
glyph = sp.getCommands()

ring_track = f"M54,{54-R} A{R},{R} 0 1,1 {54-0.001},{54-R}"
ring_arc = f"M54,{54-R} A{R},{R} 0 1,1 {54-R},54"   # 270° – превью ойнап жатыр

def vector(paths):
    body = "\n".join(paths)
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Әуен каталогы иконкасы: «Ә» әрпі (Montserrat Bold) және превью сақинасы. tools/make_icon.py шығарған. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
{body}
</vector>
'''
def stroke(d, color):
    return f'    <path android:pathData="{d}" android:strokeColor="{color}" android:strokeWidth="{STROKE}" android:strokeLineCap="round" android:fillColor="#00000000"/>'
def fill(d, color):
    return f'    <path android:pathData="{d}" android:fillColor="{color}"/>'

dr = os.path.join(RES, "drawable")
open(os.path.join(dr, "ic_launcher_foreground.xml"), "w").write(
    vector([stroke(ring_track, TRACK), stroke(ring_arc, PAPER), fill(glyph, PAPER)]))
open(os.path.join(dr, "ic_launcher_monochrome.xml"), "w").write(
    vector([stroke(ring_arc, "#FFFFFFFF"), fill(glyph, "#FFFFFFFF")]))
open(os.path.join(dr, "ic_launcher_background.xml"), "w").write(f'''<?xml version="1.0" encoding="utf-8"?>
<!-- DESIGN.md: Ink #121212 -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z" android:fillColor="{INK}"/>
</vector>
''')

# --- Растр (API 24–25 және превью) ---
def render(px, round_shape):
    k = 4                                  # supersampling
    S = px * k
    sc = S / 72.0                          # 108 кенептің ортадағы 72 dp-сы иконкаға түседі
    off = lambda v: (v - 18) * sc
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if round_shape: d.ellipse([0, 0, S - 1, S - 1], fill=INK)
    else: d.rounded_rectangle([0, 0, S - 1, S - 1], radius=int(S * 0.22), fill=INK)
    wpx = int(STROKE * sc)
    h = wpx / 2                            # PIL сызықты ішке қарай салады: қорапты жарты қалыңдыққа кеңейтеміз
    box = [off(54 - R) - h, off(54 - R) - h, off(54 + R) + h, off(54 + R) + h]
    d.arc(box, 0, 360, fill=TRACK, width=wpx)
    d.arc(box, -90, 180, fill=PAPER, width=wpx)
    for ang in (-90, 180):                 # дөңгелек ұштар
        import math
        cx = off(54) + R * sc * math.cos(math.radians(ang)) - 0 ; cy = off(54) + R * sc * math.sin(math.radians(ang))
        rr = wpx / 2
        cx -= rr * 0 ;
        d.ellipse([cx - rr, cy - rr, cx + rr, cy + rr], fill=PAPER)
    # әріп
    fsize = 200
    while True:
        font = ImageFont.truetype(FONT, fsize)
        bb = d.textbbox((0, 0), "Ә", font=font)
        if bb[3] - bb[1] >= GLYPH_H * sc: break
        fsize += 4
    bb = d.textbbox((0, 0), "Ә", font=font)
    d.text((off(54) - (bb[0] + bb[2]) / 2, off(54) - (bb[1] + bb[3]) / 2), "Ә", font=font, fill=PAPER)
    return img.resize((px, px), Image.LANCZOS)

for dens, px in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
    m = os.path.join(RES, f"mipmap-{dens}")
    render(px, False).save(os.path.join(m, "ic_launcher.webp"), "WEBP", lossless=True)
    render(px, True).save(os.path.join(m, "ic_launcher_round.webp"), "WEBP", lossless=True)
render(512, False).save(os.path.join(PREVIEW, "icon-512.png"))   # Play Store / README үшін
print("ok", gname, round(w, 1))
