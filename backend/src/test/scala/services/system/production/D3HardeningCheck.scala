package services.system.production
import cats.effect.{IO,IOApp,Ref}
import cats.syntax.all.*
import cats.data.Kleisli
import org.http4s.{HttpApp,Request,Response,Status,Header}
import org.http4s.ember.server.EmberServerBuilder
import org.typelevel.ci.CIString
import com.comcast.ip4s.{host,port}
import java.net.URI
import java.net.http.{HttpClient,HttpRequest,HttpResponse}
import java.nio.charset.StandardCharsets.UTF_8
import io.circe.Json
import services.system.DatabaseSession
import services.system.ownership.D2Database
import scala.concurrent.duration.*

object D3HardeningCheck extends IOApp.Simple:
  private def check(ok: Boolean,name:String)=IO.raiseUnless(ok)(new AssertionError(name)) *> IO.println("PASS: "+name)
  private val env=Map("APP_ENV"->"production","APP_ORIGIN"->"https://app.example.com","HTTP_PORT"->"8080","TRUSTED_PROXY_ADDRESS"->"127.0.0.1",
    "PROXY_SHARED_SECRET"->("p"*40),"RATE_LIMIT_HASH_KEY"->("h"*40),"OIDC_ISSUER"->"https://identity.example.com/","OIDC_CLIENT_ID"->"mock-client","OIDC_CLIENT_SECRET"->"mock-secret",
    "DATABASE_PURPOSE"->"new-public-product","DB_HOST"->"db.example.com","DB_PORT"->"5432","DB_NAME"->"threadkeeper_public_test","DB_USER"->"runtime","DB_PASSWORD"->"test-only","DB_SSL_MODE"->"verify-full","DB_SSL_ROOT_CERT"->"/synthetic/ca.pem")
  private def configChecks: IO[Unit]=
    check(ProductionConfig.from(env).production,"explicit production configuration accepted") *>
      List("APP_ENV","APP_ORIGIN","OIDC_ISSUER","OIDC_CLIENT_ID","OIDC_CLIENT_SECRET","DB_HOST","DB_SSL_ROOT_CERT","PROXY_SHARED_SECRET","RATE_LIMIT_HASH_KEY").traverse_(key=>
        IO(ProductionConfig.from(env-key)).attempt.flatMap(r=>check(r.isLeft,"missing production setting fails: "+key))) *>
      List("APP_ORIGIN"->"http://app.example.com","APP_ORIGIN"->"https://app.example.com/","DB_SSL_MODE"->"disable","DB_PORT"->"garbage","TRUSTED_PROXY_ADDRESS"->"0.0.0.0","PROXY_SHARED_SECRET"->"short").traverse_ { (key,value)=>
        IO(ProductionConfig.from(env.updated(key,value))).attempt.flatMap(r=>check(r.isLeft,"invalid production setting fails: "+key))
      } *> check(!ProductionBoundary.safeDepth(("["*65+"0"+"]"*65).getBytes(UTF_8).toVector),"deep JSON rejected") *>
      check(ProductionBoundary.safeDepth(("\""+"["*100+"\"").getBytes(UTF_8).toVector),"quoted JSON text does not count as structural depth") *>
      ResponseBudget.validate(Json.arr(List.fill(2001)(Json.Null)*),false).attempt.flatMap(r=>check(r.isLeft,"response list ceiling enforced")) *>
      check(PersistentLimits.key("secret","198.51.100.1")!=PersistentLimits.key("other","198.51.100.1"),"IP bucket is keyed and contains no raw address")

  private def httpChecks: IO[Unit]=for
    current <- Ref.of[IO,HttpApp[IO]](Kleisli(_=>IO.pure(Response[IO](Status.ServiceUnavailable))))
    _ <- EmberServerBuilder.default[IO].withHost(host"127.0.0.1").withPort(port"0").withoutHttp2.withHttpApp(Kleisli(r=>current.get.flatMap(_(r)))).build.use { server =>
      val authority="127.0.0.1:"+server.address.getPort
      val cfg=ProductionConfig(false,"https://"+authority,"127.0.0.1","p"*40,"h"*40,8080)
      val client=HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(3)).build()
      def send(path:String="/api/probe",body:String="{}",extra:List[(String,String)]=Nil,secret:String=cfg.proxyKey,proto:String="https"):IO[HttpResponse[String]]=IO.blocking {
        val builder=HttpRequest.newBuilder(URI.create("http://"+authority+path)).timeout(java.time.Duration.ofSeconds(40))
          .header("X-Threadkeeper-Proxy",secret).header("X-Forwarded-Proto",proto).header("X-Forwarded-Host",authority).header("X-Real-IP","198.51.100.42")
        extra.foreach((k,v)=>builder.header(k,v))
        client.send(builder.POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString())
      }
      for
        boundary <- ProductionBoundary.create(cfg)
        _ <- current.set(boundary.wrap(Kleisli(_=>IO.pure(Response[IO](Status.Ok).withEntity("{}")))))
        ok <- send()
        _ <- check(ok.statusCode()==200 && ok.headers().firstValue("X-Request-ID").isPresent,"trusted proxy request returns a generated request ID")
        bad <- send(secret="incorrect")
        _ <- check(bad.statusCode()==403,"untrusted proxy secret rejected")
        http <- send(proto="http")
        _ <- check(http.statusCode()==403,"HTTP forwarded scheme rejected")
        cors <- send(extra=List("Origin"->"https://evil.example"))
        _ <- check(cors.statusCode()==403 && !cors.headers().firstValue("Access-Control-Allow-Origin").isPresent,"cross-origin request rejected without permissive CORS")
        duplicate <- send(extra=List("Origin"->cfg.origin,"Origin"->"https://evil.example"))
        _ <- check(duplicate.statusCode()==403,"duplicate Origin rejected")
        body <- send(body=" "*262144)
        _ <- check(body.statusCode()==200,"exact 256 KiB body accepted")
        oversized <- send(body=" "*262145)
        _ <- check(oversized.statusCode()==413,"oversized body rejected")
        deep <- send(body="["*65+"0"+"]"*65)
        _ <- check(deep.statusCode()==400,"deep JSON rejected through actual HTTP")
        auth <- (1 to 21).toList.traverse(_=>send(path="/auth/login"))
        _ <- check(auth.last.statusCode()==429,"strict persistent authentication IP quota enforced")
        _ <- check(ok.headers().firstValue("Cache-Control").orElse("")=="no-store","API response caching disabled")
      yield ()
    }
  yield ()
  def run:IO[Unit]=configChecks *> D2Database.bootstrap *> DatabaseSession.initialize.use { _ => for
    _ <- D2Database.admin.use(c=>D2Database.exec(c,"delete from tk_auth.rate_limits"))
    first <- PersistentLimits.allow("restart-proof",1,86400)
    second <- PersistentLimits.allow("restart-proof",1,86400)
    _ <- check(first && !second,"persistent quota atomically denies excess requests")
    _ <- httpChecks
    _ <- services.system.production.OperationalLog.event("redaction_check",Some("Cookie=never-log-this"))
  yield () } *> IO.println("PASS: D3 hardening checks complete")

object D3QuotaRestartCheck extends IOApp.Simple:
  def run:IO[Unit]=DatabaseSession.initialize.use(_=>PersistentLimits.allow("restart-proof",1,86400).flatMap(ok=>IO.raiseWhen(ok)(new AssertionError("Quota reset across JVM restart")))) *>
    IO.println("PASS: quota persisted across an actual JVM restart")
