package services.insights.objects

import io.circe.{Decoder, Encoder}

enum FrictionCategory:
  case Time, Energy, Knowledge, People, Motivation, Environment

object FrictionCategory:
  def toString(category: FrictionCategory): String =
    category match
      case FrictionCategory.Time => "time"
      case FrictionCategory.Energy => "energy"
      case FrictionCategory.Knowledge => "knowledge"
      case FrictionCategory.People => "people"
      case FrictionCategory.Motivation => "motivation"
      case FrictionCategory.Environment => "environment"

  def fromString(value: String): Either[String, FrictionCategory] =
    value.trim.toLowerCase match
      case "time" => Right(FrictionCategory.Time)
      case "energy" => Right(FrictionCategory.Energy)
      case "knowledge" => Right(FrictionCategory.Knowledge)
      case "people" => Right(FrictionCategory.People)
      case "motivation" => Right(FrictionCategory.Motivation)
      case "environment" => Right(FrictionCategory.Environment)
      case other => Left(s"Unsupported FrictionCategory value: $other")

  given Encoder[FrictionCategory] = Encoder.encodeString.contramap(toString)
  given Decoder[FrictionCategory] = Decoder.decodeString.emap(fromString)
