const { chromium } = require('playwright');
(async () => {
  const b = await chromium.launch();
  const ctx = await b.newContext({ viewport: { width: 1600, height: 900 }, recordVideo: { dir: 'cap/vid', size: { width: 1600, height: 900 } } });
  const p = await ctx.newPage();
  await p.goto('file:///home/claude/trailer/src/launcher.html');
  await p.addStyleTag({content:`#fc{position:fixed;z-index:99999;width:26px;height:26px;border-radius:50%;background:rgba(80,240,230,.35);border:2px solid #7ff;box-shadow:0 0 18px #4ff;pointer-events:none;transform:translate(-50%,-50%);transition:transform .12s} #fc.down{transform:translate(-50%,-50%) scale(.6)}`});
  await p.evaluate(()=>{const d=document.createElement('div');d.id='fc';d.style.left='800px';d.style.top='450px';document.body.appendChild(d);
    window.__mv=(x,y)=>{d.style.left=x+'px';d.style.top=y+'px'}; window.__dn=(v)=>d.classList.toggle('down',v);});
  let cx=800, cy=450;
  async function moveTo(sel, steps=25){ const el = typeof sel==='string'? p.locator(sel).first(): sel; const bb = await el.boundingBox(); const tx=bb.x+bb.width/2, ty=bb.y+bb.height/2;
    for(let i=1;i<=steps;i++){ const k=i/steps, e=k<.5?2*k*k:1-Math.pow(-2*k+2,2)/2; const x=cx+(tx-cx)*e, y=cy+(ty-cy)*e; await p.mouse.move(x,y); await p.evaluate(([x,y])=>__mv(x,y),[x,y]); await p.waitForTimeout(16);} cx=tx; cy=ty; }
  async function click(sel){ await moveTo(sel); await p.evaluate(()=>__dn(true)); await p.mouse.down(); await p.waitForTimeout(90); await p.mouse.up(); await p.evaluate(()=>__dn(false)); }
  await p.waitForTimeout(1200);
  await click('button:has-text("NeoForge")'); await p.waitForTimeout(400);
  await click('button:has-text("Quality")'); await p.waitForTimeout(400);
  await click('button.play-btn'); await p.waitForTimeout(2600);
  await click('nav button:has-text("Instances"), button:has-text("Instances")'); await p.waitForTimeout(1300);
  await click('button:has-text("Classic PvP")'); await p.waitForTimeout(800);
  await click('button:has-text("Mods")'); await p.waitForTimeout(1500);
  await click('button:has-text("Settings")'); await p.waitForTimeout(800);
  await click('button:has-text("120 Hz")'); await p.waitForTimeout(800);
  await click('button.notebook-tab'); await p.waitForTimeout(2200);
  await ctx.close(); await b.close();
})();
