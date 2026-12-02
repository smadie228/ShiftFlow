const fs=require('fs'),vm=require('vm'),assert=require('assert/strict');
const html=fs.readFileSync('native/assets/index.html','utf8');
const model=html.split('// MODEL_START')[1].split('// MODEL_END')[0];
const ctx={Intl,Date,structuredClone,console,assert};vm.createContext(ctx);
vm.runInContext(model+String.raw`
const keys=new Set();
for(let m=1;m<=12;m++)for(let h=0;h<24;h++){
 const day='2026-'+String(m).padStart(2,'0')+'-15',t={day,minute:day+'T'+String(h).padStart(2,'0')+':00'};
 const x=forestScene98(t);keys.add(x.key);
 assert.equal(x.season,m>=3&&m<=5?'spring':m>=6&&m<=8?'summer':m>=9&&m<=11?'autumn':'winter');
}
assert.equal(keys.size,28);
const phases=['night','night','night','night','predawn','predawn','dawn','dawn','morning','morning','morning','noon','noon','noon','day','day','day','day','sunset','sunset','sunset','night','night','night'];
for(let h=0;h<24;h++)assert.equal(forestScene98({day:'2026-12-02',minute:'2026-12-02T'+String(h).padStart(2,'0')+':00'}).period,phases[h]);
for(let y of [1,1900,2000,2024,2025,9999])for(let m=1;m<=12;m++){const g=calendarGrid98(y,m);assert.equal(g.length,42);assert.equal(g.filter(x=>x.inMonth).length,new Date(Date.UTC(y<100?y+400:y,m,0)).getUTCDate());assert.equal(g.filter(x=>x.inMonth)[0].day,1);}
assert.equal(calendarGrid98(2024,2).filter(x=>x.inMonth).length,29);
assert.equal(calendarGrid98(2025,2).filter(x=>x.inMonth).length,28);
assert.equal(calendarMonth98(2026,1,-1).year,2025);assert.equal(calendarMonth98(2026,12,1).month,1);
assert.equal(calendarMonth98(1,1,-1),null);assert.equal(calendarMonth98(9999,12,1),null);
assert.equal(calendarDayAllowed98('2026-12-01','','2026-12-02'),true);assert.equal(calendarDayAllowed98('2026-12-03','','2026-12-02'),false);
assert.equal(calendarDayAllowed98('2026-02-29'),false);
assert.equal(calendarCandidate98('date','2026-12-02',''),'2026-12-02');
assert.equal(calendarCandidate98('datetime-local','2026-12-02','08:30'),'2026-12-02T08:30');
assert.equal(calendarCandidate98('datetime-local','2026-12-02','08:30:12'),'2026-12-02T08:30:12');
assert.equal(calendarCandidate98('datetime-local','2026-12-02',''),'');
assert.equal(calendarCandidate98('datetime-local','2026-12-02','24:00'),'');
console.log('PASS 28 seasonal keys, all clock boundaries, Gregorian month grid, limits and exact datetime values');
`,ctx);
new Function(html.match(/<script>([\s\S]*?)<\/script>/)[1]);
const files=fs.readdirSync('native/assets/season98').filter(f=>f.endsWith('.webp'));assert.equal(files.length,28);
const hashes=new Set(files.map(f=>require('crypto').createHash('sha256').update(fs.readFileSync('native/assets/season98/'+f)).digest('hex')));assert.equal(hashes.size,28);
console.log('PASS 28 distinct bundled seasonal files; script syntax');
