const { chromium } = require('playwright');
const fs=require('fs');
(async () => {
  const mode=process.argv[2]; // "preview" t1,t2,... or "all"
  const b = await chromium.launch({args:['--disable-gpu-vsync']});
  const p = await b.newPage({ viewport: { width: 1920, height: 1080 } });
  p.on('console',m=>console.log('PAGE',m.text())); p.on('pageerror',e=>console.log('ERR',e.message));
  await p.goto('file:///home/claude/trailer/trailer.html'); await p.evaluate(()=>window.ready);
  await p.evaluate(()=>document.fonts.ready);
  if(mode==='preview'){ for(const t of process.argv[3].split(',')){ await p.evaluate(t=>render(+t),t); await p.screenshot({path:`cap/prev_${t}.jpg`,quality:80,type:'jpeg'}); } }
  else { fs.mkdirSync('out/frames',{recursive:true}); const N=56*30; const start=+(process.argv[3]||0), end=+(process.argv[4]||N);
    for(let i=start;i<end;i++){ await p.evaluate(t=>render(t),i/30); await p.screenshot({path:`out/frames/${String(i).padStart(5,'0')}.jpg`,type:'jpeg',quality:93}); if(i%150==0)console.log('frame',i); } }
  await b.close();
})();
