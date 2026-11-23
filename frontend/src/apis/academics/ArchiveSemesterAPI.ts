import { APIMessage } from '@/system/api/APIMessage'
import type { SemesterId } from '@/objects/academics/SemesterId'
import type { SemesterRecord } from '@/objects/academics/SemesterRecord'
export class ArchiveSemesterAPI extends APIMessage<SemesterRecord> {
  readonly semesterId: SemesterId
  readonly expectedVersion: number
  constructor(semesterId: SemesterId, expectedVersion: number) {
    super()
    this.semesterId = semesterId
    this.expectedVersion = expectedVersion
  }
}
