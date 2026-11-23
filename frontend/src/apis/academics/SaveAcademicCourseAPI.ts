import { APIMessage } from '@/system/api/APIMessage'
import type { SemesterId } from '@/objects/academics/SemesterId'
import type { AcademicCourseId } from '@/objects/academics/AcademicCourseId'
import type { AcademicCourseRecord } from '@/objects/academics/AcademicCourseRecord'
export class SaveAcademicCourseAPI extends APIMessage<AcademicCourseRecord> {
  readonly courseId: AcademicCourseId
  readonly semesterId: SemesterId
  readonly name: string
  readonly code: string
  readonly lecturer: string
  readonly colour: AcademicCourseRecord['colour']
  readonly expectedVersion: number|null
  constructor(courseId: AcademicCourseId, semesterId: SemesterId, name: string, code: string, lecturer: string, colour: AcademicCourseRecord['colour'], expectedVersion: number|null) {
    super()
    this.courseId = courseId
    this.semesterId = semesterId
    this.name = name
    this.code = code
    this.lecturer = lecturer
    this.colour = colour
    this.expectedVersion = expectedVersion
  }
}
