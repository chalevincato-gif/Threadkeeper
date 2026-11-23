import cabin from '../assets/cabin-v3-1280.webp'
import cabinSmall from '../assets/cabin-v3-640.webp'
import botanical from '../assets/botanical-v3-1280.webp'
import botanicalSmall from '../assets/botanical-v3-640.webp'
import studio from '../assets/studio-v3-1280.webp'
import studioSmall from '../assets/studio-v3-640.webp'
import type {Theme} from '@/system/preferences/Theme'
export const roomScenes:Record<Theme,{src:string;small:string;name:string;nameZh:string;description:string;descriptionZh:string}>={
 'cozy-dark':{src:cabin,small:cabinSmall,name:'The evening room',nameZh:'雨夜书房',description:'Rain at the window. A warm lamp. Nothing else you need to be.',descriptionZh:'窗外落雨，灯下有暖意。此刻，只需在这里。'},
 'sage-study':{src:botanical,small:botanicalSmall,name:'A little daylight',nameZh:'日光小憩',description:'A garden outside, a quiet page inside. Let the day breathe.',descriptionZh:'窗外草木，手边书页。给这一天留一点呼吸。'},
 'clear-system':{src:studio,small:studioSmall,name:'The quiet studio',nameZh:'宁静阅读室',description:'Soft light, open water, and a small space to think.',descriptionZh:'柔光、远水，还有一小片留给思绪的空间。'},
}
