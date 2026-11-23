import { LittlePaper as Mascot } from '@/components/ui/LittlePaper'
import { useI18n } from '@/system/i18n/useI18n'

type Mood = 'calm' | 'happy' | 'curious' | 'sleepy'

/**
 * An original, code-drawn study corner. Every shape is part of the component,
 * so the room follows the cozy palette instead of a screenshot.
 */
export function CozyRoom({ mood, onCompanionClick, celebrating }: {
  mood: Mood
  onCompanionClick: () => void
  celebrating: boolean
}) {
  const { t } = useI18n()
  return <div data-cozy-room className="relative overflow-hidden rounded-2xl border border-line bg-clay shadow-sm">
    <svg viewBox="0 0 720 460" role="img" aria-label={t('cozy.roomLabel')} className="block h-auto w-full">
      <defs>
        <linearGradient id="cozy-sky" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor="var(--tk-scene-window)" />
          <stop offset="55%" stopColor="var(--tk-scene-window)" />
          <stop offset="100%" stopColor="var(--tk-scene-window)" />
        </linearGradient>
        <linearGradient id="cozy-wall" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor="var(--tk-scene-wall)" />
          <stop offset="100%" stopColor="var(--tk-scene-wood)" />
        </linearGradient>
        <linearGradient id="cozy-floor" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor="var(--tk-scene-deep)" />
          <stop offset="100%" stopColor="var(--tk-scene-shadow)" />
        </linearGradient>
        <radialGradient id="cozy-lamp-glow" cx="50%" cy="50%" r="50%">
          <stop offset="0%" stopColor="var(--tk-scene-light)" stopOpacity="0.55" />
          <stop offset="55%" stopColor="var(--tk-scene-light)" stopOpacity="0.16" />
          <stop offset="100%" stopColor="var(--tk-scene-light)" stopOpacity="0" />
        </radialGradient>
        <radialGradient id="cozy-vignette" cx="50%" cy="45%" r="72%">
          <stop offset="55%" stopColor="var(--tk-scene-shadow)" stopOpacity="0" />
          <stop offset="100%" stopColor="var(--tk-scene-shadow)" stopOpacity="0.42" />
        </radialGradient>
        <pattern id="cozy-plaid" width="16" height="16" patternUnits="userSpaceOnUse">
          <rect width="16" height="16" fill="var(--tk-scene-chair)" />
          <rect width="16" height="5" fill="var(--tk-scene-chair)" opacity="0.7" />
          <rect width="5" height="16" fill="var(--tk-scene-wood)" opacity="0.55" />
          <rect x="8" width="2" height="16" fill="var(--tk-scene-paper)" opacity="0.22" />
        </pattern>
        <pattern id="cozy-rug" width="18" height="18" patternUnits="userSpaceOnUse">
          <rect width="18" height="18" fill="var(--tk-scene-deep)" />
          <circle cx="9" cy="9" r="1.6" fill="var(--tk-scene-rose)" opacity="0.5" />
        </pattern>
        <filter id="cozy-soft" x="-20%" y="-20%" width="140%" height="140%">
          <feGaussianBlur stdDeviation="6" />
        </filter>
      </defs>

      {/* wall + floor */}
      <rect width="720" height="460" fill="url(#cozy-wall)" />
      <path d="M0 350h720v110H0Z" fill="url(#cozy-floor)" />
      <path d="M0 350h720" stroke="var(--tk-scene-shadow)" strokeWidth="3" opacity="0.45" />
      <path d="M88 350 74 460M270 350 252 460M470 350 486 460M620 350 640 460" stroke="var(--tk-scene-shadow)" strokeWidth="2" opacity="0.5" />

      {/* pinned postcards above the chair */}
      <g transform="rotate(-3 514 96)">
        <rect x="470" y="62" width="86" height="66" rx="3" fill="var(--tk-scene-paper)" stroke="var(--tk-scene-light)" />
        <rect x="476" y="69" width="74" height="34" rx="2" fill="var(--tk-scene-chair)" opacity="0.6" />
        <path d="M478 94c14-16 26 6 38-4 8-6 16-4 26 2" stroke="var(--tk-scene-paper)" strokeWidth="2.4" fill="none" />
        <rect x="504" y="57" width="18" height="8" fill="var(--tk-scene-light)" opacity="0.6" transform="rotate(-6 504 57)" />
      </g>
      <g transform="rotate(4 612 88)">
        <rect x="578" y="58" width="74" height="60" rx="3" fill="var(--tk-scene-rose)" />
        <circle cx="604" cy="80" r="12" fill="var(--tk-scene-paper)" opacity="0.75" />
        <path d="M588 104c8-6 14-6 20 0s12 4 20-2" stroke="var(--tk-scene-deep)" strokeWidth="2" fill="none" opacity="0.7" />
        <rect x="610" y="53" width="14" height="7" fill="var(--tk-scene-paper)" opacity="0.75" transform="rotate(5 610 53)" />
      </g>

      {/* rainy window */}
      <g>
        <rect x="58" y="48" width="214" height="204" rx="8" fill="var(--tk-scene-shadow)" />
        <rect x="66" y="56" width="198" height="188" rx="5" fill="url(#cozy-sky)" />
        <g stroke="var(--tk-scene-paper)" strokeLinecap="round" opacity="0.5">
          <line className="cozy-rain-line" x1="82" y1="60" x2="82" y2="238" strokeWidth="1.2" strokeDasharray="2 18" />
          <line className="cozy-rain-line" x1="99" y1="60" x2="99" y2="238" strokeWidth="1.2" strokeDasharray="3 24" style={{ animationDelay: '0.25s', animationDuration: '1.15s' }} />
          <line className="cozy-rain-line" x1="118" y1="60" x2="118" y2="238" strokeWidth="1" strokeDasharray="2 20" style={{ animationDelay: '0.5s' }} />
          <line className="cozy-rain-line" x1="140" y1="60" x2="140" y2="238" strokeWidth="1.4" strokeDasharray="3 26" style={{ animationDelay: '0.15s', animationDuration: '1.3s' }} />
          <line className="cozy-rain-line" x1="162" y1="60" x2="162" y2="238" strokeWidth="1" strokeDasharray="2 18" style={{ animationDelay: '0.7s' }} />
          <line className="cozy-rain-line" x1="184" y1="60" x2="184" y2="238" strokeWidth="1.3" strokeDasharray="3 22" style={{ animationDelay: '0.35s', animationDuration: '1.1s' }} />
          <line className="cozy-rain-line" x1="208" y1="60" x2="208" y2="238" strokeWidth="1" strokeDasharray="2 20" style={{ animationDelay: '0.9s' }} />
          <line className="cozy-rain-line" x1="232" y1="60" x2="232" y2="238" strokeWidth="1.2" strokeDasharray="2 24" style={{ animationDelay: '0.6s', animationDuration: '1.25s' }} />
          <line className="cozy-rain-line" x1="252" y1="60" x2="252" y2="238" strokeWidth="1" strokeDasharray="3 18" style={{ animationDelay: '0.05s' }} />
        </g>
        {/* distant city lights */}
        <g opacity="0.55">
          <rect x="86" y="196" width="10" height="30" fill="var(--tk-scene-window)" />
          <rect x="104" y="206" width="8" height="20" fill="var(--tk-scene-window)" />
          <rect x="122" y="188" width="12" height="38" fill="var(--tk-scene-window)" />
          <circle className="cozy-twinkle" cx="112" cy="196" r="1.4" fill="var(--tk-scene-light)" />
          <circle className="cozy-twinkle" cx="132" cy="182" r="1.2" fill="var(--tk-scene-light)" style={{ animationDelay: '1.4s' }} />
        </g>
        {/* mullions + sill */}
        <path d="M165 56v188M66 150h198" stroke="var(--tk-scene-shadow)" strokeWidth="6" />
        <rect x="50" y="248" width="230" height="12" rx="4" fill="var(--tk-scene-deep)" />
        <rect x="50" y="248" width="230" height="4" rx="2" fill="var(--tk-scene-wood)" opacity="0.6" />
      </g>

      {/* plant on the sill */}
      <g transform="translate(238 196)">
        <path d="M12 42h34l-4 30H16Z" fill="var(--tk-scene-wood)" />
        <path d="M29 42c-2-18-12-22-18-26 6 14 10 20 18 26Z" fill="var(--tk-scene-chair)" />
        <path d="M29 42c4-20 16-24 22-30-4 16-10 24-22 30Z" fill="var(--tk-scene-chair)" />
        <path d="M29 42c0-14 2-20 1-28" stroke="var(--tk-scene-chair)" strokeWidth="1.6" fill="none" />
        <path d="M20 38c2-8 6-10 10-12m6 12c-1-9 3-13 7-16" stroke="var(--tk-scene-chair)" strokeWidth="1.4" fill="none" />
      </g>

      {/* bookshelf, right wall */}
      <g>
        <rect x="604" y="188" width="104" height="148" rx="4" fill="var(--tk-scene-deep)" stroke="var(--tk-scene-shadow)" strokeWidth="2" />
        <path d="M604 232h104M604 280h104" stroke="var(--tk-scene-shadow)" strokeWidth="3" />
        <g>
          <rect x="612" y="198" width="9" height="32" fill="var(--tk-scene-rose)" />
          <rect x="623" y="204" width="7" height="26" fill="var(--tk-scene-chair)" />
          <rect x="632" y="192" width="10" height="38" fill="var(--tk-scene-rose)" />
          <rect x="644" y="200" width="8" height="30" fill="var(--tk-scene-light)" />
          <rect x="654" y="206" width="12" height="24" fill="var(--tk-scene-wood)" />
          <rect x="668" y="196" width="8" height="34" fill="var(--tk-scene-chair)" />
          <rect x="678" y="202" width="10" height="28" fill="var(--tk-scene-wood)" />
          <rect x="690" y="198" width="9" height="32" fill="var(--tk-scene-chair)" />
        </g>
        <g>
          <rect x="614" y="246" width="8" height="30" fill="var(--tk-scene-chair)" />
          <rect x="624" y="240" width="11" height="36" fill="var(--tk-scene-rose)" />
          <rect x="637" y="248" width="7" height="28" fill="var(--tk-scene-rose)" />
          <rect x="648" y="244" width="9" height="32" fill="var(--tk-scene-light)" />
          <rect x="660" y="250" width="12" height="26" fill="var(--tk-scene-wood)" />
          <rect x="676" y="242" width="8" height="34" fill="var(--tk-scene-chair)" />
          <rect x="686" y="248" width="10" height="28" fill="var(--tk-scene-wood)" />
        </g>
        <g>
          <path d="M612 292h12v22h-12zm14 0h10v22h-10z" fill="var(--tk-scene-rose)" />
          <path d="M640 316h16l-2 8h-12Z" fill="var(--tk-scene-chair)" />
          <circle cx="690" cy="306" r="8" fill="var(--tk-scene-rose)" opacity="0.8" />
          <path d="M690 314v8" stroke="var(--tk-scene-deep)" strokeWidth="3" />
        </g>
      </g>

      {/* desk lamp + side table */}
      <ellipse cx="540" cy="330" rx="120" ry="94" fill="url(#cozy-lamp-glow)" />
      <g>
        <rect x="500" y="318" width="112" height="8" rx="3" fill="var(--tk-scene-deep)" />
        <rect x="506" y="326" width="6" height="38" fill="var(--tk-scene-deep)" />
        <rect x="600" y="326" width="6" height="38" fill="var(--tk-scene-deep)" />
        <path d="M540 318v-28" stroke="var(--tk-scene-deep)" strokeWidth="4" />
        <path d="M518 276h44l-7 20h-30Z" fill="var(--tk-scene-rose)" />
        <path d="M518 276h44" stroke="var(--tk-scene-wood)" strokeWidth="2" />
        <ellipse className="cozy-twinkle" cx="540" cy="292" rx="14" ry="7" fill="var(--tk-scene-paper)" opacity="0.6" />
        {/* books */}
        <rect x="596" y="308" width="16" height="10" fill="var(--tk-scene-chair)" />
        <rect x="596" y="300" width="14" height="8" fill="var(--tk-scene-rose)" />
        <rect x="598" y="294" width="18" height="6" fill="var(--tk-scene-light)" />
        {/* mug + steam */}
        <g transform="translate(508 290)">
          <path d="M0 8h20v12a10 10 0 0 1-20 0Z" fill="var(--tk-scene-paper)" />
          <path d="M20 11h4a5 5 0 0 1 0 10h-4" stroke="var(--tk-scene-paper)" strokeWidth="3" fill="none" />
          <path className="cozy-steam" d="M7 5c-3-4 3-5 0-9" stroke="var(--tk-scene-paper)" strokeWidth="1.6" fill="none" opacity="0.5" />
          <path className="cozy-steam" d="M13 4c-3-4 3-5 0-9" stroke="var(--tk-scene-paper)" strokeWidth="1.6" fill="none" opacity="0.4" style={{ animationDelay: '1.1s' }} />
        </g>
      </g>

      {/* armchair with plaid blanket */}
      <g>
        <ellipse cx="360" cy="424" rx="150" ry="22" fill="var(--tk-scene-shadow)" opacity="0.45" />
        <path d="M252 416h212v-88a30 30 0 0 0-30-30h-42c-10 0-17 5-21 13l-6 13h-72c-16 0-29 13-29 29v63Z" fill="var(--tk-scene-wood)" />
        <path d="M256 416h204v-78a24 24 0 0 0-24-24h-38c-8 0-15 4-19 11l-5 11h-74a24 24 0 0 0-24 24v56Z" fill="var(--tk-scene-wood)" />
        <path d="M268 418v-24c0-14 10-24 24-24h70v48Z" fill="var(--tk-scene-wood)" />
        <path d="M446 406v-40c0-10 6-18 16-21l10-3v64Z" fill="var(--tk-scene-wood)" />
        {/* blanket */}
        <path d="M318 348c18-8 52-10 72-4l10 34c-4 22-18 34-42 36-24 2-44-6-50-20-4-14 2-38 10-46Z" fill="url(#cozy-plaid)" stroke="var(--tk-scene-chair)" strokeWidth="1" />
        <path d="M318 348c18-8 52-10 72-4" stroke="var(--tk-scene-paper)" strokeWidth="2" opacity="0.35" fill="none" />
        {/* cushion */}
        <rect x="330" y="352" width="84" height="52" rx="18" fill="var(--tk-scene-paper)" opacity="0.9" transform="rotate(-4 372 378)" />
        <path d="M342 384c8 6 20 6 28 0" stroke="var(--tk-scene-light)" strokeWidth="2" fill="none" transform="rotate(-4 372 378)" />
      </g>

      {/* sleeping cat on the rug */}
      <ellipse cx="170" cy="402" rx="118" ry="38" fill="url(#cozy-rug)" opacity="0.9" />
      <g transform="translate(132 372)">
        <ellipse cx="28" cy="26" rx="30" ry="15" fill="var(--tk-scene-wood)" />
        <circle cx="8" cy="20" r="11" fill="var(--tk-scene-wood)" />
        <path d="M0 13-5 3l9 5m7-5 3-9 4 10" fill="var(--tk-scene-wood)" stroke="var(--tk-scene-wood)" strokeWidth="1" />
        <path d="M-2 19h.1m10 0h.1" stroke="var(--tk-scene-deep)" strokeWidth="1.8" strokeLinecap="round" />
        <path d="M56 24c10 2 14-2 16-8" stroke="var(--tk-scene-wood)" strokeWidth="4" fill="none" strokeLinecap="round" />
        <path d="M50 32c-4 4-10 4-14 0" stroke="var(--tk-scene-wood)" strokeWidth="2" fill="none" />
        <path d="M22 34c8 4 18 4 26 0" stroke="var(--tk-scene-wood)" strokeWidth="2" fill="none" opacity="0.7" />
      </g>

      {/* small fairy lights along the wall */}
      <g>
        <path d="M300 44c40 26 80 26 120 0" stroke="var(--tk-scene-deep)" strokeWidth="1.5" fill="none" opacity="0.6" />
        <circle className="cozy-twinkle" cx="318" cy="54" r="2.4" fill="var(--tk-scene-light)" />
        <circle className="cozy-twinkle" cx="352" cy="63" r="2" fill="var(--tk-scene-rose)" style={{ animationDelay: '0.8s' }} />
        <circle className="cozy-twinkle" cx="386" cy="62" r="2.4" fill="var(--tk-scene-paper)" style={{ animationDelay: '1.6s' }} />
        <circle className="cozy-twinkle" cx="418" cy="50" r="2" fill="var(--tk-scene-light)" style={{ animationDelay: '2.2s' }} />
      </g>

      {/* floating dust */}
      <g fill="var(--tk-scene-paper)">
        <circle className="cozy-dust" cx="470" cy="120" r="1.8" opacity="0.5" />
        <circle className="cozy-dust" cx="530" cy="160" r="1.2" opacity="0.4" style={{ animationDelay: '1.2s' }} />
        <circle className="cozy-dust" cx="320" cy="200" r="1.6" opacity="0.35" style={{ animationDelay: '2.4s' }} />
        <circle className="cozy-dust" cx="600" cy="120" r="1.4" opacity="0.45" style={{ animationDelay: '3.1s' }} />
        <circle className="cozy-dust" cx="250" cy="300" r="1.1" opacity="0.3" style={{ animationDelay: '4s' }} />
      </g>

      <rect width="720" height="460" fill="url(#cozy-vignette)" pointerEvents="none" />
    </svg>

    {/* The companion sits on the cushion and stays clickable above the drawing. */}
    <button type="button" data-cozy-mascot data-mood={mood} onClick={onCompanionClick} aria-label={t('cozy.pet')}
      className={`cozy-focus absolute z-10 left-[52%] top-[63%] -translate-x-1/2 -translate-y-1/2 rounded-lg p-1.5 transition hover:brightness-110 sm:p-2 ${celebrating ? 'cozy-hop' : ''}`}>
      <Mascot mood={mood} className="h-16 w-16 sm:h-20 sm:w-20 lg:h-24 lg:w-24" />
    </button>

    <div className="pointer-events-none absolute inset-x-0 bottom-0 bg-linear-to-t from-surface to-transparent px-5 pb-4 pt-14">
      <p className="cozy-hand text-sm text-ink">{t('cozy.catNap')}</p>
    </div>
  </div>
}
