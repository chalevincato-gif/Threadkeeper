import { APIMessage } from '@/system/api/APIMessage'
import type { AcademicCourseId } from '@/objects/academics/AcademicCourseId'
import type { AcademicCourseRecord } from '@/objects/academics/AcademicCourseRecord'
export class ArchiveAcademicCourseAPI extends APIMessage<AcademicCourseRecord> {
  readonly courseId: AcademicCourseId
  readonly expectedVersion: number
  constructor(courseId: AcademicCourseId, expectedVersion: number) {
    super()
    this.courseId = courseId
    this.expectedVersion = expectedVersion
  }
}
