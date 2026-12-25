// Optional: packs the game into one HTML file that opens by double-click (dist/held-breath.html).
// Development and hosting use the plain modules; this is only for offline copies. Needs network once, for esbuild.
import { execFileSync } from 'node:child_process';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
const root = fileURLToPath(new URL('..', import.meta.url)), rd = (p) => readFileSync(root + p, 'utf8');
mkdirSync(root + 'dist', { recursive: true });
execFileSync('npx', ['--yes', 'esbuild@0.25.0', 'src/main.js', '--bundle', '--format=esm', '--target=es2022', '--charset=utf8', '--outfile=dist/bundle.js'], { cwd: root, stdio: 'inherit' });
const js = rd('dist/bundle.js').replace(/<\/script/gi, '<\\/script');
const html = rd('index.html')
  .replace(/<link rel="stylesheet" href="(css\/[^"]+)">/g, (_, p) => '<style>\n' + rd(p) + '\n</style>')
  .replace('<script type="module" src="src/main.js"></script>', () => '<script type="module">\n' + js + '\n</script>');
writeFileSync(root + 'dist/held-breath.html', html);
console.log('dist/held-breath.html', (html.length / 1024).toFixed(0) + ' KB');
