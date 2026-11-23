package services.academics
import cats.effect.{IO,Resource}
import services.system.{DatabaseConfig,DatabaseSession}
import java.sql.Connection
private[academics] object AcademicTestSupport:
  private final class Rollback extends RuntimeException
  def check(ok: Boolean,label: String): IO[Unit] = IO.raiseUnless(ok)(new AssertionError(label)) *> IO.println("PASS: "+label)
  def isolated(action: IO[Unit]): IO[Unit] =
    DatabaseConfig.default.flatMap(c=>IO.raiseUnless(c.host=="127.0.0.1" && c.port==15432 && c.databaseName=="postgres" && c.user=="threadkeeper_test" &&
      sys.env.get("DB_PORT").contains("15432") && sys.env.get("THREADKEEPER_ISOLATED_TESTS").contains("1"))(new IllegalArgumentException("Isolated database required")) *>
      DatabaseSession.initialize.use(_=>action))
  def rollback(action: Connection=>IO[Unit]): IO[Unit] =
    DatabaseSession.withTransactionConnection(c=>action(c) *> IO.raiseError[Unit](new Rollback)).attempt.flatMap {
      case Left(_: Rollback)=>IO.unit
      case Left(e)=>IO.raiseError(e)
      case Right(_)=>IO.raiseError(new AssertionError("Expected rollback"))
    }
  def reject(c: Connection,action: IO[?],label: String): IO[Unit] =
    for
      save <- IO.blocking(c.setSavepoint())
      result <- action.attempt
      _ <- IO.blocking(c.rollback(save))
      _ <- check(result.isLeft,label)
    yield ()
  def sql(c: Connection,query: String): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(c.createStatement())).use(s=>IO.blocking(s.execute(query)).void)
