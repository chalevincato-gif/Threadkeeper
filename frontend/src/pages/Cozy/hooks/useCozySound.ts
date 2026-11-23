import {useCallback,useEffect,useRef,useState} from 'react'
export type CozySound = 'paper'|'pop'|'shuffle'|'confirm'
const tones:Record<CozySound,{frequency:number;end:number;duration:number}> = {
 paper:{frequency:390,end:280,duration:.045},pop:{frequency:520,end:150,duration:.075},
 shuffle:{frequency:310,end:220,duration:.06},confirm:{frequency:440,end:560,duration:.09},
}
/** A Cozy-only interaction boundary. No context, sound or resume is created on mount. */
export function useCozySound(enabled:boolean) {
 const context=useRef<AudioContext|null>(null),mounted=useRef(true),last=useRef(-Infinity)
 const [unavailable,setUnavailable]=useState(false)
 useEffect(()=>{mounted.current=true;return()=>{mounted.current=false;const audio=context.current;context.current=null;if(audio)void audio.close().catch(()=>{})}},[])
 useEffect(()=>{if(!enabled&&context.current?.state==='running')void context.current.suspend().catch(()=>{})},[enabled])
 const play=useCallback((kind:CozySound)=>{
  if(!enabled||document.hidden||location.pathname!=='/cozy'||performance.now()-last.current<80)return
  last.current=performance.now()
  try {
   if(!window.AudioContext){setUnavailable(true);return}
   const audio=context.current??new AudioContext()
   context.current=audio
   const start=()=>{
    if(!mounted.current||context.current!==audio||location.pathname!=='/cozy'||audio.state!=='running')return
    const tone=tones[kind],oscillator=audio.createOscillator(),gain=audio.createGain(),now=audio.currentTime
    oscillator.type='sine';oscillator.frequency.setValueAtTime(tone.frequency,now);oscillator.frequency.exponentialRampToValueAtTime(tone.end,now+tone.duration)
    gain.gain.setValueAtTime(.001,now);gain.gain.linearRampToValueAtTime(.025,now+.008);gain.gain.exponentialRampToValueAtTime(.001,now+tone.duration)
    oscillator.connect(gain);gain.connect(audio.destination);oscillator.start(now);oscillator.stop(now+tone.duration)
    oscillator.onended=()=>{oscillator.disconnect();gain.disconnect()}
   }
   if(audio.state==='suspended')void audio.resume().then(start,()=>{if(mounted.current)setUnavailable(true)})
   else start()
  }catch{setUnavailable(true)}
 },[enabled])
 return {play,unavailable}
}
