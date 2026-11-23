import cats.effect.{IO, IOApp}
import services.system.DatabaseSession
import services.commitments.tables.commitment.CommitmentTableInitializer
import services.commitments.tables.dependency.DependencyTableInitializer
import services.commitments.tables.waitingitem.WaitingItemTableInitializer
import services.focus.tables.whatifcomparison.WhatIfComparisonTableInitializer
import services.insights.tables.frictionobstacle.FrictionObstacleTableInitializer

/** Only prepares the disposable local cluster used for legacy regression checks. */
object IsolatedScheduleRegressionSetup extends IOApp.Simple:
  def run: IO[Unit] =
    IO.raiseUnless(sys.env.get("DB_PORT").contains("55432") && sys.env.get("DB_USER").contains("threadkeeper_test") && sys.env.get("THREADKEEPER_ISOLATED_TESTS").contains("1"))(new IllegalStateException("Refusing initialization outside isolated test cluster")) *>
      DatabaseSession.initialize.use(_ => DatabaseSession.withTransactionConnection(c =>
        CommitmentTableInitializer.initialize(c) *> DependencyTableInitializer.initialize(c) *>
          WaitingItemTableInitializer.initialize(c) *> WhatIfComparisonTableInitializer.initialize(c) *>
          FrictionObstacleTableInitializer.initialize(c)))
