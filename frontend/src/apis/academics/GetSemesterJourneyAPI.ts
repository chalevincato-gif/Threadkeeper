import { APIMessage } from '@/system/api/APIMessage'
import type { SemesterId } from '@/objects/academics/SemesterId'
import type { SemesterJourneyResponse } from '@/objects/academics/SemesterJourneyResponse'
export class GetSemesterJourneyAPI extends APIMessage<SemesterJourneyResponse> {
  readonly semesterId: SemesterId|null
  readonly workingStart: string
  readonly workingEnd: string
  readonly dailyStudyMinutes: number
  readonly studyDays: number[]
  constructor(semesterId: SemesterId|null, workingStart: string, workingEnd: string, dailyStudyMinutes: number, studyDays: number[]) {
    super()
    this.semesterId = semesterId
    this.workingStart = workingStart
    this.workingEnd = workingEnd
    this.dailyStudyMinutes = dailyStudyMinutes
    this.studyDays = studyDays
  }
}
