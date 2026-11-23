import {useState,useRef,useEffect} from 'react'
import {useTheme} from '@/system/preferences/useTheme'
import {useI18n} from '@/system/i18n/useI18n'
import {roomScenes} from '../objects/roomScenes'
import {useReducedMotion} from '../hooks/useReducedMotion'
type Action='lamp'|'window'|'book'|'notebook'|'frame'
export function ImmersiveRoom(){
 const {theme}=useTheme(),{language}=useI18n(),zh=language==='zh',scene=roomScenes[theme],reduced=useReducedMotion()
 const [lit,setLit]=useState(true),[weather,setWeather]=useState({theme,rain:theme==='cozy-dark'}),[prompt,setPrompt]=useState(false)
 const room=useRef<HTMLDivElement>(null)
 useEffect(()=>{
  const node=room.current
  if(!node)return
  const visible={intersects:true}
  const sync=()=>{node.style.setProperty('--room-play',visible.intersects&&!document.hidden?'running':'paused')}
  const observer=new IntersectionObserver(entries=>{visible.intersects=entries.some(e=>e.isIntersecting);sync()})
  observer.observe(node);document.addEventListener('visibilitychange',sync);sync()
  return()=>{observer.disconnect();document.removeEventListener('visibilitychange',sync)}
 },[])
 const rain=weather.theme===theme?weather.rain:theme==='cozy-dark'
 const labels:Record<Action,string>=zh?{lamp:'调整灯光',window:'切换窗边雨纹',book:'翻开一页',notebook:'写下自己的话',frame:'打开回忆墙'}:{lamp:'Adjust the lamplight',window:'Toggle window rain',book:'Open a quiet page',notebook:'Write a personal note',frame:'Open the memory wall'}
 const action=(key:Action)=>{if(key==='lamp')setLit(v=>!v);if(key==='window')setWeather({theme,rain:!rain});if(key==='book')setPrompt(v=>!v);if(key==='frame'||key==='notebook'){document.getElementById('memory-wall')?.scrollIntoView({behavior:reduced?'instant':'smooth',block:'start'});if(key==='notebook')document.querySelector<HTMLButtonElement>('[data-add-note]')?.click()}}
 const spots:{key:Action;x:number;y:number;symbol:string}[]=[{key:'window',x:24,y:30,symbol:'◌'},{key:'lamp',x:73,y:46,symbol:'☼'},{key:'book',x:87,y:38,symbol:'≋'},{key:'notebook',x:65,y:62,symbol:'↗'},{key:'frame',x:63,y:30,symbol:'▧'}]
 return <section aria-label={zh?'可互动的私人书房':'Your interactive study retreat'} className="space-y-3">
  <div ref={room} data-immersive-room data-scene={theme} className={`room-art relative isolate overflow-hidden rounded-[1.75rem] shadow-[var(--tk-shadow)] ${!lit?'room-dim':''}`}>
   <img key={theme} src={scene.src} srcSet={`${scene.small} 640w, ${scene.src} 1280w`} sizes="(max-width:767px) 100vw, 1100px" width={1536} height={1024} loading="lazy" decoding="async" alt={zh?`${scene.nameZh}：座椅、书桌、窗户、书架与温暖的饮品。`:`${scene.name}: a chair, desk, window, bookshelf and warm drink.`} className="aspect-[3/2] w-full object-cover transition-[filter] duration-500"/>
   {lit&&<div aria-hidden="true" className="room-lamp-glow absolute inset-0 pointer-events-none"/>}
   {rain&&!reduced&&<div aria-hidden="true" className="room-rain pointer-events-none absolute left-[4%] top-[3%] h-[48%] w-[32%]"/>}
   {spots.map(spot=><button key={spot.key} data-room-action={spot.key} title={labels[spot.key]} aria-label={labels[spot.key]} aria-pressed={spot.key==='lamp'?lit:spot.key==='window'?rain:undefined} onClick={()=>action(spot.key)} className="room-hotspot absolute flex h-11 w-11 -translate-x-1/2 -translate-y-1/2 items-center justify-center rounded-full text-xl transition hover:scale-110 focus-visible:scale-110" style={{left:spot.x+'%',top:spot.y+'%'}}>{spot.symbol}</button>)}
   <div className="room-caption pointer-events-none absolute inset-x-0 bottom-0 px-5 pb-5 pt-20 sm:px-8 sm:pb-7"><p className="text-[10px] uppercase tracking-[.22em] opacity-80">{zh?'一扇可以暂停的窗':'A small retreat, just for you'}</p><h2 className="mt-2 font-display text-2xl sm:text-4xl">{zh?scene.nameZh:scene.name}</h2><p className="mt-2 hidden max-w-lg text-sm sm:block">{zh?scene.descriptionZh:scene.description}</p></div>
  </div>
  <div className="flex flex-wrap gap-2">{spots.map(spot=><button key={spot.key} onClick={()=>action(spot.key)} className="rounded-full bg-muted/60 px-3 py-2 text-xs text-soft transition hover:bg-muted hover:text-ink">{labels[spot.key]}</button>)}</div>
  {prompt&&<aside role="status" className="memory-paper max-w-2xl px-6 py-5"><p className="text-xs uppercase tracking-widest text-clay">{zh?'一页小小的思考':'A quiet reading prompt'}</p><p className="mt-3 font-display text-xl leading-relaxed">{zh?'不必在今天想清所有的事。只挑一件值得带到明天的小事，把它写下来。':'You do not need to understand the whole day. Choose one small thing worth carrying into tomorrow, and write it down.'}</p><button className="mt-3 text-sm text-clay underline" onClick={()=>setPrompt(false)}>{zh?'合上书页':'Close the page'}</button></aside>}
 </section>
}
