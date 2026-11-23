package services.commitments.objects

import io.circe.{Decoder, Encoder}

enum RiskLevel:
  case Low, Medium, High

object RiskLevel:
  def toString(level: RiskLevel): String =
    level match
      case RiskLevel.Low => "low"
      case RiskLevel.Medium => "medium"
      case RiskLevel.High => "high"

  def fromString(value: String): Either[String, RiskLevel] =
    value.trim.toLowerCase match
      case "low" => Right(RiskLevel.Low)
      case "medium" => Right(RiskLevel.Medium)
      case "high" => Right(RiskLevel.High)
      case other => Left(s"Unsupported RiskLevel value: $other")

  def rank(level: RiskLevel): Int =
    level match
      case RiskLevel.Low => 0
      case RiskLevel.Medium => 1
      case RiskLevel.High => 2

  given Encoder[RiskLevel] = Encoder.encodeString.contramap(toString)
  given Decoder[RiskLevel] = Decoder.decodeString.emap(fromString)
