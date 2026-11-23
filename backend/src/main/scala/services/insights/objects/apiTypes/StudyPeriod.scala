package services.insights.objects.apiTypes
import io.circe.{Decoder,Encoder}
import io.circe.generic.semiauto.*
final case class StudyPeriod(period: services.insights.objects.StudyPeriodName,minutes: Double,sessions: Int,completedSessions: Int,distinctDays: Int)
object StudyPeriod:
  given Encoder[StudyPeriod] = deriveEncoder
  given Decoder[StudyPeriod] = deriveDecoder
