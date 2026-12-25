// Turns the canvas into a video file. Everything is feature-detected; can() says up front whether to offer the button.
const TYPES = ['video/webm;codecs=vp9,opus', 'video/webm;codecs=vp9', 'video/webm;codecs=vp8', 'video/webm', 'video/mp4'];
const pickType = () => { try { return TYPES.find((t) => MediaRecorder.isTypeSupported(t)) || ''; } catch { return ''; } };
export const canRecord = (canvas) => typeof MediaRecorder === 'function' && !!canvas?.captureStream && !!pickType();

/** The picture to film. A small pixel canvas is first enlarged by a whole number, so every art pixel in the video is the same square. */
function film(canvas) {
  const k = Math.max(1, Math.floor(1920 / Math.max(canvas.width, canvas.height))), w = canvas.width * k, H = canvas.height * k;
  if (k === 1 && !(w & 1) && !(H & 1)) return { stream: canvas.captureStream(60), end() {} };
  const c = document.createElement('canvas'); c.width = w + (w & 1); c.height = H + (H & 1); // video encoders want even sizes
  const g = c.getContext('2d'); let id = 0;
  const copy = () => { // if the window changes shape while filming, stay centred and stay on whole numbers
    id = requestAnimationFrame(copy); const n = Math.max(1, Math.floor(Math.min(c.width / canvas.width, c.height / canvas.height))), a = canvas.width * n, b = canvas.height * n;
    if (a < c.width - 1 || b < c.height - 1) { g.fillStyle = '#0b0908'; g.fillRect(0, 0, c.width, c.height); } g.imageSmoothingEnabled = false; g.drawImage(canvas, (c.width - a) >> 1, (c.height - b) >> 1, a, b);
  }; copy();
  return { stream: c.captureStream(60), end() { cancelAnimationFrame(id); } };
}
/** recordClip(canvas, audio) → { stop(): Promise<Blob>, cancel() } */
export function recordClip(canvas, audio) {
  const type = pickType(), { stream, end } = film(canvas), parts = [];
  let untap = null; // a second listener on the master output, so the clip has the fight's sound
  try { const { context, output } = audio?.debug || {}; if (context && output) { const d = context.createMediaStreamDestination(); output.connect(d); untap = () => output.disconnect(d); for (const t of d.stream.getAudioTracks()) stream.addTrack(t); } } catch (err) { console.warn(err); }
  const rec = new MediaRecorder(stream, { mimeType: type, videoBitsPerSecond: 9e6 });
  rec.ondataavailable = (e) => { if (e.data?.size) parts.push(e.data); };
  const done = new Promise((ok, no) => { rec.onstop = () => { end(); for (const t of stream.getTracks()) t.stop(); try { untap?.(); } catch { /* closed */ } ok(new Blob(parts, { type: type.split(';')[0] })); }; rec.onerror = (e) => { end(); no(e.error || new Error('Recording failed')); }; });
  rec.start(500);
  return { stop() { if (rec.state !== 'inactive') rec.stop(); return done; }, cancel() { try { rec.stop(); } catch { /* already stopped */ } } };
}
/** Ask early whether the page around us can save files, so the save itself still happens inside the player's click. */
export const saver = () => Promise.resolve().then(() => window.claude?.use?.('downloads') ?? null).catch(() => null);
/** 'saved' | 'declined' | 'link': link means the caller should rely on the visible <a download> and the preview */
export async function saveFile(host, blob, filename) {
  if (!host) return 'link';
  try { await host.save({ filename, data: blob }); return 'saved'; } catch (err) { return err?.code === 'declined' ? 'declined' : 'link'; }
}
