package services.planning.routes
import io.circe.generic.auto.*
import services.planning.api.GetRecommendationAPIMessage
import services.planning.objects.apiTypes.PlanningResponse
import services.system.api.RegisteredAPIMessage
object PlanningRoutes:
  val apiMessages: List[RegisteredAPIMessage] = List(RegisteredAPIMessage.api[GetRecommendationAPIMessage,PlanningResponse])
