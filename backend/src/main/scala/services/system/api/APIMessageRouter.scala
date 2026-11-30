package services.system.api

import cats.effect.IO
import io.circe.syntax.*
import org.http4s.{HttpRoutes, InvalidMessageBodyFailure, Response, Status}
import org.http4s.circe.CirceEntityCodec.*
import org.http4s.dsl.io.*
import org.typelevel.log4cats.slf4j.Slf4jLogger
import services.system.{DatabaseSession, HttpError}
import services.system.objects.ErrorResponse
import services.system.auth.AuthService
import services.system.ownership.{UserContext,OwnedExport,SampleWorkspace}
import org.http4s.Header
import org.typelevel.ci.CIString

object APIMessageRouter:

  private val logger = Slf4jLogger.getLogger[IO]

  def routes(apiMessages: List[RegisteredAPIMessage], auth: Option[AuthService] = None): HttpRoutes[IO] =
    val apiMessagesByName = apiMessages.map(apiMessage => normalize(apiMessage.apiName) -> apiMessage).toMap

    HttpRoutes.of[IO] {
      case req @ POST -> Root / namespace / apiName if namespace == "api" || namespace == "demo-api" =>
        handleErrors(apiName) {
          val sample = namespace == "demo-api"
          val openSample = sample && normalize(apiName) == "opensampleworkspaceapi"
          for
            user <- auth.fold[IO[UserContext]](IO.raiseError(HttpError.Unauthorized("Authentication required")))(_.authorizeApplication(req))
            response <- if openSample then
              // READ COMMITTED lets a concurrent opener observe the winning insert.
              DatabaseSession.withTransactionConnection(SampleWorkspace.open(_,user,apiMessagesByName)).as(io.circe.Json.obj("ok" -> io.circe.Json.True))
            else
              for
                apiMessage <- IO.fromOption(apiMessagesByName.get(normalize(apiName)))(HttpError.NotFound(s"Unsupported API: $apiName"))
                payload <- req.as[io.circe.Json]
                isExport = normalize(apiName)=="exportpersonaldataapi"
                _ <- if isExport then OwnedExport.authorize(user) else IO.unit
                authorized = user.copy(exportAllowed=isExport)
                result <- DatabaseSession.withUserConnection(authorized,readOnly=isExport,serializable=normalize(apiName)=="applyrescueplanapi") { connection =>
                  val scope = if sample then SampleWorkspace.enter(connection, authorized) else IO.pure(authorized)
                  scope.flatMap(apiMessage.execute(payload, connection, _)).flatMap(json =>
                    services.system.production.ResponseBudget.validate(json,isExport).as(json))
                }
              yield result
            httpResponse <- Ok(response)
          yield httpResponse.putHeaders(Header.Raw(CIString("Cache-Control"),"no-store"))
        }
    }

  private def normalize(apiName: String): String =
    apiName.trim.toLowerCase

  private def handleErrors(apiName: String)(action: IO[Response[IO]]): IO[Response[IO]] =
    action.handleErrorWith {
      case _: services.system.production.PersistentLimits.Rejected => services.system.production.OperationalLog.event("rate_limit_account") *>
        IO.pure(Response[IO](Status.TooManyRequests).withEntity(ErrorResponse("Please retry later","RATE_LIMITED").asJson).putHeaders(Header.Raw(CIString("Retry-After"),"60")))
      case _: OwnedExport.RateLimited => IO.pure(Response[IO](Status.TooManyRequests).withEntity(ErrorResponse("Please retry later","RATE_LIMITED").asJson).putHeaders(Header.Raw(CIString("Retry-After"),"60")))
      case error: InvalidMessageBodyFailure =>
        BadRequest(ErrorResponse("Invalid request body", "VALIDATION_ERROR").asJson)
      case error: HttpError.BadRequest =>
        BadRequest(ErrorResponse(error.getMessage, "VALIDATION_ERROR").asJson)
      case error: HttpError.Unauthorized =>
        IO.pure(Response[IO](Status.Unauthorized).withEntity(ErrorResponse(error.getMessage,"UNAUTHORIZED").asJson))
      case error: HttpError.ServiceUnavailable =>
        ServiceUnavailable(ErrorResponse(error.getMessage,"AUTH_UNAVAILABLE").asJson)
      case error: HttpError.Forbidden =>
        Forbidden(ErrorResponse(error.getMessage,if error.getMessage=="Sign in again before exporting" then "REAUTHENTICATION_REQUIRED" else "FORBIDDEN").asJson)
      case error: HttpError.Conflict =>
        Conflict(ErrorResponse(error.getMessage,"CONFLICT").asJson)
      case error: HttpError.NotFound =>
        NotFound(ErrorResponse("Resource not found","NOT_FOUND").asJson)
      case error: java.sql.SQLException if Set("23503","23505","42501").contains(error.getSQLState) =>
        NotFound(ErrorResponse("Resource not found","NOT_FOUND").asJson)
      case error: java.sql.SQLException if Set("23505","40001","40P01").contains(error.getSQLState) =>
        Conflict(ErrorResponse("State changed; refresh before retrying", "CONFLICT").asJson)
      case error: java.sql.SQLException if Set("23514","22001","22007","22P02").contains(error.getSQLState) =>
        BadRequest(ErrorResponse("Invalid field value", "VALIDATION_ERROR").asJson)
      case error: java.sql.SQLException =>
        services.system.production.OperationalLog.event("database_request_failed") *>
          InternalServerError(ErrorResponse("Database request failed", "DATABASE_ERROR").asJson)
      case error =>
        services.system.production.OperationalLog.event("application_request_failed") *>
          InternalServerError(ErrorResponse("Internal server error").asJson)
    }.map(_.putHeaders(Header.Raw(CIString("Cache-Control"),"no-store")))
