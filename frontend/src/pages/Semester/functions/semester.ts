import type { SemesterRecord } from '@/objects/academics/SemesterRecord'
export function preferredSemester(semesters:readonly SemesterRecord[],today:string):SemesterRecord|undefined {
  const open=semesters.filter(s=>!s.archived)
  return open.filter(s=>s.startDate<=today&&s.endDate>=today).toSorted((a,b)=>b.startDate.localeCompare(a.startDate))[0]??
    open.filter(s=>s.startDate>today).toSorted((a,b)=>a.startDate.localeCompare(b.startDate))[0]??
    open.toSorted((a,b)=>b.endDate.localeCompare(a.endDate))[0]??
    semesters.toSorted((a,b)=>b.endDate.localeCompare(a.endDate))[0]
}
export function semesterStatus(semester:SemesterRecord,today:string):'archived'|'upcoming'|'current'|'completed' {
  return semester.archived?'archived':today<semester.startDate?'upcoming':today>semester.endDate?'completed':'current'
}
export function elapsedPercent(semester:SemesterRecord,today:string):number {
  const day=(date:string)=>Date.parse(date+'T00:00:00Z')/86400000
  return Math.max(0,Math.min(100,Math.round((day(today)-day(semester.startDate))/(day(semester.endDate)-day(semester.startDate)+1)*100)))
}
export function addDays(date:string,amount:number):string {
  return new Date(Date.parse(date+'T00:00:00Z')+amount*86400000).toISOString().slice(0,10)
}
