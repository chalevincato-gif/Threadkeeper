package services.rewards.utils

import cats.effect.IO
import services.commitments.tables.commitmentcompletion.CommitmentCompletionTable
import services.rewards.objects.*
import services.rewards.tables.rewardmilestone.RewardMilestoneTable
import services.rewards.tables.rewardchoice.RewardChoiceTable
import services.system.HttpError
import services.rewards.tables.rewardclaim.RewardClaimTable
import java.sql.Connection

object RewardAchievement:
  private[rewards] def lock(connection: Connection, id: RewardMilestoneId): IO[RewardMilestoneRecord] =
    RewardMilestoneTable.findByIdForUpdate(connection, id).flatMap(value =>
      IO.fromOption(value)(HttpError.NotFound("Reward milestone not found.")))

  /** Caller already holds the milestone lock; evidence is owned and recorded by commitments. */
  private[rewards] def resolve(connection: Connection, milestone: RewardMilestoneRecord): IO[RewardMilestoneRecord] =
    if milestone.completionEventId.nonEmpty || milestone.archivedAt.nonEmpty then IO.pure(milestone)
    else CommitmentCompletionTable.firstAfterBaseline(connection, milestone.sourceCommitmentId, milestone.baselineCompletionEventId).flatMap {
      case None => IO.pure(milestone)
      case Some(event) => RewardMilestoneTable.attachAchievement(connection, milestone.milestoneId, event.id, event.completedAt)
        .flatMap(value => IO.fromOption(value)(HttpError.Conflict("Reward state changed.")))
    }

  private[rewards] def view(connection: Connection, milestone: RewardMilestoneRecord): IO[RewardMilestoneView] =
    for
      choices <- RewardChoiceTable.list(connection, milestone.milestoneId)
      claim <- RewardClaimTable.findByMilestone(connection, milestone.milestoneId)
    yield RewardMilestoneView(
      milestone.milestoneId, milestone.commitmentId, milestone.taskTitleSnapshot,
      RewardRules.progress(milestone.achievedAt, claim.map(_.claimedAt)), milestone.version, milestone.createdAt,
      milestone.achievedAt, milestone.archivedAt, milestone.commitmentId.isEmpty, milestone.completionEventId, choices,
      claim = claim
    )
