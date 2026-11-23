package services.insights.utils

import services.commitments.objects.apiTypes.CommitmentWithRisk

object WeeklyReviewRules:

  private[insights] def buildReviewPrompts(
    atRisk: List[CommitmentWithRisk],
    overdueFollowUps: Int,
    atRiskWithoutPlanB: List[CommitmentWithRisk]
  ): List[String] =
    List(
      Option.when(atRisk.nonEmpty)(
        s"${atRisk.size} commitment(s) are at risk. Review the risk reasons and complete the recommended next action."
      ),
      Option.when(overdueFollowUps > 0)(
        s"$overdueFollowUps follow-up(s) are overdue. Contact the responsible people first."
      ),
      Option.when(atRiskWithoutPlanB.nonEmpty)(
        s"Add a Plan B for: ${atRiskWithoutPlanB.map(_.commitment.title).mkString(", ")}."
      )
    ).flatten
