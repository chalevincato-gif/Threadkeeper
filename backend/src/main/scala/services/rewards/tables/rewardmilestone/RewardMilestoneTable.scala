package services.rewards.tables.rewardmilestone

import cats.effect.{IO, Resource}
import io.circe.Json
import io.circe.parser.parse
import services.commitments.objects.{CommitmentCompletionId, CommitmentId}
import services.rewards.objects.{RewardMilestoneId, RewardMilestoneRecord}
import java.sql.{Connection, PreparedStatement, ResultSet, Timestamp}
import java.time.Instant
import java.util.UUID

object RewardMilestoneTable:
  private val exportJsonSql = """select coalesce(jsonb_agg(
    to_jsonb(m) || jsonb_build_object('baseline_completion_event_id', m.baseline_completion_event_id::text,
    'completion_event_id', m.completion_event_id::text) order by m.id), '[]'::jsonb)::text from reward_milestones m"""
  def exportJson(connection: Connection): IO[Json] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(exportJsonSql))).use(statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(rows =>
        IO.blocking { rows.next(); rows.getString(1) }.flatMap(value => IO.fromEither(parse(value)))))

  private val columns = "id, commitment_id, source_commitment_id, task_title_snapshot, baseline_completion_event_id, completion_event_id, achieved_at, archived_at, created_at, version, creation_request"

  private val findByIdSql = s"select $columns from reward_milestones where id = ? for share"
  def findById(connection: Connection, id: RewardMilestoneId): IO[Option[RewardMilestoneRecord]] =
    queryOne(connection, findByIdSql)(_.setObject(1, id.value))

  private val findByIdForUpdateSql = s"select $columns from reward_milestones where id = ? for update"
  def findByIdForUpdate(connection: Connection, id: RewardMilestoneId): IO[Option[RewardMilestoneRecord]] =
    queryOne(connection, findByIdForUpdateSql)(_.setObject(1, id.value))

  private val findBySourceSql = s"select $columns from reward_milestones where source_commitment_id = ? for share"
  def findBySource(connection: Connection, id: CommitmentId): IO[Option[RewardMilestoneRecord]] =
    queryOne(connection, findBySourceSql)(_.setObject(1, id.value))

  private val insertSql = s"""insert into reward_milestones
    (id, commitment_id, source_commitment_id, task_title_snapshot, baseline_completion_event_id, created_at, creation_request)
    values (?, ?, ?, ?, ?, ?, ?::jsonb) returning $columns"""
  def insert(connection: Connection, record: RewardMilestoneRecord): IO[RewardMilestoneRecord] =
    queryOne(connection, insertSql) { statement =>
      statement.setObject(1, record.milestoneId.value)
      statement.setObject(2, record.commitmentId.map(_.value).orNull)
      statement.setObject(3, record.sourceCommitmentId.value)
      statement.setString(4, record.taskTitleSnapshot)
      statement.setLong(5, record.baselineCompletionEventId.fold(0L)(_.value))
      statement.setTimestamp(6, Timestamp.from(record.createdAt))
      statement.setString(7, record.creationRequest.noSpaces)
    }.flatMap(value => IO.fromOption(value)(new IllegalStateException("Milestone insert returned no row")))

  private val listSql = s"select $columns from reward_milestones where (?::uuid is null or id > ?::uuid) order by id limit ? for share"
  def list(connection: Connection, after: Option[RewardMilestoneId], limit: Int): IO[List[RewardMilestoneRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(listSql))).use { statement =>
      IO.blocking {
        statement.setObject(1, after.map(_.value).orNull)
        statement.setObject(2, after.map(_.value).orNull)
        statement.setInt(3, limit)
      } *> Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(readRows)
    }

  private val bumpVersionSql = s"update reward_milestones set version = version + 1 where id = ? and version = ? and completion_event_id is null and archived_at is null returning $columns"
  def bumpVersion(connection: Connection, id: RewardMilestoneId, expectedVersion: Int): IO[Option[RewardMilestoneRecord]] =
    queryOne(connection, bumpVersionSql) { statement =>
      statement.setObject(1, id.value)
      statement.setInt(2, expectedVersion)
    }

  private val attachAchievementSql = s"update reward_milestones set completion_event_id = ?, achieved_at = ?, version = version + 1 where id = ? and completion_event_id is null and archived_at is null returning $columns"
  def attachAchievement(connection: Connection, id: RewardMilestoneId, eventId: CommitmentCompletionId, at: Instant): IO[Option[RewardMilestoneRecord]] =
    queryOne(connection, attachAchievementSql) { statement =>
      statement.setLong(1, eventId.value)
      statement.setTimestamp(2, Timestamp.from(at))
      statement.setObject(3, id.value)
    }

  private val archiveSql = s"update reward_milestones set archived_at = ?, version = version + 1 where id = ? and version = ? and archived_at is null returning $columns"
  def archive(connection: Connection, id: RewardMilestoneId, version: Int, at: Instant): IO[Option[RewardMilestoneRecord]] =
    queryOne(connection, archiveSql) { statement =>
      statement.setTimestamp(1, Timestamp.from(at))
      statement.setObject(2, id.value)
      statement.setInt(3, version)
    }

  private def queryOne(connection: Connection, sql: String)(bind: PreparedStatement => Unit): IO[Option[RewardMilestoneRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(sql))).use { statement =>
      IO.blocking(bind(statement)) *> Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { rows =>
        IO.blocking(rows.next()).flatMap {
          case false => IO.pure(None)
          case true => readRow(rows).map(Some(_))
        }
      }
    }

  private def readRows(rows: ResultSet): IO[List[RewardMilestoneRecord]] =
    def remaining(acc: List[RewardMilestoneRecord]): IO[List[RewardMilestoneRecord]] =
      IO.blocking(rows.next()).flatMap {
        case false => IO.pure(acc.reverse)
        case true => readRow(rows).flatMap(row => remaining(row :: acc))
      }
    remaining(Nil)

  private def readRow(rows: ResultSet): IO[RewardMilestoneRecord] =
    for
      fields <- IO.blocking(RewardMilestoneRecord(
        RewardMilestoneId(rows.getObject("id", classOf[UUID])),
        Option(rows.getObject("commitment_id", classOf[UUID])).map(CommitmentId.apply),
        CommitmentId(rows.getObject("source_commitment_id", classOf[UUID])),
        rows.getString("task_title_snapshot"),
        Option.when(rows.getLong("baseline_completion_event_id") > 0)(CommitmentCompletionId(rows.getLong("baseline_completion_event_id"))),
        Option(rows.getObject("completion_event_id")).map(value => CommitmentCompletionId(value.asInstanceOf[Number].longValue)),
        Option(rows.getTimestamp("achieved_at")).map(_.toInstant),
        Option(rows.getTimestamp("archived_at")).map(_.toInstant),
        rows.getTimestamp("created_at").toInstant,
        rows.getInt("version"), Json.Null
      ))
      raw <- IO.blocking(rows.getString("creation_request"))
      canonical <- IO.fromEither(parse(raw))
    yield fields.copy(creationRequest = canonical)
