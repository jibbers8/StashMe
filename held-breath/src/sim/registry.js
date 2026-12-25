// Content registry. Fighters and stage objects register themselves here; the engine only
// ever looks things up, so it has no import dependency on any one element.
export const FIGHTERS = {};
export const OBJECTS = {};
const REACT = {};

export function defineFighter(id, def) {
  def.id = id;
  def.byId = Object.create(null); // no inherited names: a peer may send 'constructor' as a move
  for (const m of def.moves) {
    m.total = m.total ?? m.startup + m.active + m.recovery;
    m.iasa = m.iasa ?? m.total;
    m.params = m.params || [];
    m.air = m.air || 'g';
    if (def.byId[m.id]) throw new Error('duplicate move ' + m.id);
    def.byId[m.id] = m;
  }
  FIGHTERS[id] = def;
}
export function defineObject(kind, def) { def.k = kind; OBJECTS[kind] = def; }

/** Two materials touching. fn(s, a, b) always receives them in the order given here. */
export function defineReaction(matA, matB, fn) { REACT[matA + '|' + matB] = fn; }
export function findReaction(ma, mb) {
  const f = REACT[ma + '|' + mb]; if (f) return [f, false];
  const g = REACT[mb + '|' + ma]; if (g) return [g, true];
  return null;
}
