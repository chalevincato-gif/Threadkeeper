package services.commitments.objects

import io.circe.{Decoder, Encoder}

enum TimelineEntryKind:
  case Deadline, NextAction, FollowUp

object TimelineEntryKind:
  def toString(kind: TimelineEntryKind): String =
    kind match
      case TimelineEntryKind.Deadline => "deadline"
      case TimelineEntryKind.NextAction => "nextaction"
      case TimelineEntryKind.FollowUp => "followup"

  def fromString(value: String): Either[String, TimelineEntryKind] =
    value.trim.toLowerCase match
      case "deadline" => Right(TimelineEntryKind.Deadline)
      case "nextaction" => Right(TimelineEntryKind.NextAction)
      case "followup" => Right(TimelineEntryKind.FollowUp)
      case other => Left(s"Unsupported TimelineEntryKind value: $other")

  def rank(kind: TimelineEntryKind): Int =
    kind match
      case TimelineEntryKind.Deadline => 0
      case TimelineEntryKind.NextAction => 1
      case TimelineEntryKind.FollowUp => 2

  given Encoder[TimelineEntryKind] = Encoder.encodeString.contramap(toString)
  given Decoder[TimelineEntryKind] = Decoder.decodeString.emap(fromString)
