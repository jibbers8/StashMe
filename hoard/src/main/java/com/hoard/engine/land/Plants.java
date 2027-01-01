package com.hoard.engine.land;

import java.util.stream.IntStream;

/**
 * What covers the ground, after the trees: leaf litter under whatever dropped it, grass in drifts and not everywhere, flowers in
 * company, reeds with their feet wet, moss where the sun never gets. Each kind keeps to its own places, which is what tells one part of the country from another.
 */
final class Plants {
    private static final int N = Terrain.N;
    private final Country c;
    private final Terrain t;
    private final Volume v;
    private final Woods woods;

    Plants(Country c, Woods woods) {
        this.c = c;
        this.woods = woods;
        t = c.terrain;
        v = c.v;
    }

    void grow(final int x0, final int z0, final int x1, final int z1) {
        // What lies on the ground first, all of it, since plants look at it
        IntStream.rangeClosed(z0, z1).parallel().forEach(z -> {
            for (int x = x0; x <= x1; x++) if (!c.claimed(x, z)) ground(x, z);
        });
        // By rows of sections, so that no two threads write to one
        IntStream.rangeClosed(z0 >> 4, z1 >> 4).parallel().forEach(cz -> {
            for (int z = Math.max(z0, cz * 16); z <= Math.min(z1, cz * 16 + 15); z++) for (int x = x0; x <= x1; x++) if (!c.claimed(x, z)) column(x, z);
        });
        IntStream.rangeClosed(z0 >> 4, z1 >> 4).parallel().forEach(cz -> {
            for (int z = Math.max(z0, cz * 16); z <= Math.min(z1, cz * 16 + 15); z++) for (int x = x0; x <= x1; x++) if (!c.claimed(x, z)) hang(x, z);
        });
        IntStream.rangeClosed(z0 >> 4, z1 >> 4).parallel().forEach(cz -> {
            for (int z = Math.max(z0, cz * 16); z <= Math.min(z1, cz * 16 + 15); z++) for (int x = x0; x <= x1; x++) if (c.claimed(x, z)) trodden(x, z);
        });
    }

    /** Where people have camped in the wood nothing grows, but leaves fall there as everywhere. */
    private void trodden(int x, int z) {
        int i = Terrain.at(x, z);
        if (t.kind[i] != Terrain.RUSTWOOD || t.road[i] != 0) return;
        // Whoever levelled the place did not tell the terrain.
        int top = Math.min(Land.HEIGHT - 6, t.top(x, z) + 8);
        while (top > 1 && v.cell(x, top, z) == 0) top--;
        Vox g = v.vox(x, top, z);
        if (!soft(g) && g != Vox.DIRT || Form.of(v.cell(x, top, z)) != Form.FULL) return;
        for (int y = top + 1; y < top + 5; y++) if (v.cell(x, y, z) != 0) return;
        float dice = Noise.at(x, 616, z);
        if (dice < (drift(x, z, 6, 615) > .55 ? .55 : .08)) v.set(x, top + 1, z, Vox.LEAVES);
        else if (dice > .97) v.set(x, top + 1, z, Vox.TWIGS);
    }

    private static float drift(int x, int z, double wide, int seed) {
        return Noise.layers(x / wide, z / wide, 2, seed);
    }

    private static boolean soft(Vox g) {
        return g == Vox.GRASS || g == Vox.MEADOW || g == Vox.LITTER || g == Vox.COPPER || g == Vox.DOWN || g == Vox.ALP || g == Vox.SEDGE || g == Vox.HEATH || g == Vox.MOSS || g == Vox.PEAT;
    }

    /** Leaves lie thickest near the trunk and thin out in patches past the edge of the crown. */
    private void ground(int x, int z) {
        int i = Terrain.at(x, z), top = t.top(x, z), kind = t.kind[i];
        if (t.road[i] != 0 || t.wet[i] != 0 || Walks.spring(x, z)) return;
        Vox g = v.vox(x, top, z);
        if (!soft(g)) return;
        int over = woods.cover[i];
        if (over == 0) return;
        Vox from = Vox.of(woods.whose[i] & 255), now = null;
        float n = drift(x, z, 7, 601);
        boolean deep = over * .078 + n > .62;
        if (from == Vox.PINE_LEAF || from == Vox.PINE_SNOW || from == Vox.COAST_LEAF || from == Vox.YEW_LEAF) now = deep && (kind != Terrain.COLD || g == Vox.ALP) ? Vox.NEEDLES : null;
        else if (from == Vox.BEECH_LEAF) now = deep ? Vox.COPPER : null;
        else if (kind == Terrain.RUSTWOOD) now = deep ? Vox.LITTER : null;
        else if (kind == Terrain.VALE && from != Vox.BUSH && from != Vox.WILLOW_LEAF) now = over * .065 + n > .8 ? Vox.LITTER : null;
        if (now != null) v.set(x, top, z, now);
    }

    private void column(int x, int z) {
        int i = Terrain.at(x, z), top = t.top(x, z), kind = t.kind[i], shore = t.shore[i], wet = t.wet[i] & 255, off = t.off[i];
        float dice = Noise.at(x, 602, z), pick = Noise.at(x, 603, z), low = drift(x, z, 11, 604), wide = drift(x, z, 34, 605), other = drift(x, z, 17, 606);
        if (wet > 0) {
            water(x, z, i, top, wet, kind, dice, pick, low, other);
            return;
        }
        int y = top + 1;
        if (v.cell(x, y, z) != 0) return;
        Vox g = v.vox(x, top, z);
        int over = woods.cover[i];
        if (t.road[i] != 0) {
            if (g == Vox.PLANK) return;
            // Things blown and kicked onto the road
            int by = 0;
            for (int k = 0; k < 4; k++) {
                int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0);
                if (t.road(nx, nz) != 0) continue;
                Vox b = v.vox(nx, t.top(nx, nz), nz);
                if (b == Vox.LITTER || b == Vox.COPPER) by++;
            }
            // Thick at the edge, where they blow in, and clear where people walk
            if (over > 0 && dice < (by > 0 ? .6 : .07) && kind == Terrain.RUSTWOOD) v.set(x, y, z, Vox.LEAVES);
            else if (dice > .955) v.set(x, y, z, Vox.PEBBLES);
            return;
        }
        // Grass is short beside a road and nothing tall leans over it
        boolean verge = off <= 1;
        Vox p = null;
        if (g == Vox.STONE || g == Vox.GRANITE || g == Vox.GRAVEL || g == Vox.BASALT || g == Vox.SHINGLE || g == Vox.CLIFF || g == Vox.SLATE || g == Vox.CHALK || g == Vox.MOSSTONE) {
            if (dice < .07) p = Vox.PEBBLES;
        } else switch (kind) {
            case Terrain.RUSTWOOD:
                p = wood(x, z, g, over, shore, verge, dice, pick, low, wide, other);
                break;
            case Terrain.SALLOWS:
                p = marsh(x, z, g, shore, verge, dice, pick, low, wide, other);
                break;
            case Terrain.COLD:
                if (g == Vox.ALP || g == Vox.SNOWY) {
                    double tuft = low > .52 ? .4 : .1;
                    p = dice < tuft ? g == Vox.ALP && top < 118 ? pick < .3 ? Vox.HEATHER : Vox.SHORT_GRASS : Vox.SNOW_GRASS : dice > .985 && g == Vox.ALP ? Vox.BELLFLOWER : dice > .95 ? Vox.PEBBLES : null;
                } else if (g == Vox.SNOW) {
                    if (dice < .012) p = Vox.SNOW_GRASS;
                    else drifted(x, y, z);
                } else if (g == Vox.NEEDLES) p = dice < .12 ? Vox.TWIGS : dice < .16 ? Vox.SNOW_GRASS : null;
                break;
            case Terrain.WESTERING:
                if (g == Vox.HEATH) {
                    // Heather in sheets, gorse in clumps on the seaward side of rises, thrift near the edge
                    if (other > .6 && dice < .5) p = Vox.GORSE;
                    else if (dice < (low > .42 ? .62 : .16)) p = Vox.HEATHER;
                    else if (dice > .93) p = Vox.SEDGE_TUFT;
                } else if (g == Vox.ALP) p = dice < .3 ? Vox.SHORT_GRASS : dice > (x < 130 ? .82 : .96) ? Vox.THRIFT : dice < .36 ? Vox.MARRAM : null;
                else if (g == Vox.PEAT) p = dice < .14 ? Vox.SEDGE_TUFT : dice > .95 ? Vox.PEBBLES : null;
                else if (g == Vox.SAND) p = low > .5 && dice < .4 ? Vox.MARRAM : dice > .98 ? Vox.PEBBLES : null;
                else if (g == Vox.NEEDLES) p = dice < .14 ? Vox.TWIGS : null;
                break;
            case Terrain.DOWNS:
                if (g == Vox.DOWN) p = dice < (low > .5 ? .34 : .1) ? Vox.MEADOW_SHORT : other > .62 && dice > .72 ? Vox.DAISY : dice > .97 ? pick < .5 ? Vox.THISTLE : Vox.POPPY : wide > .56 && dice > .86 ? Vox.CLOVER : null;
                else if (g == Vox.COPPER) p = dice < .3 ? Vox.LEAVES : null;
                break;
            default:
                p = vale(x, z, g, over, shore, verge, dice, pick, low, wide, other, y);
        }
        if (p != null && !(p.look == Vox.Look.PLANT && Sites.blocks(x, z, 1))) put(x, y, z, p);
    }

    private void put(int x, int y, int z, Vox p) {
        v.set(x, y, z, p);
        Vox head = p == Vox.SEED_LOW ? Vox.SEED_HIGH : p == Vox.REED_LOW ? Vox.REED_HIGH : p == Vox.FOXGLOVE_LOW ? Vox.FOXGLOVE_HIGH : null;
        if (head == null) return;
        if (v.cell(x, y + 1, z) == 0) v.set(x, y + 1, z, head);
        else v.set(x, y, z, p == Vox.FOXGLOVE_LOW ? Vox.FERN : Vox.MEADOW_TALL);
    }

    private Vox wood(int x, int z, Vox g, int over, int shore, boolean verge, float dice, float pick, float low, float wide, float other) {
        boolean leafy = g == Vox.LITTER || g == Vox.COPPER;
        if (g == Vox.MEADOW) return dice < .3 ? Vox.MEADOW_SHORT : dice > .8 ? pick < .6 ? Vox.DAISY : Vox.BELLFLOWER : dice > .77 ? Vox.CLOVER : null;
        if (g == Vox.MUD || g == Vox.ROOTS || g == Vox.DIRT) return dice < .1 ? Vox.TWIGS : null;
        // Under beeches there is nothing but leaves
        if (g == Vox.COPPER) return dice < .26 ? Vox.LEAVES : dice < .3 ? Vox.TWIGS : dice > .992 ? Vox.MUSHROOM : null;
        if (g == Vox.NEEDLES) return dice < .1 ? Vox.TWIGS : dice > .985 ? Vox.TOADSTOOL : null;
        if (g == Vox.MOSS) return dice < (low > .5 ? .34 : .08) ? Vox.FERN : dice > .97 ? Vox.MUSHROOM : dice > .94 ? Vox.LEAVES : null;
        if (verge) return dice < .3 ? leafy ? Vox.LEAVES : Vox.SHORT_GRASS : dice > .97 ? Vox.PEBBLES : null;
        // Bracken stands in the open and at the edges, ferns in the shade, brambles where a tree has let the light in
        if (low > .58 && dice < .62) return over > 3 ? Vox.FERN : pick < .8 ? Vox.BRACKEN : Vox.FERN;
        if (other > .66 && over < 4 && dice < .55) return Vox.BRAMBLE;
        if (leafy) return dice < .3 ? Vox.LEAVES : dice < .36 ? Vox.TWIGS : dice > .985 ? pick < .5 ? Vox.TOADSTOOL : Vox.MUSHROOM : dice > .96 ? Vox.FERN : null;
        if (over == 0) {
            if (wide > .56 && dice < .06) return Vox.FOXGLOVE_LOW;
            return dice < .06 ? Vox.TALL_GRASS : dice < .46 ? Vox.SHORT_GRASS : dice > .985 ? Vox.SAPLING : null;
        }
        return dice < .18 ? Vox.SHORT_GRASS : dice > .93 ? Vox.LEAVES : null;
    }

    private Vox vale(int x, int z, Vox g, int over, int shore, boolean verge, float dice, float pick, float low, float wide, float other, int y) {
        if (g == Vox.SAND || g == Vox.GRAVEL || g == Vox.MUD) {
            if (shore <= 2 && low > .54 && dice < .5 && t.wet(x, z) == 0) return pick < .3 ? Vox.CATTAIL : Vox.REED_LOW;
            return dice > .94 ? Vox.PEBBLES : null;
        }
        if (!verge && Walks.reeds(x, z)) return dice < .7 ? Vox.REED_LOW : null;
        if (g == Vox.LITTER) return dice < .22 ? Vox.LEAVES : dice < .27 ? Vox.SHORT_GRASS : dice > .985 ? Vox.MUSHROOM : null;
        if (g != Vox.MEADOW) return null;
        if (Walks.ring(x, z)) return Vox.TOADSTOOL;
        if (verge) return dice < .34 ? Vox.MEADOW_SHORT : dice > .95 ? pick < .4 ? Vox.DAISY : Vox.CLOVER : null;
        if (shore < 5 && low > .5 && dice < .4) return pick < .5 ? Vox.SEDGE_TUFT : pick < .56 ? Vox.BELLFLOWER : pick < .75 ? Vox.MEADOW_TALL : Vox.MEADOW_SHORT;
        if (over > 2) return dice < .26 ? Vox.MEADOW_SHORT : dice > .97 ? Vox.FERN : null;
        // Uncut hay stands in swathes; between them the grass is grazed short, with flowers where the soil is thin
        if (wide > .67 && low > .47) return dice < .4 ? Vox.SEED_LOW : dice < .7 ? Vox.MEADOW_TALL : dice > .97 ? Vox.POPPY : null;
        if (wide > .6) return dice < .1 ? Vox.MEADOW_TALL : dice < .5 ? Vox.MEADOW_SHORT : dice > .95 ? Vox.POPPY : null;
        if (other > .63) return dice < .24 ? Vox.DAISY : dice < .5 ? Vox.MEADOW_SHORT : null;
        if (other < .32) return dice < .12 ? Vox.BELLFLOWER : dice < .4 ? Vox.MEADOW_SHORT : dice > .9 ? Vox.CLOVER : null;
        return dice < (low > .5 ? .34 : .12) ? Vox.MEADOW_SHORT : dice > .992 ? Vox.THISTLE : dice > .98 ? Vox.CLOVER : null;
    }

    private Vox marsh(int x, int z, Vox g, int shore, boolean verge, float dice, float pick, float low, float wide, float other) {
        if (verge) return dice < .2 ? Vox.SEDGE_TUFT : null;
        if (Walks.reeds(x, z)) return dice < .82 ? Vox.REED_LOW : Vox.CATTAIL;
        // Lights in the dark places
        if (other > .665 && dice < .16) return Vox.GLOWCAP;
        if (shore <= 3 && low > .46 && dice < (low > .56 ? .5 : .12)) return pick < .4 ? Vox.CATTAIL : pick < .7 ? Vox.SEDGE_TUFT : Vox.REED_LOW;
        if (g == Vox.MUD) return dice < .08 ? Vox.SEDGE_TUFT : dice > .97 ? Vox.TWIGS : null;
        if (g == Vox.PEAT) return dice < .16 ? Vox.SEDGE_TUFT : dice > .96 ? Vox.TWIGS : dice > .94 ? Vox.MUSHROOM : null;
        if (g == Vox.MOSS) return dice < .1 ? Vox.FERN : dice > .95 ? Vox.MUSHROOM : null;
        if (wide > .66 && low > .5) return dice < .34 ? Vox.REED_LOW : dice < .5 ? Vox.SEDGE_TUFT : null;
        // In a fen the sedge is the ground: it stands in drifts, and between them there is next to nothing.
        return dice < (low > .54 ? .5 : .04) ? Vox.SEDGE_TUFT : null;
    }

    /** Reed beds on mud just under the surface, and lilies where the water stands still. */
    private void water(int x, int z, int i, int top, int wet, int kind, float dice, float pick, float low, float other) {
        if (wet > 100 || t.road[i] != 0 || kind == Terrain.WESTERING || kind == Terrain.DOWNS || wet == 62 && kind != Terrain.SALLOWS) return;
        boolean still = Math.abs(t.flow[i * 2]) + Math.abs(t.flow[i * 2 + 1]) < 14;
        if (!still || v.cell(x, wet + 1, z) != 0 || v.vox(x, wet, z) != Vox.WATER) return;
        int deep = wet - top;
        if (deep == 1 && low > .56 && dice < .7) {
            v.set(x, wet, z, Vox.MUD);
            if (dice < .56) put(x, wet + 1, z, pick < .2 ? Vox.CATTAIL : Vox.REED_LOW);
        } else if (deep >= 1 && deep < 6 && other > .56 && dice < .34) v.set(x, wet + 1, z, Vox.LILY);
    }

    /** Snow blown against whatever stands higher. */
    private void drifted(int x, int y, int z) {
        int higher = 0;
        for (int k = 0; k < 4; k++) if (t.top(x + (k == 0 ? 1 : k == 1 ? -1 : 0), z + (k == 2 ? 1 : k == 3 ? -1 : 0)) >= y) higher++;
        if (higher > 0 && Noise.at(x, 607, z) < .75) v.set(x, y, z, Vox.SNOW, higher > 1 ? Form.LAYER2 : Form.LAYER1);
    }

    /** What clings to upright faces and hangs from branches: ivy on trunks and old rock, moss from the undersides of limbs. */
    private void hang(int x, int z) {
        int i = Terrain.at(x, z), kind = t.kind[i], top = t.top(x, z);
        if (kind == Terrain.COLD || kind == Terrain.DOWNS || kind == Terrain.WESTERING) return;
        float vine = drift(x, z, 6, 611);
        if (kind == Terrain.SALLOWS || kind == Terrain.RUSTWOOD) {
            if (Noise.at(x, 612, z) < (kind == Terrain.SALLOWS ? .3 : .13)) for (int y = top + 3; y < top + 14; y++) {
                int a = v.cell(x, y + 1, z);
                if (a == 0 || v.cell(x, y, z) != 0) continue;
                String n = Vox.of(a).name();
                if (a >> 8 != 0 || !n.endsWith("_BARK") && !n.endsWith("_MOSS") && Vox.of(a) != Vox.DEAD_WOOD) continue;
                int down = 1 + (int) (Noise.at(x, 613, z) * 3);
                for (int k = 0; k < down && v.cell(x, y - k, z) == 0 && y - k > top + 1; k++) v.set(x, y - k, z, Vox.WILLOW_HANG);
                break;
            }
        }
        if (vine < .56) return;
        for (int y = top + 1; y < top + 9; y++) {
            if (v.cell(x, y, z) != 0) continue;
            if ((y - top) * .035 > vine - .56 + Noise.at(x, 614, z) * .16) break;
            for (int k = 0; k < 4; k++) {
                int a = v.cell(x + (k == 0 ? 1 : k == 1 ? -1 : 0), y, z + (k == 2 ? 1 : k == 3 ? -1 : 0));
                if (a == 0 || a >> 8 != 0) continue;
                Vox w = Vox.of(a);
                if (w == Vox.OAK_BARK || w == Vox.OAK_MOSS || w == Vox.STONE || w == Vox.MOSSTONE || w == Vox.CLIFF || w == Vox.BEECH_BARK && kind == Terrain.VALE) {
                    v.set(x, y, z, Vox.IVY);
                    break;
                }
            }
        }
    }
}
