import room from '../assets/quiet-room.svg'
import rain from '../assets/rainy-window.svg'
import cat from '../assets/sleepy-cat.svg'
import tea from '../assets/warm-tea.svg'
import sky from '../assets/moon-hills.svg'

/** Build-time provenance: every asset is an original code-native drawing made for Threadkeeper. */
export const cozyArtwork = {
  room: { src: room, width: 700, height: 400, alt: 'cozy.roomAlt' },
  rain: { src: rain, width: 480, height: 300, alt: 'cozy.rainAlt' },
  cat: { src: cat, width: 480, height: 300, alt: 'cozy.catAlt' },
  tea: { src: tea, width: 480, height: 300, alt: 'cozy.teaAlt' },
  sky: { src: sky, width: 480, height: 300, alt: 'cozy.skyAlt' },
} as const
export const artworkProvenance = {
  creator: 'Original Threadkeeper code-native artwork',
  licence: 'Project-original artwork; no third-party assets or attribution requirements',
  language: 'Language-neutral SVG; EN/ZH alternative text in cozyMessages',
} as const
export const wallPictures = [
  { artwork: cozyArtwork.rain, title: 'cozy.rainTitle', text: 'cozy.rainText' },
  { artwork: cozyArtwork.cat, title: 'cozy.catTitle', text: 'cozy.catText' },
  { artwork: cozyArtwork.tea, title: 'cozy.teaTitle', text: 'cozy.teaText' },
  { artwork: cozyArtwork.sky, title: 'cozy.skyTitle', text: 'cozy.skyText' },
] as const
