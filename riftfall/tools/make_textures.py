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

from riftart import ambient, blocks, bosses, common, furniture, gui, icons, menus, mobs, scene, stone, weapons  # noqa: E402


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
    for part in (gui, icons, ambient, blocks, stone, furniture, weapons, bosses, mobs, scene, menus):
        part.write()
    sweep()
    print("Wrote %d files under %s" % (len(common.WRITTEN), common.ASSETS))
