package services.commitments.objects

import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.commitments.objects.TimeCodecs.given

import java.time.LocalDate

final case class CommitmentSaveData(
  title: String,
  description: String,
  area: String,
  priority: Priority,
  deadline: Option[LocalDate],
  consequenceOfDelay: String,
  nextAction: String,
  nextActionDate: Option[LocalDate],
  estimatedMinutes: Option[Int] = None
)

object CommitmentSaveData:
  given Encoder[CommitmentSaveData] = deriveEncoder[CommitmentSaveData]
  given Decoder[CommitmentSaveData] = deriveDecoder[CommitmentSaveData]
