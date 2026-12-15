#!/usr/bin/env python3
"""
NomaTune icon pack — code-drawn vector generator.

Generates every launcher icon as an Android VectorDrawable (pure code, no images),
each one containing the 々 (U+3005) symbol, drawn on a full-bleed SQUARE background.

Outputs:  IconPack/vector/<id>.xml   (consumed by GenerateIconPackTask)
          /tmp/icon-qc/<id>.svg       (SVG twins for a visual QC contact sheet)

Run:  python3 IconPack/generate_vectors.py
"""
import json
import math
import os
import re

# ---------------------------------------------------------------- glyph: 々 (U+3005)
def load_itaru_path():
    """Extract the 々 outline from Noto Serif CJK Bold as SVG path commands."""
    from fontTools.ttLib import TTCollection
    from fontTools.pens.svgPathPen import SVGPathPen
    from fontTools.pens.transformPen import TransformPen
    from fontTools.misc.transform import Transform

    coll = TTCollection("/usr/share/fonts/opentype/noto/NotoSerifCJK-Bold.ttc")
    font = coll.fonts[0]
    gname = font.getBestCmap()[0x3005]
    glyphset = font.getGlyphSet()
    glyph = glyphset[gname]

    from fontTools.pens.boundsPen import BoundsPen
    bpen = BoundsPen(glyphset)
    glyph.draw(bpen)
    x0, y0, x1, y1 = bpen.bounds

    # normalize glyph into a 0..1 box (y already up), caller flips Y
    w, h = (x1 - x0) or 1, (y1 - y0) or 1
    pen = SVGPathPen(glyphset)
    s = 1.0 / max(w, h)
    tp = TransformPen(pen, Transform(s, 0, 0, -s, -x0 * s, y1 * s))
    glyph.draw(tp)
    d = pen.getCommands()
    # tidy numbers: 6 decimals, strip trailing zeros
    d = re.sub(r"-?\d+\.\d+", lambda m: f"{float(m.group()):.4f}".rstrip("0").rstrip("."), d)
    return d, w / max(w, h), h / max(w, h)  # path in 0..1 box, y down

ITUARU, ITARU_W, ITARU_H = load_itaru_path()

# ---------------------------------------------------------------- geometry helpers
def circle(cx, cy, r):
    k = 0.5522847498 * r
    return (f"M{cx - r:.2f},{cy:.2f}"
            f"C{cx - r:.2f},{cy - k:.2f} {cx - k:.2f},{cy - r:.2f} {cx:.2f},{cy - r:.2f}"
            f"C{cx + k:.2f},{cy - r:.2f} {cx + r:.2f},{cy - k:.2f} {cx + r:.2f},{cy:.2f}"
            f"C{cx + r:.2f},{cy + k:.2f} {cx + k:.2f},{cy + r:.2f} {cx:.2f},{cy + r:.2f}"
            f"C{cx - k:.2f},{cy + r:.2f} {cx - r:.2f},{cy + k:.2f} {cx - r:.2f},{cy:.2f}Z")

def ellipse(cx, cy, rx, ry):
    kx, ky = 0.5522847498 * rx, 0.5522847498 * ry
    return (f"M{cx - rx:.2f},{cy:.2f}"
            f"C{cx - rx:.2f},{cy - ky:.2f} {cx - kx:.2f},{cy - ry:.2f} {cx:.2f},{cy - ry:.2f}"
            f"C{cx + kx:.2f},{cy - ry:.2f} {cx + rx:.2f},{cy - ky:.2f} {cx + rx:.2f},{cy:.2f}"
            f"C{cx + rx:.2f},{cy + ky:.2f} {cx + kx:.2f},{cy + ry:.2f} {cx:.2f},{cy + ry:.2f}"
            f"C{cx - kx:.2f},{cy + ry:.2f} {cx - rx:.2f},{cy + ky:.2f} {cx - rx:.2f},{cy:.2f}Z")

def poly(points):
    pts = " ".join(f"{x:.2f},{y:.2f}" for x, y in points)
    return f"M{pts}Z"

def rrect(x, y, w, h, r):
    return (f"M{x + r:.2f},{y:.2f}H{x + w - r:.2f}A{r},{r} 0 0 1 {x + w:.2f},{y + r:.2f}"
            f"V{y + h - r:.2f}A{r},{r} 0 0 1 {x + w - r:.2f},{y + h:.2f}"
            f"H{x + r:.2f}A{r},{r} 0 0 1 {x:.2f},{y + h - r:.2f}"
            f"V{y + r:.2f}A{r},{r} 0 0 1 {x + r:.2f},{y:.2f}Z")

def star5(cx, cy, r_out, r_in, rot=-90):
    pts = []
    for i in range(10):
        ang = math.radians(rot + i * 36)
        r = r_out if i % 2 == 0 else r_in
        pts.append((cx + r * math.cos(ang), cy + r * math.sin(ang)))
    return poly(pts)

def scale_path(d, sx, sy, tx, ty):
    """Affine-scale an absolute-command path (M/L/C/Q/H/V/Z only — glyph uses these)."""
    def num(s, i):
        while i < len(s) and s[i] in " ,\n\t\r":
            i += 1
        m = re.match(r"-?\d*\.?\d+(?:[eE][-+]?\d+)?", s[i:])
        if not m:
            raise ValueError(f"bad number at {i}: {s[i:i+24]!r}")
        return float(m.group()), i + m.end()
    out, i, cmd = [], 0, None
    while i < len(d):
        c = d[i]
        if c.isalpha():
            cmd = c; out.append(c); i += 1
            if cmd in "Zz": continue
        if cmd in "MmLl":
            v, i = num(d, i); x = v * sx + tx
            v, i = num(d, i); y = v * sy + ty
            out.append(f"{x:.3f},{y:.3f} ")
        elif cmd in "Hh":
            v, i = num(d, i); out.append(f"{v * sx + tx:.3f} ")
        elif cmd in "Vv":
            v, i = num(d, i); out.append(f"{v * sy + ty:.3f} ")
        elif cmd in "Cc":
            vals = []
            for _ in range(6):
                v, i = num(d, i); vals.append(v)
            xs = vals[0::2]; ys = vals[1::2]
            out.append(" ".join(f"{xs[k] * sx + tx:.3f},{ys[k] * sy + ty:.3f}" for k in range(3)) + " ")
        elif cmd in "Qq":
            vals = []
            for _ in range(4):
                v, i = num(d, i); vals.append(v)
            out.append(f"{vals[0] * sx + tx:.3f},{vals[1] * sy + ty:.3f} "
                       f"{vals[2] * sx + tx:.3f},{vals[3] * sy + ty:.3f} ")
        else:
            i += 1  # unknown char — skip
    return "".join(out)

def itaru_at(x, y, size):
    """々 path scaled to `size` tall, top-left at (x, y)."""
    return scale_path(ITUARU, size, size, x, y)

# ---------------------------------------------------------------- icon designs
# Each builder returns: bg=(top,bottom) gradient, items=[(path, fill, stroke?, width?)]
def itaru_badge(bg_contrast="#FFFFFF", glyph="#1A1A1A"):
    """Bottom-right square badge with 々 — appears on EVERY icon."""
    items = []
    items.append((rrect(66, 66, 38, 38, 9), bg_contrast, None, 0))
    # glyph ~20 tall centered in badge (66..104)
    gsz = 21
    items.append((itaru_at(66 + (38 - gsz * ITARU_W) / 2, 66 + (38 - gsz) / 2 + 1, gsz), glyph, None, 0))
    return items

def d_vice():
    items = [(circle(54, 46, 26), "url(#g_sun)", None, 0)]
    for i, y in enumerate([38, 46, 54, 62]):
        items.append((f"M24,{y}H84", None, "#3B1F5E", 3.2 - i * 0.4))
    items += itaru_badge("#FFE66D", "#3B1F5E")
    return ("#3B1F5E", "#C13B7A"), items

def d_neon():
    items = [
        (circle(50, 46, 24), None, "#FF2E9A", 4),
        (circle(50, 46, 15), None, "#22E6F5", 3),
        (circle(50, 46, 6), "#FFE66D", None, 0),
        (f"M20,70H60", None, "#FF2E9A", 3),
    ]
    items += itaru_badge("#0A0A1A", "#22E6F5")
    return ("#0A0A1A", "#1A0A2E"), items

def d_sakura():
    petals = []
    for ang in (-40, 0, 40):
        a = math.radians(ang - 90)
        cx, cy = 50 + 16 * math.cos(a), 44 + 16 * math.sin(a)
        petals.append((ellipse(cx, cy, 9, 15), "#FFD7E6", None, 0))
    items = petals + [(circle(50, 44, 7), "#FF7FA8", None, 0),
                      (f"M50,51V66", None, "#7FA85E", 3)]
    items += itaru_badge("#FFFFFF", "#C2406E")
    return ("#FFB7D5", "#FFE9F1"), items

def d_frost():
    items = []
    for ang in (0, 60, 120):
        a = math.radians(ang)
        dx, dy = 22 * math.cos(a), 22 * math.sin(a)
        items.append((f"M{50 - dx:.1f},{44 - dy:.1f}L{50 + dx:.1f},{44 + dy:.1f}", None, "#FFFFFF", 4))
        for s in (1, -1):
            bx, by = 50 + s * dx * 0.55, 44 + s * dy * 0.55
            for t in (-0.5, 0.5):
                a2 = a + math.radians(60 * t + (0 if s > 0 else 180))
                items.append((f"M{bx:.1f},{by:.1f}l{7 * math.cos(a2):.1f},{7 * math.sin(a2):.1f}", None, "#FFFFFF", 2.6))
    items += itaru_badge("#FFFFFF", "#2E7BB5")
    return ("#A5D8F6", "#E8F6FE"), items

def d_pixel():
    cells = [(30, 26, 12), (42, 26, 12), (54, 26, 12),
             (30, 38, 12), (54, 38, 12),
             (30, 50, 12), (42, 50, 12), (54, 50, 12)]
    items = [(rrect(x, y, w - 2, w - 2, 2), c, None, 0)
             for (x, y, w), c in zip(cells, ["#0B3954", "#0B3954", "#0B3954",
                                             "#0B3954", "#0B3954",
                                             "#FFFFFF", "#0B3954", "#FFFFFF"])]
    items += itaru_badge("#0B3954", "#7EC8E3")
    return ("#7EC8E3", "#B8E4F5"), items

def d_midnight():
    items = [(circle(46, 42, 22), "#F5E9C8", None, 0),
             (circle(56, 36, 20), "#1A1A3E", None, 0)]
    for x, y, r in [(76, 24, 3), (24, 66, 2.4), (70, 58, 2), (30, 20, 2)]:
        items.append((star5(x, y, r + 1.6, r * 0.5), "#FFE66D", None, 0))
    items += itaru_badge("#F5E9C8", "#1A1A3E")
    return ("#1A1A3E", "#2D2D6B"), items

def d_sakura_moon():
    items = [(circle(48, 42, 24), "#FFE9F1", None, 0),
             (circle(58, 36, 21), "#2B1B4A", None, 0),
             (ellipse(30, 62, 7, 11), "#FFB7D5", None, 0)]
    items += itaru_badge("#FFE9F1", "#6B3FA0")
    return ("#2B1B4A", "#6B3FA0"), items

def d_rose_night():
    items = [(circle(50, 44, 24), "#FF8FB8", None, 0),
             (circle(50, 44, 17), "#E84A87", None, 0),
             (circle(50, 44, 10), "#FFD1E0", None, 0),
             (circle(50, 44, 4), "#8E2260", None, 0),
             (f"M50,68V80", None, "#3E7A4E", 3),
             (ellipse(60, 74, 7, 4), "#3E7A4E", None, 0)]
    items += itaru_badge("#FFD1E0", "#8E2260")
    return ("#4A1030", "#8E2260"), items

def d_mountain_lake():
    items = [
        (poly([(10, 66), (36, 30), (62, 66)]), "#1E4E44", None, 0),
        (poly([(44, 66), (68, 38), (92, 66)]), "#2E6B5E", None, 0),
        (poly([(30, 44), (36, 30), (42, 44), (36, 40)]), "#EAF7F4", None, 0),
        (f"M12,74H96", None, "#8FD3C7", 3),
        (f"M12,82H96", None, "#8FD3C7", 2),
    ]
    items += itaru_badge("#EAF7F4", "#1E4E44")
    return ("#2E6B5E", "#8FD3C7"), items

def d_starry_night():
    items = []
    for x, y, r in [(26, 26, 4), (74, 22, 3), (80, 52, 3.4), (24, 56, 3), (52, 16, 2.4)]:
        items.append((star5(x, y, r + 2, r * 0.45), "#FFE66D", None, 0))
    items += [
        (f"M14,70C34,58 54,82 74,68S94,58 100,64", None, "#9FB8FF", 3.4),
        (f"M14,80C34,68 54,92 74,78", None, "#6C8AE0", 2.6),
    ]
    items += itaru_badge("#FFE66D", "#10204A")
    return ("#10204A", "#3050A0"), items

def d_sumi_ink():
    items = [
        (f"M20,58C34,34 60,30 84,40C70,42 56,50 46,64C40,72 30,72 20,58Z", "#1A1A1A", None, 0),
        (f"M62,30C70,26 80,26 86,30", None, "#1A1A1A", 3),
    ]
    items += itaru_badge("#1A1A1A", "#F5F2EA")
    return ("#F5F2EA", "#E8E2D4"), items

def d_forest_frost():
    items = []
    for cx, s in [(30, 1.0), (54, 1.25), (78, 0.9)]:
        base = 74
        h = 34 * s
        items.append((poly([(cx - 12 * s, base), (cx, base - h), (cx + 12 * s, base)]), "#1E4034", None, 0))
        items.append((poly([(cx - 6 * s, base - h + 6), (cx, base - h + 1), (cx + 6 * s, base - h + 6),
                            (cx, base - h + 10)]), "#EAF7F4", None, 0))
    items += itaru_badge("#EAF7F4", "#1E4034")
    return ("#1E4034", "#3E7A5E"), items

def d_daisy_gold():
    items = []
    for i in range(8):
        a = math.radians(i * 45)
        cx, cy = 48 + 16 * math.cos(a), 42 + 16 * math.sin(a)
        items.append((ellipse(cx, cy, 8, 5.5), "#FFFFFF", None, 0))
    items = [(f"M{48 + 10 * math.cos(math.radians(i * 45)):.1f},{42 + 10 * math.sin(math.radians(i * 45)):.1f}"
              f"l{12 * math.cos(math.radians(i * 45)):.1f},{12 * math.sin(math.radians(i * 45)):.1f}",
              None, "#FFFFFF", 9) for i in range(8)]
    items.append((circle(48, 42, 11), "#8A5A00", None, 0))
    items.append((circle(48, 42, 6), "#FFE680", None, 0))
    items += itaru_badge("#8A5A00", "#FFE680")
    return ("#F5C518", "#FFE680"), items

def d_ocean_deep():
    items = [
        (f"M6,44C20,36 32,52 48,44S76,36 102,46L102,84L6,84Z", "#0E5C96", None, 0),
        (f"M6,56C22,48 34,64 52,56S82,50 102,58L102,84L6,84Z", "#1A7AAE", None, 0),
        (f"M6,68C24,62 40,76 58,68S86,62 102,70L102,84L6,84Z", "#54B8E8", None, 0),
        (circle(76, 26, 10), "#FFE66D", None, 0),
    ]
    items += itaru_badge("#FFFFFF", "#0A3A5E")
    return ("#0A3A5E", "#1A7AAE"), items

def d_pagoda(base, top, silhouette, cap):
    tiers = [(28, 74, 52, 8), (32, 62, 44, 8), (36, 50, 36, 8), (40, 38, 28, 8)]
    items = []
    for x, y, w, h in tiers:
        items.append((poly([(x, y + h), (x + w, y + h), (x + w - 6, y), (x + 6, y)]), silhouette, None, 0))
    items += [
        (f"M54,14V30", None, silhouette, 3),
        (poly([(54, 8), (60, 16), (48, 16)]), cap, None, 0),
        (f"M18,82H90", None, silhouette, 3),
    ]
    items += itaru_badge(cap, silhouette)
    return (base, top), items

def d_pagoda_dusk():
    return d_pagoda("#5E2A1E", "#E07A3F", "#2A1208", "#FFD9A0")

def d_pagoda_purple():
    return d_pagoda("#3A1E5E", "#8A5AC8", "#1E0E38", "#EADFFF")

def d_outlaw():
    items = [
        (rrect(30, 24, 40, 34, 12), "#EDEAE0", None, 0),
        (rrect(36, 52, 28, 14, 5), "#EDEAE0", None, 0),
        (circle(43, 40, 6), "#2A2A2A", None, 0),
        (circle(57, 40, 6), "#2A2A2A", None, 0),
        (poly([(50, 46), (54, 52), (46, 52)]), "#2A2A2A", None, 0),
        (f"M40,58V64M46,58V66M54,58V66M60,58V64", None, "#2A2A2A", 2.4),
    ]
    items += itaru_badge("#EDEAE0", "#2A2A2A")
    return ("#2A2A2A", "#555560"), items

def d_sheriff():
    items = [
        (star5(50, 44, 30, 13), "#FFE680", None, 0),
        (star5(50, 44, 22, 9.5), "#B8860B", None, 0),
        (circle(50, 44, 8), "#8A6A20", None, 0),
    ]
    items += itaru_badge("#8A6A20", "#FFE680")
    return ("#8A6A20", "#E0B84A"), items

def d_drifter():
    body = poly([(14, 58), (22, 46), (40, 40), (64, 40), (80, 46), (92, 50),
                 (92, 60), (84, 62), (14, 62)])
    items = [
        (body, "#E8ECF5", None, 0),
        (poly([(30, 46), (42, 41), (58, 41), (66, 46)]), "#30405E", None, 0),
        (circle(34, 62, 8), "#1A1A22", None, 0),
        (circle(34, 62, 3.5), "#8899BB", None, 0),
        (circle(74, 62, 8), "#1A1A22", None, 0),
        (circle(74, 62, 3.5), "#8899BB", None, 0),
    ]
    items += itaru_badge("#E8ECF5", "#30405E")
    return ("#30405E", "#6880B0"), items

def d_mustang():
    # horse-head silhouette (Mustang!)
    head = ("M38,74C34,62 32,52 36,42C39,34 46,30 52,26C55,22 54,16 50,14"
            "C56,14 60,18 61,24C67,26 72,32 74,40C77,52 74,64 68,74"
            "C62,78 44,78 38,74Z")
    items = [
        (head, "#F5EDE2", None, 0),
        (circle(58, 40, 3), "#4A1010", None, 0),
        (poly([(50, 14), (47, 8), (54, 12)]), "#F5EDE2", None, 0),
        (f"M42,74C40,68 42,64 46,62", None, "#4A1010", 2.4),
    ]
    items += itaru_badge("#F5EDE2", "#B03030")
    return ("#4A1010", "#B03030"), items

def d_chiron():
    body = poly([(10, 60), (18, 50), (40, 42), (66, 42), (84, 48), (98, 54),
                 (98, 62), (90, 66), (16, 66), (10, 64)])
    items = [
        (body, "#DCE4F5", None, 0),
        (poly([(34, 48), (46, 43), (62, 43), (70, 48)]), "#101828", None, 0),
        (circle(32, 66, 9), "#0A0A12", None, 0),
        (circle(32, 66, 4), "#7080A0", None, 0),
        (circle(78, 66, 9), "#0A0A12", None, 0),
        (circle(78, 66, 4), "#7080A0", None, 0),
        (f"M88,50L98,50", None, "#3050F0", 3),
    ]
    items += itaru_badge("#DCE4F5", "#101828")
    return ("#101828", "#3050A0"), items

def d_aventador():
    body = poly([(8, 62), (20, 52), (44, 44), (70, 44), (88, 50), (100, 56),
                 (100, 64), (92, 68), (14, 68), (8, 66)])
    items = [
        (body, "#3A3A42", None, 0),
        (poly([(36, 50), (50, 45), (66, 45), (74, 50)]), "#0C0C10", None, 0),
        (poly([(88, 52), (100, 50), (100, 54), (90, 56)]), "#C8FF3A", None, 0),
        (circle(32, 68, 9), "#0A0A0C", None, 0),
        (circle(32, 68, 4), "#6A6A72", None, 0),
        (circle(80, 68, 9), "#0A0A0C", None, 0),
        (circle(80, 68, 4), "#6A6A72", None, 0),
    ]
    items += itaru_badge("#3A3A42", "#C8FF3A")
    return ("#1A1A1A", "#4A4A55"), items

BUILDERS = {
    "vice": d_vice, "neon": d_neon, "sakura": d_sakura, "frost": d_frost,
    "pixel": d_pixel, "midnight": d_midnight, "sakura-moon": d_sakura_moon,
    "rose-night": d_rose_night, "mountain-lake": d_mountain_lake,
    "starry-night": d_starry_night, "sumi-ink": d_sumi_ink,
    "forest-frost": d_forest_frost, "daisy-gold": d_daisy_gold,
    "ocean-deep": d_ocean_deep, "pagoda-dusk": d_pagoda_dusk,
    "pagoda-purple": d_pagoda_purple, "outlaw": d_outlaw,
    "sheriff": d_sheriff, "drifter": d_drifter, "mustang": d_mustang,
    "chiron": d_chiron, "aventador": d_aventador,
}

# ---------------------------------------------------------------- emitters
def emit_vector(id_, bg, items):
    top, bottom = bg
    parts = [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    xmlns:aapt="http://schemas.android.com/aapt"',
        '    android:width="108dp"',
        '    android:height="108dp"',
        '    android:viewportWidth="108"',
        '    android:viewportHeight="108">',
        '    <!-- Code-drawn icon (IconPack/generate_vectors.py) — square, full-bleed. -->',
        '    <path android:pathData="M0,0h108v108H0z">',
        '        <aapt:attr name="android:fillColor">',
        f'            <gradient android:type="linear" android:startX="54" android:startY="0" android:endX="54" android:endY="108" android:startColor="{top}" android:endColor="{bottom}"/>',
        '        </aapt:attr>',
        '    </path>',
    ]
    for path, fill, stroke, width in items:
        attrs = [f'android:pathData="{path}"']
        if fill:
            if fill.startswith("url("):
                # gradient refs unsupported in VD pathData fills — fallback to flat
                attrs.append('android:fillColor="#FFFFFF"')
            else:
                attrs.append(f'android:fillColor="{fill}"')
        else:
            attrs.append('android:fillColor="#00000000"')
        if stroke:
            attrs.append(f'android:strokeColor="{stroke}"')
            attrs.append(f'android:strokeWidth="{width}"')
            attrs.append('android:strokeLineCap="round"')
            attrs.append('android:strokeLineJoin="round"')
        parts.append(f'    <path {" ".join(attrs)}/>')
    parts.append('</vector>')
    return "\n".join(parts) + "\n"

def emit_svg(id_, bg, items):
    top, bottom = bg
    body = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="256" height="256">',
            '<defs>', f'<linearGradient id="bg" x1="0" y1="0" x2="0" y2="1">',
            f'<stop offset="0" stop-color="{top}"/><stop offset="1" stop-color="{bottom}"/>',
            '</linearGradient>']
    # sun gradient for vice
    body.append('<linearGradient id="g_sun" x1="0" y1="0" x2="0" y2="1">'
                '<stop offset="0" stop-color="#FFE66D"/><stop offset="1" stop-color="#FF5C8A"/>'
                '</linearGradient>')
    body.append('</defs>')
    body.append('<rect width="108" height="108" fill="url(#bg)"/>')
    for path, fill, stroke, width in items:
        f = fill if fill and not fill.startswith("url(") else (fill or "none")
        s = stroke or "none"
        w = width or 0
        body.append(f'<path d="{path}" fill="{f}" stroke="{s}" stroke-width="{w}" '
                    f'stroke-linecap="round" stroke-linejoin="round"/>')
    body.append('</svg>')
    return "\n".join(body)

def main():
    root = os.path.dirname(os.path.abspath(__file__))
    out_dir = os.path.join(root, "vector")
    qc_dir = "/tmp/icon-qc"
    os.makedirs(out_dir, exist_ok=True)
    os.makedirs(qc_dir, exist_ok=True)

    ids = sorted(BUILDERS.keys())
    for id_ in ids:
        bg, items = BUILDERS[id_]()
        with open(os.path.join(out_dir, f"{id_}.xml"), "w") as f:
            f.write(emit_vector(id_, bg, items))
        with open(os.path.join(qc_dir, f"{id_}.svg"), "w") as f:
            f.write(emit_svg(id_, bg, items))
    print(f"generated {len(ids)} vector icons -> {out_dir}")

    # default app icon (square, code-drawn, 々 centered) -> committed app resources
    default_items = [
        (itaru_at(54 - 30 * ITARU_W, 54 - 30, 60), "#FFFFFF", None, 0),
    ]
    res_dir = os.path.normpath(os.path.join(root, "..", "app", "src", "main", "res", "drawable"))
    with open(os.path.join(res_dir, "ic_launcher_foreground.xml"), "w") as f:
        f.write(emit_vector("default", ("#211E33", "#4F5BD5"), default_items))
    # monochrome (themed icons): glyph only, white
    mono = [(itaru_at(54 - 26 * ITARU_W, 54 - 26, 52), "#FFFFFF", None, 0)]
    with open(os.path.join(res_dir, "ic_launcher_monochrome.xml"), "w") as f:
        f.write(emit_vector("mono", ("#00000000", "#00000000"), mono))
    print("wrote res/drawable ic_launcher_foreground + ic_launcher_monochrome")

    # update metadata.json sources to .xml
    meta_path = os.path.join(root, "metadata.json")
    with open(meta_path) as f:
        meta = json.load(f)
    for e in meta:
        if e["Id"] in BUILDERS:
            e["Source"] = f'{e["Id"]}.xml'
    with open(meta_path, "w") as f:
        json.dump(meta, f, indent=2)
        f.write("\n")
    print(f"metadata.json: {len(meta)} entries -> .xml sources")

if __name__ == "__main__":
    main()
