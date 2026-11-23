export const noteOutline='M10 8h20v6H19v5h5a8 8 0 0 1 0 16H11v-6h13a2 2 0 0 0 0-4h-5a9 9 0 0 1-9-9V8Z'
export const threadDetail='m19 14-4 5 4 6'
/** The browser icon and rendered mark share their geometry and selected palette. */
export function brandIcon(accent:string,surface:string,muted:string):string {
 return 'data:image/svg+xml,'+encodeURIComponent(`<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 40 40"><rect x="1" y="1" width="38" height="38" rx="12" fill="${muted}"/><path d="${noteOutline}" fill="${accent}" stroke="${accent}" stroke-width=".4" stroke-linejoin="round"/><path d="${threadDetail}" fill="none" stroke="${surface}" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/></svg>`)
}
