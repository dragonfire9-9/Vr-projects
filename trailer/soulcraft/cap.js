const { chromium } = require('playwright');
const fs=require('fs');
const FPS=30, DUR=42;
(async () => {
  const b = await chromium.launch();
  const p = await b.newPage({ viewport:{width:1920,height:1080}, deviceScaleFactor:2 });
  await p.clock.install({time:new Date('2026-12-10T20:00:00')});
  await p.goto('file:///home/claude/sc/launcher.html');
  await p.clock.runFor(500); await p.waitForTimeout(800);
  const box=async s=>{const bb=await p.locator(s).first().boundingBox();return bb};
  const T={tab:'.nav button:has-text("Play")', neo:'button:has-text("NeoForge")', play:'button.play-btn', inst:'.nav button:has-text("Instances")', sky:'button:has-text("Skyblock")', pvp:'button:has-text("Classic PvP")', mods:'.nav button:has-text("Mods")', install:'button.btn.primary >> nth=1', set:'.nav button:has-text("Settings")', hz:'button:has-text("120 Hz")', ver:'#verSel, select >> nth=0'};
  // waypoints: [time, target or [x,y], click?]
  const W=[[0,[1500,950]],[8.0,[1500,950]],[10.8,'tab'],[14.6,'tab'],[16.2,'neo',1],[17.0,'neo'],[17.9,'play',1],[20.6,'play'],[21.3,'inst',1],[22.5,'sky'],[23.6,'pvp',1],[24.4,'pvp'],[25.3,'mods',1],[26.2,'mods'],[27.0,'install',1],[28.4,'install'],[29.3,'set',1],[30.2,'set'],[31.0,'hz',1],[32.4,'hz'],[33.3,'tab',1],[34.5,'neo'],[35.6,'play'],[36.6,[1300,620]],[42,[1300,620]]];
  const resolved=[]; // resolve target boxes lazily at segment start (page changes)
  const log=[]; fs.mkdirSync('ui',{recursive:true});
  let wi=0, from={x:1500,y:950}, to=null;
  const pos=async (w)=>{ if(Array.isArray(w[1]))return {x:w[1][0],y:w[1][1]}; const bb=await box(T[w[1]]); return {x:bb.x+bb.width/2,y:bb.y+bb.height/2,bb}; };
  let cur={x:1500,y:950}; let segA=await pos(W[0]), segB=await pos(W[1]);
  const targets={};
  for(let f=0; f<FPS*DUR; f++){
    const t=f/FPS;
    let need=false; while(wi<W.length-2 && t>=W[wi+1][0]){ wi++; segA=segB; need=true; }
    const [ta]=W[wi],[tb]=W[wi+1]; let k=Math.min(1,(t-ta)/(tb-ta)); k=k<.5?4*k*k*k:1-Math.pow(-2*k+2,3)/2;
    cur={x:segA.x+(segB.x-segA.x)*k, y:segA.y+(segB.y-segA.y)*k};
    await p.mouse.move(cur.x,cur.y);
    // click when we arrive at a click waypoint
    const arrive=W.findIndex(w=>Math.abs(w[0]-t)<1e-6 && w[2]);
    let clicked=false;
    if(arrive>=0){ await p.mouse.down(); await p.mouse.up(); clicked=true; }
    await p.clock.runFor(1000/FPS); await p.waitForTimeout(clicked?250:5);
    if(need){ segB=await pos(W[wi+1]); if(segB.bb) targets[W[wi+1][1]+'@'+W[wi+1][0]]=segB.bb; }
    await p.screenshot({path:`ui/${String(f).padStart(4,'0')}.jpg`,type:'jpeg',quality:90});
    log.push({t,x:cur.x,y:cur.y,c:clicked?1:0});
    if(f%150==0) console.log('f',f);
  }
  // key boxes on play page for close-ups
  fs.writeFileSync('uilog.json',JSON.stringify({log,targets}));
  await b.close();
})();
