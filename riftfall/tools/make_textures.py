#!/usr/bin/env python3
"""Draws every texture, block model, item model and blockstate for Riftfall. See docs/ART.md for the direction.

Deterministic: all noise is seeded, so rerunning gives the same bytes. Needs Pillow and numpy. Names shown to the player, sounds
and mod metadata are written by hand and are not touched here.

The drawing lives in tools/riftart: gui, glyphs, icons (with pictures), blocks (with model), weapons, bosses, mobs (with sculpt and stuff) and scene.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.dont_write_bytecode = True

from riftart import ambient, blocks, bosses, common, furniture, gui, icons, mobs, scene, stone, weapons  # noqa: E402

FIRST = {"rotation": [0, -135, 25], "translation": [0, 3, 1.5], "scale": [1.35, 1.35, 1.35]}
HELD = {"rotation": [0, 90, -35], "translation": [0, 1.25, -3.5], "scale": [.85, .85, .85]}
BOW = {"rotation": [5, 80, -45], "translation": [.75, 0, .25], "scale": [1, 1, 1]}


def item_models():
    for w in weapons.WEAPONS:
        name = w.__name__
        common.write_json({
            "parent": "builtin/generated",
            "textures": {"layer0": "riftfall:items/" + name},
            "display": {"thirdperson": BOW if name == "galebow" else HELD, "firstperson": FIRST},
        }, common.ASSETS, "models", "item", name + ".json")


def sweep():
    """Removes art this script no longer makes, so old textures cannot linger in the jar."""
    keep = set(common.WRITTEN)
    for folder in ("textures", "models", "blockstates"):
        for root, _, files in os.walk(os.path.join(common.ASSETS, folder)):
            for f in files:
                p = os.path.join(root, f)
                if p not in keep:
                    os.remove(p)
                    print("Removed " + os.path.relpath(p, common.ASSETS))


if __name__ == "__main__":
    for part in (gui, icons, ambient, blocks, stone, furniture, weapons, bosses, mobs, scene):
        part.write()
    item_models()
    sweep()
    print("Wrote %d files under %s" % (len(common.WRITTEN), common.ASSETS))
