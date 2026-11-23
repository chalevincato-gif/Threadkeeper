package services.rewards.api

import cats.effect.IO
import cats.syntax.all.*
import services.commitments.objects.CommitmentId
import services.rewards.objects.apiTypes.GetTaskRewardResponse
import services.rewards.tables.rewardmilestone.RewardMilestoneTable
import services.rewards.utils.RewardAchievement
import services.system.api.APIMessage
import java.sql.Connection

final case class GetTaskRewardAPIMessage(commitmentId: CommitmentId) extends APIMessage[GetTaskRewardResponse]:
  def plan(connection: Connection): IO[GetTaskRewardResponse] =
    RewardMilestoneTable.findBySource(connection, commitmentId)
      .flatMap(_.traverse(record => RewardAchievement.view(connection, record))).map(GetTaskRewardResponse.apply)
