package services.insights
import cats.effect.{IO,Resource}
import services.system.{DatabaseConfig,DatabaseSession}
import java.sql.Connection
private[insights] object StudyTestSupport:
  private final class Rollback extends RuntimeException
  def check(value: Boolean,label: String): IO[Unit] = IO.raiseUnless(value)(new AssertionError(label)) *> IO.println("PASS: "+label)
  def isolated(action: IO[Unit]): IO[Unit] =
    DatabaseConfig.default.flatMap(c=>IO.raiseUnless(c.host=="127.0.0.1" && c.port==15432 && c.user=="threadkeeper_test" && c.databaseName=="postgres" && sys.env.get("THREADKEEPER_ISOLATED_TESTS").contains("1"))(new IllegalArgumentException("Isolated database required"))) *> DatabaseSession.initialize.use(_=>action)
  def rollback(action: Connection=>IO[Unit]): IO[Unit] =
    DatabaseSession.withTransactionConnection(c=>action(c) *> IO.raiseError[Unit](new Rollback)).attempt.flatMap {
      case Left(_: Rollback)=>IO.unit
      case Left(error)=>IO.raiseError(error)
      case Right(_)=>IO.raiseError(new AssertionError("Expected rollback"))
    }
  def scalar(c: Connection,sql: String): IO[String] =
    Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s=>Resource.fromAutoCloseable(IO.blocking(s.executeQuery(sql))).use(r=>IO.blocking {r.next();r.getString(1)}))
