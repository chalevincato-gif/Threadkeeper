package services.rewards.tables.rewardclaim
import cats.effect.{IO, Resource}
import io.circe.Json
import io.circe.parser.parse
import services.commitments.objects.CommitmentCompletionId
import services.rewards.objects.*
import java.sql.{Connection, ResultSet, Timestamp}
import java.util.UUID
object RewardClaimTable:
  private val findByMilestoneSql = "select * from reward_claims where milestone_id = ?"
  def findByMilestone(connection: Connection, id: RewardMilestoneId): IO[Option[RewardClaimRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(findByMilestoneSql))).use { statement =>
      IO.blocking(statement.setObject(1, id.value)) *>
        Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(rows =>
          IO.blocking(if rows.next() then Some(readRow(rows)) else None))
    }

  private val findByRequestSql = "select * from reward_claims where request_id = ?"
  def findByRequest(connection: Connection, id: RewardClaimRequestId): IO[Option[RewardClaimRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(findByRequestSql))).use { statement =>
      IO.blocking(statement.setObject(1, id.value)) *>
        Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(rows =>
          IO.blocking(if rows.next() then Some(readRow(rows)) else None))
    }

  private val insertSql = "insert into reward_claims(milestone_id, choice_id, completion_event_id, request_id, claimed_at) values (?, ?, ?, ?, ?)"
  def insert(connection: Connection, record: RewardClaimRecord): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(insertSql))).use { statement =>
      IO.blocking {
        statement.setObject(1, record.milestoneId.value)
        statement.setObject(2, record.choiceId.value)
        statement.setLong(3, record.completionEventId.value)
        statement.setObject(4, record.requestId.value)
        statement.setTimestamp(5, Timestamp.from(record.claimedAt))
        statement.executeUpdate()
      }.void
    }

  private val exportJsonSql = """select coalesce(jsonb_agg(
    to_jsonb(c) || jsonb_build_object('completion_event_id', c.completion_event_id::text)
    order by c.milestone_id), '[]'::jsonb)::text from reward_claims c"""
  def exportJson(connection: Connection): IO[Json] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(exportJsonSql))).use(statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(rows =>
        IO.blocking { rows.next(); rows.getString(1) }.flatMap(value => IO.fromEither(parse(value)))))

  private def readRow(rows: ResultSet): RewardClaimRecord = RewardClaimRecord(
    RewardMilestoneId(rows.getObject("milestone_id", classOf[UUID])),
    RewardChoiceId(rows.getObject("choice_id", classOf[UUID])),
    CommitmentCompletionId(rows.getLong("completion_event_id")),
    RewardClaimRequestId(rows.getObject("request_id", classOf[UUID])),
    rows.getTimestamp("claimed_at").toInstant)
