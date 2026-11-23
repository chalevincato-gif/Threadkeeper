export interface WeeklyReviewResponse {
  weekStart: string
  weekEnd: string
  commitmentsCreated: number
  commitmentsCompleted: number
  atRiskNow: number
  overdueFollowUps: number
  obstaclesRecorded: number
  planBFilled: number
  whatIfComparisons: number
  reviewPrompts: string[]
}
