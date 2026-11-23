import {useEffect,useRef} from 'react'
import {useI18n} from '@/system/i18n/useI18n'
import {useTheme} from '@/system/preferences/useTheme'
import {Button} from '@/components/ui/Button'
type Point={x:number;y:number}
export function ZenGarden(){
 const {language}=useI18n(),zh=language==='zh',{theme}=useTheme(),canvas=useRef<HTMLCanvasElement>(null),paths=useRef<readonly (readonly Point[])[]>([]),pointer=useRef<number|null>(null)
 const draw=(points:readonly Point[])=>{const ctx=canvas.current?.getContext('2d');if(!ctx||points.length<2)return;ctx.strokeStyle=getComputedStyle(document.documentElement).getPropertyValue('--tk-honey');ctx.lineCap='round';ctx.lineJoin='round';ctx.lineWidth=7;ctx.beginPath();points.forEach((p,i)=>i===0?ctx.moveTo(p.x,p.y):ctx.lineTo(p.x,p.y));ctx.stroke()}
 const replay=()=>{const ctx=canvas.current?.getContext('2d');ctx?.clearRect(0,0,1000,540);paths.current.forEach(draw)}
 useEffect(()=>{replay()},[theme])
 const point=(event:React.PointerEvent<HTMLCanvasElement>):Point=>{const box=event.currentTarget.getBoundingClientRect();return{x:(event.clientX-box.left)/box.width*1000,y:(event.clientY-box.top)/box.height*540}}
 const wave=()=>{const values=Array.from({length:180},(_,i)=>({x:50+i*5,y:270+Math.sin(i/14)*85}));paths.current=[...paths.current,values].slice(-80);replay()}
 return <div data-zen-garden className="space-y-4"><p className="text-sm text-soft">{zh?'用鼠标或手指轻轻耙出纹路。键盘也可以画一道波纹。不计时，不计分。':'Rake a pattern with your mouse or finger. Use the wave button with a keyboard. No timer, no score.'}</p>
  <canvas ref={canvas} width={1000} height={540} aria-label={zh?'沙园绘画区域，或使用下方键盘绘画按钮':'Sand drawing area, with a keyboard wave button below'} className="sand-garden aspect-[50/27] w-full touch-none rounded-2xl" onPointerDown={event=>{event.preventDefault();pointer.current=event.pointerId;event.currentTarget.setPointerCapture(event.pointerId);paths.current=[...paths.current,[point(event)]].slice(-80)}} onPointerMove={event=>{if(pointer.current!==event.pointerId)return;const last=paths.current.at(-1)??[],next=point(event),previous=last.at(-1);if(previous&&Math.hypot(next.x-previous.x,next.y-previous.y)<2)return;paths.current=[...paths.current.slice(0,-1),[...last,next].slice(-4000)];if(previous)draw([previous,next])}} onPointerUp={()=>{pointer.current=null}} onPointerCancel={()=>{pointer.current=null}}/>
  <div className="flex gap-2"><Button onClick={wave}>{zh?'画一道波纹':'Rake a wave'}</Button><Button onClick={()=>{paths.current=[];replay()}}>{zh?'抚平沙面':'Smooth the sand'}</Button></div>
 </div>
}
