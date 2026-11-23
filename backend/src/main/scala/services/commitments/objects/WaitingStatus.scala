package services.commitments.objects

import io.circe.{Decoder, Encoder}

enum WaitingStatus:
  case Pending, Received

object WaitingStatus:
  def toString(status: WaitingStatus): String =
    status match
      case WaitingStatus.Pending => "pending"
      case WaitingStatus.Received => "received"

  def fromString(value: String): Either[String, WaitingStatus] =
    value.trim.toLowerCase match
      case "pending" => Right(WaitingStatus.Pending)
      case "received" => Right(WaitingStatus.Received)
      case other => Left(s"Unsupported WaitingStatus value: $other")

  given Encoder[WaitingStatus] = Encoder.encodeString.contramap(toString)
  given Decoder[WaitingStatus] = Decoder.decodeString.emap(fromString)
