package services.system.auth

import cats.effect.IO
import io.circe.Json
import io.circe.syntax.*
import org.http4s.{Header, HttpRoutes, Request, Response, Status}
import org.http4s.circe.CirceEntityCodec.*
import org.http4s.dsl.io.*
import org.typelevel.ci.CIString
import java.time.Instant

final class AuthService(val config: AuthConfig, store: AuthStore, provider: IdentityProvider, clock: IO[Instant] = IO.realTimeInstant, enforceLimits: Boolean = true):
  private def raw(req: Request[IO]): IO[String] = IO.fromOption(AuthSecurity.cookie(req,AuthSecurity.sessionCookie))(AuthFailure())
  def authenticated(req: Request[IO], csrf: Boolean): IO[SessionIdentity] =
    for
      token <- raw(req)
      _ <- if csrf then AuthSecurity.checkCsrf(req,token,config.origin) else IO.unit
      now <- clock
      identity <- store.authenticate(AuthSecurity.sessionHash(token),now).flatMap(v => IO.fromOption(v)(AuthFailure()))
    yield identity

  private def param(req: Request[IO], name: String): IO[String] =
    val values = req.uri.query.multiParams.getOrElse(name,Seq.empty)
    IO.fromOption(values.headOption.filter(v => values.size==1 && v.nonEmpty && v.length<=4096))(AuthFailure(400))
  private def secured(response: Response[IO]): Response[IO] = response.putHeaders(
    Header.Raw(CIString("Cache-Control"),"no-store"), Header.Raw(CIString("Pragma"),"no-cache"),
    Header.Raw(CIString("Referrer-Policy"),"no-referrer"))
  private def setCookie(response: Response[IO], name: String, value: String, age: Long): Response[IO] =
    response.putHeaders(Header.Raw(CIString("Set-Cookie"),AuthSecurity.cookieValue(name,value,age)))
  private def redirect(url: String): Response[IO] = Response[IO](Status.SeeOther).putHeaders(Header.Raw(CIString("Location"),url))

  private def login: IO[Response[IO]] =
    for
      state <- AuthSecurity.secret
      browser <- AuthSecurity.secret
      nonce <- AuthSecurity.secret
      verifier <- AuthSecurity.secret
      now <- clock
      _ <- store.saveLogin(AuthSecurity.hash(state),AuthSecurity.hash(browser),LoginAttempt(AuthSecurity.hash(nonce),verifier),now)
    yield setCookie(redirect(provider.authorizationUrl(state,nonce,verifier)),AuthSecurity.loginCookie,browser,600)

  private def callback(req: Request[IO]): IO[Response[IO]] =
    for
      state <- param(req,"state")
      _ <- IO.raiseUnless(AuthSecurity.validSecret(state))(AuthFailure(400))
      browser <- IO.fromOption(AuthSecurity.cookie(req,AuthSecurity.loginCookie))(AuthFailure())
      now <- clock
      attempt <- store.consumeLogin(AuthSecurity.hash(state),AuthSecurity.hash(browser),now).flatMap(v => IO.fromOption(v)(AuthFailure()))
      code <- param(req,"code")
      identity <- provider.redeem(code,attempt,now)
      token <- AuthSecurity.secret
      issuedAt <- clock
      _ <- store.rotate(identity,AuthSecurity.cookie(req,AuthSecurity.sessionCookie).map(AuthSecurity.sessionHash),AuthSecurity.sessionHash(token),issuedAt)
      response = setCookie(redirect(config.origin + "/"),AuthSecurity.sessionCookie,token,config.absoluteSeconds)
    yield response.withHeaders(org.http4s.Headers(response.headers.headers :+
      Header.Raw(CIString("Set-Cookie"),AuthSecurity.cookieValue(AuthSecurity.loginCookie,"",0))))

  private def status(req: Request[IO]): IO[Response[IO]] =
    for
      user <- authenticated(req,false)
      token <- raw(req)
      response <- Ok(Json.obj("authenticated" -> true.asJson,"userId" -> user.userId.asJson,"csrfToken" -> AuthSecurity.csrf(token).asJson,
        "applicationAccess" -> "owner-isolated".asJson))
    yield response

  private def logout(req: Request[IO]): IO[Response[IO]] =
    for
      _ <- authenticated(req,true)
      token <- raw(req)
      _ <- store.revoke(AuthSecurity.sessionHash(token))
    yield setCookie(Response[IO](Status.NoContent),AuthSecurity.sessionCookie,"",0)

  private def safe(action: IO[Response[IO]]): IO[Response[IO]] =
    action.handleErrorWith {
      case e: AuthFailure => IO.pure(Response[IO](Status.fromInt(e.status).getOrElse(Status.Unauthorized)).withEntity(Json.obj("code" -> "AUTHENTICATION_FAILED".asJson)))
      // Never log callback URLs, codes, credentials, claims or provider response bodies.
      case _ => IO.pure(Response[IO](Status.ServiceUnavailable).withEntity(Json.obj("code" -> "AUTH_UNAVAILABLE".asJson)))
    }.map(secured)

  private def audit(event: String,req: Request[IO],action: IO[Response[IO]]): IO[Response[IO]] = safe(action).flatTap(r=>
    services.system.production.OperationalLog.event(if r.status.code<400 then event else "authentication_failed",AuthSecurity.header(req,"X-Request-ID"),Some(r.status.code)))

  private def revokeAll(req: Request[IO]): IO[Response[IO]] =
    for
      user <- authenticated(req,true)
      _ <- store.revokeAll(user.userId)
    yield setCookie(Response[IO](Status.NoContent),AuthSecurity.sessionCookie,"",0)

  val routes: HttpRoutes[IO] = HttpRoutes.of[IO] {
    case req @ GET -> Root / "auth" / "login" => audit("login_started",req,login)
    case req @ GET -> Root / "auth" / "callback" => audit("authentication_succeeded",req,callback(req))
    case req @ GET -> Root / "auth" / "session" => safe(status(req))
    case req @ POST -> Root / "auth" / "logout" => audit("session_revoked",req,logout(req))
    case req @ POST -> Root / "auth" / "revoke-all" => audit("all_sessions_revoked",req,revokeAll(req))
  }

  def authorizeApplication(req: Request[IO]): IO[services.system.ownership.UserContext] =
    authenticated(req,true).handleErrorWith {
      case e: AuthFailure if e.status == 403 => IO.raiseError(services.system.HttpError.Forbidden("CSRF validation failed"))
      case _: AuthFailure => IO.raiseError(services.system.HttpError.Unauthorized("Authentication required"))
      case _ => IO.raiseError(services.system.HttpError.ServiceUnavailable("Authentication unavailable"))
    }.flatMap(user => IO(java.util.UUID.fromString(user.userId)).map(id => services.system.ownership.UserContext(id,user.authenticatedAt))).flatTap { user =>
      if !enforceLimits then IO.unit else
        val expensive=Set("getstudyintelligenceapi","getsemesterjourneyapi","simulaterescueapi","preparerescueplanapi","applyrescueplanapi")(req.uri.path.renderString.split('/').last.toLowerCase)
        services.system.production.PersistentLimits.allow("account:"+user.id,120).flatMap(ok=>
          IO.raiseUnless(ok)(services.system.production.PersistentLimits.Rejected())) *>
          (if expensive then services.system.production.PersistentLimits.allow("expensive:"+user.id,20).flatMap(ok=>IO.raiseUnless(ok)(services.system.production.PersistentLimits.Rejected())) else IO.unit)
    }
