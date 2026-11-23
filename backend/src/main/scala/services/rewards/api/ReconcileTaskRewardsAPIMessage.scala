package services.rewards.api

import cats.effect.IO
import cats.syntax.all.*
import services.rewards.objects.RewardMilestoneId
import services.rewards.objects.apiTypes.ReconcileTaskRewardsResponse
import services.rewards.utils.RewardAchievement
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection

final case class ReconcileTaskRewardsAPIMessage(
  milestoneIds: List[RewardMilestoneId]
) extends APIMessage[ReconcileTaskRewardsResponse]:
  def plan(connection: Connection): IO[ReconcileTaskRewardsResponse] =
    for
      _ <- IO.raiseUnless(milestoneIds.nonEmpty && milestoneIds.size <= 50 && milestoneIds.distinct.size == milestoneIds.size)(
        HttpError.BadRequest("Provide 1 to 50 distinct milestone IDs."))
      results <- milestoneIds.sortBy(_.value.toString).traverse { id =>
        for
          locked <- RewardAchievement.lock(connection, id)
          resolved <- RewardAchievement.resolve(connection, locked)
          view <- RewardAchievement.view(connection, resolved)
        yield (view, locked.achievedAt.isEmpty && resolved.achievedAt.nonEmpty)
      }
    yield ReconcileTaskRewardsResponse(results.map(_._1), results.collect { case (view, true) => view.milestoneId })
