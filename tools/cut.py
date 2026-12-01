"""Cuts the Codex sheets in art/sheets into the app's pictures (res/drawable-nodpi).

    python tools/cut.py            # everything
    python tools/cut.py magpie     # only these sheets

Creatures (3x2): pet_<species>_<0..5> – young, grown, old, carrying a bundle, asleep on its heap, delighted.
Treasures (4x3): item_<0..11>. Homes (4x3): home_<0..11>. Backgrounds: bg_glade_<season>, bg_lair, bg_ravine, bg_fair.
The magenta background is flood-filled from the edges, plus enclosed pure-magenta holes; each frame is cropped to its picture.
The icon goes to the mipmaps by tools/icon.py.
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image
from scipy import ndimage

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))
from species import SPECIES  # noqa: E402

SHEETS = ROOT / "art" / "sheets"
OUT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
MAX = 360


def dist(arr):
    """How far each pixel is from pure magenta (0 = exactly #FF00FF)."""
    r, g, b = arr[..., 0].astype(float), arr[..., 1].astype(float), arr[..., 2].astype(float)
    return np.sqrt((255 - r) ** 2 + g ** 2 + (255 - b) ** 2)


def key(im, flood=True):
    arr = np.array(im.convert("RGBA"))
    d = dist(arr)
    near = d < 100          # could be background (tighter than Inkling's: lavender and pink fur sit near magenta)
    if flood:
        lab, _ = ndimage.label(near)
        edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
        bg = np.isin(lab, list(edge))
        # background shut inside a shape (between an arm and a bag): pure magenta patches of some size
        lab2, n2 = ndimage.label(d < 32)
        if n2:
            sizes = ndimage.sum(np.ones_like(lab2), lab2, range(n2 + 1))
            holes = np.isin(lab2, [k for k in range(1, n2 + 1) if sizes[k] >= 25])
            bg = bg | ndimage.binary_dilation(holes, iterations=2) & near
    else:
        bg = d < 110
    alpha = arr[..., 3].astype(float)
    alpha[bg & (d < 65)] = 0
    fringe = bg & (d >= 65)
    # pull the pink out of the fringe and fade it
    k = np.clip((100 - d) / 35, 0, 1)
    for c in (0, 2):
        ch = arr[..., c].astype(float)
        arr[..., c] = np.where(fringe, ch - (ch - arr[..., 1]) * k, ch).astype(np.uint8)
    alpha = np.where(fringe, alpha * (1 - k), alpha)
    # pixels next to the cut-out that still look pink lose their tint too
    grown = ndimage.binary_dilation(alpha == 0, iterations=1) & (alpha > 0) & (d < 120)
    for c in (0, 2):
        ch = arr[..., c].astype(float)
        arr[..., c] = np.where(grown, np.minimum(ch, arr[..., 1] + 40), ch).astype(np.uint8)
    # watercolour edges keep a pink cast: within a few pixels of the cut, pull magenta-ish pixels to grey and fade them
    arr[..., 3] = alpha.astype(np.uint8)
    r, g, b = (arr[..., i].astype(float) for i in range(3))
    m = np.minimum(r, b) - g
    band = ndimage.binary_dilation(arr[..., 3] < 20, iterations=6) & (arr[..., 3] > 0)
    # near the cut any pink cast goes; inside a figure only strong magenta (lilac fur and rosy cheeks stay)
    pink = (band & (m > 18)) | ((arr[..., 3] > 0) & (m > 48))
    k = np.clip((m - 18) / 70, 0, 1)
    for c, ch in ((0, r), (2, b)):
        arr[..., c] = np.where(pink, ch - (ch - g) * np.maximum(k, 0.6), ch).astype(np.uint8)
    a = arr[..., 3].astype(float)
    arr[..., 3] = np.where(pink, a * (1 - 0.85 * k), a).astype(np.uint8)
    # bits of pure background shut inside a figure (a lens, a gap under an arm)
    left = (r > 190) & (b > 190) & (g < 100)
    arr[..., 3] = np.where(left, 0, arr[..., 3]).astype(np.uint8)
    return Image.fromarray(arr)


def border_clean(cell):
    """Drops bits of the neighbouring cells: anything opaque that touches the cell's edge."""
    import numpy as np
    from scipy import ndimage
    arr = np.array(cell)
    lab, n = ndimage.label(arr[:, :, 3] > 30)
    edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    sizes = ndimage.sum(np.ones_like(lab), lab, range(n + 1))
    big = max(range(1, n + 1), key=lambda k: sizes[k]) if n else 0
    for k in edge:
        if k != big:
            arr[lab == k, 3] = 0
    return Image.fromarray(arr)


def frames(sheet, cols, rows):
    im = key(Image.open(sheet))
    w, h = im.size
    cw, ch = w / cols, h / rows
    out = []
    for j in range(rows):
        for i in range(cols):
            cell = border_clean(im.crop((int(i * cw), int(j * ch), int((i + 1) * cw), int((j + 1) * ch))))
            box = cell.getchannel("A").point(lambda v: 255 if v > 30 else 0).getbbox()
            cell = cell.crop(box) if box else cell
            s = MAX / max(cell.size)
            if s < 1:
                cell = cell.resize((max(1, round(cell.width * s)), max(1, round(cell.height * s))), Image.LANCZOS)
            out.append(cell)
    return out


def save(im, name, q=90):
    im.save(OUT / f"{name}.webp", "WEBP", quality=q, method=6)


def grid(name, cols, rows, prefix, size, want):
    f = SHEETS / f"{name}.png"
    if not f.exists() or (want and name not in want):
        return
    for n, fr in enumerate(frames(f, cols, rows)):
        fr.thumbnail((size, size), Image.LANCZOS)
        save(fr, f"{prefix}{n}")
    print(name)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    want = set(sys.argv[1:])
    for p in SPECIES:
        f = SHEETS / f"{p}.png"
        if want and p not in want:
            continue
        if not f.exists():
            print("missing", p)
            continue
        for n, fr in enumerate(frames(f, 3, 2)):
            save(fr, f"pet_{p}_{n}")
        print("pet", p)
    grid("items", 4, 3, "item_", 220, want)
    grid("homes", 4, 3, "home_", 300, want)
    from gen_art import ICONS1, ICONS2
    for sheet, names, rows in (("icons1", ICONS1, 4), ("icons2", ICONS2, 3)):
        f = SHEETS / f"{sheet}.png"
        if f.exists() and (not want or sheet in want):
            for (name, _), fr in zip(names, frames(f, 4, rows)):
                fr.thumbnail((160, 160), Image.LANCZOS)
                save(fr, f"ic_{name}")
            print(sheet)
    for bg in ["glade_spring", "glade_summer", "glade_autumn", "glade_winter", "lair", "ravine", "fair"]:
        f = SHEETS / f"{bg}.png"
        if f.exists() and (not want or bg in want):
            g = Image.open(f).convert("RGB")
            g = g.resize((1080, round(1080 * g.height / g.width)), Image.LANCZOS)
            save(g, f"bg_{bg}", 80)
            print(bg)


if __name__ == "__main__":
    main()
