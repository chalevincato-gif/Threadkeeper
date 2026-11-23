package services.insights.routes

import io.circe.generic.auto.*
import services.insights.api.*
import services.insights.objects.FrictionObstacleRecord
import services.insights.objects.TimeCodecs.given
import services.insights.objects.apiTypes.*
import services.system.api.RegisteredAPIMessage
import services.system.api.RegisteredAPIMessage.{api, noRequest}

object InsightsRoutes:

  val apiMessages: List[RegisteredAPIMessage] = List(
    api[GetStudyIntelligenceAPIMessage, StudyIntelligenceResponse],
    api[GetFocusReviewAPIMessage, FocusReviewResponse],
    api[CreateFrictionAPIMessage, FrictionObstacleRecord],
    api[ListFrictionAPIMessage, FrictionObstacleListResponse],
    api[ResolveFrictionAPIMessage, FrictionObstacleRecord],
    api[GetWeeklyReviewAPIMessage, WeeklyReviewResponse]
  )
