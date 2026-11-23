package services.focus.objects

import io.circe.{Decoder, Encoder}

enum FocusStatus:
  case Running, Paused, Completed

object FocusStatus:
  def toString(status: FocusStatus): String = status match
    case FocusStatus.Running => "running"
    case FocusStatus.Paused => "paused"
    case FocusStatus.Completed => "completed"
  def fromString(value: String): Either[String, FocusStatus] = value match
    case "running" => Right(FocusStatus.Running)
    case "paused" => Right(FocusStatus.Paused)
    case "completed" => Right(FocusStatus.Completed)
    case _ => Left("Invalid focus status")
  given Encoder[FocusStatus] = Encoder.encodeString.contramap(toString)
  given Decoder[FocusStatus] = Decoder.decodeString.emap(fromString)
