import {test} from 'node:test'
import assert from 'node:assert/strict'
import {readFile} from 'node:fs/promises'
import {brandIcon,noteOutline,threadDetail} from '../src/system/preferences/brandIcon.ts'
import {normalizeTheme,loadTheme} from '../src/system/preferences/Theme.ts'
import {localInstant,localParts,datePlus,monday} from '../src/pages/Schedule/functions/time.ts'

test('application icon shares note/thread geometry and uses the selected palette',()=>{
 const svg=decodeURIComponent(brandIcon('#496b50','#fffef9','#e1eadb').split(',')[1])
 assert(svg.includes(noteOutline)&&svg.includes(threadDetail))
 assert(svg.includes('fill="#e1eadb"')&&svg.includes('stroke="#496b50"'))
 assert(!/https?:\/\//.test(svg.replace('http://www.w3.org/2000/svg','')))
})

test('all stored appearance values migrate; first visit uses Sage Study',()=>{
 const cases=[[null,'sage-study'],['light','sage-study'],['cozy-light','sage-study'],['sage-study','sage-study'],['dark','cozy-dark'],['cozy-dark','cozy-dark'],['system','clear-system'],['clear-system','clear-system'],['broken','sage-study']]
 cases.forEach(([input,expected])=>assert.equal(normalizeTheme(input),expected))
})
test('appearance read is isolated from language, planning and other storage',()=>{
 const original=globalThis.window,read=[]
 try{
  globalThis.window={localStorage:{getItem:key=>{read.push(key);return 'dark'},setItem:()=>assert.fail('load must not write')}}
  assert.equal(loadTheme(),'cozy-dark');assert.deepEqual(read,['threadkeeper.theme'])
  globalThis.window={localStorage:{getItem:()=>{throw Error('denied')}}}
  assert.equal(loadTheme(),'sage-study')
 }finally{globalThis.window=original}
})
test('schedule local dates follow the requested zone across both date boundaries',()=>{
 assert.equal(localParts('2026-11-07T00:30:00Z','America/Los_Angeles').slice(0,10),'2026-11-06')
 assert.equal(localParts('2026-11-07T12:30:00Z','Pacific/Kiritimati').slice(0,10),'2026-11-08')
 assert.equal(localInstant('2026-11-08T00:00','Pacific/Kiritimati'),'2026-11-07T10:00:00.000Z')
 assert.equal(localInstant('2026-11-06T23:30','America/Los_Angeles'),'2026-11-07T07:30:00.000Z')
})
test('DST gaps reject; overlap chooses earlier instant; local day lengths remain real',()=>{
 assert.throws(()=>localInstant('2026-03-08T02:30','America/New_York'),/SCHEDULE_LOCAL_TIME/)
 assert.equal(localInstant('2026-11-01T01:30','America/New_York'),'2026-11-01T05:30:00.000Z')
 const hours=(a,b)=>(Date.parse(localInstant(b,'America/New_York'))-Date.parse(localInstant(a,'America/New_York')))/3600000
 assert.equal(hours('2026-03-08T00:00','2026-03-09T00:00'),23)
 assert.equal(hours('2026-11-01T00:00','2026-11-02T00:00'),25)
})
test('civil calendar arithmetic handles leap days and year-crossing weeks',()=>{
 assert.equal(datePlus('2028-02-28',1),'2028-02-29')
 assert.equal(datePlus('2028-02-29',1),'2028-03-01')
 assert.equal(monday('2027-01-01'),'2026-12-28')
})
test('all three token palettes maintain readable text and principal buttons',async()=>{
 const css=await readFile(new URL('../src/system/preferences/themes.css',import.meta.url),'utf8')
 const luminance=hex=>{
  const values=[1,3,5].map(i=>parseInt(hex.slice(i,i+2),16)/255).map(c=>c<=.04045?c/12.92:((c+.055)/1.055)**2.4)
  return values[0]*.2126+values[1]*.7152+values[2]*.0722
 }
 const contrast=(a,b)=>{const x=luminance(a),y=luminance(b);return(Math.max(x,y)+.05)/(Math.min(x,y)+.05)}
 for(const theme of ['sage-study','cozy-dark','clear-system']){
  const block=css.match(new RegExp('\\[data-theme="'+theme+'"\\]\\s*\\{([^}]+)\\}'))[1]
  const tokens=Object.fromEntries([...block.matchAll(/--tk-([\w-]+):\s*(#[a-f0-9]{6})/g)].map(m=>[m[1],m[2]]))
  for(const bg of ['canvas','surface','muted'])for(const fg of ['ink','soft'])assert(contrast(tokens[bg],tokens[fg])>=4.5,`${theme} ${fg}/${bg}`)
  assert(contrast(tokens.clay,tokens['on-accent'])>=4.5,theme+' principal button')
 }
})
