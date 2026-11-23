package services.rewards.objects.apiTypes
import io.circe.{Decoder, Encoder}
import io.circe.generic.semiauto.{deriveDecoder, deriveEncoder}
import services.rewards.objects.RewardMilestoneView
final case class ClaimTaskRewardResponse(reward: RewardMilestoneView)
object ClaimTaskRewardResponse:
  given Encoder[ClaimTaskRewardResponse] = deriveEncoder
  given Decoder[ClaimTaskRewardResponse] = deriveDecoder
