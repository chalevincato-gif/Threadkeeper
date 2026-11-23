package services.academics.objects
import io.circe.{Decoder, Encoder, Json}
import io.circe.generic.semiauto.*
import services.commitments.objects.*
import services.commitments.objects.TimeCodecs.given
import java.time.LocalDate
final case class SemesterRecord(semesterId: SemesterId, name: String, startDate: LocalDate, endDate: LocalDate, zoneId: String, archived: Boolean, version: Int)
object SemesterRecord:
  given Encoder[SemesterRecord] = deriveEncoder
  given Decoder[SemesterRecord] = deriveDecoder
