#!/usr/bin/env python3
"""Generates the placeholder art for the Trading Cards prototype.

Produces the 16x16 item icons (cards, booster pack, card binder) and the Card Binder GUI
background. Each card gets a flat theme-coloured face inside a rarity-coloured frame, plus a
small emblem block so the themes are distinguishable at a glance. Replace the generated PNGs
under src/main/resources/assets/tradingcards/textures/ with real art when it exists.

Usage:  python3 tools/generate_placeholder_textures.py
"""

import pathlib
import struct
import zlib

SIZE = 16
ASSETS = (
    pathlib.Path(__file__).resolve().parent.parent
    / "src/main/resources/assets/tradingcards/textures"
)
OUT_DIR = ASSETS / "item"
GUI_DIR = ASSETS / "gui"

# Card Binder GUI geometry. Must stay in sync with CardBinderMenu / CardBinderScreen.
GUI_TEXTURE_SIZE = 256
PANEL_WIDTH = 176
PANEL_HEIGHT = 200
GRID_LEFT, GRID_TOP = 62, 22
PLAYER_INVENTORY_LEFT, PLAYER_INVENTORY_TOP = 8, 117
HOTBAR_TOP = 175
SLOT_SIZE = 18

# Vanilla GUI palette.
PANEL = (0xC6, 0xC6, 0xC6)
PANEL_LIGHT = (0xFF, 0xFF, 0xFF)
PANEL_DARK = (0x55, 0x55, 0x55)
SLOT_FILL = (0x8B, 0x8B, 0x8B)
SLOT_DARK = (0x37, 0x37, 0x37)


def shade(color, factor):
    return tuple(max(0, min(255, round(channel * factor))) for channel in color)


def write_png(path, pixels):
    """Writes an RGBA pixel grid (list of rows of (r, g, b, a)) as a PNG."""
    height = len(pixels)
    width = len(pixels[0])
    raw = b"".join(
        b"\x00" + b"".join(struct.pack("4B", *px) for px in row) for row in pixels
    )

    def chunk(tag, data):
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body))

    header = struct.pack(">2I5B", width, height, 8, 6, 0, 0, 0)
    path.write_bytes(
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", header)
        + chunk(b"IDAT", zlib.compress(raw, 9))
        + chunk(b"IEND", b"")
    )



def booster_pack_pixels():
    wrapper = (0x3B, 0x2A, 0x6B)
    wrapper_light = (0x5B, 0x45, 0x9E)
    edge = (0x1E, 0x14, 0x3A)
    star = (0xF5, 0xD9, 0x6B)
    transparent = (0, 0, 0, 0)

    rows = []
    for y in range(SIZE):
        row = []
        for x in range(SIZE):
            if x in (0, SIZE - 1) or y in (0, SIZE - 1):
                row.append(transparent)
            elif x in (1, SIZE - 2) or y in (1, SIZE - 2):
                row.append(edge + (255,))
            elif y in (2, 3):
                # Serrated tear-off strip along the top.
                row.append((edge if x % 2 == 0 else wrapper_light) + (255,))
            elif 6 <= x <= 9 and 7 <= y <= 10:
                row.append(star + (255,))
            elif (x + y) % 6 < 2:
                row.append(wrapper_light + (255,))
            else:
                row.append(wrapper + (255,))
        rows.append(row)
    return rows


# --- Card template layers -------------------------------------------------------------
# These are greyscale masks. The game multiplies each by a colour from the config, so white
# gives the colour at full strength and darker greys give shaded variants of it. Pixels left
# transparent are not drawn at all.

TRANSPARENT = (0, 0, 0, 0)


def card_face_pixels():
    """layer0: the card's inner face, with a soft vertical shade."""
    rows = []
    for y in range(SIZE):
        row = []
        for x in range(SIZE):
            if x <= 2 or x >= SIZE - 3 or y <= 1 or y >= SIZE - 2:
                row.append(TRANSPARENT)
            else:
                # 255 at the top down to ~70% at the bottom, so the tint reads as a gradient.
                shade = round(255 * (1.0 - 0.3 * (y / (SIZE - 1))))
                row.append((shade, shade, shade, 255))
        rows.append(row)
    return rows


def card_frame_pixels():
    """layer1: the border around the card, brighter on the inner edge."""
    rows = []
    for y in range(SIZE):
        row = []
        for x in range(SIZE):
            if x in (0, SIZE - 1):
                row.append(TRANSPARENT)
            elif x in (1, SIZE - 2) or y in (0, SIZE - 1):
                row.append((140, 140, 140, 255))
            elif x in (2, SIZE - 3) or y in (1, SIZE - 2):
                row.append((255, 255, 255, 255))
            else:
                row.append(TRANSPARENT)
        rows.append(row)
    return rows


def card_emblem_pixels():
    """layer2: the small block in the middle of the card."""
    rows = []
    for y in range(SIZE):
        row = []
        for x in range(SIZE):
            if 5 <= x <= 10 and 4 <= y <= 9:
                edge = x in (5, 10) or y in (4, 9)
                row.append((190, 190, 190, 255) if edge else (255, 255, 255, 255))
            else:
                row.append(TRANSPARENT)
        rows.append(row)
    return rows


def card_binder_pixels():
    """16x16 icon: a ring binder seen face on, with a card peeking out."""
    cover = (0x2E, 0x3E, 0x6B)
    cover_light = (0x45, 0x5A, 0x92)
    spine = (0x1B, 0x25, 0x42)
    ring = (0xC8, 0xCE, 0xDA)
    card = (0xE6, 0xDC, 0xC0)
    transparent = (0, 0, 0, 0)

    rows = []
    for y in range(SIZE):
        row = []
        for x in range(SIZE):
            if x == 0 or y in (0, SIZE - 1):
                row.append(transparent)
            elif x <= 3:
                # Spine with three rings down the left-hand side.
                row.append(((ring if x == 3 else spine) if y in (4, 7, 10) else spine) + (255,))
            elif x >= 12 and 3 <= y <= 12:
                # A card sticking out of the right-hand edge.
                row.append((card if x < SIZE - 1 else cover) + (255,))
            elif y in (1, SIZE - 2) or x == SIZE - 1:
                row.append(cover_light + (255,))
            else:
                row.append(cover + (255,))
        rows.append(row)
    return rows


def _blit_slot(pixels, left, top):
    """Draws a vanilla-style 18x18 slot cell with its top-left corner at (left, top)."""
    for dy in range(SLOT_SIZE):
        for dx in range(SLOT_SIZE):
            if dx == 0 or dy == 0:
                color = SLOT_DARK
            elif dx == SLOT_SIZE - 1 or dy == SLOT_SIZE - 1:
                color = PANEL_LIGHT
            else:
                color = SLOT_FILL
            pixels[top + dy][left + dx] = color + (255,)


def card_binder_gui_pixels():
    """The Card Binder GUI background, drawn into a 256x256 sheet."""
    transparent = (0, 0, 0, 0)
    pixels = [
        [transparent for _ in range(GUI_TEXTURE_SIZE)] for _ in range(GUI_TEXTURE_SIZE)
    ]

    # Panel with a vanilla-style bevel.
    for y in range(PANEL_HEIGHT):
        for x in range(PANEL_WIDTH):
            if x < 1 or y < 1:
                color = PANEL_LIGHT
            elif x >= PANEL_WIDTH - 1 or y >= PANEL_HEIGHT - 1:
                color = PANEL_DARK
            else:
                color = PANEL
            pixels[y][x] = color + (255,)

    # Inset frame around the nine card pockets, suggesting a binder page.
    for y in range(GRID_TOP - 4, GRID_TOP + 3 * SLOT_SIZE + 3):
        for x in range(GRID_LEFT - 4, GRID_LEFT + 3 * SLOT_SIZE + 3):
            on_edge = (
                y in (GRID_TOP - 4, GRID_TOP + 3 * SLOT_SIZE + 2)
                or x in (GRID_LEFT - 4, GRID_LEFT + 3 * SLOT_SIZE + 2)
            )
            if on_edge:
                pixels[y][x] = SLOT_DARK + (255,)

    # Card pockets: a 3x3 grid. Slot positions are the cell position plus one.
    for row in range(3):
        for col in range(3):
            _blit_slot(pixels, GRID_LEFT - 1 + col * SLOT_SIZE, GRID_TOP - 1 + row * SLOT_SIZE)

    # Player inventory and hotbar.
    for row in range(3):
        for col in range(9):
            _blit_slot(
                pixels,
                PLAYER_INVENTORY_LEFT - 1 + col * SLOT_SIZE,
                PLAYER_INVENTORY_TOP - 1 + row * SLOT_SIZE,
            )
    for col in range(9):
        _blit_slot(pixels, PLAYER_INVENTORY_LEFT - 1 + col * SLOT_SIZE, HOTBAR_TOP - 1)

    return pixels


def main():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    write_png(OUT_DIR / "card_face.png", card_face_pixels())
    write_png(OUT_DIR / "card_frame.png", card_frame_pixels())
    write_png(OUT_DIR / "card_emblem.png", card_emblem_pixels())
    write_png(OUT_DIR / "booster_pack.png", booster_pack_pixels())
    write_png(OUT_DIR / "card_binder.png", card_binder_pixels())
    print(f"Wrote 5 placeholder item textures to {OUT_DIR}")

    GUI_DIR.mkdir(parents=True, exist_ok=True)
    write_png(GUI_DIR / "card_binder.png", card_binder_gui_pixels())
    print(f"Wrote the Card Binder GUI background to {GUI_DIR}")


if __name__ == "__main__":
    main()
