package services.academics.objects
import io.circe.{Decoder, Encoder, Json}
import io.circe.generic.semiauto.*
import services.commitments.objects.*
import services.commitments.objects.TimeCodecs.given
import java.time.LocalDate
final case class AcademicDay(date: LocalDate, freeMinutes: Int, capacityMinutes: Int, recordedMinutes: Double)
object AcademicDay:
  given Encoder[AcademicDay] = deriveEncoder
  given Decoder[AcademicDay] = deriveDecoder
