package services.commitments.objects

import io.circe.{Decoder, Encoder}

enum Priority:
  case Low, Medium, High

object Priority:
  def toString(priority: Priority): String =
    priority match
      case Priority.Low => "low"
      case Priority.Medium => "medium"
      case Priority.High => "high"

  def fromString(value: String): Either[String, Priority] =
    value.trim.toLowerCase match
      case "low" => Right(Priority.Low)
      case "medium" => Right(Priority.Medium)
      case "high" => Right(Priority.High)
      case other => Left(s"Unsupported Priority value: $other")

  given Encoder[Priority] = Encoder.encodeString.contramap(toString)
  given Decoder[Priority] = Decoder.decodeString.emap(fromString)
