package services.rewards.objects

import io.circe.{Decoder, Encoder}

enum RewardProgress:
  case AwaitingCompletion, Unlocked, Claimed

object RewardProgress:
  def toString(value: RewardProgress): String = value match
    case RewardProgress.AwaitingCompletion => "awaiting_completion"
    case RewardProgress.Unlocked => "unlocked"
    case RewardProgress.Claimed => "claimed"

  def fromString(value: String): Either[String, RewardProgress] = value match
    case "awaiting_completion" => Right(RewardProgress.AwaitingCompletion)
    case "unlocked" => Right(RewardProgress.Unlocked)
    case "claimed" => Right(RewardProgress.Claimed)
    case other => Left(s"Unsupported reward progress: $other")

  given Encoder[RewardProgress] = Encoder.encodeString.contramap(toString)
  given Decoder[RewardProgress] = Decoder.decodeString.emap(fromString)
