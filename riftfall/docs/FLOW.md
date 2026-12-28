# Riftfall: screens

Launch to fighting: **Play**, and walk into the lift. **Again** after a shift goes straight back down.

```
Title ── Play ──────────> the Staff Room ── the lift ───> the shift ── Escape ──> On a break
  │                         │  ├ the trades, their lockers          ├ Back to it, What you carry, Options
  ├─ Continue ──────────────┼──┼────────────────────> the shift     ├ Give up (asks once)
  │                         │  ├ the Seedling (new things to find)  └ Save and quit ──> Title
  ├─ Play with friends      │  ├ Complaints (opt-in difficulty)
  │    ├ Host ─────────────>┤  ├ Notices (today's shift, a named one)
  │    └ Join ─────────────>┘  └ Records, lost property             the shift ends ──> Summary
  └─ Singleplayer, Multiplayer, Mods, Options,                        Again ──> the shift
     Minecraft's own title, Quit                                      Staff Room, The Seedling
```

## Rules
- One idea per screen. The main path is always the brightest thing on it and always answers to Enter.
- Back is always top left and always Escape. It goes up one level, never somewhere new. A page with nothing above it closes
  onto the world behind it, and its button says so.
- Everything can be reached with arrows, Tab and Enter. The mark that follows the keyboard is the same sap and the same open eye as the mouse gets.
- Screens are laid out once on a 420x236 canvas and scaled by whole pixels, so GUI scale changes nothing.
  Backgrounds run to the edge of the window.
- No half-built world is ever shown. From Play until the Staff Room is dressed, and from the lift until the first room is lit, the curtain (`Curtain`) is down.
- In the Staff Room a screen is something you walk up to (`StaffRoom.SPOTS`), opened with the inventory key or the right button, and closing it puts you back on your feet. Escape there is `GuiBreak`.

## Where a run lives
Play keeps one world of its own, the folder `riftfall-parish`: a void with the Staff Room in it, no weather, no mobs. The file
`riftfall.parish` inside it is what makes it ours; a folder of that name without the file belongs to the player, and the next
free name is used instead. (The name is older than the city. Changing it would lose people their saves.) No other world is opened, listed or written. `/rift` in any other world opens the same screens, and there is no Staff Room there.
