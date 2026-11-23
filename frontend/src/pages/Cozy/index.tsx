import {useState} from 'react'
import {Link} from 'react-router-dom'
import {useI18n} from '@/system/i18n/useI18n'
import {ImmersiveRoom} from './components/ImmersiveRoom'
import {MemoryWall} from './components/MemoryWall'
import {LowEnergyChooser} from './components/LowEnergyChooser'
import {ActivityShelf} from './components/ActivityShelf'
import {ContentWall} from './components/ContentWall'
import {SoftMoments} from './components/SoftMoments'
import {CompanionCorner} from './components/CompanionCorner'
import {useCozyPreferences} from './hooks/useCozyPreferences'
import {useCozySound} from './hooks/useCozySound'
import type {CozyActivity} from './objects/CozyActivity'
import './cozy.css'
export default function Cozy(){
 const {t,language}=useI18n(),zh=language==='zh',{preferences,update}=useCozyPreferences()
 const sound=useCozySound(preferences.soundEnabled),[activity,setActivity]=useState<CozyActivity>('zen'),[message,setMessage]=useState(''),[legacyOpen,setLegacyOpen]=useState(false)
 return <div className="cozy-shell space-y-9" onClickCapture={event=>{
  const button=(event.target as Element).closest('button')
  if(!button||button.disabled||button.closest('[data-cozy-sound-setting]'))return
  sound.play(button.hasAttribute('data-bubble')?'pop':button.hasAttribute('data-cozy-shuffle')?'shuffle':button.hasAttribute('data-memory-card')||button.hasAttribute('data-room-action')?'paper':'confirm')
 }}>
  <header className="flex flex-wrap items-end justify-between gap-4">
   <div><p className="text-[10px] uppercase tracking-[.22em] text-clay">{zh?'窗外的世界，可以等一会儿。':'The world can wait a little.'}</p><h1 className="mt-2 font-display text-3xl sm:text-4xl">{t('cozy.title')}</h1></div>
   <Link to="/today" className="rounded-full border border-line px-4 py-2 text-xs text-soft">← {t('cozy.back')}</Link>
  </header>
  <ImmersiveRoom/>
  <div data-cozy-sound-setting className="flex flex-wrap items-center justify-between gap-3 text-xs text-soft">
   <p>{zh?'选一个小小的停顿，再带着自己的节奏回去。':'Choose a small pause, then return at your own pace.'}</p>
   <label className="flex items-center gap-2"><input data-cozy-sound-toggle type="checkbox" checked={preferences.soundEnabled} onChange={e=>update({...preferences,soundEnabled:e.target.checked})}/>{t('cozy.sound')}</label>
   {sound.unavailable&&<p role="status">{t('cozy.soundUnavailable')}</p>}
  </div>
  {message&&<p role="status" className="rounded-lg bg-sage-soft/50 px-4 py-3 text-sm">{message}</p>}
  <div className="grid items-start gap-7 xl:grid-cols-[minmax(0,1.6fr)_minmax(280px,1fr)]">
   <ActivityShelf selected={activity} onSelect={setActivity} onComplete={()=>setMessage(zh?'一个小小的停顿，已经足够。':'A small pause is enough.')}/>
   <LowEnergyChooser length={preferences.breakLength} onLength={breakLength=>update({...preferences,breakLength})} onActivity={setActivity} onComplete={()=>setMessage(zh?'休息结束了，按自己的节奏继续。':'Your pause is complete. Continue at your own pace.')}/>
  </div>
  <MemoryWall/>
  <SoftMoments/>
  <details className="border-t border-line pt-5"><summary className="cursor-pointer font-display text-xl">{zh?'再翻几页小小的风景':'A few more pages to linger over'}</summary><div className="mt-6"><ContentWall/></div></details>
  <details data-legacy-companion onToggle={e=>setLegacyOpen(e.currentTarget.open)} className="border-t border-line pt-4 text-xs text-soft"><summary className="cursor-pointer">{zh?'可选：以前的纸页伙伴':'Optional: the original paper companion'}</summary>{legacyOpen&&<div className="mt-5 max-w-2xl"><CompanionCorner idleAnimation={preferences.idleAnimation} onAnimation={idleAnimation=>update({...preferences,idleAnimation})} celebration={null}/></div>}</details>
 </div>
}
