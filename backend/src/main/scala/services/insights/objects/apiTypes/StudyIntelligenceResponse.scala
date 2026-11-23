package services.insights.objects.apiTypes
import io.circe.{Decoder,Encoder}
import io.circe.generic.semiauto.*
final case class StudyIntelligenceResponse(methodVersion: String,zoneId: String,startDate: String,endDate: String,historyDays: Int,activeDays: Int,totalMinutes: Double,sessionCount: Int,completedSessionCount: Int,medianSessionMinutes: Option[Double],dailyBaselineMinutes: Option[Double],capacityReady: Boolean,averageEstimateErrorPercent: Option[Double],estimateSamples: Int,frozenSamples: Int,activeSessionCount: Int,days: List[StudyDay],weeks: List[StudyWeek],periods: List[StudyPeriod],durations: List[StudyDuration],estimates: List[EstimateComparison],categories: List[EstimateCategory],obstacles: List[StudyObstacle],recommendations: List[StudyRecommendation],forecast: services.academics.objects.AcademicForecast,budgetUsed: Int,evidenceSince: Option[String])
object StudyIntelligenceResponse:
  given Encoder[StudyIntelligenceResponse] = deriveEncoder
  given Decoder[StudyIntelligenceResponse] = deriveDecoder
