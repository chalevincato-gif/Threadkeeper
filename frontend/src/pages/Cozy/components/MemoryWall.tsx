import {useState,useRef} from 'react'
import {useI18n} from '@/system/i18n/useI18n'
import {getWorkspaceMode} from '@/system/api/workspace'
import {Button} from '@/components/ui/Button'
import {useMemories} from '../hooks/useMemories'
import {useBlobURL} from '../hooks/useBlobURL'
import {validatePhoto,photoSignature} from '../objects/Memory'
import type {Memory} from '../objects/Memory'
import rain from '../assets/cabin-v3-640.webp'
import tea from '../assets/botanical-v3-640.webp'

function Photo({blob,caption}:{blob:Blob;caption:string}){const url=useBlobURL(blob);return url?<img src={url} alt={caption} className="aspect-[4/3] w-full rounded-sm object-cover"/>:<div className="aspect-[4/3] animate-pulse bg-muted"/>}
export function MemoryWall(){
 const {language}=useI18n(),zh=language==='zh',wall=useMemories(),demo=getWorkspaceMode()==='demo'
 const [kind,setKind]=useState<'photo'|'note'>('note'),[editing,setEditing]=useState<Memory|null>(null),[form,setForm]=useState(false),[caption,setCaption]=useState(''),[body,setBody]=useState(''),[file,setFile]=useState<File>(),[issue,setIssue]=useState('')
 const validating=useRef(false),[checking,setChecking]=useState(false)
 const preview=useBlobURL(file&&validatePhoto(file.type,file.size)?file:undefined)
 const start=(value:'photo'|'note',item:Memory|null=null)=>{setKind(value);setEditing(item);setCaption(item?.caption??'');setBody(item?.body??'');setFile(undefined);setIssue('');setForm(true)}
 const persist=async()=>{
  if(kind==='note'&&!body.trim()){setIssue(zh?'写下一些自己的话。':'Write a few words of your own.');return}
  if(kind==='photo'&&!editing?.blob&&!file){setIssue(zh?'请选择照片。':'Choose a photograph.');return}
  if(file){
   if(!validatePhoto(file.type,file.size)){setIssue(zh?'请选择不超过 8 MB 的 JPEG、PNG 或 WebP 图片。':'Choose a JPEG, PNG or WebP image up to 8 MB.');return}
   try{if(!photoSignature(file.type,[...new Uint8Array(await file.slice(0,12).arrayBuffer())]))throw Error('format');const decoded=await createImageBitmap(file);const pixels=decoded.width*decoded.height;decoded.close();if(pixels>24000000)throw Error('large')}catch{setIssue(zh?'图片无法读取或分辨率过大（最多 2400 万像素）。':'Image cannot be decoded or exceeds 24 megapixels.');return}
  }
  if(wall.items.length>=100&&!editing){setIssue(zh?'此设备最多保存 100 条回忆。请先导出或移除一些内容。':'This device supports 100 memories. Save a copy and remove some items first.');return}
  const now=Date.now(),item:Memory={id:editing?.id??crypto.randomUUID(),kind,caption:caption.trim(),body:body.trim(),blob:kind==='photo'?(file??editing?.blob):undefined,rank:editing?.rank??now,createdAt:editing?.createdAt??new Date(now).toISOString()}
  if(await wall.save([item]))setForm(false)
 }
 const save=()=>{if(validating.current)return;validating.current=true;setChecking(true);return persist().finally(()=>{validating.current=false;setChecking(false)})}
 return <section id="memory-wall" aria-labelledby="memory-heading" className="scroll-mt-6 space-y-5">
  <header className="flex flex-wrap items-end justify-between gap-3"><div><p className="text-xs uppercase tracking-widest text-clay">{zh?'留给自己的纸页':'A place for your own words'}</p><h2 id="memory-heading" className="mt-1 font-display text-2xl">{zh?'我的回忆墙':'Your memory wall'}</h2><p className="mt-2 max-w-2xl text-sm text-soft">{zh?'照片和文字仅保存在此浏览器的 IndexedDB，不会上传。清除浏览器数据会移除它们；重要内容请另存副本。':'Photos and notes stay in this browser’s IndexedDB and are never uploaded. Clearing browser data removes them; keep separate copies of important memories.'}</p></div><div className="flex gap-2"><Button data-add-note onClick={()=>start('note')}>{zh?'写一张便笺':'Write a note'}</Button><Button data-add-photo onClick={()=>start('photo')}>{zh?'添加照片':'Add a photo'}</Button></div></header>
  {wall.loading&&<p role="status">{zh?'正在打开回忆…':'Opening memories…'}</p>}
  {wall.error&&<div role="alert" className="rounded-xl bg-danger-soft p-4 text-sm text-danger">{zh?'无法保存或读取本地内容。存储可能已满或被浏览器阻止；未保存的文字仍保留在表单中。':'Could not save or read local memories. Storage may be full or blocked; unsaved writing remains in the form.'}<Button onClick={()=>void wall.refresh()}>{zh?'重试':'Retry'}</Button></div>}
  {form&&<form data-memory-form onSubmit={e=>{e.preventDefault();void save()}} className="space-y-4 rounded-2xl bg-surface p-5 shadow-[var(--tk-shadow)]">
   <fieldset disabled={checking||wall.busy} className="space-y-4"><h3 className="font-display text-xl">{editing?(zh?'编辑回忆':'Edit memory'):kind==='photo'?(zh?'一张值得留下的照片':'A photograph worth keeping'):(zh?'写给自己的话':'A note to yourself')}</h3>
   {kind==='photo'&&<><label className="block text-sm">{zh?'本地图片 · JPEG / PNG / WebP · 最多 8 MB':'Local image · JPEG / PNG / WebP · up to 8 MB'}<input aria-label={zh?'选择图片':'Choose image'} type="file" accept="image/jpeg,image/png,image/webp" onChange={e=>{setFile(e.target.files?.[0]);setIssue('')}} className="mt-2 block w-full rounded-lg border border-line p-2"/></label>{preview&&<img src={preview} alt={zh?'所选图片预览':'Selected image preview'} className="max-h-56 rounded-lg object-contain"/>}</>}
   <label className="block text-sm">{zh?'标题或照片说明':'Title or caption'}<input name="memoryCaption" maxLength={160} value={caption} onChange={e=>setCaption(e.target.value)} className="mt-1 block w-full rounded-lg border border-line p-2"/></label>
   {kind==='note'&&<label className="block text-sm">{zh?'你的文字':'Your words'}<textarea name="memoryBody" maxLength={6000} required rows={5} value={body} onChange={e=>setBody(e.target.value)} className="mt-1 block w-full rounded-lg border border-line p-3 leading-relaxed"/></label>}
   {issue&&<p role="alert" className="text-sm text-danger">{issue}</p>}<div className="flex gap-2"><Button type="submit" variant="primary" disabled={wall.busy}>{zh?'保存回忆':'Save memory'}</Button><Button type="button" disabled={wall.busy} onClick={()=>setForm(false)}>{zh?'取消':'Cancel'}</Button></div>
  </fieldset></form>}
  {!wall.loading&&!wall.error&&wall.items.length===0&&!demo&&<div className="rounded-2xl border border-dashed border-line px-6 py-10 text-center"><p className="font-display text-xl">{zh?'这里还留着空白。':'A little blank space, just for you.'}</p><p className="mt-2 text-sm text-soft">{zh?'留下第一张照片，或写一句想记住的话。':'Add your first photograph or a few words you want to remember.'}</p></div>}
  {demo&&wall.items.length===0&&<div data-sample-memories className="grid gap-5 sm:grid-cols-3"><article className="memory-paper p-4"><img src={rain} alt={zh?'示例：雨窗插画':'Sample: illustrated rainy window'} className="aspect-[4/3] w-full object-cover"/><p className="mt-3 font-display">{zh?'示例 · 雨天的书房':'Sample · A rainy study afternoon'}</p></article><article className="memory-paper p-5"><p className="text-xs text-soft">{zh?'虚构示例便笺':'Fictional sample note'}</p><p className="mt-5 font-display text-xl leading-relaxed">{zh?'完成论文提纲后，去校园里走走。':'After the essay outline, take a walk through campus.'}</p></article><article className="memory-paper p-4"><img src={tea} alt={zh?'示例：原创植物书房插画':'Sample: original botanical study illustration'} className="aspect-[4/3] w-full object-cover"/><p className="mt-3 font-display">{zh?'示例 · 学习后的片刻':'Sample · A pause after studying'}</p></article></div>}
  <div className="grid items-start gap-6 sm:grid-cols-2 lg:grid-cols-3">{wall.items.map((item,index)=><article data-memory-id={item.id} key={item.id} className={`memory-paper relative p-4 ${index%3===1?'sm:rotate-1':index%3===2?'sm:-rotate-1':''}`}>
   <span aria-hidden="true" className="memory-tape"/>{item.blob&&<Photo blob={item.blob} caption={item.caption||(zh?'个人照片':'Personal photograph')}/>}
   <h3 className="mt-4 font-display text-lg">{item.caption}</h3>{item.kind==='note'&&<p className="mt-3 whitespace-pre-wrap break-words text-sm leading-7">{item.body}</p>}
   <div className="mt-5 flex flex-wrap gap-2 text-xs"><Button size="sm" onClick={()=>start(item.kind,item)}>{zh?'编辑':'Edit'}</Button><Button size="sm" disabled={wall.busy||index===0} aria-label={zh?'向前移动':'Move earlier'} onClick={()=>void wall.move(item.id,-1)}>←</Button><Button size="sm" disabled={wall.busy||index===wall.items.length-1} aria-label={zh?'向后移动':'Move later'} onClick={()=>void wall.move(item.id,1)}>→</Button><Button size="sm" disabled={wall.busy} onClick={()=>{if(window.confirm(zh?'从本设备移除此回忆？':'Remove this memory from this device?'))void wall.save([],[item.id])}}>{zh?'移除':'Remove'}</Button>{item.blob&&<Download blob={item.blob} zh={zh}/>}</div>
  </article>)}</div>
 </section>
}
function Download({blob,zh}:{blob:Blob;zh:boolean}){const url=useBlobURL(blob);return <a href={url} download="threadkeeper-memory" className="px-2 py-1 underline">{zh?'另存图片':'Save image copy'}</a>}
