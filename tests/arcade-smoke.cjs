const fs=require('node:fs'), vm=require('node:vm'), assert=require('node:assert/strict');
const noop=()=>{};
const g={fillRect:noop,fillText:noop,beginPath:noop,lineTo:noop,moveTo:noop,closePath:noop,fill:noop};
const canvas={getContext:()=>g,addEventListener:noop};
const ctx={document:{getElementById:()=>canvas},innerWidth:390,innerHeight:844,addEventListener:noop,requestAnimationFrame:noop,performance:{now:()=>0},console};
const file=process.argv[2]||'app/src/main/assets/arcade.html';
const js=fs.readFileSync(file,'utf8').match(/<script>\s*([\s\S]*?)<\/script>/)[1];
vm.createContext(ctx);vm.runInContext(js,ctx);
assert.equal(vm.runInContext('demos.length',ctx),5);
for(let i=0;i<5;i++){
  vm.runInContext('active='+i+';resize();for(let k=0;k<1200;k++)scene.frame(.05)',ctx);
  console.log('Arcade scene '+i+' passed 60 seconds.');
}
for(let i=0;i<5;i++){
 vm.runInContext('elapsed=44.99;last=1000;loop(1050)',ctx);
 assert.equal(vm.runInContext('active',ctx),i);
}
console.log('Five-scene autoplay loop passed.');
