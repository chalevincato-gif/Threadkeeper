import cats.effect.{IO, IOApp}
import services.system.DatabaseSession

/** Read-only pool lifecycle test; no table initialization or business writes. */
object CoursePoolCheck extends IOApp.Simple:
  private def check(condition: Boolean, label: String): IO[Unit] =
    IO.raiseUnless(condition)(new AssertionError(label)) *> IO.println(s"PASS: $label")

  def run: IO[Unit] =
    val deferred = DatabaseSession.withTransactionConnection(connection => IO.blocking(connection.isValid(2)))
    for
      before <- deferred.attempt
      _ <- check(before.left.exists(_.isInstanceOf[IllegalStateException]), "pool access before registration fails through IO")
      _ <- DatabaseSession.initialize.use(_ => deferred.flatMap(valid => check(valid, "preconstructed IO reads the current registered pool")))
      after <- deferred.attempt
      _ <- check(after.left.exists(_.isInstanceOf[IllegalStateException]), "pool release clears registration")
    yield ()
