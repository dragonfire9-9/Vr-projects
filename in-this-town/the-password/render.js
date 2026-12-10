const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');
const root = __dirname;
const FPS = 60;
const only = process.argv[2] && process.argv[2] !== 'all' ? process.argv[2].split(',').map(Number) : null;

(async () => {
  const browser = await chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader'] });
  const page = await browser.newPage({ viewport: { width: 720, height: 1280 } });
  page.on('console', m => console.log('PAGE:', m.text()));
  page.on('pageerror', e => console.log('ERR:', e.message));
  await page.route('http://local/**', route => {
    const p = path.join(root, decodeURIComponent(new URL(route.request().url()).pathname));
    const type = p.endsWith('.js') ? 'text/javascript' : p.endsWith('.json') ? 'application/json' : 'text/html';
    route.fulfill({ body: fs.readFileSync(p), contentType: type });
  });
  await page.goto('http://local/index.html');
  await page.waitForFunction(() => window.ready === true, null, { timeout: 120000 });
  const dir = path.join(root, only ? 'preview' : 'frames');
  fs.mkdirSync(dir, { recursive: true });
  const DUR = await page.evaluate(() => window.DURATION);
  const N = Math.ceil(DUR * FPS); const part = process.argv[3] ? process.argv[3].split('/').map(Number) : [0, 1];
  let all = Array.from({ length: N }, (_, i) => i);
  if (process.env.RANGES) { const rs = process.env.RANGES.split(',').map(x => x.split('-').map(Number)); all = all.filter(i => rs.some(([a, b]) => i / FPS >= a && i / FPS < b)); }
  const idx = all.filter((_, j) => j % part[1] === part[0]);
  const times = only || idx.map(i => i / FPS);
  if (!only) console.log('total frames', N, 'dur', DUR);
  for (let i = 0; i < times.length; i++) {
    const data = await page.evaluate(t => window.renderAt(t), times[i]);
    const name = only ? `t_${times[i]}.jpg` : `f_${String(idx[i]).padStart(4, '0')}.jpg`;
    fs.writeFileSync(path.join(dir, name), Buffer.from(data.split(',')[1], 'base64'));
    if (!only && i % 60 === 0) console.log('frame', i);
  }
  await browser.close();
})();
