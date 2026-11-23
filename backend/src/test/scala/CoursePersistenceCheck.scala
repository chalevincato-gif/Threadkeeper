import cats.effect.{IO, IOApp, Resource}
import services.commitments.api.CreateCommitmentAPIMessage
import services.commitments.objects.Priority
import services.commitments.tables.commitment.CommitmentTable
import services.focus.api.{CreateWhatIfComparisonAPIMessage, ListWhatIfComparisonsAPIMessage}
import services.insights.api.{CreateFrictionAPIMessage, ListFrictionAPIMessage, ResolveFrictionAPIMessage}
import services.insights.objects.{FrictionCategory, FrictionImpact}
import services.system.DatabaseConfig
import java.sql.DriverManager

/** Covers the focus/insights Resource conversions without HTTP writes or schema setup. */
object CoursePersistenceCheck extends IOApp.Simple:
  private def check(condition: Boolean, label: String): IO[Unit] =
    IO.raiseUnless(condition)(new AssertionError(label)) *> IO.println(s"PASS: $label")

  def run: IO[Unit] =
    Resource.make(DatabaseConfig.default.flatMap { config => IO.blocking {
      val connection = DriverManager.getConnection(config.url, config.user, config.password)
      connection.setAutoCommit(false)
      connection
    } })(connection => IO.blocking(connection.rollback()).guarantee(IO.blocking(connection.close()))).use { connection =>
      for
        parent <- CreateCommitmentAPIMessage("ROLLBACK course resource check", "", "test", Priority.Low, None, "", "", None).plan(connection)
        obstacle <- CreateFrictionAPIMessage(Some(parent.id), FrictionCategory.People, "Test response", FrictionImpact.Medium).plan(connection)
        _ <- check(obstacle.commitmentId.contains(parent.id) && !obstacle.resolved, "friction insert and row mapping")
        filtered <- ListFrictionAPIMessage(Some(parent.id)).plan(connection)
        _ <- check(filtered.obstacles.map(_.id) == List(obstacle.id), "friction filtered list via immutable cursor traversal")
        all <- ListFrictionAPIMessage(None).plan(connection)
        _ <- check(all.obstacles.exists(_.id == obstacle.id), "friction all list via Resource")
        resolved <- ResolveFrictionAPIMessage(obstacle.id).plan(connection)
        _ <- check(resolved.resolved, "friction update with returning row")
        comparison <- CreateWhatIfComparisonAPIMessage(Some(parent.id), "Email", "Visit", 1, 3, 3, 4).plan(connection)
        _ <- check(comparison.scoreA == 5 && comparison.scoreB == 5, "comparison insert preserves scoring")
        comparisons <- ListWhatIfComparisonsAPIMessage().plan(connection)
        _ <- check(comparisons.comparisons.exists(_.comparison.id == comparison.comparison.id), "comparison all list via immutable cursor traversal")
        _ <- IO.blocking(connection.rollback())
        absent <- CommitmentTable.findById(connection, parent.id)
        _ <- check(absent.isEmpty, "course fixtures all rolled back")
      yield ()
    }
