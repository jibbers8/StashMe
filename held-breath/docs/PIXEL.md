# Art direction: pixel art (replaces every earlier note about posters, flat print, grain or smooth vector drawing)

The player asked for pixel art. Everything on the stage is real pixel art: one grid, hard edges, limited palette. It is our own
look: own palette, own silhouettes, own costumes, own stages. Do not imitate the sprites, palette, stages or interface of any existing game or show.

## The grid
- The world is drawn into one low-resolution buffer and scaled up by a WHOLE number with smoothing off. Never mix pixel sizes: effects,
  objects, fighters, floor, ghosts and stage all live in the same buffer. Camera position snaps to art pixels.
- The buffer is about 360 art pixels high (640 x 360 for a 1280 x 720 view, shown at 2x; 4x on a double-density screen).
- `ART = 0.8` art pixels per world unit in the normal view, so a fighter is about 74 px tall. The player asked for "slightly more detailed" than the
  first mock-up, which used 0.625. Zooming out redraws the world at ART 0.65 or 0.5 into the same buffer, so pixels on screen never change size.
- No anti-aliasing, no soft gradients, no blur, no rotation of finished bitmaps, no semi-transparent smears.

## How it stays pixel art while look modules keep drawing with canvas paths
The render core owns a **pixel pass**: each layer (stage, back objects, fighters, front objects and effects) is drawn at buffer resolution, then
1. alpha is cut hard (on or off; translucent things use an ordered 4x4 dither instead), and
2. every pixel snaps to the master palette through a lookup table, and
3. fighters and solids get a one-pixel dark outline, selective: lighter where light hits, none between a limb and the body it overlaps if the tones already separate them.
So `objects`, `garment`, `onEvent`, `during` keep the same signatures. Their authors must design FOR the grid:
- Nothing thinner than 1.3 world units (1 px). Detail smaller than 2.5 units is noise: remove it. Big readable shape first, then 2-4 secondary details (stitching, straps, folds, chips, cracks).
- Flat mid-tone fills: the pixel pass shades each colour region by form into 5 tones, light from the upper left. Paint your own light and shadow shapes only where form shading cannot know better. No gradients, no `glow` halos larger than a dithered ring of 2-4 px.
- Shape changes in steps: hold effect shapes 2-3 ticks and redraw, like hand-made frames. Use `hash(id + (t / 3 | 0))` for flicker, not smooth noise.
- Fire: 3-4 flat tones in chunky tongues that detach into square embers. Water: mid body, bright 1 px crest, a few white glints, blobs that break off.
  Ice: hard facets, white edge. Rock: big facets, lit top edge, crack lines 1 px. Wind: 1-2 px curved dashes with gaps that travel; never fog. Lightning: 2 px white core, 1 px coloured edge, hard angles, alternating two shapes.
  Steam and dust: round clusters that shrink and break apart rather than fade.

## Palette
One master palette of about 80 colours in ramps of 5-6: skin x3, bone/cloth neutrals, ochre-clay (earth), deep teal to foam (water), oxblood to straw (fire), slate-violet to pearl
(air), plus leaf, night and one signal colour. Hue shifts along each ramp (shadows cooler, lights warmer). `palette` in a look module names ramp colours.

## Animation
Simulation stays 60 Hz. Drawn poses step on threes (20 fps) during normal motion, on ones for the 4 ticks around contact, with one smear frame on fast limbs.
Feet lock to the pixel grid. Cloth chains draw 2-3 px thick with a pixel tip.

## Interface
Pixel-framed panels (stepped corners, 1 px light top edge, 1 px dark bottom edge, scaled by a whole number), pixel icons and thumbnails drawn from the same renderer at whole-number scale, a chunky original pixel
display face for names, buttons and numbers. Paragraph text of 14px and up stays in a clean readable font: legibility wins over style. Animations move in steps, not eases.

## Quality bar (from a reference clip the player shared: take the craft, never its content)
The clip's own fighters, costumes, arena and scenery are off limits. Ours are Dolmen, Ondra, Vesk and Ilo on our four stages, seen from the side.
- **Fine, rich sprites, not chunky minimal ones.** About 74 px tall with 4-5 tones per material: deep shadow, shadow, mid, light, highlight. Shade by form (muscle groups, cloth folds), not just by edge.
- **Coloured dark outlines.** Near-black outside, a darker tone of the same ramp for lines inside the figure.
- **Lush backgrounds, calm floor.** Big layered shapes with many tones and small believable detail (moss, chips, planks, rope) kept lower in contrast than the fighters. The floor strip where people stand stays pale or quiet so fighters pop.
- **Weight.** Hard contact shadow under every fighter and object, squashed when they are airborne.
- **Rock is built from columns.** A slab is a row of separate stone columns with uneven lit tops that rise one after another, with crumbs at the base. Broken rock becomes a heap, then scattered crumbs that STAY on the ground as decals for a few turns.
- **Trails of debris.** A thrown boulder sheds square chips that arc and settle. The same idea for droplets, embers and torn wind dashes.
- **Clean light.** Bright, saturated, daylight-clear colour. No murk, no overall tint, no bloom.
