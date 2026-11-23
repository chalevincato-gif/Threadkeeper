package services.rewards.api

import cats.effect.IO
import cats.syntax.all.*
import io.circe.Decoder
import services.rewards.objects.RewardMilestoneId
import services.rewards.objects.apiTypes.ListPersonalRewardsResponse
import services.rewards.tables.rewardmilestone.RewardMilestoneTable
import services.rewards.utils.RewardAchievement
import services.system.HttpError
import services.system.api.APIMessage
import java.sql.Connection

final case class ListPersonalRewardsAPIMessage(
  afterMilestoneId: Option[RewardMilestoneId] = None,
  limit: Int = 50
) extends APIMessage[ListPersonalRewardsResponse]:
  def plan(connection: Connection): IO[ListPersonalRewardsResponse] =
    for
      _ <- IO.raiseUnless(limit >= 1 && limit <= 50)(HttpError.BadRequest("Limit must be between 1 and 50."))
      records <- RewardMilestoneTable.list(connection, afterMilestoneId, limit + 1)
      page = records.take(limit)
      views <- page.traverse(record => RewardAchievement.view(connection, record))
      cursor = if records.size > limit then page.lastOption.map(_.milestoneId) else None
    yield ListPersonalRewardsResponse(views, cursor)

object ListPersonalRewardsAPIMessage:
  given Decoder[ListPersonalRewardsAPIMessage] = Decoder.instance { cursor =>
    for
      after <- cursor.get[Option[RewardMilestoneId]]("afterMilestoneId")
      limit <- cursor.get[Option[Int]]("limit")
    yield ListPersonalRewardsAPIMessage(after, limit.getOrElse(50))
  }
