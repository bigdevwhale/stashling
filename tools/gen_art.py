"""Draws the Stashlings' art with the Codex CLI image tool.

Codex saves images into ~/.codex/generated_images/<session>/; the image of the session named in
the run's output is copied to art/sheets/<id>.png. Already present sheets are skipped. Jobs run 4 at a time.
tools/cut.py then cuts the sheets into the app's drawables.

    python tools/gen_art.py               # everything missing
    python tools/gen_art.py magpie items  # only these
"""
import re
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))
from species import SPECIES  # noqa: E402

OUT = ROOT / "art" / "sheets"
GEN = Path.home() / ".codex" / "generated_images"

HEAD = "Use your image generation tool to create ONE image. Do nothing else (no file copying, no code).\n\n"

STYLE = (
    "Style: a classic fairy-tale picture-book illustration, like a fine old English children's book from the 1900s: "
    "delicate brown-black ink line drawing with light hatching, coloured with soft transparent watercolour washes. "
    "Muted, faded, natural palette (moss green, ochre, rust, slate blue, warm grey, cream), like an old printed storybook, never neon or candy-bright. "
    "Gentle, kind, believable animal, drawn by a skilled human illustrator, not a cartoon mascot and not a generated picture. "
    "IMPORTANT for cutting out: every figure has a clean continuous ink outline and the watercolour stays strictly inside it; "
    "no paint splashes, no wash, no ground shadow, no grass and no paper texture on the background."
)

GRID = (
    "Layout: 3 columns x 2 rows of equal square cells on ONE flat, solid, perfectly uniform pure magenta (#FF00FF) background. "
    "One figure per cell, centred, about 75% of the cell, with clear margin; nothing touches the cell borders. "
    "No text, no letters, no numbers, no grid lines, no frames, nothing else in the picture."
)

FRAMES = """1) young: a small, round youngster, sitting, curious
2) grown: sitting calmly and contentedly, three-quarter view
3) old and wise: the same creature grown old, a little grey around the muzzle, very calm and dignified{elder}
4) carrying a small knotted cloth bundle as a gift, walking, pleased
5) asleep, curled up on top of a small untidy heap of {heap}, peaceful
6) delighted: up on its toes, happy, as if it just found something good"""


def creature(s):
    return HEAD + f"""Image: a character sheet of one little fairy-tale creature for a cosy app where creatures keep their owner's collections: {s['desc']}.
{STYLE}
{GRID}
Cells, left to right, top to bottom:
{FRAMES.format(elder=s.get('elder', ''), heap=s['heap'])}
The SAME character with the same colours and markings in every cell, facing three-quarters right.
Correct anatomy: {s['anatomy']} Objects have no faces."""


ITEMS = ["a rolled parchment scroll tied with a red thread",
         "a small clear seeing crystal on a little brass stand, a faint picture glowing inside",
         "a small glass jar of homemade jam with a cloth cap tied with string",
         "a folded old map with a red wax seal",
         "a shiny little jewel: a cut garnet set in an old gold ring",
         "a small brass hand bell",
         "a tiny thick leather-bound book with brass corners",
         "a small iron key and a little brass wrench tied together",
         "a shard of old stained glass in soft amber and blue",
         "a flat grey stone with one carved rune",
         "a single old gold coin",
         "a small grey stone fossil of a spiral shell"]


def items():
    listed = "\n".join(f"{i + 1}) {t}" for i, t in enumerate(ITEMS))
    return HEAD + f"""Image: a sheet of twelve small treasures for a cosy fairy-tale app where little creatures keep collections.
{STYLE}
These are plain objects: NO faces, NO eyes, nothing alive about them.
Layout: 4 columns x 3 rows of equal square cells on ONE flat, solid, perfectly uniform pure magenta (#FF00FF) background. One object per cell, centred, about 70% of the cell, with clear margin; no text, no letters, no numbers, no grid lines.
Objects in order (left to right, top to bottom):
{listed}"""


SCENE = (
    "Style: a classic fairy-tale picture-book illustration from the 1900s: delicate ink line drawing with soft transparent watercolour washes, "
    "muted faded palette, calm and quiet, painted by a skilled human illustrator, not a generated picture. "
    "Nothing random added for decoration: no swirls, no sun rays, no sparkles, no flowers everywhere, not every surface decorated."
)

SEASON = {
    "spring": "early spring: fresh pale green grass, a few white blossoms on the trees, soft morning light",
    "summer": "high summer: deep green grass, full leafy crowns, warm afternoon light",
    "autumn": "autumn: ochre and rust leaves, some fallen leaves on the grass, soft low light",
    "winter": "winter: soft snow on the ground and on the branches, bare grey trees, pale blue-grey light",
}


def glade(season):
    return HEAD + f"""Image: a background for a calm mobile app screen, portrait 9:16, filling the whole image edge to edge (no frame, no border).
Scene: a small cosy forest glade in {SEASON[season]}, seen from a low point of view with real depth: old trees with big roots frame the glade on the left and right edges and meet in the crowns at the top; between the trunks the forest goes far back into soft light. The meadow in the middle gently rises and falls in soft hummocks, with patches of light and shade, low tufts of grass, a little clover, a few fallen twigs; it is calm and open (from 30% to 92% of the height), so little creatures and their homes can be drawn on it later, but it is NOT a flat empty colour: it has gentle tone, light and a few small details. A mossy root and a stone at the edges, a fern in a bottom corner.
{SCENE}
No animals, no creatures, no people, no houses, no path, no text, no letters, no signature."""


HOMES = ["a mossy old tree stump with a small round door-hole",
         "a burrow entrance under a big root, with a little earthen step",
         "a cosy twig nest on top of a short stump",
         "a hollow log lying on its side, ferns at one end",
         "a flat sun-warmed stone with moss",
         "a small ring of brown mushrooms around a patch of moss",
         "a tiny wooden lean-to shelter made of bark",
         "an old upturned clay flowerpot with a doorway, moss on top",
         "a little haystack",
         "a mossy hummock with a small burrow opening",
         "a small pile of smooth river stones by a puddle",
         "a low wooden crate on its side, lined with straw"]


def homes():
    listed = "\n".join(f"{i + 1}) {t}" for i, t in enumerate(HOMES))
    return HEAD + f"""Image: a sheet of twelve little forest homes for small fairy-tale creatures, for a cosy app. Each home is seen from the front and a little above, small and low (wider than tall), standing on its own tiny patch of grass.
{STYLE}
These are plain places: NO faces, NO eyes, no creatures, no animals.
Layout: 4 columns x 3 rows of equal square cells on ONE flat, solid, perfectly uniform pure magenta (#FF00FF) background. One home per cell, centred, about 75% of the cell width, with clear margin; no text, no letters, no grid lines.
Homes in order (left to right, top to bottom):
{listed}"""


BGS = {
    "lair": HEAD + f"""Image: a background for a calm mobile app screen, portrait 9:16, filling the whole image edge to edge.
Scene: the inside of a cosy burrow under an old tree, seen straight from the front: warm earthen walls, a few roots coming through the ceiling, a small round window of light at the top left. The large CENTRE and BOTTOM of the picture is a plain, calm, warm earthen wall and floor with almost no detail – a list of treasures will be laid over it.
{SCENE} Dark and warm, low contrast, earthy browns and ochres.
No animals, no creatures, no text.""",
    "ravine": HEAD + f"""Image: a background for a calm mobile app screen, portrait 9:16, filling the whole image edge to edge.
Scene: a quiet misty ravine in a forest at dusk, seen from above its edge: ferns and roots on the slopes, a thin brook far below, soft fog. The CENTRE is calm, foggy and almost empty – a list will be laid over it.
{SCENE} Muted grey-green and slate blue, low contrast.
No animals, no creatures, no text.""",
    "fair": HEAD + f"""Image: a background for a calm mobile app screen, portrait 9:16, filling the whole image edge to edge.
Scene: a small forest fair at a clearing on a Sunday: at the top, a string of faded cloth bunting between two trees and the striped canvas roofs of three small wooden market stalls; the stall counters are EMPTY. The lower half of the picture is calm trodden grass with almost no detail.
{SCENE}
No animals, no creatures, no people, no goods, no text.""",
    "icon": HEAD + """Image: an app icon, square 1:1, the picture fills the whole square edge to edge (no border, no rounded corners, no text, no letters).
Subject: a magpie in a fairy-tale picture-book style (ink line and soft muted watercolour) standing and holding a small knotted cloth bundle in its beak, seen from the side; the bird is centred and fits inside the middle 60% of the square, big clear shapes that read at small size.
Background: a flat warm moss-green background with a very soft lighter glow behind the bird.
Correct anatomy: two legs, two wings, one beak. No sparkles, no rays, nothing else in the picture.""",
}

JOBS = {k: creature(s) for k, s in SPECIES.items()}
JOBS["items"] = items()
JOBS["homes"] = homes()

# Interface icons: painted little objects, read at 28–32 dp. Names match ui/kit/Kit.kt (Ic) and tools/cut.py.
ICONS1 = [("help", "a small round wooden sign with a big question mark burnt into it (the only mark in the whole picture)"),
          ("paw", "a single brown animal paw print stamped in ink"),
          ("tent", "a small market stall tent with faded red and cream stripes and a little pennant"),
          ("gear", "a small brass cog wheel"),
          ("search", "a brass magnifying glass with a wooden handle"),
          ("open", "a small round wooden door, slightly ajar, warm light coming out"),
          ("book", "an open old book, pages fanned"),
          ("move", "a small wicker basket with a handle"),
          ("rune", "a flat grey pebble with one carved rune"),
          ("pen", "a goose quill pen dipped in a small ink pot"),
          ("gem", "a single cut red gemstone"),
          ("bundle", "a knotted cloth bundle with a flower print"),
          ("share", "a folded paper letter with a red wax seal"),
          ("drop", "a single falling autumn oak leaf"),
          ("title", "a small blank wooden name board hanging on two strings"),
          ("archive", "a small wooden footbridge over a misty gully")]
ICONS2 = [("import", "a wicker basket full of rolled letters"),
          ("export", "a leather satchel with a buckle"),
          ("restore", "a coil of rope with an iron hook"),
          ("trash", "a snuffed-out candle with a thin curl of smoke"),
          ("spark", "a small golden four-pointed sparkle"),
          ("globe", "a small old desk globe on a wooden stand"),
          ("bug", "a small brown beetle seen from above"),
          ("idea", "a small lit lantern"),
          ("bell", "a small brass hand bell"),
          ("chat", "a grey pigeon carrying a tiny letter"),
          ("heart", "a small leather coin pouch tied with string"),
          ("broom", "a small twig broom")]


def icons(items, cols, rows):
    listed = "\n".join(f"{i + 1}) {t}" for i, (_, t) in enumerate(items))
    return HEAD + f"""Image: a sheet of small interface icons for a cosy fairy-tale app, painted like tiny spot illustrations in an old storybook.
Style: bold, simple, instantly readable at a very small size (32 pixels): ONE object per icon, big clear silhouette, strong dark-brown ink outline, flat soft watercolour fill in a muted palette (moss green, rust, ochre, slate blue, warm brown), very little inner detail, no background, no shadow, no ground.
These are objects: NO faces and NO eyes on any object (the beetle and the pigeon are ordinary animals). No text, no letters, no numbers anywhere except the single question mark on the first sign.
Layout: {cols} columns x {rows} rows of equal square cells on ONE flat, solid, perfectly uniform pure magenta (#FF00FF) background. One icon per cell, centred, about 70% of the cell, with clear margin; no grid lines.
Icons in order (left to right, top to bottom):
{listed}"""


JOBS["icons1"] = icons(ICONS1, 4, 4)
JOBS["icons2"] = icons(ICONS2, 4, 3)
for s in SEASON:
    JOBS["glade_" + s] = glade(s)
JOBS.update(BGS)


def image_of(output):
    m = re.search(r"session id:\s*([0-9a-f-]+)", output)
    if not m:
        return None
    pngs = sorted((GEN / m.group(1)).glob("*.png"), key=lambda p: p.stat().st_mtime)
    return pngs[-1] if pngs else None


def run(name):
    dst = OUT / f"{name}.png"
    if dst.exists():
        print("skip", name, flush=True)
        return
    cmd = [shutil.which("codex.cmd") or shutil.which("codex") or "codex", "exec", "--skip-git-repo-check", "--sandbox", "read-only", "-"]
    r = None
    for _ in range(2):
        r = subprocess.run(cmd, input=JOBS[name], text=True, encoding="utf-8", errors="replace", capture_output=True, cwd=str(ROOT))
        p = image_of((r.stdout or "") + (r.stderr or ""))
        if p is not None:
            shutil.copy(p, dst)
            print("ok", name, flush=True)
            return
    print("FAIL", name, (r.stdout or "")[-300:], (r.stderr or "")[-300:], flush=True)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    want = sys.argv[1:]
    names = [k for k in JOBS if k in want] if want else list(JOBS)
    with ThreadPoolExecutor(4) as ex:
        list(ex.map(run, names))


if __name__ == "__main__":
    main()
