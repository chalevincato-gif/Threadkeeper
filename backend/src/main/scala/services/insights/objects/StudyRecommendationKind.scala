package services.insights.objects
import io.circe.{Decoder,Encoder}
enum StudyRecommendationKind(val code: String):
  case CategoryAdjustment extends StudyRecommendationKind("category_adjustment")
  case SessionConsistency extends StudyRecommendationKind("session_consistency")
  case RecordedPeriod extends StudyRecommendationKind("recorded_period")
  case WeeklyOverload extends StudyRecommendationKind("weekly_overload")
  case UnrecordedFreeTime extends StudyRecommendationKind("unrecorded_free_time")
  case RepeatedPostponement extends StudyRecommendationKind("repeated_postponement")
  case StartEarlier extends StudyRecommendationKind("start_earlier")
  case BlockedWork extends StudyRecommendationKind("blocked_work")
  case HabitChange extends StudyRecommendationKind("habit_change")
object StudyRecommendationKind:
  def toString(value: StudyRecommendationKind): String = value.code
  def fromString(value: String): Either[String,StudyRecommendationKind] = values.find(_.code==value).toRight("Invalid StudyRecommendationKind")
  given Encoder[StudyRecommendationKind] = Encoder.encodeString.contramap(toString)
  given Decoder[StudyRecommendationKind] = Decoder.decodeString.emap(fromString)
