import test from 'node:test'
import assert from 'node:assert/strict'
import {validatePhoto,photoSignature,orderedMemories} from '../src/pages/Cozy/objects/Memory.ts'
import {workspacePath,getWorkspace,selectWorkspace} from '../src/system/api/workspace.ts'
import {setAccount} from '../src/system/api/accountScope.ts'
test('photo limits and signatures reject disguised and oversized uploads',()=>{
 assert(validatePhoto('image/png',8*1024*1024));assert(!validatePhoto('image/png',8*1024*1024+1));assert(!validatePhoto('image/svg+xml',100));assert(!validatePhoto('image/jpeg',0))
 assert(photoSignature('image/png',[137,80,78,71,13,10,26,10]));assert(photoSignature('image/jpeg',[255,216,255]));assert(photoSignature('image/webp',[82,73,70,70,0,0,0,0,87,69,66,80]));assert(!photoSignature('image/png',[60,115,118,103]));assert(!photoSignature('image/webp',[]))
})
test('memory ordering is deterministic and never mutates its source',()=>{const items=[{id:'z',rank:2},{id:'b',rank:1},{id:'a',rank:1}];assert.deepEqual(orderedMemories(items).map(i=>i.id),['a','b','z']);assert.equal(items[0].id,'z')})
test('local storage follows authenticated identity and cannot select Personal or Sample transport',()=>{assert.equal(getWorkspace(),'anonymous');setAccount('synthetic-account');assert.equal(getWorkspace(),'synthetic-account');assert.equal(workspacePath('/api/getstudyintelligenceapi','demo'),'/api/getstudyintelligenceapi');assert.throws(()=>selectWorkspace('personal'));assert.throws(()=>selectWorkspace('demo'));setAccount(null)})
