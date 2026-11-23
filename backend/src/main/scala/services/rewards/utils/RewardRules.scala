package services.rewards.utils

import io.circe.Json
import io.circe.syntax.*
import services.commitments.objects.{CommitmentId, CommitmentStatus}
import services.rewards.objects.{RewardChoiceInput, RewardProgress}

import java.time.Instant
import java.util.Locale

object RewardRules:
  private[rewards] def validateChoices(choices: List[RewardChoiceInput]): Either[String, List[RewardChoiceInput]] =
    val clean = choices.map(choice => choice.copy(description = choice.description.trim))
    if clean.isEmpty || clean.size > 3 then Left("Provide one to three reward choices.")
    else if clean.exists(choice => choice.description.isEmpty || choice.description.length > 300) then
      Left("Reward descriptions must contain 1 to 300 characters.")
    else if clean.map(_.description.toLowerCase(Locale.ROOT)).distinct.size != clean.size then
      Left("Reward choices must have different descriptions.")
    else Right(clean)

  private[rewards] def progress(achievedAt: Option[Instant], claimedAt: Option[Instant]): RewardProgress =
    if claimedAt.nonEmpty then RewardProgress.Claimed
    else if achievedAt.nonEmpty then RewardProgress.Unlocked
    else RewardProgress.AwaitingCompletion

  private[rewards] def eligible(status: CommitmentStatus): Boolean = status match
    case CommitmentStatus.Active | CommitmentStatus.Waiting | CommitmentStatus.Blocked => true
    case CommitmentStatus.Completed | CommitmentStatus.Cancelled => false

  private[rewards] def canonicalRequest(id: CommitmentId, choices: List[RewardChoiceInput]): Json =
    Json.obj("commitmentId" -> id.asJson, "choices" -> choices.asJson)
