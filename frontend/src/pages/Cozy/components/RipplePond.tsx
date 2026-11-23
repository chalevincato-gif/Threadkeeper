import {useState} from 'react'
import {useI18n} from '@/system/i18n/useI18n'
import {useReducedMotion} from '../hooks/useReducedMotion'
import {Button} from '@/components/ui/Button'
export function RipplePond(){
 const {language}=useI18n(),zh=language==='zh',reduced=useReducedMotion(),[ripples,setRipples]=useState<{id:string;x:number;y:number}[]>([])
 return <div className="space-y-4"><p className="text-sm text-soft">{zh?'轻触水面，或按 Enter 泛起涟漪。减少动态效果时显示静止水纹。':'Touch the water, or press Enter to make a ripple. Reduced motion shows still water rings.'}</p><button data-ripple-pond aria-label={zh?'轻触池塘，泛起涟漪':'Touch the pond to make ripples'} className="ripple-pond relative block aspect-[50/27] w-full overflow-hidden rounded-2xl" onClick={event=>{const box=event.currentTarget.getBoundingClientRect();const ripple={id:crypto.randomUUID(),x:event.detail===0?50:(event.clientX-box.left)/box.width*100,y:event.detail===0?50:(event.clientY-box.top)/box.height*100};setRipples(previous=>[...previous.slice(-7),ripple])}}><span aria-hidden="true" className="pond-leaf left-[15%] top-[25%]"/><span aria-hidden="true" className="pond-leaf bottom-[20%] right-[15%] -rotate-45"/>{ripples.map(r=><span data-ripple key={r.id} aria-hidden="true" className={reduced?'pond-ring pond-still':'pond-ring'} style={{left:r.x+'%',top:r.y+'%'}} onAnimationEnd={()=>setRipples(values=>values.filter(value=>value.id!==r.id))}/>)}</button><Button onClick={()=>setRipples([])}>{zh?'让水面平静':'Still the water'}</Button></div>
}
