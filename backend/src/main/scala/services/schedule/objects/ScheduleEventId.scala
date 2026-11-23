package services.schedule.objects
import io.circe.{Decoder, Encoder}
import java.util.UUID
final case class ScheduleEventId(value: UUID)
object ScheduleEventId:
  given Encoder[ScheduleEventId] = Encoder.encodeUUID.contramap(_.value)
  given Decoder[ScheduleEventId] = Decoder.decodeUUID.map(ScheduleEventId.apply)
