#!/usr/bin/env python3
"""Extract the CatCo Atlas artwork and remove labels rendered by Compose."""
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageOps

ROOT = Path(__file__).resolve().parents[1]
REFERENCES = ROOT / "docs/concepts/catco-atlas/genesis"
OUTPUT = ROOT / "android/app/src/main/res/drawable-nodpi"
SCALE = 3

sources = {
    "home": ("main-screen", 333),
    "library": ("library", 281),
    "words": ("words", 281),
    "school": ("school-words", 281),
    "personal": ("personal-words", 306),
    "practice": ("practice", 281),
}
images = {
    name: Image.open(REFERENCES / f"{filename}.png").convert("RGB").resize(
        (width * SCALE, 500 * SCALE), Image.Resampling.LANCZOS
    )
    for name, (filename, width) in sources.items()
}


def scaled(bounds):
    return tuple(p * SCALE for p in bounds)


def clean(image, bounds, donor=None):
    """Retouch lettering from the surrounding paper or replace an overlay."""
    left, top, right, bottom = scaled(bounds)
    if donor:
        width, height = right - left, bottom - top
        patch = image.crop(scaled(donor)).resize((width, height), Image.Resampling.BICUBIC)
        mask = Image.new("L", patch.size)
        ImageDraw.Draw(mask).rectangle((2, 2, width - 3, height - 3), fill=255)
        image.paste(patch, (left, top), mask.filter(ImageFilter.GaussianBlur(2)))
        return

    margin = 6 * SCALE
    region = (left - margin, top - margin, right + margin, bottom + margin)
    patch = image.crop(region)
    # Dark ink has substantially less red than the cream, gold, and rose paint.
    ink = patch.getchannel("R").point(lambda red: 255 if red < 187 else 0)
    focus = Image.new("L", patch.size)
    ImageDraw.Draw(focus).rectangle((margin, margin, right - left + margin, bottom - top + margin), fill=255)
    ink = ImageChops.multiply(ink, focus).filter(ImageFilter.MaxFilter(9))
    paper = ImageOps.invert(ink)
    blur = ImageFilter.GaussianBlur(5 * SCALE)
    weights = paper.filter(blur).tobytes()
    channels = []
    for channel in patch.split():
        weighted = ImageChops.multiply(channel, paper).filter(blur)
        values = bytes(min(255, round(value * 255 / weight)) if weight else 230
                       for value, weight in zip(weighted.tobytes(), weights))
        channels.append(Image.frombytes("L", patch.size, values))
    image.paste(Image.merge("RGB", channels), region[:2], ink.filter(ImageFilter.GaussianBlur(0.8)))


def asset(name, source, bounds, *, erase=(), radius=None, donors=()):
    image = images[source].copy()
    for area in erase:
        clean(image, area)
    for area, donor in donors:
        clean(image, area, donor=donor)
    picture = image.crop(scaled(bounds))
    if radius is not None:
        mask = Image.new("L", picture.size)
        ImageDraw.Draw(mask).rounded_rectangle(
            (0, 0, picture.width - 1, picture.height - 1), radius * SCALE, fill=255
        )
        picture.putalpha(mask.filter(ImageFilter.GaussianBlur(0.5)))
    picture.save(OUTPUT / f"atlas_{name}.webp", quality=91, method=6)


# Keep the illustrated CatCo mark, window, books, and carved plaques. The Android
# status bar draws its own glyphs above these images.
asset("home_scene", "home", (0, 0, 333, 187), erase=((150, 69, 227, 105),),
      donors=(((34, 3, 58, 14), (33, 15, 57, 24)),
              ((233, 2, 317, 14), (233, 12, 317, 19)),
              ((233, 20, 318, 47), (235, 82, 320, 105)),
              ((229, 52, 323, 79), (229, 84, 323, 111))))
asset("library_scene", "library", (0, 0, 281, 115), erase=((94, 90, 189, 110),),
      donors=(((18, 2, 42, 13), (18, 12, 42, 20)), ((175, 2, 266, 13), (175, 12, 266, 20))))
asset("words_scene", "words", (0, 0, 281, 103), erase=((84, 82, 200, 97),),
      donors=(((18, 2, 42, 13), (17, 12, 41, 18)), ((191, 2, 266, 13), (191, 13, 266, 18))))
asset("school_scene", "school", (0, 0, 281, 160), erase=((54, 132, 230, 152),),
      donors=(((9, 2, 35, 13), (9, 12, 35, 19)), ((219, 2, 271, 13), (219, 12, 271, 19))))
asset("personal_scene", "personal", (0, 0, 306, 76), erase=((164, 31, 254, 46),),
      donors=(((14, 2, 43, 13), (14, 13, 43, 19)), ((210, 2, 291, 14), (210, 14, 291, 20))))
asset("practice_scene", "practice", (0, 0, 281, 154), erase=((95, 126, 188, 146),))

asset("cover_general", "library", (8, 149, 273, 232), radius=21,
      erase=((127, 158, 203, 175), (130, 178, 228, 198)),
      donors=(((132, 201, 213, 222), (133, 220, 210, 225)),))
asset("cover_school", "library", (8, 237, 273, 316), radius=19,
      erase=((128, 244, 230, 262), (130, 265, 208, 284)),
      donors=(((131, 285, 211, 307), (132, 306, 210, 310)),))
asset("cover_personal", "library", (8, 321, 274, 405), radius=19,
      erase=((131, 328, 180, 347), (133, 347, 219, 368)),
      donors=(((131, 370, 209, 394), (132, 393, 207, 398)),))

asset("practice_review", "practice", (6, 155, 274, 264), radius=21,
      erase=((116, 164, 256, 198),),
      donors=(((117, 199, 254, 219), (118, 194, 255, 201)),
              ((116, 219, 261, 256), (264, 184, 266, 235))))
for name, bounds, label in (
    ("cards", (7, 266, 274, 315), (79, 282, 147, 298)),
    ("en_ru", (7, 316, 274, 361), (79, 326, 228, 343)),
    ("ru_en", (7, 360, 274, 403), (79, 370, 229, 386)),
    ("spelling", (7, 403, 274, 446), (79, 412, 158, 431)),
):
    asset(f"practice_{name}", "practice", bounds, radius=17, erase=(label,))

asset("school_empty", "school", (27, 207, 253, 331))
asset("home_review", "home", (10, 229, 323, 285), radius=18,
      erase=((79, 237, 176, 246), (79, 246, 226, 259)),
      donors=(((80, 260, 168, 274), (83, 271, 170, 277)),
              ((230, 236, 317, 279), (173, 261, 226, 280))))
asset("home_calendar", "home", (24, 190, 56, 221), radius=6)
asset("home_trophy", "home", (193, 297, 236, 343), radius=8)
asset("coin", "home", (235, 57, 253, 75), radius=9)
asset("home_dictionary", "home", (24, 360, 76, 397), radius=8)
asset("home_cards", "home", (100, 359, 154, 397), radius=8)
asset("home_practice", "home", (181, 359, 231, 397), radius=8)
asset("home_mission", "home", (133, 297, 177, 342), radius=6)
asset("add_icon", "library", (27, 415, 59, 439), radius=7)
asset("import_icon", "library", (151, 416, 181, 438), radius=8)
asset("speaker", "personal", (220, 159, 253, 194), radius=16)
asset("bookmark", "personal", (257, 159, 291, 194), radius=17)

for word, top, bottom in (
    ("abandon", 157, 180), ("ability", 183, 205), ("absent", 209, 231),
    ("accept", 235, 256), ("accident", 260, 282), ("adventure", 286, 308),
    ("answer", 312, 333), ("autumn", 337, 360), ("bookcase", 364, 384),
    ("brave", 389, 410),
):
    asset(f"word_{word}", "words", (13, top, 48, bottom), radius=5)

# The band is a separate slice. Its bottom seam meets the solid plum tab bar.
asset("nav_ornament", "practice", (0, 446, 281, 456))
