package services.academics.objects
import io.circe.{Decoder,Encoder}
enum ForecastIssue(val code: String):
  case MissingEstimate extends ForecastIssue("missing_estimate")
  case MissingDeadline extends ForecastIssue("missing_deadline")
  case EstimateExhausted extends ForecastIssue("estimate_exhausted")
  case Overdue extends ForecastIssue("overdue")
  case Blocked extends ForecastIssue("blocked")
  case InsufficientCapacity extends ForecastIssue("insufficient_capacity")
  case StartEarlier extends ForecastIssue("start_earlier")
  case OutsideSemester extends ForecastIssue("outside_semester")
object ForecastIssue:
  given Encoder[ForecastIssue] = Encoder.encodeString.contramap(_.code)
  given Decoder[ForecastIssue] = Decoder.decodeString.emap(value=>ForecastIssue.values.find(_.code==value).toRight("Unknown forecast issue"))
