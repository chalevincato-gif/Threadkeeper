package services.schedule.objects
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.*
import java.time.{DayOfWeek, Instant, LocalDate, LocalTime}
enum Recurrence:
  case Once(start: Instant, end: Instant)
  case Weekly(weekday: DayOfWeek, start: LocalTime, end: LocalTime, endsNextDay: Boolean, validFrom: LocalDate, validUntil: Option[LocalDate])
object Recurrence:
  given Encoder[DayOfWeek] = Encoder.encodeInt.contramap(_.getValue)
  given Decoder[DayOfWeek] = Decoder.decodeInt.emap(value => DayOfWeek.values.find(_.getValue == value).toRight("Weekday must be 1..7"))
  given Encoder[Recurrence] = deriveEncoder
  given Decoder[Recurrence] = deriveDecoder
