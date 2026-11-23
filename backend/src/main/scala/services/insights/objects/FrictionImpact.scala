package services.insights.objects

import io.circe.{Decoder, Encoder}

enum FrictionImpact:
  case Low, Medium, High

object FrictionImpact:
  def toString(impact: FrictionImpact): String =
    impact match
      case FrictionImpact.Low => "low"
      case FrictionImpact.Medium => "medium"
      case FrictionImpact.High => "high"

  def fromString(value: String): Either[String, FrictionImpact] =
    value.trim.toLowerCase match
      case "low" => Right(FrictionImpact.Low)
      case "medium" => Right(FrictionImpact.Medium)
      case "high" => Right(FrictionImpact.High)
      case other => Left(s"Unsupported FrictionImpact value: $other")

  given Encoder[FrictionImpact] = Encoder.encodeString.contramap(toString)
  given Decoder[FrictionImpact] = Decoder.decodeString.emap(fromString)
