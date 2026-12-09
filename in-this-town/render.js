const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');
const root = __dirname;
const FPS = 30, DUR = 20;
const only = process.argv[2] ? process.argv[2].split(',').map(Number) : null;

(async () => {
  const browser = await chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader'] });
  const page = await browser.newPage({ viewport: { width: 720, height: 1280 } });
  page.on('console', m => console.log('PAGE:', m.text()));
  page.on('pageerror', e => console.log('ERR:', e.message));
  await page.route('http://local/**', route => {
    const p = path.join(root, decodeURIComponent(new URL(route.request().url()).pathname));
    const type = p.endsWith('.js') ? 'text/javascript' : 'text/html';
    route.fulfill({ body: fs.readFileSync(p), contentType: type });
  });
  await page.goto('http://local/index.html');
  await page.waitForFunction(() => window.ready === true);
  const dir = path.join(root, only ? 'preview' : 'frames');
  fs.mkdirSync(dir, { recursive: true });
  const times = only || Array.from({ length: FPS * DUR }, (_, i) => i / FPS);
  for (let i = 0; i < times.length; i++) {
    const data = await page.evaluate(t => window.renderAt(t), times[i]);
    const name = only ? `t_${times[i]}.jpg` : `f_${String(i).padStart(4, '0')}.jpg`;
    fs.writeFileSync(path.join(dir, name), Buffer.from(data.split(',')[1], 'base64'));
    if (!only && i % 60 === 0) console.log('frame', i);
  }
  await browser.close();
})();
