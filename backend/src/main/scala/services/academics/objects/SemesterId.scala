package services.academics.objects
import io.circe.{Decoder, Encoder}
import java.util.UUID
final case class SemesterId(value: UUID)
object SemesterId:
  given Encoder[SemesterId] = Encoder.encodeUUID.contramap(_.value)
  given Decoder[SemesterId] = Decoder.decodeUUID.map(SemesterId.apply)
