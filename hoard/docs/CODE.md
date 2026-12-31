# How it is put together

Minecraft 1.8.9, Forge 11.15.1.2318, MCP stable_22, **Java 8**, no new dependencies. Package `com.hoard`.

| Package | Knows about Minecraft | What |
|---|---|---|
| `engine.land` | no | The country: `Vox` (what it is made of), `Form` (shapes), `Volume`/`LandFile` (the cells), `Country` (makes it), `Light` (bakes it), `Baker`, `Places` |
| `engine.model` | no | `Model` (bones, boxes, painted pixels, sheets of skin), `Pose` |
| `engine.cast` | no | `Role` (a kind of creature: its model and how it moves), `Act` (one attack and its timing), `Motion` (what one of them is up to now) |
| `engine.gl` | no (LWJGL only) | `Renderer` draws a `Stage`. **It draws everything in the world**; Minecraft draws only menus and the HUD |
| `rpg` | no | Rules and lists: weapons, spells, charms, skills, foes' numbers, quests. Tested with JUnit |
| `game` | yes | The mod. `world` (the country as a Minecraft world), `fight`, `foe`, `hero`, `client`, `net` |

- **The land never changes** and is not saved. It is baked at build time into `assets/hoard/land/country.land`; chunks are made from it on demand for walking on. Gates, barrels and the like are actors on the
  stage plus `Hoard.LAND` blocks with `SORT` 1 (invisible, solid) where they stand.
- **A frame**: `client.Eyes` takes the place of Minecraft's `EntityRenderer`. It clears the `Stage`, everybody puts on it what should be seen (`Cast` the creatures, `Hands` the weapon, effects their motes, ribbons,
  marks, lamps, chips), and `Renderer.draw` draws it. Nobody else calls GL in the world. For a new source of things to draw, implement `client.Eyes.Prop` and add yourself to `Eyes.PROPS`.
- **Timing**: `Act` holds when a move hurts. The pose and the damage both read it.
- **Sides**: one to four players (`COOP.md`): never "the" player on the server. The server decides health, loot and deaths, and the client decides what our own weapon touched, at once, and tells the server. `net.Wire` carries it. Rendering code is only
  ever reached through `client.Client`.
- **Saving**: `hero.Hero.page("yours")`. **Things that happen**: `Deeds.tell` / `Deeds.listen`. **Sounds**: `client.Noises`, names in `docs/SOUNDS.md`.
- No allocation storms per frame, no log spam, no reflection by one name only (use `ReflectionHelper` with both the MCP and SRG name, or it breaks outside the workshop).
- GLSL 1.20 with `GL_EXT_texture_array`; must also run on a weak laptop with Look: Classic.
- Comments say why, briefly, in plain words. Match the code around you: no abbreviations that need a key, no stubs, no TODOs.
