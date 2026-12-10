const { chromium } = require('playwright');
const fs=require('fs');
(async () => {
  const mode=process.argv[2];
  const b = await chromium.launch();
  const p = await b.newPage({ viewport:{width:1920,height:1080} });
  p.on('pageerror',e=>console.log('ERR',e.message)); p.on('console',m=>{if(m.type()==='error'||m.type()==='warning')console.log('PAGE',m.text().slice(0,300))});
  await p.goto('http://127.0.0.1:8765/scene.html'); await p.waitForFunction(()=>window.ready===true,null,{timeout:120000}); await p.evaluate(()=>document.fonts.ready);
  if(mode==='preview'){ fs.mkdirSync('prev',{recursive:true}); for(const t of process.argv[3].split(',')){ const s=Date.now(); await p.evaluate(t=>render(+t),t); await p.screenshot({path:`prev/p_${t}.jpg`,type:'jpeg',quality:85}); console.log(t,Date.now()-s,'ms'); } }
  else if(mode==="list"){ for(const i of process.argv[3].split(",").map(Number)){ await p.evaluate(t=>render(t),i/30); await p.waitForTimeout(400); await p.screenshot({path:`frames/${String(i).padStart(5,"0")}.jpg`,type:"jpeg",quality:93}); } }
  else { fs.mkdirSync('frames',{recursive:true}); const a=+process.argv[3], e=+process.argv[4];
    for(let i=a;i<e;i++){ await p.evaluate(t=>render(t),i/30); await p.screenshot({path:`frames/${String(i).padStart(5,'0')}.jpg`,type:'jpeg',quality:93}); if(i%60==0)console.log('f',i); } }
  await b.close();
})();
