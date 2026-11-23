package services.commitments.tables.commitment

import cats.effect.{IO, Resource}
import cats.syntax.all.*
import services.commitments.objects.{CommitmentId, CommitmentRecord, CommitmentSaveData, CommitmentStatus, Priority}

import java.sql.{Connection, Date, PreparedStatement, ResultSet, Timestamp}
import java.time.Instant
import java.util.UUID

object CommitmentTable:
  private val exportJsonSql = "select coalesce(jsonb_agg(to_jsonb(t) order by to_jsonb(t)::text),'[]'::jsonb)::text from commitments t"
  def exportJson(connection: java.sql.Connection): cats.effect.IO[io.circe.Json] =
    cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(connection.prepareStatement(exportJsonSql))).use(s =>
      cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(s.executeQuery())).use(r =>
        cats.effect.IO.blocking { r.next(); r.getString(1) }.flatMap(value =>
          cats.effect.IO.fromEither(io.circe.parser.parse(value)))))


  private val columns =
    "id, title, description, area, status, priority, deadline, consequence_of_delay, next_action, next_action_date, plan_b, created_at, updated_at, estimated_minutes"

  private val insertSql: String =
    s"""
      |insert into commitments ($columns)
      |values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      |returning $columns
      |""".stripMargin

  def insert(connection: Connection, request: CommitmentSaveData): IO[CommitmentRecord] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(insertSql))).use { statement =>
      IO.blocking {
        val now = Instant.now()
        statement.setObject(1, UUID.randomUUID())
        statement.setString(2, request.title.trim)
        statement.setString(3, request.description.trim)
        statement.setString(4, request.area.trim)
        statement.setString(5, CommitmentStatus.toString(CommitmentStatus.Active))
        statement.setString(6, Priority.toString(request.priority))
        bindOptionalDate(statement, 7, request.deadline)
        statement.setString(8, request.consequenceOfDelay.trim)
        statement.setString(9, request.nextAction.trim)
        bindOptionalDate(statement, 10, request.nextActionDate)
        statement.setString(11, "")
        statement.setTimestamp(12, Timestamp.from(now))
        statement.setTimestamp(13, Timestamp.from(now))
        statement.setObject(14, request.estimatedMinutes.map(Int.box).orNull)
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          if resultSet.next() then readCommitment(resultSet)
          else throw new IllegalStateException("Commitment insert returned no row")
        }
      }
    }

  private val listSql: String =
    s"""
      |select $columns
      |from commitments
      |where (? = ''
      |  or lower(title) like ?
      |  or lower(description) like ?
      |  or lower(area) like ?)
      |order by updated_at desc
      |""".stripMargin

  def list(connection: Connection, keyword: String): IO[List[CommitmentRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(listSql))).use { statement =>
      IO.blocking {
        val normalized = keyword.trim.toLowerCase
        val like = s"%$normalized%"
        statement.setString(1, normalized)
        statement.setString(2, like)
        statement.setString(3, like)
        statement.setString(4, like)
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          readCommitments(resultSet)
        }
      }
    }

  private val findByIdSql: String =
    s"""
      |select $columns
      |from commitments
      |where id = ?
      |""".stripMargin

  def findById(connection: Connection, id: CommitmentId): IO[Option[CommitmentRecord]] =
    queryOne(connection.prepareStatement(findByIdSql)) { statement =>
      statement.setObject(1, id.value)
    }

  private val findByIdForUpdateSql: String =
    s"select $columns from commitments where id = ? for update"

  def findByIdForUpdate(connection: Connection, id: CommitmentId): IO[Option[CommitmentRecord]] =
    queryOne(connection.prepareStatement(findByIdForUpdateSql)) { statement =>
      statement.setObject(1, id.value)
    }

  private val updateSql: String =
    s"""
      |update commitments
      |set title = ?,
      |    description = ?,
      |    area = ?,
      |    priority = ?,
      |    deadline = ?,
      |    consequence_of_delay = ?,
      |    next_action = ?,
      |    next_action_date = ?,
      |    estimated_minutes = ?,
      |    updated_at = ?
      |where id = ?
      |returning $columns
      |""".stripMargin

  def update(
    connection: Connection,
    id: CommitmentId,
    request: CommitmentSaveData
  ): IO[Option[CommitmentRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(updateSql))).use { statement =>
      IO.blocking {
        statement.setString(1, request.title.trim)
        statement.setString(2, request.description.trim)
        statement.setString(3, request.area.trim)
        statement.setString(4, Priority.toString(request.priority))
        bindOptionalDate(statement, 5, request.deadline)
        statement.setString(6, request.consequenceOfDelay.trim)
        statement.setString(7, request.nextAction.trim)
        bindOptionalDate(statement, 8, request.nextActionDate)
        statement.setObject(9, request.estimatedMinutes.map(Int.box).orNull)
        statement.setTimestamp(10, Timestamp.from(Instant.now()))
        statement.setObject(11, id.value)
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          if resultSet.next() then Some(readCommitment(resultSet))
          else None
        }
      }
    }

  private val updateStatusSql: String =
    s"""
      |update commitments
      |set status = ?,
      |    updated_at = ?
      |where id = ?
      |returning $columns
      |""".stripMargin

  def updateStatus(
    connection: Connection,
    id: CommitmentId,
    status: CommitmentStatus
  ): IO[Option[CommitmentRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(updateStatusSql))).use { statement =>
      IO.blocking {
        statement.setString(1, CommitmentStatus.toString(status))
        statement.setTimestamp(2, Timestamp.from(Instant.now()))
        statement.setObject(3, id.value)
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          if resultSet.next() then Some(readCommitment(resultSet))
          else None
        }
      }
    }

  private val updatePlanBSql: String =
    s"""
      |update commitments
      |set plan_b = ?,
      |    updated_at = ?
      |where id = ?
      |returning $columns
      |""".stripMargin

  def updatePlanB(
    connection: Connection,
    id: CommitmentId,
    planB: String
  ): IO[Option[CommitmentRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(updatePlanBSql))).use { statement =>
      IO.blocking {
        statement.setString(1, planB)
        statement.setTimestamp(2, Timestamp.from(Instant.now()))
        statement.setObject(3, id.value)
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          if resultSet.next() then Some(readCommitment(resultSet))
          else None
        }
      }
    }

  private val deleteSql: String =
    """
      |delete from commitments
      |where id = ?
      |""".stripMargin

  def delete(connection: Connection, id: CommitmentId): IO[Boolean] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(deleteSql))).use { statement =>
      IO.blocking {
        statement.setObject(1, id.value)
        statement.executeUpdate() == 1
      }
    }

  private def bindOptionalDate(statement: PreparedStatement, index: Int, value: Option[java.time.LocalDate]): Unit =
    value match
      case Some(date) => statement.setDate(index, Date.valueOf(date))
      case None => statement.setNull(index, java.sql.Types.DATE)

  private def queryOne(createStatement: => PreparedStatement)(bind: PreparedStatement => Unit): IO[Option[CommitmentRecord]] =
    Resource.fromAutoCloseable(IO.blocking(createStatement)).use { statement =>
      IO.blocking {
        bind(statement)
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          if resultSet.next() then Some(readCommitment(resultSet))
          else None
        }
      }
    }

  private def readCommitments(resultSet: ResultSet): List[CommitmentRecord] =
    @scala.annotation.tailrec
    def remaining(accumulated: List[CommitmentRecord]): List[CommitmentRecord] =
      if resultSet.next() then remaining(readCommitment(resultSet) :: accumulated)
      else accumulated.reverse
    remaining(Nil)

  private def readCommitment(resultSet: ResultSet): CommitmentRecord =
    CommitmentRecord(
      id = CommitmentId(resultSet.getObject("id", classOf[UUID])),
      title = resultSet.getString("title"),
      description = resultSet.getString("description"),
      area = resultSet.getString("area"),
      status = CommitmentStatus.fromString(resultSet.getString("status")).getOrElse(CommitmentStatus.Active),
      priority = Priority.fromString(resultSet.getString("priority")).getOrElse(Priority.Medium),
      deadline = Option(resultSet.getDate("deadline")).map(_.toLocalDate),
      consequenceOfDelay = resultSet.getString("consequence_of_delay"),
      nextAction = resultSet.getString("next_action"),
      nextActionDate = Option(resultSet.getDate("next_action_date")).map(_.toLocalDate),
      planB = resultSet.getString("plan_b"),
      createdAt = resultSet.getTimestamp("created_at").toInstant,
      updatedAt = resultSet.getTimestamp("updated_at").toInstant,
      estimatedMinutes = Option(resultSet.getObject("estimated_minutes")).map(_.asInstanceOf[Number].intValue)
    )
