package services.academics.objects.apiTypes
import io.circe.{Decoder,Encoder}
import io.circe.generic.semiauto.*
import services.academics.objects.{RecoveryStrategy,AcademicForecast}
final case class RescuePlan(strategy: RecoveryStrategy, forecast: AcademicForecast)
object RescuePlan:
  given Encoder[RescuePlan] = deriveEncoder
  given Decoder[RescuePlan] = deriveDecoder
