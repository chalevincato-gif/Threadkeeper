import { APIMessage } from '@/system/api/APIMessage'
import type { AcademicMilestoneId } from '@/objects/academics/AcademicMilestoneId'
export class UnlinkAcademicMilestoneAPI extends APIMessage<{ok:boolean}> {
  readonly milestoneId: AcademicMilestoneId
  readonly expectedVersion: number
  constructor(milestoneId: AcademicMilestoneId, expectedVersion: number) {
    super()
    this.milestoneId = milestoneId
    this.expectedVersion = expectedVersion
  }
}
