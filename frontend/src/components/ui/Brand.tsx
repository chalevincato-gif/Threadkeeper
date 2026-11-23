import {noteOutline,threadDetail} from '@/system/preferences/brandIcon'
/** Folded Ribbon, built to stay legible at application-icon size. */
export function Logo({className='h-9 w-9'}:{className?:string}) {
  return <svg viewBox="0 0 40 40" fill="none" aria-hidden="true" className={className}>
    <rect x="1" y="1" width="38" height="38" rx="11" fill="var(--tk-clay-soft)"/>
    <path d={noteOutline} fill="var(--tk-clay)" stroke="var(--tk-clay)" strokeWidth=".4" strokeLinejoin="round"/>
    <path d={threadDetail} stroke="var(--tk-surface)" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round"/>
  </svg>
}
export function Brand({compact=false}:{compact?:boolean}) {
  return <span className="inline-flex items-center gap-2.5"><Logo className={compact?'h-8 w-8 shrink-0':'h-10 w-10 shrink-0'}/><span className={`${compact?'text-sm':'text-base'} font-semibold tracking-tight whitespace-nowrap`}>Threadkeeper <span className="ml-0.5">线记</span></span></span>
}
