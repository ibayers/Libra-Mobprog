#!/usr/bin/env python3
"""Ubah ikon Lucide (SVG) menjadi VectorDrawable Android.

Pemakaian: python3 tools/lucide2vd.py <out_dir> [ikon ...]
Sumber: unpkg.com/lucide-static (lisensi ISC). Warna diatur lewat android:tint saat dipakai.
"""
import re
import sys
import urllib.request
import xml.etree.ElementTree as ET

VERSION = "0.468.0"
URL = "https://unpkg.com/lucide-static@{}/icons/{{}}.svg".format(VERSION)
DEFAULT = """house compass library folder user-round search sliders-horizontal bell bell-ring
arrow-left arrow-right arrow-up-right chevron-right chevron-down bookmark bookmark-plus book-open
share-2 external-link copy ellipsis plus check x pen-line pencil pencil-line file-text folder-open
bold italic list quote eye eye-off sun shield info log-out wifi-off trash-2 triangle-alert
circle-check clock mail log-in refresh-cw""".split()
VECTOR_HEAD = (
    '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
    '    android:width="24dp"\n    android:height="24dp"\n'
    '    android:viewportWidth="24"\n    android:viewportHeight="24">\n'
)
VECTOR_TAIL = "</vector>\n"
# Satu <path> per elemen SVG: digabung ke satu pathData, perintah "m" relatif pada elemen
# kedua akan dihitung dari titik akhir elemen pertama (contoh: arrow-right rusak jadi garis).
PATH = (
    '    <path\n        android:pathData="{}"\n        android:strokeWidth="2"\n'
    '        android:strokeColor="#FF000000"\n        android:strokeLineCap="round"\n'
    '        android:strokeLineJoin="round"\n'
    '        android:fillColor="@android:color/transparent" />\n'
)


def num(value):
    """Angka rapat: 2.0 -> "2", 1.5 -> "1.5"."""
    text = "{:.3f}".format(float(value)).rstrip("0").rstrip(".")
    return text if text not in ("", "-0") else "0"


def shape_path(tag, a):
    """Geometri SVG selain <path> menjadi data path. a = atribut elemen."""
    if tag == "path":
        return a.get("d", "")
    if tag == "line":
        return "M{},{}L{},{}".format(num(a.get("x1")), num(a.get("y1")), num(a.get("x2")), num(a.get("y2")))
    if tag in ("polyline", "polygon"):
        n = re.findall(r"-?\d*\.?\d+", a.get("points", ""))
        pts = ["{},{}".format(num(n[i]), num(n[i + 1])) for i in range(0, len(n) - 1, 2)]
        return "M" + "L".join(pts) + ("Z" if tag == "polygon" else "")
    if tag in ("circle", "ellipse"):
        cx, cy = float(a.get("cx", 0)), float(a.get("cy", 0))
        rx = float(a.get("r", 0)) if tag == "circle" else float(a.get("rx", 0))
        ry = float(a.get("r", 0)) if tag == "circle" else float(a.get("ry", 0))
        return ("M{0},{1}a{2},{3} 0 1,0 {4},0a{2},{3} 0 1,0 -{4},0Z"
                .format(num(cx - rx), num(cy), num(rx), num(ry), num(2 * rx)))
    if tag == "rect":
        x, y, w, h = (float(a.get(k, 0)) for k in ("x", "y", "width", "height"))
        rx = min(float(a.get("rx", 0) or a.get("ry", 0)), w / 2)
        ry = min(float(a.get("ry", 0) or rx), h / 2)
        if rx <= 0 or ry <= 0:
            return "M{},{}h{}v{}h{}Z".format(num(x), num(y), num(w), num(h), num(-w))
        return ("M{0},{1}h{2}a{3},{4} 0 0,1 {3},{4}v{5}a{3},{4} 0 0,1 -{3},{4}h-{2}"
                "a{3},{4} 0 0,1 -{3},-{4}v-{5}a{3},{4} 0 0,1 {3},-{4}Z"
                .format(num(x + rx), num(y), num(w - 2 * rx), num(rx), num(ry), num(h - 2 * ry)))
    return ""


def selftest():
    assert shape_path("line", {"x1": "5", "y1": "12", "x2": "19", "y2": "12"}) == "M5,12L19,12"
    circle = shape_path("circle", {"cx": "12", "cy": "12", "r": "10"})
    assert circle == "M2,12a10,10 0 1,0 20,0a10,10 0 1,0 -20,0Z", circle
    rect = shape_path("rect", {"x": "3", "y": "3", "width": "18", "height": "18", "rx": "2"})
    assert rect == ("M5,3h14a2,2 0 0,1 2,2v14a2,2 0 0,1 -2,2h-14"
                    "a2,2 0 0,1 -2,-2v-14a2,2 0 0,1 2,-2Z"), rect
    poly = shape_path("polyline", {"points": "5 12 19 12 12 19 5 12"})
    assert poly == "M5,12L19,12L12,19L5,12", poly
    square = shape_path("rect", {"x": "4", "y": "2", "width": "16", "height": "20"})
    assert square == "M4,2h16v20h-16Z", square
    arrow = convert('<svg xmlns="http://www.w3.org/2000/svg"><path d="M5 12h14"/>'
                    '<path d="m12 5 7 7-7 7"/></svg>')
    assert arrow.count("<path") == 2 and "m12 5 7 7-7 7" in arrow, arrow


def convert(svg_text):
    shapes = [shape_path(el.tag.split("}")[-1], el.attrib) for el in ET.fromstring(svg_text)]
    return VECTOR_HEAD + "".join(PATH.format(s) for s in shapes if s) + VECTOR_TAIL


def fetch(name):
    req = urllib.request.Request(URL.format(name), headers={"User-Agent": "libra-icons/1.0"})
    with urllib.request.urlopen(req, timeout=20) as response:
        return response.read().decode("utf-8")


def main():
    selftest()
    out, names = sys.argv[1], sys.argv[2:] or list(dict.fromkeys(DEFAULT))
    for name in names:
        with open("{}/ic_{}.xml".format(out, name.replace("-", "_")), "w", encoding="utf-8") as f:
            f.write(convert(fetch(name)))
    print("ok: {} icons -> {}".format(len(names), out))


if __name__ == "__main__":
    main()
