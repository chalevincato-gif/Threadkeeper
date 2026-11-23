package services.insights.objects.apiTypes
import io.circe.{Decoder,Encoder}
import io.circe.generic.semiauto.*
final case class StudyWeek(startDate: String,minutes: Double,activeDays: Int,completedTasks: Int,availableMinutes: Double,observedDays: Int)
object StudyWeek:
  given Encoder[StudyWeek] = deriveEncoder
  given Decoder[StudyWeek] = deriveDecoder
