package services.schedule.objects
import io.circe.{Decoder, Encoder}
import java.time.ZoneId
object ScheduleTimeCodecs:
  given Encoder[ZoneId] = Encoder.encodeString.contramap(_.getId)
  given Decoder[ZoneId] = Decoder.decodeString.emap(value =>
    Either.cond(ZoneId.getAvailableZoneIds.contains(value), value, "Unknown IANA time zone").map(ZoneId.of))
