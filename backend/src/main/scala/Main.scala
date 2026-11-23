import cats.effect.{IO, IOApp}
import com.comcast.ip4s.{Port, host, port}
import org.http4s.ember.server.EmberServerBuilder
import org.http4s.server.Server
import org.typelevel.log4cats.slf4j.Slf4jLogger
import services.system.routes.ApiRouter
import services.system.auth.{AuthConfig, AuthSchema, AuthService, OidcProvider, PostgresAuthStore}
import services.system.DatabaseSession
import services.system.production.*
import scala.concurrent.duration.*

object Main extends IOApp.Simple:

  private val logger = Slf4jLogger.getLogger[IO]
  private val httpPort: IO[Port] = IO {
    sys.env
      .get("HTTP_PORT")
      .orElse(sys.env.get("PORT"))
      .flatMap(_.toIntOption)
      .flatMap(Port.fromInt)
      .getOrElse(port"8080")
  }

  private def serverResource(configured: ProductionConfig): cats.effect.Resource[IO, Server] =
    for
      config <- cats.effect.Resource.eval(AuthConfig.load)
      _ <- DatabaseSession.initialize
      _ <- cats.effect.Resource.eval(
        DatabaseSession.withTransactionConnection(AuthSchema.verify)
      )
      _ <- cats.effect.Resource.eval(DatabaseSession.withTransactionConnection(services.system.ownership.OwnershipSchema.verifyRuntime))
      _ <- cats.effect.Resource.eval(DatabaseSession.withTransactionConnection(HardeningSchema.verify))
      boundary <- cats.effect.Resource.eval(ProductionBoundary.create(configured))
      server <- EmberServerBuilder
        .default[IO]
        .withHost(host"127.0.0.1")
        .withPort(Port.fromInt(configured.port).get)
        .withIdleTimeout(60.seconds)
        .withRequestHeaderReceiveTimeout(10.seconds)
        .withMaxHeaderSize(16384)
        .withoutHttp2
        .withMaxConnections(128)
        .withShutdownTimeout(20.seconds)
        .withHttpApp(boundary.wrap(ApiRouter.authenticatedHttpApp(new AuthService(config, new PostgresAuthStore(config), new OidcProvider(config), enforceLimits=true))))
        .build
    yield server

  override def run: IO[Unit] =
    (for
      configured <- ProductionConfig.load
      _ <- OperationalLog.event("startup")
      _ <- serverResource(configured).use(_=>OperationalLog.event("ready") *> IO.never).guarantee(OperationalLog.event("shutdown"))
    yield ()).handleErrorWith(_=>OperationalLog.event("startup_validation_failed") *> IO.raiseError(new IllegalStateException("Startup failed: check private configuration, database and schema")))
