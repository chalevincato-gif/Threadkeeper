package services.academics.objects
import io.circe.generic.semiauto.*
import io.circe.{Decoder,Encoder}
import services.commitments.objects.TimeCodecs.given
import java.time.LocalDate
final case class RescueScenario(firstDate: LocalDate, days: Int, zoneId: String, workingStart: String, workingEnd: String,
  dailyStudyMinutes: Int, studyDays: List[Int], dayChanges: List[RescueDayChange], taskChanges: List[RescueTaskChange])
object RescueScenario:
  given Encoder[RescueScenario] = deriveEncoder
  given Decoder[RescueScenario] = deriveDecoder
