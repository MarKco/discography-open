#!/usr/bin/env python3
"""Makes the macOS icon of the desktop app from the Android launcher icon (adaptive icon vectors).

    python3 tools/make_mac_icon.py        ->  desktopApp/icons/Discography.icns (+ Discography.png, 1024 px)

The Android icon is a background (cream) + a foreground (the vinyl); the launcher masks it, so only the central 72 of
the 108 units are seen. Here the same central part is drawn on a rounded square, with the margin and the soft shadow macOS icons have.
Needs: rsvg-convert (brew install librsvg), sips and iconutil (macOS).
"""
import re, subprocess, sys, tempfile, xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res/drawable"
OUT = ROOT / "desktopApp/icons"
A = "{http://schemas.android.com/apk/res/android}"
AAPT = "{http://schemas.android.com/aapt}"
defs, counter = [], [0]


def color(argb):
    """#AARRGGBB (or #RRGGBB) -> (#rrggbb, opacity)."""
    h = argb.lstrip("#")
    if len(h) == 8:
        return "#" + h[2:], int(h[:2], 16) / 255
    return "#" + h, 1.0


def gradient(g):
    kind = g.get(A + "type")
    counter[0] += 1
    gid = f"g{counter[0]}"
    stops = "".join(
        '<stop offset="%s" stop-color="%s" stop-opacity="%.3f"/>' % ((i.get(A + "offset"),) + (color(i.get(A + "color"))[0], color(i.get(A + "color"))[1]))
        for i in g.findall("item")
    )
    if kind == "radial":
        defs.append(f'<radialGradient id="{gid}" gradientUnits="userSpaceOnUse" cx="{g.get(A+"centerX")}" cy="{g.get(A+"centerY")}" r="{g.get(A+"gradientRadius")}">{stops}</radialGradient>')
    elif kind == "linear":
        defs.append(f'<linearGradient id="{gid}" gradientUnits="userSpaceOnUse" x1="{g.get(A+"startX")}" y1="{g.get(A+"startY")}" x2="{g.get(A+"endX")}" y2="{g.get(A+"endY")}">{stops}</linearGradient>')
    else:
        return None  # sweep: SVG has none, the caller uses a flat faint white (the two light reflections of the disc)
    return f"url(#{gid})"


def paths(file):
    out = []
    for p in ET.parse(file).getroot().iter("path"):
        attrs = [f'd="{p.get(A + "pathData")}"']
        fill = p.get(A + "fillColor")
        grad = p.find(f"{AAPT}attr/gradient")
        if grad is not None:
            ref = gradient(grad)
            attrs.append(f'fill="{ref}"' if ref else 'fill="#ffffff" fill-opacity="0.09"')
        elif fill:
            c, o = color(fill)
            attrs.append(f'fill="{c}" fill-opacity="{o:.3f}"')
        else:
            attrs.append('fill="none"')
        stroke = p.get(A + "strokeColor")
        if stroke:
            c, o = color(stroke)
            attrs.append(f'stroke="{c}" stroke-opacity="{o:.3f}" stroke-width="{p.get(A + "strokeWidth", "1")}"')
            if p.get(A + "strokeLineCap"):
                attrs.append(f'stroke-linecap="{p.get(A + "strokeLineCap")}"')
        out.append("<path " + " ".join(attrs) + "/>")
    return "\n".join(out)


def main():
    bg, fg = paths(RES / "ic_launcher_background.xml"), paths(RES / "ic_launcher_foreground.xml")
    size, margin = 1024, 100
    body = size - 2 * margin  # 824, the size macOS gives an icon inside its 1024 canvas
    scale = body / 72  # the 72 central units of the 108 that a launcher shows
    svg = f"""<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 {size} {size}">
<defs>{''.join(defs)}
<clipPath id="shape"><rect x="{margin}" y="{margin}" width="{body}" height="{body}" rx="185" ry="185"/></clipPath>
<filter id="shadow" x="-10%" y="-10%" width="120%" height="125%"><feDropShadow dx="0" dy="10" stdDeviation="14" flood-color="#000" flood-opacity="0.30"/></filter>
</defs>
<rect x="{margin}" y="{margin}" width="{body}" height="{body}" rx="185" ry="185" fill="#f3e6d2" filter="url(#shadow)"/>
<g clip-path="url(#shape)"><g transform="translate({margin} {margin}) scale({scale:.5f}) translate(-18 -18)">
{bg}
{fg}
</g></g></svg>"""
    OUT.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        (tmp / "icon.svg").write_text(svg)
        png = OUT / "Discography.png"
        subprocess.run(["rsvg-convert", "-w", "1024", "-h", "1024", str(tmp / "icon.svg"), "-o", str(png)], check=True)
        iconset = tmp / "Discography.iconset"
        iconset.mkdir()
        for s in (16, 32, 128, 256, 512):
            for factor, suffix in ((1, ""), (2, "@2x")):
                px = s * factor
                subprocess.run(["sips", "-z", str(px), str(px), str(png), "--out", str(iconset / f"icon_{s}x{s}{suffix}.png")], check=True, stdout=subprocess.DEVNULL)
        subprocess.run(["iconutil", "-c", "icns", str(iconset), "-o", str(OUT / "Discography.icns")], check=True)
    print("written", OUT / "Discography.icns")


if __name__ == "__main__":
    sys.exit(main())
