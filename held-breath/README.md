# Held Breath

A simultaneous-turn elemental fighting game. Both players choose one move in secret, then time runs until somebody can
act again. When it is over, the whole fight plays back once at full speed.

Four fighters, four things to own: **Dolmen** (earth) owns solids, **Ondra** (water) owns quantity and phase, **Vesk** (fire)
owns time, **Ilo** (air) owns vectors.

## Ways to play
- **Your first fight** starts by itself the first time: one minute, and it teaches you the game while you win it
- **Quick duel**: every move, best of three, about half a minute a round. Against the computer, or two on one device; **Teach a friend** begins with eight moves and a round in which both choices lie open
- **Climb**: seven bouts alone, a boss at the fourth and seventh, one new teaching after every win, colours and harder tiers to unlock
- **Full fight**: every move, against the computer, on one device or **Online**. One long fight, with ways out of a combo
- **Learn** has eight short lessons; every finished fight can be watched, saved and shared as a code

## Run it
Any static server works; there is no build step and there are no dependencies.
```bash
npx --yes serve held-breath
```
`npm run bundle` writes `dist/held-breath.html`, a single file that opens by double-click.

## Work on it
```bash
npm test
```
```bash
npm run balance -- --games 20
```
- `src/sim` deterministic engine: state is plain JSON, inputs are the only thing that varies, so replays and online play store only choices
- `src/fighters` one file per element: moves, objects, resource
- `src/render` canvas renderer; `src/render/el` the look of each element
- `src/ui` match screen and shell; `src/ai` opponent; `src/audio` synthesized sound; `src/net` online play
- `docs/DESIGN.md` what the game is; `docs/FEEL.md` what a turn should feel like, and the quick duel; `docs/CONTRACT.md` how modules talk to each other

## Credit
The turn format is inspired by Ivy Sly's *Your Only Move Is HUSTLE*, which you should play. Fighters, moves, art, sound, UI and code
here are original; this project is not affiliated with it or with any other game or show.
