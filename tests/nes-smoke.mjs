import fs from 'node:fs';
import vm from 'node:vm';
import path from 'node:path';
import {pathToFileURL} from 'node:url';
import assert from 'node:assert/strict';

const packageDir=process.env.JSNES_PACKAGE;
if(!packageDir)throw Error('JSNES_PACKAGE is required');
const jsnes=await import(pathToFileURL(path.join(packageDir,'src/index.js')).href);
const fakeCanvasContext={createImageData:(w,h)=>({data:new Uint8ClampedArray(w*h*4)}),putImageData(){}};
function element(id=''){return {id,value:'',textContent:'',tagName:'DIV',disabled:false,classList:{add(){},remove(){},toggle(){}},append(){},replaceChildren(){},addEventListener(){},getContext(){return fakeCanvasContext}}}
const elements=new Map();const getElementById=id=>{if(!elements.has(id))elements.set(id,element(id));return elements.get(id);};
const storage=new Map();
const env={jsnes,console,atob,btoa,Uint8Array,Uint32Array,Uint8ClampedArray,performance,confirm:()=>true,localStorage:{getItem:k=>storage.get(k),setItem:(k,v)=>storage.set(k,v),removeItem:k=>storage.delete(k)},document:{getElementById,querySelectorAll:()=>[],createElement:()=>element(),addEventListener(){},hidden:false},addEventListener(){},requestAnimationFrame(){}};
env.window=env;
vm.createContext(env);
const html=fs.readFileSync('app/src/main/assets/nes.html','utf8');
vm.runInContext(html.match(/<script>\s*([\s\S]+)<\/script>/)[1],env);
// Original minimal homebrew test ROM, generated entirely here; no commercial ROM.
const raw=new Uint8Array(16+16384+8192);raw.set([0x4e,0x45,0x53,0x1a,1,1],0);
raw.fill(0xea,16,16+16384);
// Continuously latch controller, read A, and store value at RAM $10.
raw.set([0x78,0xd8,0xa9,0x01,0x8d,0x16,0x40,0xa9,0x00,0x8d,0x16,0x40,0xad,0x16,0x40,0x85,0x10,0x4c,0x02,0x80],16);
for(let i=0;i<3;i++){raw[16+0x3ffa+i*2]=0x00;raw[16+0x3ffb+i*2]=0x80;}
const rom=Buffer.from(raw).toString('base64');
env.testRom=rom;
vm.runInContext('onRomPicked(0,testRom,"");onRomPicked(1,testRom,"");startPlay(0);$("level").value=1;beginRecording();',env);
assert.equal(vm.runInContext('mode',env),'manual');
assert.equal(vm.runInContext('!!recording',env),true);
vm.runInContext('for(let i=0;i<90;i++){held=i<45?1:0;runFrame()}saveRecording();',env);
assert.equal(vm.runInContext('meta.clips.length',env),1);
vm.runInContext('showMenu();startPlay(1);$("level").value=1;beginRecording();for(let i=0;i<90;i++){held=i<30?2:1;runFrame()}saveRecording();showMenu();startAuto();',env);
assert.equal(vm.runInContext('meta.clips.length',env),2);
assert.equal(vm.runInContext('mode',env),'auto');
assert.equal(vm.runInContext('slot',env),0);
vm.runInContext('for(let i=0;i<91;i++)runFrame()',env);
assert.equal(vm.runInContext('slot',env),1);
vm.runInContext('for(let i=0;i<91;i++)runFrame()',env);
assert.equal(vm.runInContext('slot',env),0);
console.log('JSNES homebrew smoke test passed: ROM import, save state, controller replay, level switching and playlist loop.');


// Verify plain-text FM2 imports using an original synthetic input file, not a commercial game.
env.setTimeout=setTimeout;
const goodHeader='version 3\nemuVersion 22600\npalFlag 0\nfourscore 0\nport0 1\nport1 1\nport2 0\n';
const movie=goodHeader+'length 150\n'+Array.from({length:150},(_,i)=>'|'+(i===0?'2':'0')+'|'+(i<50?'R......A':i<100?'....T...':'........')+'|........||').join('\n')+'\n';
env.testMovie=movie;
assert.equal(vm.runInContext('parseFM2(testMovie).masks.length',env),150);
assert.equal(vm.runInContext('parseFM2(testMovie).masks[0]',env),129);
assert.equal(vm.runInContext('parseFM2(testMovie).masks[50]',env),8);
assert.equal(vm.runInContext('parseFM2(testMovie).masks[149]',env),0);
assert.throws(()=>vm.runInContext('parseFM2(testMovie.replace("palFlag 0","palFlag 1"))',env));
assert.throws(()=>vm.runInContext('parseFM2(testMovie.replace("port2 0","savestate fake\\nport2 0"))',env));
vm.runInContext('showMenu()',env);
await vm.runInContext('importMovie(0,testMovie,{level:2,start:0,end:""})',env);
await vm.runInContext('importMovie(1,testMovie,{level:2,start:110,end:150})',env);
assert.equal(vm.runInContext('meta.clips.length',env),4);
assert.equal(vm.runInContext('sorted()[2].type',env),'tas');
assert.equal(vm.runInContext('sorted()[3].frames',env),40);
vm.runInContext('startAuto();loadClip(2);',env);
assert.equal(vm.runInContext('slot',env),0);
vm.runInContext('runFrame()',env);
assert.equal(vm.runInContext('applied',env),129);
vm.runInContext('for(let i=0;i<150;i++)runFrame()',env);
assert.equal(vm.runInContext('slot',env),1);
vm.runInContext('for(let i=0;i<41;i++)runFrame()',env);
assert.equal(vm.runInContext('slot',env),0);
assert.equal(vm.runInContext('position',env),0);
console.log('FM2 smoke test passed: power-on movie import, frame-range import, replay order, and invalid-format checks.');
