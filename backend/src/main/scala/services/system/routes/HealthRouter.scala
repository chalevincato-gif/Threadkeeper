package services.system.routes

import cats.effect.IO
import io.circe.syntax.*
import org.http4s.HttpRoutes
import org.http4s.circe.CirceEntityCodec.*
import org.http4s.dsl.io.*
import services.system.objects.HealthResponse
import scala.concurrent.duration.*

object HealthRouter:

  val routes: HttpRoutes[IO] = HttpRoutes.of[IO] {
    case GET -> Root / "health" =>
      Ok(HealthResponse(status = "ok", service = "threadkeeper").asJson)
    case GET -> Root / "ready" =>
      services.system.DatabaseSession.withTransactionConnection(services.system.production.HardeningSchema.verify).timeout(2.seconds)
        .flatMap(_=>Ok(io.circe.Json.obj("status"->"ready".asJson)))
        .handleErrorWith(_=>ServiceUnavailable(io.circe.Json.obj("status"->"unavailable".asJson)))
  }
