package services.commitments.objects

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.TimeCodecs.given

import java.time.LocalDate

final case class WaitingItemSaveData(
  personOrOrganization: String,
  expectedDescription: String,
  requestDate: LocalDate,
  followUpDate: LocalDate
)

object WaitingItemSaveData:
  given Encoder[WaitingItemSaveData] = deriveEncoder[WaitingItemSaveData]
  given Decoder[WaitingItemSaveData] = deriveDecoder[WaitingItemSaveData]
