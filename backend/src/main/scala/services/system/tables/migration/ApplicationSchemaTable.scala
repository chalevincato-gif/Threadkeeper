package services.system.tables.migration

import cats.effect.{IO, Resource}
import java.sql.Connection

/** Read-only startup check. Schema upgrades are always an explicit deployment action. */
object ApplicationSchemaTable:
  private val requiredTables = List(
    "schema_migrations", "commitments", "dependencies", "waiting_items", "friction_obstacles",
    "whatif_comparisons", "schedule_events", "schedule_event_exceptions", "focus_sessions",
    "focus_session_segments", "commitment_completion_events", "reward_milestones", "reward_choices",
    "reward_claims", "academic_semesters", "academic_courses", "academic_milestones", "commitment_study_events")
  private val message = "Threadkeeper requires application schema 10. Back up the configured database, then explicitly run services.system.ApplyApplicationMigrations with APPLICATION_SCHEMA_ACTION=upgrade before startup. Startup does not modify the schema."
  private val tablesSql = "select count(*) from information_schema.tables where table_schema=current_schema() and table_name = any (?)"
  def verify(connection: Connection): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(tablesSql))).use { statement =>
      Resource.make(IO.blocking(connection.createArrayOf("text", requiredTables.toArray[AnyRef])))(a => IO.blocking(a.free())).use { names =>
        IO.blocking(statement.setArray(1, names)) *>
          Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(r => IO.blocking { r.next(); r.getInt(1) })
      }
    }.flatMap(count => IO.raiseUnless(count == requiredTables.size)(new IllegalStateException(message))) *>
      verifyVersions(connection)

  private val versionsSql = "select count(*) from schema_migrations where version between 1 and 10"
  private def verifyVersions(connection: Connection): IO[Unit] =
      Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(versionsSql))).use { statement =>
        Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(r => IO.blocking { r.next(); r.getInt(1) })
      }.flatMap(count => IO.raiseUnless(count == 10)(new IllegalStateException(message)))
