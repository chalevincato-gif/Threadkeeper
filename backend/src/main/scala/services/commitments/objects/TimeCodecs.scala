package services.commitments.objects

import io.circe.{Decoder, Encoder, Json}

import java.time.{Instant, LocalDate}
import java.time.format.DateTimeFormatter

object TimeCodecs:
  given Encoder[Instant] = Encoder.encodeString.contramap(_.toString)
  given Decoder[Instant] = Decoder.decodeString.emap(value =>
    Decoder.decodeInstant.decodeJson(Json.fromString(value)).left.map(_ => s"Invalid Instant value: $value")
  )

  given Encoder[LocalDate] = Encoder.encodeString.contramap(_.format(DateTimeFormatter.ISO_LOCAL_DATE))
  given Decoder[LocalDate] = Decoder.decodeString.emap(value =>
    Decoder.decodeLocalDate.decodeJson(Json.fromString(value)).left.map(_ => s"Invalid LocalDate value: $value")
  )
