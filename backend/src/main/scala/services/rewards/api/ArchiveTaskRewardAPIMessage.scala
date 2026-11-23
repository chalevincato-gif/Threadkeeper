package services.rewards.api

import cats.effect.IO
import services.rewards.objects.RewardMilestoneId
import services.rewards.objects.apiTypes.ArchiveTaskRewardResponse
import services.rewards.tables.rewardmilestone.RewardMilestoneTable
import services.rewards.utils.RewardAchievement
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection

final case class ArchiveTaskRewardAPIMessage(
  milestoneId: RewardMilestoneId,
  expectedVersion: Int
) extends APIMessage[ArchiveTaskRewardResponse]:
  def plan(connection: Connection): IO[ArchiveTaskRewardResponse] =
    for
      _ <- IO.raiseUnless(expectedVersion > 0)(HttpError.BadRequest("Version must be positive."))
      locked <- RewardAchievement.lock(connection, milestoneId)
      result <- if locked.archivedAt.nonEmpty then IO.pure(locked)
        else for
          _ <- IO.raiseUnless(locked.version == expectedVersion)(HttpError.Conflict("Reward version changed."))
          resolved <- RewardAchievement.resolve(connection, locked)
          now <- IO.realTimeInstant
          changed <- RewardMilestoneTable.archive(connection, milestoneId, resolved.version, now)
          archived <- IO.fromOption(changed)(HttpError.Conflict("Reward state changed."))
        yield archived
      view <- RewardAchievement.view(connection, result)
    yield ArchiveTaskRewardResponse(view)
