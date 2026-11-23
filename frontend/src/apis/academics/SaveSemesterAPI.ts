import { APIMessage } from '@/system/api/APIMessage'
import type { SemesterId } from '@/objects/academics/SemesterId'
import type { SemesterRecord } from '@/objects/academics/SemesterRecord'
export class SaveSemesterAPI extends APIMessage<SemesterRecord> {
  readonly semesterId: SemesterId
  readonly name: string
  readonly startDate: string
  readonly endDate: string
  readonly zoneId: string
  readonly expectedVersion: number|null
  constructor(semesterId: SemesterId, name: string, startDate: string, endDate: string, zoneId: string, expectedVersion: number|null) {
    super()
    this.semesterId = semesterId
    this.name = name
    this.startDate = startDate
    this.endDate = endDate
    this.zoneId = zoneId
    this.expectedVersion = expectedVersion
  }
}
