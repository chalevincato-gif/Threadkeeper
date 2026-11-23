package services.commitments.objects

import io.circe.{Decoder, Encoder}

enum CommitmentStatus:
  case Active, Waiting, Blocked, Completed, Cancelled

object CommitmentStatus:
  def toString(status: CommitmentStatus): String =
    status match
      case CommitmentStatus.Active => "active"
      case CommitmentStatus.Waiting => "waiting"
      case CommitmentStatus.Blocked => "blocked"
      case CommitmentStatus.Completed => "completed"
      case CommitmentStatus.Cancelled => "cancelled"

  def fromString(value: String): Either[String, CommitmentStatus] =
    value.trim.toLowerCase match
      case "active" => Right(CommitmentStatus.Active)
      case "waiting" => Right(CommitmentStatus.Waiting)
      case "blocked" => Right(CommitmentStatus.Blocked)
      case "completed" => Right(CommitmentStatus.Completed)
      case "cancelled" => Right(CommitmentStatus.Cancelled)
      case other => Left(s"Unsupported CommitmentStatus value: $other")

  def isOpen(status: CommitmentStatus): Boolean =
    status match
      case CommitmentStatus.Completed | CommitmentStatus.Cancelled => false
      case _ => true

  given Encoder[CommitmentStatus] = Encoder.encodeString.contramap(toString)
  given Decoder[CommitmentStatus] = Decoder.decodeString.emap(fromString)
