#!/usr/bin/env python3
"""Draws every texture, block model, item model and blockstate for Riftfall. See docs/ART.md for the direction.

Deterministic: all noise is seeded, so rerunning gives the same bytes. Needs Pillow and numpy. Names shown to the player, sounds
and mod metadata are written by hand and are not touched here.

The drawing lives in tools/riftart: gui, glyphs, icons (with pictures), blocks (with fixtures and model), city, weapons, bosses, residents, tram, swan, matron, mobs (with sculpt and stuff) and scene.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.dont_write_bytecode = True

from riftart import ambient, blocks, bosses, city, common, furniture, groundskeeper, gui, icons, matron, menus, mobs, pump, residents, tram, scene, staff, stone, swan, weapons  # noqa: E402


# Written by hand for the living city, and small enough to stay that way.
BY_HAND = ("rift_living", "rift_glimmer", "living_plain", "rift_wade")


def sweep():
    """Removes art this script no longer makes, so old textures cannot linger in the jar."""
    keep = set(common.WRITTEN)
    for folder in ("textures", "models", "blockstates"):
        for root, _, files in os.walk(os.path.join(common.ASSETS, folder)):
            for f in files:
                p = os.path.join(root, f)
                if p not in keep and not f.startswith(BY_HAND):
                    os.remove(p)
                    print("Removed " + os.path.relpath(p, common.ASSETS))


if __name__ == "__main__":
    for part in (gui, icons, ambient, blocks, stone, furniture, weapons, bosses, groundskeeper, pump, mobs, residents, tram, swan, matron, scene, menus):
        part.write()
    for draw in list(city.ALL.values()) + [staff.staff]:
        draw()
    sweep()
    print("Wrote %d files under %s" % (len(common.WRITTEN), common.ASSETS))
