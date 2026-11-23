import cats.effect.{IO, IOApp, Resource}
import services.commitments.objects.*
import services.commitments.tables.commitment.CommitmentTable
import services.commitments.api.CreateCommitmentAPIMessage
import services.system.DatabaseConfig
import java.sql.DriverManager

/** Real database round trips; fixtures always roll back. */
object EstimateDatabaseCheck extends IOApp.Simple:
  private def check(value: Boolean): IO[Unit] = IO.raiseUnless(value)(new AssertionError("Estimate round trip failed"))
  def run: IO[Unit] = DatabaseConfig.default.flatMap { config =>
    IO.raiseUnless(config.port.toString == "15432" && config.user == "threadkeeper_test")(
      new IllegalArgumentException("Isolated database required")) *>
    Resource.make(IO.blocking {
      val c = DriverManager.getConnection(config.url, config.user, config.password)
      c.setAutoCommit(false)
      c
    })(c => IO.blocking(c.rollback()).guarantee(IO.blocking(c.close()))).use { c =>
      val data = CommitmentSaveData("ROLLBACK ONLY estimate check", "", "test", Priority.Low, None, "", "", None)
      for
        record <- CommitmentTable.insert(c, data)
        _ <- check(record.estimatedMinutes.isEmpty)
        estimated <- CreateCommitmentAPIMessage("ROLLBACK ONLY estimated API", "", "test", Priority.Low, None, "", "", None, Some(25)).plan(c)
        _ <- check(estimated.estimatedMinutes.contains(25))
        rejected <- CreateCommitmentAPIMessage("invalid estimate", "", "test", Priority.Low, None, "", "", None, Some(0)).plan(c).attempt
        _ <- check(rejected.isLeft)
        updated <- CommitmentTable.update(c, record.id, data.copy(estimatedMinutes = Some(10080)))
        loaded <- CommitmentTable.findById(c, record.id)
        _ <- check(updated.flatMap(_.estimatedMinutes).contains(10080) && loaded.flatMap(_.estimatedMinutes).contains(10080))
        cleared <- CommitmentTable.update(c, record.id, data)
        _ <- check(cleared.exists(_.estimatedMinutes.isEmpty))
        _ <- IO.println("PASS: estimate NULL/create/update/read/clear round trips; rollback cleanup")
      yield ()
    }
  }

