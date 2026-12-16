#!/usr/bin/env python3
"""photo2vector.py — trace the16 photo icons into code-drawn SVGs.

Keeps the real artwork (cars, pagodas, sakura scenes) as poster-style vector
layers and preserves the 々 glyph baked into each image. Output: IconPack/svg/*.svg
(viewBox 0 0 320 320 — the build rasterizes to1024px PNG).
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageFilter

TRACE = 384          # tracing grid
N_COLORS = 34        # poster palette size
RDP_EPS = 0.7        # polyline simplification tolerance (px)
MIN_AREA = 10        # drop color specks smaller than this (px)
MIN_LAYER = 40       # drop color layers smaller than this (px) unless central

PNG_DIR = os.path.join(os.path.dirname(__file__), "png")
SVG_DIR = os.path.join(os.path.dirname(__file__), "svg")


# ── quantization ────────────────────────────────────────────────────────

def quantize(img: Image.Image):
    img = img.convert("RGB").resize((TRACE, TRACE), Image.LANCZOS)
    img = img.filter(ImageFilter.MedianFilter(3))          # despeckle
    q = img.convert("P", palette=Image.ADAPTIVE, colors=N_COLORS, dither=Image.Dither.NONE)
    arr = np.array(q, dtype=np.int32)
    pal = np.array(q.getpalette()[: N_COLORS * 3], dtype=np.int32).reshape(-1, 3)
    return arr, pal


def majority_smooth(arr: np.ndarray, passes: int = 1) -> np.ndarray:
    """Replace minority pixels with the local majority (5x5) — cleaner regions."""
    h, w = arr.shape
    for _ in range(passes):
        out = arr.copy()
        votes = np.zeros((N_COLORS, h, w), dtype=np.int16)
        for dr in range(-2, 3):
            for dc in range(-2, 3):
                shifted = np.roll(np.roll(arr, dr, axis=0), dc, axis=1)
                for c in range(N_COLORS):
                    votes[c] += (shifted == c)
        # winner per pixel (ties keep original)
        winner = np.argmax(votes, axis=0)
        orig_votes = votes[arr, np.arange(h)[:, None], np.arange(w)[None, :]]
        win_votes = votes[winner, np.arange(h)[:, None], np.arange(w)[None, :]]
        change = (winner != arr) & (win_votes > orig_votes + 6)
        out[change] = winner[change]
        arr = out
    return arr


# ── contour extraction (pixel-boundary marching) ────────────────────────

def contours_of(mask: np.ndarray):
    """Chain boundary edges of a boolean mask into closed loops (int coords)."""
    filled = mask
    h, w = filled.shape
    pad = np.zeros((h + 2, w + 2), dtype=bool)
    pad[1:-1, 1:-1] = filled

    # collect directed edges around each filled cell (counter-clockwise in
    # image coords so outer loops and holes wind oppositely)
    edges = {}
    rs, cs = np.nonzero(filled)
    for r, c in zip(rs.tolist(), cs.tolist()):
        rr, cc = r + 1, c + 1  # padded coords
        # pixel square corners: TL(rr-1,cc-1) TR(rr-1,cc) BR(rr,cc) BL(rr,cc-1);
        # directed TL→TR→BR→BL so chains close and shared edges cancel
        # top edge TL→TR when no neighbor above
        if not pad[rr - 1, cc]:
            edges.setdefault((rr - 1, cc - 1), []).append((rr - 1, cc))
        # right edge TR→BR when no neighbor right
        if not pad[rr, cc + 1]:
            edges.setdefault((rr - 1, cc), []).append((rr, cc))
        # bottom edge BR→BL when no neighbor below
        if not pad[rr + 1, cc]:
            edges.setdefault((rr, cc), []).append((rr, cc - 1))
        # left edge BL→TL when no neighbor left
        if not pad[rr, cc - 1]:
            edges.setdefault((rr, cc - 1), []).append((rr - 1, cc - 1))

    loops = []
    while edges:
        start = next(iter(edges))
        loop = [start]
        cur = start
        while True:
            outs = edges.get(cur)
            if not outs:
                break
            nxt = outs.pop()
            if not outs:
                del edges[cur]
            loop.append(nxt)
            cur = nxt
            if cur == start:
                break
        if len(loop) >= 5:
            loops.append(loop)
    return loops


# ── simplify + smooth ───────────────────────────────────────────────────

def rdp(points, eps):
    if len(points) < 3:
        return points
    pts = np.asarray(points, dtype=np.float64)
    keep = np.zeros(len(pts), dtype=bool)
    keep[0] = keep[-1] = True
    stack = [(0, len(pts) - 1)]
    while stack:
        i, j = stack.pop()
        if j <= i + 1:
            continue
        a, b = pts[i], pts[j]
        ab = b - a
        seg = np.hypot(*ab)
        if seg < 1e-9:
            d = np.hypot(*(pts[i + 1 : j] - a).T)
        else:
            n = np.array([-ab[1], ab[0]]) / seg
            d = np.abs((pts[i + 1 : j] - a) @ n)
        k = int(np.argmax(d)) + i + 1
        if d[k - i - 1] > eps:
            keep[k] = True
            stack.append((i, k))
            stack.append((k, j))
    return [tuple(p) for p in pts[keep]]


def smooth_path(loop) -> str:
    """Closed loop → quadratic-bezier path through edge midpoints."""
    pts = [(float(x), float(y)) for x, y in loop]
    if pts[0] == pts[-1]:
        pts = pts[:-1]
    n = len(pts)
    if n < 3:
        return ""
    mid = lambda a, b: ((a[0] + b[0]) / 2.0, (a[1] + b[1]) / 2.0)
    m0 = mid(pts[-1], pts[0])
    d = [f"M{m0[0]:.1f} {m0[1]:.1f}"]
    for i in range(n):
        p = pts[i]
        m = mid(p, pts[(i + 1) % n])
        d.append(f"Q{p[0]:.1f} {p[1]:.1f} {m[0]:.1f} {m[1]:.1f}")
    d.append("Z")
    return "".join(d)


# ── main tracing ────────────────────────────────────────────────────────

def trace_image(path: str, out_path: str) -> dict:
    img = Image.open(path)
    arr, pal = quantize(img)
    arr = majority_smooth(arr, passes=1)

    counts = np.bincount(arr.ravel(), minlength=N_COLORS)
    order = np.argsort(-counts)

    paths = []
    glyph_ok = False
    for ci in order:
        area = int(counts[ci])
        if area < MIN_LAYER:
            continue
        mask = arr == ci
        # morphological close (fill pinholes) via 3x3 dilate+erode
        m = mask.copy()
        for _ in range(1):
            d = m.copy()
            d[1:, :] |= m[:-1, :]; d[:-1, :] |= m[1:, :]
            d[:, 1:] |= m[:, :-1]; d[:, :-1] |= m[:, 1:]
            e = d.copy()
            e[1:, :] &= d[:-1, :]; e[:-1, :] &= d[1:, :]
            e[:, 1:] &= d[:, :-1]; e[:, :-1] &= d[:, 1:]
            m = e
        loops = contours_of(m)
        segs = []
        for loop in loops:
            pts = rdp(loop, RDP_EPS)
            if len(pts) < 4:
                continue
            # loop points are (row, col) — SVG wants (x, y)
            pts = [(p[1], p[0]) for p in pts]
            # area filter on shoelace
            xs = np.array([p[0] for p in pts]); ys = np.array([p[1] for p in pts])
            area2 = abs(np.dot(xs, np.roll(ys, -1)) - np.dot(ys, np.roll(xs, -1))) / 2
            if area2 < MIN_AREA:
                continue
            d = smooth_path(pts)
            if d:
                segs.append(d)
        if not segs:
            continue
        hexc = "#%02X%02X%02X" % tuple(int(v) for v in pal[ci])
        # white-ish layers near the center = the 々 glyph survives
        if ci != order[0] and pal[ci].min() > 200 and area > 2500:
            cy, cx = np.nonzero(mask)
            if len(cx) and abs(cx.mean() - TRACE / 2) < TRACE * 0.22 and abs(cy.mean() - TRACE / 2) < TRACE * 0.22:
                glyph_ok = True
        paths.append(f'<path fill="{hexc}" fill-rule="evenodd" d="{"".join(segs)}"/>')

    svg = (
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {TRACE} {TRACE}" '
        f'width="{TRACE}" height="{TRACE}">\n  ' + "\n  ".join(paths) + "\n</svg>\n"
    )
    with open(out_path, "w", encoding="utf-8") as f:
        f.write(svg)
    return {"file": os.path.basename(out_path), "layers": len(paths),
            "bytes": len(svg), "glyph": glyph_ok}


def main():
    os.makedirs(SVG_DIR, exist_ok=True)
    names = sorted(f for f in os.listdir(PNG_DIR) if f.endswith(".png"))
    if len(sys.argv) > 1:
        names = [n for n in names if n in sys.argv[1:]]
    bad = []
    for n in names:
        out = os.path.join(SVG_DIR, n[:-4] + ".svg")
        info = trace_image(os.path.join(PNG_DIR, n), out)
        flag = "" if info["glyph"] else "  <-- GLYPH?"
        if not info["glyph"]:
            bad.append(info["file"])
        print(f"{info['file']:26s} layers={info['layers']:3d}  {info['bytes']//1024:4d}KB{flag}")
    if bad:
        print("glyph check failed:", bad)


if __name__ == "__main__":
    main()
