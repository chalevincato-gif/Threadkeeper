import { APIMessage } from '@/system/api/APIMessage'
import type { AcademicMilestoneId } from '@/objects/academics/AcademicMilestoneId'
import type { AcademicMilestoneRecord } from '@/objects/academics/AcademicMilestoneRecord'
import type { AcademicKind } from '@/objects/academics/AcademicKind'
export class EditAcademicMilestoneAPI extends APIMessage<AcademicMilestoneRecord> {
  readonly milestoneId: AcademicMilestoneId
  readonly kind: AcademicKind
  readonly parentId: AcademicMilestoneId|null
  readonly expectedVersion: number
  constructor(milestoneId: AcademicMilestoneId, kind: AcademicKind, parentId: AcademicMilestoneId|null, expectedVersion: number) {
    super()
    this.milestoneId = milestoneId
    this.kind = kind
    this.parentId = parentId
    this.expectedVersion = expectedVersion
  }
}
