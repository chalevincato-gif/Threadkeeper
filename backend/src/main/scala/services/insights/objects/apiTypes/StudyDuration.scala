package services.insights.objects.apiTypes
import io.circe.{Decoder,Encoder}
import io.circe.generic.semiauto.*
final case class StudyDuration(band: services.insights.objects.StudyDurationBand,sessions: Int)
object StudyDuration:
  given Encoder[StudyDuration] = deriveEncoder
  given Decoder[StudyDuration] = deriveDecoder
