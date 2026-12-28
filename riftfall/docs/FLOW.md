# Riftfall: screens

Launch to fighting in two clicks: **Play**, **Go down**. Three if you want to be somebody else today.

```
Title ── Play ──────────> Who is on shift? ── Go down ──> the shift ── Escape ──> On a break
  │                         │  ├ Seedling (new things to find)      ├ Back to it, What you carry, Options
  ├─ Continue ──────────────┼──┼────────────────────> the shift     ├ Give up (asks once)
  │                         │  ├ Complain (opt-in difficulty)       └ Save and quit ──> Title
  ├─ Play with friends      │  ├ Other ways (today's shift, a named one)
  │    ├ Host ─────────────>┤  └ Records (found, your file)
  │    └ Join ─────────────>┘                         the shift ends ──> Summary
  └─ Singleplayer, Multiplayer, Mods, Options,          Again ──> the shift
     Minecraft's own title, Quit                        Change class ──> Who is on shift?
                                                        Title
```

## Rules
- One idea per screen. The main path is always the brightest thing on it and always answers to Enter.
- Back is always top left and always Escape. It goes up one level, never somewhere new. A page with nothing above it closes
  onto the world behind it, and its button says so.
- Everything can be reached with arrows, Tab and Enter. The mark that follows the keyboard is the same sap and the same open eye as the mouse gets.
- Screens are laid out once on a 420x236 canvas and scaled by whole pixels, so GUI scale changes nothing.
  Backgrounds run to the edge of the window.
- No world is ever shown. From Play until the first room is lit, the curtain (`Curtain`) is down.

## Where a run lives
Play keeps one world of its own, the folder `riftfall-parish`: a void with a platform in it, no weather, no mobs. The file
`riftfall.parish` inside it is what makes it ours; a folder of that name without the file belongs to the player, and the next
free name is used instead. (The name is older than the city. Changing it would lose people their saves.) No other world is opened, listed or written. `/rift` in any other world opens the same screens.
