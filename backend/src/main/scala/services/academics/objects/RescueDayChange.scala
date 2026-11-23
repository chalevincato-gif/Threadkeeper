package services.academics.objects
import io.circe.generic.semiauto.*
import io.circe.{Decoder,Encoder}
import services.commitments.objects.TimeCodecs.given
import java.time.LocalDate
final case class RescueDayChange(date: LocalDate, lost: Boolean, reducedMinutes: Int, unexpectedMinutes: Int)
object RescueDayChange:
  given Encoder[RescueDayChange] = deriveEncoder
  given Decoder[RescueDayChange] = deriveDecoder
