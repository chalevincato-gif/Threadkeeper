package services.academics.objects
import io.circe.{Decoder, Encoder, Json}
import io.circe.generic.semiauto.*
import services.commitments.objects.*
import services.commitments.objects.TimeCodecs.given
import java.time.LocalDate
final case class AcademicAllocation(commitmentId: CommitmentId, date: LocalDate, minutes: Int)
object AcademicAllocation:
  given Encoder[AcademicAllocation] = deriveEncoder
  given Decoder[AcademicAllocation] = deriveDecoder
