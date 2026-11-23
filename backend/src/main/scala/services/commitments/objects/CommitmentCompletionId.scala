package services.commitments.objects

import io.circe.{Decoder, Encoder}

final case class CommitmentCompletionId(value: Long)

object CommitmentCompletionId:
  given Encoder[CommitmentCompletionId] =
    Encoder.encodeString.contramap(_.value.toString)

  given Decoder[CommitmentCompletionId] = Decoder.decodeString.emap { value =>
    value.toLongOption.filter(number => number > 0 && number.toString == value)
      .map(number => Right(CommitmentCompletionId(number)))
      .getOrElse(Left("Completion ID must be a positive decimal string within the 64-bit range."))
  }
