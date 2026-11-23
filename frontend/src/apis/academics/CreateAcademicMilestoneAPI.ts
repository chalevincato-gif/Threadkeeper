import { APIMessage } from '@/system/api/APIMessage'
import type { AcademicCourseId } from '@/objects/academics/AcademicCourseId'
import type { AcademicMilestoneId } from '@/objects/academics/AcademicMilestoneId'
import type { AcademicMilestoneRecord } from '@/objects/academics/AcademicMilestoneRecord'
import type { AcademicTaskInput } from '@/objects/academics/AcademicMilestoneRecord'
import type { AcademicKind } from '@/objects/academics/AcademicKind'
import type { CommitmentId } from '@/objects/commitments/CommitmentId'
export class CreateAcademicMilestoneAPI extends APIMessage<AcademicMilestoneRecord> {
  readonly milestoneId: AcademicMilestoneId
  readonly courseId: AcademicCourseId
  readonly kind: AcademicKind
  readonly parentId: AcademicMilestoneId|null
  readonly commitmentId: CommitmentId|null
  readonly newTask: AcademicTaskInput|null
  constructor(milestoneId: AcademicMilestoneId, courseId: AcademicCourseId, kind: AcademicKind, parentId: AcademicMilestoneId|null, commitmentId: CommitmentId|null, newTask: AcademicTaskInput|null) {
    super()
    this.milestoneId = milestoneId
    this.courseId = courseId
    this.kind = kind
    this.parentId = parentId
    this.commitmentId = commitmentId
    this.newTask = newTask
  }
}
