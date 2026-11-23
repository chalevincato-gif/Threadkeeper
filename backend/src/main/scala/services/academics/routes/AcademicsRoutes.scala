package services.academics.routes
import io.circe.generic.auto.*
import services.commitments.objects.TimeCodecs.given
import services.academics.api.*
import services.academics.objects.*
import services.academics.objects.apiTypes.SemesterJourneyResponse
import services.commitments.objects.apiTypes.SimpleOkResponse
import services.system.api.RegisteredAPIMessage
import services.system.api.RegisteredAPIMessage.api
object AcademicsRoutes:
  val apiMessages: List[RegisteredAPIMessage] = List(
    api[SimulateRescueAPIMessage,services.academics.objects.apiTypes.RescuePreview],
    api[PrepareRescuePlanAPIMessage,List[RescueBlock]],
    api[ApplyRescuePlanAPIMessage,SimpleOkResponse],
    api[GetSemesterJourneyAPIMessage,SemesterJourneyResponse],
    api[SaveSemesterAPIMessage,SemesterRecord],
    api[ArchiveSemesterAPIMessage,SemesterRecord],
    api[SaveAcademicCourseAPIMessage,AcademicCourseRecord],
    api[ArchiveAcademicCourseAPIMessage,AcademicCourseRecord],
    api[CreateAcademicMilestoneAPIMessage,AcademicMilestoneRecord],
    api[EditAcademicMilestoneAPIMessage,AcademicMilestoneRecord],
    api[UnlinkAcademicMilestoneAPIMessage,SimpleOkResponse])
