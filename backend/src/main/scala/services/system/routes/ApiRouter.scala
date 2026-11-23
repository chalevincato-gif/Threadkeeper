package services.system.routes

import cats.effect.IO
import cats.syntax.semigroupk.*
import org.http4s.{HttpApp, HttpRoutes}
import org.http4s.implicits.*
import services.commitments.routes.CommitmentsRoutes
import services.schedule.routes.ScheduleRoutes
import services.focus.routes.FocusRoutes
import services.insights.routes.InsightsRoutes
import services.rewards.routes.RewardsRoutes
import services.system.api.APIMessageRouter
import services.system.auth.AuthService

object ApiRouter:

  val registered: List[services.system.api.RegisteredAPIMessage] =
    services.academics.routes.AcademicsRoutes.apiMessages ++ SystemRoutes.apiMessages ++ services.planning.routes.PlanningRoutes.apiMessages ++ ScheduleRoutes.apiMessages ++ CommitmentsRoutes.apiMessages ++ FocusRoutes.apiMessages ++ InsightsRoutes.apiMessages ++ RewardsRoutes.apiMessages

  private def allRoutes(auth: Option[AuthService]): HttpRoutes[IO] =
    HealthRouter.routes <+> APIMessageRouter.routes(
      registered
    , auth)

  val httpApp: HttpApp[IO] = allRoutes(None).orNotFound
  def authenticatedHttpApp(auth: AuthService): HttpApp[IO] = (auth.routes <+> allRoutes(Some(auth))).orNotFound
