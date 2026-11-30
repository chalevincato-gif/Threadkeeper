package services.system.production
import cats.effect.IO
import cats.effect.std.Semaphore
import cats.syntax.all.*
import cats.data.Kleisli
import io.circe.Json
import io.circe.syntax.*
import org.http4s.{HttpApp,Request,Response,Status,Header}
import org.http4s.circe.CirceEntityCodec.*
import org.typelevel.ci.CIString
import services.system.auth.AuthSecurity
import scala.concurrent.duration.*
import java.net.URI
import java.util.UUID

final class ProductionBoundary(config: ProductionConfig,slots: Semaphore[IO],metrics: Metrics):
  private val authority=URI.create(config.origin).getRawAuthority
  def trusted(req: Request[IO],peer: String): Boolean =
    peer==config.proxyAddress && AuthSecurity.header(req,"X-Threadkeeper-Proxy").exists(AuthSecurity.equal(_,config.proxyKey)) &&
      AuthSecurity.header(req,"X-Forwarded-Proto").contains("https") && AuthSecurity.header(req,"Host").contains(authority) &&
      AuthSecurity.header(req,"X-Forwarded-Host").contains(authority) &&
      AuthSecurity.header(req,"X-Real-IP").exists(v=>v.nonEmpty && v.length<=45 && v.matches("[0-9a-fA-F:.]+"))
  private def error(status: Status,code: String): Response[IO]=Response[IO](status).putHeaders(Header.Raw(CIString("Connection"),"close")).withEntity(Json.obj("code"->code.asJson,"message"->"Request could not be completed".asJson))
  private def run(req: Request[IO],app: HttpApp[IO]): IO[Response[IO]] =
    val path=req.uri.path.renderString
    val internal=Set("/health","/ready","/metrics")(path)
    val peer=req.remoteAddr.map(_.toString).getOrElse("")
    if internal then
      if peer!=config.proxyAddress then IO.pure(error(Status.Forbidden,"FORBIDDEN"))
      else if path=="/metrics" then metrics.render.map(s=>Response[IO](Status.Ok).withEntity(s))
      else app(req)
    else if !trusted(req,peer) then IO.pure(error(Status.Forbidden,"TRUSTED_HTTPS_PROXY_REQUIRED"))
    else if !originAllowed(req) || req.method.name=="OPTIONS" || AuthSecurity.header(req,"Sec-Fetch-Site").contains("cross-site") && (path.startsWith("/api/") || path.startsWith("/demo-api/")) then
      IO.pure(error(Status.Forbidden,"ORIGIN_REJECTED"))
    else if req.contentLength.exists(_>262144) || AuthSecurity.header(req,"Content-Encoding").exists(_!="identity") then IO.pure(error(Status.PayloadTooLarge,"BODY_TOO_LARGE"))
    else
      val ip=AuthSecurity.header(req,"X-Real-IP").get
      val auth=path=="/auth/login" || path=="/auth/callback"
      for
        allowed <- PersistentLimits.allow(PersistentLimits.key(config.ipHashKey,(if auth then "auth:" else "ip:")+ip),if auth then 20 else 300)
        response <- if !allowed then OperationalLog.event("rate_limit_ip").as(error(Status.TooManyRequests,"RATE_LIMITED").putHeaders(Header.Raw(CIString("Retry-After"),"60")))
          else req.body.take(262145).compile.toVector.timeout(5.seconds).flatMap { bytes =>
            if bytes.size>262144 then IO.pure(error(Status.PayloadTooLarge,"BODY_TOO_LARGE"))
            else if !ProductionBoundary.safeDepth(bytes) then IO.pure(error(Status.BadRequest,"JSON_DEPTH_EXCEEDED"))
            else app(req.withBodyStream(fs2.Stream.emits(bytes).covary[IO])).timeoutTo(30.seconds,IO.pure(error(Status.GatewayTimeout,"REQUEST_TIMEOUT")))
          }
      yield response
  def originAllowed(req: Request[IO]): Boolean =
    val values=req.headers.headers.filter(_.name==CIString("Origin"))
    values.size<=1 && values.forall(_.value==config.origin)
  def wrap(app: HttpApp[IO]): HttpApp[IO]=Kleisli { original =>
    val id=UUID.randomUUID().toString
    val req=original.putHeaders(Header.Raw(CIString("X-Request-ID"),id))
    slots.tryAcquire.flatMap {
      case false => IO.pure(error(Status.ServiceUnavailable,"BUSY"))
      case true => run(req,app).handleErrorWith {
        case _: java.util.concurrent.TimeoutException => IO.pure(error(Status.RequestTimeout,"REQUEST_TIMEOUT"))
        case _ => OperationalLog.event("request_failed",Some(id)).as(error(Status.ServiceUnavailable,"UNAVAILABLE"))
      }.guarantee(slots.release)
    }.flatTap(r=>metrics.record(r.status.code) *> OperationalLog.event("request_complete",Some(id),Some(r.status.code))).map(_.putHeaders(
      Header.Raw(CIString("X-Request-ID"),id),Header.Raw(CIString("Cache-Control"),"no-store"),
      Header.Raw(CIString("X-Content-Type-Options"),"nosniff"),Header.Raw(CIString("Referrer-Policy"),"no-referrer")))
  }
object ProductionBoundary:
  def safeDepth(bytes: Vector[Byte]): Boolean =
    val result=bytes.foldLeft((0,false,false,true)) { case ((depth,quoted,escaped,safe),b) =>
      if quoted then (depth,if escaped then true else b!=34,if escaped then false else b==92,safe)
      else if b==34 then (depth,true,false,safe)
      else
        val next=depth+(if b==123 || b==91 then 1 else if b==125 || b==93 then -1 else 0)
        (next,false,false,safe && next<=64)
    }
    result._4
  def create(config: ProductionConfig): IO[ProductionBoundary]=(Semaphore[IO](32),Metrics.create).mapN(new ProductionBoundary(config,_,_))

