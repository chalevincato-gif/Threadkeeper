package services.system.tables.migration
import cats.effect.{IO, Resource}
import services.rewards.tables.rewardclaim.RewardClaimTableInitializer
import java.sql.Connection
object RewardClaimsMigrationTable:
  private val appliedSql = "select version from schema_migrations where version = 8"
  def applied(connection: Connection): IO[Boolean] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(appliedSql))).use(statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(rows => IO.blocking(rows.next())))
  private val recordSql = "insert into schema_migrations(version) values (8)"
  private def record(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(recordSql))).use(statement =>
      IO.blocking(statement.executeUpdate()).void)
  def upgrade(connection: Connection): IO[Unit] =
    applied(connection).flatMap(exists => if exists then IO.unit
      else RewardClaimTableInitializer.initialize(connection) *> record(connection))
