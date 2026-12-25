# Online play

Two players, no server of ours. Both commit in secret, then the same deterministic sim runs on both machines, so only
moves travel. Three ways to carry them, one interface.

| `mode` | What it is | Needs | Survives closing the page |
|---|---|---|---|
| `room` | Live. Both have the page open, meet by a 6 letter code. | claude.ai page with the `room` capability | A reload, yes. Both leaving, no: whoever is left waits. |
| `db` | Play by turn. Take a turn, close the page, come back tomorrow. | claude.ai page with `db` (and `user`), Contributor access or higher | Yes |
| `code` | Paste short texts to each other in any chat. | Nothing. Works on a static site, offline, anywhere. | Yes, on the same browser |

## Quick start for the shell

```js
import { createNet } from '../net/index.js';
const net = createNet();                 // starts looking for the platform in the background, never blocks, never throws

net.onChange((c) => {                    // fires now and again whenever something becomes available
  liveBtn.disabled = c.room.state !== 'ready';  liveNote.textContent = c.room.text;
  slowBtn.disabled = c.db.state !== 'ready';    slowNote.textContent = c.db.text;
});                                      // c.code.state is always 'ready': always offer it

const session = net.host({ mode: 'room', fighter: 'earth', stage: 2, name: 'Ana', clock: 0 });   // returns at once
// or  net.join({ mode: 'room', code: 'K7QX2M', fighter: 'air', name: 'Bo' })
session.onStatus((s) => {
  note.textContent = s.text;                                     // always a full sentence for the player
  if (s.status === 'waiting') codeBox.textContent = s.code;      // the code to give to a friend
  if (s.status === 'playing' && !view)
    view = createMatchView(root, { match: s.match, players: s.players(), renderer, audio, onEnd });
  if (s.status === 'error') showProblem(s.error.text);
});
```
Show every string with `textContent`. Names and codes come from another person's machine.

## `createNet()` → net
| Call | Result |
|---|---|
| `capabilities()` | Snapshot `{ room, db, code }`, each `{ state: 'checking'\|'ready'\|'off', text, why }`. `text` is ready to display, including the "you can look but not write here, play by code" case. |
| `onChange(cb)` | `cb(snapshot)` now and on every change. Returns unsubscribe. The platform can take over a minute to answer: after 10 s a mode reads `off`, and flips to `ready` if the answer comes later. |
| `host({ mode, fighter, stage, name, clock })` | A session, at once. `clock` is seconds per turn, 0 (default) for no timer. Not available in `code` mode. Optional `code` reuses a code (rematch: close both sessions, then host and join the same code). Optional `listed: true` shows a `db` match in `openMatches()`. |
| `join({ mode, code, fighter, name })` | A session, at once. In `code` mode, `code` is the whole pasted invite. |
| `peek(text)` | For a pasted invite: `{ name, fighter, stage }`, or null. Lets the select screen say who is waiting. Picks are open: the host picks first and the guest can see it. |
| `saved()` | `Promise` of unfinished matches, newest first: `[{ mode, code, me, name, fighter, peerName, peerFighter, turn, at }]`. Offer them as "Continue". Matches from another device appear once `db` is ready, so ask again when `onChange` says so. |
| `resume(entry)` | A session for one of those, at once. |
| `forget(entry)` | Removes it from this device. |
| `openMatches()` | `Promise` of listed `db` matches waiting for a guest: `[{ code, name, fighter, stage, at }]`. |

Problems never throw from `host`/`join`/`resume`: they arrive as `status: 'error'`.

## Session
| Field | Meaning |
|---|---|
| `status` | `connecting` → `waiting` (for the other player to join) → `playing` → `over`. Or `error` (final), or `closed`. |
| `text` | One sentence for the player about right now. |
| `error` | null or `{ code, text }`. Codes: `unavailable nohost taken full version cheat desync moved lost-seal readonly lost quota bad-invite bad-setup internal`. |
| `onStatus(cb)` | `cb(session)` now and on every change (also when the opponent locks in, drops or returns). Returns unsubscribe. |
| `ready` | Promise of `match`. Rejects if the session dies first. |
| `match` | `{ a, b, seed, stage }` for `createMatch` / `createMatchView`, null until agreed. |
| `me` | 0 for the host, 1 for the guest. |
| `peer` | null or `{ name, fighter, online }`; `online` is null when it cannot be known (`db`, `code`). |
| `players()` | Ready-made `players` array for `createMatchView`: `{ type:'human', name }` and `{ type:'remote', link, name }` in the right order. |
| `clock`, `code`, `mode`, `name` | As agreed. |
| `result` | null or `{ win: 0\|1\|-1, why: 'fight'\|'concede' }`. `over` can arrive while the last turn is still being animated: let the match view finish. |
| `concede()` | Gives the match to the opponent. |
| `close()` | Stops without conceding. The match stays in `saved()`. |
| `outbox`, `onOutbox(cb)`, `receive(text)` | `code` mode only, see below. |

## `session.link`, for the match view
`turn` is `state.turn` as it is **before** the commit: the first turn is 0.

```js
async function takeTurn(state, myAction) {                 // myAction may be null when I have nothing to choose
  const t = state.turn;
  await link.exchange(t, myAction);                        // resolves with the opponent's action once both are known
  commit(state, link.acts(t));                             // use this pair, not your own copy of myAction
  // ...step until the next open turn, exactly like run() in the engine...
  link.verify(t, hash(state)).then((r) => { if (!r.ok) state = r.state; });
}
```
| Call | Meaning |
|---|---|
| `exchange(turn, action)` | Seals and sends `action`, resolves with the opponent's (sanitized) action. The first action given for a turn is final: calling again with another one returns the same result. For a turn already played it answers from the log. Rejects with an `Error` that has `.code` (`over closed bad-turn` or a session error code) when the session ends first: catch it and let `onStatus` do the talking. |
| `acts(turn)` | `[action0, action1]`, the sanitized pair both machines use. Always commit this. It differs from what you passed in when the clock ran out, or when you were `busy` (then it is a plain `keep` without Drift). |
| `verify(turn, hash)` | Promise of `{ ok, state }`. Compares the view with the referee copy that net keeps. If `ok` is false, replace the view's state with `state`. The comparison with the opponent happens by itself and ends in `status: 'error'`, code `desync`. |
| `resume()` | The log so far, `[[a0, a1], ...]`. After `net.resume` play it through quickly (or start from `link.state()`), then go on. |
| `state(turn?)` | A copy of the referee state in front of `turn` (default: the newest). |
| `turn` | Number of turns fully known. Can be ahead of the turn on screen while you are `busy`. |
| `locked(turn?)` | My action if it is already decided for that turn (for example sealed before a reload), else null. If set, skip planning and call `exchange(turn, null)`. |
| `peerReady()` | True once the opponent has locked in for this turn. |
| `deadline()` | Time in ms (`Date.now()` scale) when my time is up, 0 without a clock. |
| `claim()` | See The clock. Returns false if it is too early. |
| `onForced(cb)` | `cb({ turn, action })` when my own client locked in for me. Close the planner and call `exchange(turn, null)`. |
| `close()` | Same as `session.close()`. |

If `modeOf(state, state.f[me])` is `'busy'` there is nothing to choose: call `exchange(turn, null)` straight away. A turn that only one player can act on skips the ceremony: the other side's action is a forced `keep`, nothing is sealed, and
`exchange` resolves as soon as the acting player's move is known. This is what keeps `code` mode short.

## `code` mode
Each player sends **one text per turn**, about 60 to 130 letters and digits, starting with `HB1`.

1. Host: `net.host({ mode:'code', ... })`. `session.outbox` is the invite. Show it with a Copy button.
2. Guest pastes it: `net.join({ mode:'code', code: text, fighter, name })`. Their `outbox` is the reply.
3. Host: `await session.receive(text)`. The host is now `playing` and picks a first move; the guest turns `playing` on receiving the text that carries it.
4. From here on the match view calls `link.exchange` as always. When a new text has to be sent, `outbox` changes and `onOutbox` fires.
   When `outbox` is not empty: "Copy this and send it", with a paste box under it.

`receive(text)` → `Promise<{ ok, code, text }>`. It never throws, and a rejected text changes nothing, so the player can just try
again. The text may have other words around it or line breaks in it. `code` is one of `empty damaged big version other-match own duplicate old ahead broken cheat desync`,
and `text` is the sentence to show. `outbox` is an empty string when nothing is owed, and it stays available after a reload.

## The clock
`clock` is advice until somebody uses it. By joining a match that has a clock, a player lets **their own client** lock in a plain
`wait` (or `keep`) for them, and only when two things are true: their own machine agrees that their time is up, and the opponent has
asked for it with `link.claim()` (allowed 5 s after the deadline). Nobody can ever produce an action for somebody else, so a player who
has closed the page cannot be moved: the match waits, and the other side can leave and keep the log as a replay. The view may also submit
the current plan by itself when `deadline()` passes. That needs no rule, it is the player's own client.

## Protocol
- `code` 6 letters. Host commits to a random 128-bit share, `hs = SHA-256(code, share)`. Guest answers with its own share in the clear.
  Host opens. `seed = SHA-256(both shares)`. Neither can steer it. `mid` = hash of code, `hs`, both picks, stage, clock and the guest share, so nothing
  from another match can be replayed.
- Turn: `H = SHA-256(mid, player, turn, action, 128-bit nonce)`. The action is written one single way (`shot:a=-12/40,0,1`: move, sorted
  integer parameters, drift x, drift y, feint). `player` inside the hash stops a mirror attack (echoing your seal back at you).
- A client publishes its opening only after it holds the other's `H`. From then on it ignores any other seal for that turn.
  An opening that does not match its seal ends the match (`cheat`).
- The nonce, the action and the opponent's seal are saved before the seal or the opening that depends on them leaves the machine.
- A player who comes back without their nonce (another device, storage wiped) may seal again, but opens only once the other side confirms it answered the new
  seal. If the other side had already opened, the player forfeits: `lost-seal`.
- Actions then go through the engine's `sanitize`, so an illegal one becomes `wait`/`keep` on both machines.
- Each client keeps a referee copy of the sim. Every message carries `turn:hash`. On a mismatch each side replays the whole log and compares
  again; only if both have done so and still differ is it a `desync`.
- Before the match both sides compare a fingerprint of the rules (`sim.RULES`, numbers of every move of the two fighters plus a short scripted fight), so two
  different versions of the page refuse each other with `version` instead of drifting apart. A saved match remembers the `RULES` it was begun
  under; after a change `saved()` marks it `old` and `resume()` ends in `version`.
- `room` and `db` send **absolute state**, never deltas: my hello, my current seal, my recent openings (in `db`, all of them), my hash, and a
  growing number `n`. Only the newest `n` counts, so drops, duplicates and reordering need no special handling. In `room` the packet also says
  which `n` it has seen, and both repeat theirs until it is acknowledged.
- `room`: the packet travels as presence in the named room `hb-<code>` (anybody who can open the page may set presence, and newcomers get it), and also on the topic `hb`
  for those who may send. A seat belongs to the `peer` label the platform stamps. After a reload the player proves it is them with
  the next key of a hash chain (each key hashes to the one before it, so it works however many reloads the other side missed), or with the same `by` id.
- `db`: `matches/<code>` is only a signpost (who hosts, who joined). Each player writes one document, `seats/<own id>/m/<code>-<0|1>`, that nobody
  else can write under the rules below. A private copy of the player's own record goes to `data/users/<id>/hb-<code>-<0|1>`, so a match can be continued on another device.
- `code`: a text holds `[opening I owe] [my moves on turns where only I could act] [my answer to your seal, or a new seal]`, a message number, a turn number,
  the state hash and a checksum, in base 62 (letters and digits only, so chat apps do not eat it). Seals are cut to 160 bits.

What it cannot stop: a player who sees they are losing can leave without opening. The match then simply stops for both.

## What the page has to declare
```json
{
  "room": { "topics": { "hb": "interact" } },
  "user": {},
  "db": { "rules": [
    { "path": "seats", "read": "view", "write": "owner" },
    { "path": "seats/{self}", "read": "view", "write": "interact" }
  ] }
}
```
`matches/...` and `data/users/<id>/...` use the platform defaults. Everything still works with `db: {}` and without `user`, but then any
Contributor could overwrite a seat document (which can stop a match, not win it), and a match cannot move to another device.
Viewers and Commenters cannot write to `db`: they get `off` with a sentence that points to `code` mode. Live play goes over presence and is open to them.

## Files
`index.js` interface and capability probing, `table.js` session, link and status shared by all modes, `duel.js` referee copy and rules fingerprint, `live.js` protocol for
`room` and `db`, `wires.js` the two transports, `paste.js` `code` mode, `codec.js` canonical actions, validation, base 62, `sha256.js`, `vault.js` storage, `text.js` every sentence shown.
Tests: `node --test test/net.test.mjs`. They run on a simulated clock with seeded randomness, so load does not matter and failures repeat; `NET_SEED=7` gives another set of drops and delays.
