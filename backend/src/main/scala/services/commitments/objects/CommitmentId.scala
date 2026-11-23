package services.commitments.objects

import io.circe.{Decoder, Encoder}

import java.util.UUID

final case class CommitmentId(value: UUID)

object CommitmentId:
  given Encoder[CommitmentId] = Encoder.encodeUUID.contramap(_.value)
  given Decoder[CommitmentId] = Decoder.decodeUUID.map(CommitmentId.apply)
