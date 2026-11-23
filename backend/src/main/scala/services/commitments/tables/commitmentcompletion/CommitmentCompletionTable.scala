package services.commitments.tables.commitmentcompletion

import cats.effect.{IO, Resource}
import io.circe.Json
import io.circe.parser.parse
import services.commitments.objects.{CommitmentCompletionEvent, CommitmentCompletionId, CommitmentId}

import java.sql.{Connection, ResultSet}
import java.util.UUID

/** Read-only application access. Only the commitments status trigger writes evidence. */
object CommitmentCompletionTable:
  private val listSql = "select id,commitment_id,source_commitment_id,commitment_title_snapshot,completed_at from commitment_completion_events order by completed_at,id"
  def list(connection: Connection): IO[List[CommitmentCompletionEvent]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(listSql))).use(s=>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use { rows =>
        def read: IO[List[CommitmentCompletionEvent]] = IO.blocking(rows.next()).flatMap {
          case false => IO.pure(Nil)
          case true => IO.blocking(readEvent(rows)).flatMap(head=>read.map(head::_))
        }
        read
      })
  private val latestEventIdForSourceSql: String =
    """
      |select id from commitment_completion_events
      |where source_commitment_id = ? order by id desc limit 1
      |""".stripMargin

  def latestEventIdForSource(
    connection: Connection,
    sourceId: CommitmentId
  ): IO[Option[CommitmentCompletionId]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(latestEventIdForSourceSql))).use { statement =>
      IO.blocking(statement.setObject(1, sourceId.value)) *>
        Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { rows =>
          IO.blocking {
            if rows.next() then Some(CommitmentCompletionId(rows.getLong("id"))) else None
          }
        }
    }

  private val firstAfterBaselineSql: String =
    """
      |select id, commitment_id, source_commitment_id, commitment_title_snapshot, completed_at
      |from commitment_completion_events
      |where source_commitment_id = ? and id > ? order by id limit 1
      |""".stripMargin

  /** None represents an activation baseline of zero, without inventing an event ID. */
  def firstAfterBaseline(
    connection: Connection,
    sourceId: CommitmentId,
    baseline: Option[CommitmentCompletionId]
  ): IO[Option[CommitmentCompletionEvent]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(firstAfterBaselineSql))).use { statement =>
      IO.blocking {
        statement.setObject(1, sourceId.value)
        statement.setLong(2, baseline.fold(0L)(_.value))
      } *>
        Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { rows =>
          IO.blocking { if rows.next() then Some(readEvent(rows)) else None }
        }
    }

  private val exportJsonSql: String =
    """
      |select coalesce(jsonb_agg(
      |  to_jsonb(e) || jsonb_build_object('id', e.id::text) order by e.id
      |), '[]'::jsonb)::text from commitment_completion_events e
      |""".stripMargin

  def exportJson(connection: Connection): IO[Json] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(exportJsonSql))).use { statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { rows =>
        IO.blocking { rows.next(); rows.getString(1) }
          .flatMap(value => IO.fromEither(parse(value)))
      }
    }

  private def readEvent(rows: ResultSet): CommitmentCompletionEvent =
    CommitmentCompletionEvent(
      id = CommitmentCompletionId(rows.getLong("id")),
      commitmentId = Option(rows.getObject("commitment_id", classOf[UUID])).map(CommitmentId.apply),
      sourceCommitmentId = CommitmentId(rows.getObject("source_commitment_id", classOf[UUID])),
      commitmentTitleSnapshot = rows.getString("commitment_title_snapshot"),
      completedAt = rows.getTimestamp("completed_at").toInstant
    )
