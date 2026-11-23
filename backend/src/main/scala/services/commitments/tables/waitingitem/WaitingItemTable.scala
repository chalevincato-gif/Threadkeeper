package services.commitments.tables.waitingitem

import cats.effect.{IO, Resource}
import cats.syntax.all.*
import services.commitments.objects.{CommitmentId, WaitingItemId, WaitingItemRecord, WaitingItemSaveData, WaitingStatus}

import java.sql.{Connection, Date, ResultSet, Timestamp}
import java.time.Instant
import java.util.UUID

object WaitingItemTable:
  private val exportJsonSql = "select coalesce(jsonb_agg(to_jsonb(t) order by to_jsonb(t)::text),'[]'::jsonb)::text from waiting_items t"
  def exportJson(connection: java.sql.Connection): cats.effect.IO[io.circe.Json] =
    cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(connection.prepareStatement(exportJsonSql))).use(s =>
      cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(s.executeQuery())).use(r =>
        cats.effect.IO.blocking { r.next(); r.getString(1) }.flatMap(value =>
          cats.effect.IO.fromEither(io.circe.parser.parse(value)))))


  private val columns =
    "id, commitment_id, person_or_organization, expected_description, request_date, follow_up_date, last_follow_up_date, status, created_at, updated_at"

  private val insertSql: String =
    s"""
      |insert into waiting_items ($columns)
      |values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      |returning $columns
      |""".stripMargin

  def insert(connection: Connection, commitmentId: CommitmentId, request: WaitingItemSaveData): IO[WaitingItemRecord] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(insertSql))).use { statement =>
      IO.blocking {
        val now = Instant.now()
        statement.setObject(1, UUID.randomUUID())
        statement.setObject(2, commitmentId.value)
        statement.setString(3, request.personOrOrganization.trim)
        statement.setString(4, request.expectedDescription.trim)
        statement.setDate(5, Date.valueOf(request.requestDate))
        statement.setDate(6, Date.valueOf(request.followUpDate))
        statement.setNull(7, java.sql.Types.DATE)
        statement.setString(8, WaitingStatus.toString(WaitingStatus.Pending))
        statement.setTimestamp(9, Timestamp.from(now))
        statement.setTimestamp(10, Timestamp.from(now))
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          if resultSet.next() then readWaitingItem(resultSet)
          else throw new IllegalStateException("Waiting item insert returned no row")
        }
      }
    }

  private val listByCommitmentSql: String =
    s"""
      |select $columns
      |from waiting_items
      |where commitment_id = ?
      |order by follow_up_date asc
      |""".stripMargin

  def listByCommitment(connection: Connection, commitmentId: CommitmentId): IO[List[WaitingItemRecord]] =
    queryList(connection.prepareStatement(listByCommitmentSql)) { statement =>
      statement.setObject(1, commitmentId.value)
    }

  private val listPendingSql: String =
    s"""
      |select $columns
      |from waiting_items
      |where status = 'pending'
      |order by follow_up_date asc
      |""".stripMargin

  def listPending(connection: Connection): IO[List[WaitingItemRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(listPendingSql))).use { statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          readWaitingItems(resultSet)
        }
      }
    }

  private val listAllSql: String =
    s"select $columns from waiting_items order by follow_up_date asc"

  def listAll(connection: Connection): IO[List[WaitingItemRecord]] =
    queryList(connection.prepareStatement(listAllSql))(_ => ())

  private val findByIdSql: String =
    s"""
      |select $columns
      |from waiting_items
      |where id = ?
      |""".stripMargin

  def findById(connection: Connection, id: WaitingItemId): IO[Option[WaitingItemRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(findByIdSql))).use { statement =>
      IO.blocking {
        statement.setObject(1, id.value)
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          if resultSet.next() then Some(readWaitingItem(resultSet))
          else None
        }
      }
    }

  private val markReceivedSql: String =
    s"""
      |update waiting_items
      |set status = 'received',
      |    updated_at = ?
      |where id = ?
      |returning $columns
      |""".stripMargin

  def markReceived(connection: Connection, id: WaitingItemId): IO[Option[WaitingItemRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(markReceivedSql))).use { statement =>
      IO.blocking {
        statement.setTimestamp(1, Timestamp.from(Instant.now()))
        statement.setObject(2, id.value)
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          if resultSet.next() then Some(readWaitingItem(resultSet))
          else None
        }
      }
    }

  private val updateSql: String =
    s"""update waiting_items
       |set person_or_organization = ?, expected_description = ?, request_date = ?, follow_up_date = ?, updated_at = ?
       |where id = ? and (last_follow_up_date is null or (last_follow_up_date >= ? and last_follow_up_date <= ?))
       |returning $columns""".stripMargin

  def update(connection: Connection, id: WaitingItemId, request: WaitingItemSaveData): IO[Option[WaitingItemRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(updateSql))).use { statement =>
      IO.blocking {
        statement.setString(1, request.personOrOrganization)
        statement.setString(2, request.expectedDescription)
        statement.setDate(3, Date.valueOf(request.requestDate))
        statement.setDate(4, Date.valueOf(request.followUpDate))
        statement.setTimestamp(5, Timestamp.from(Instant.now()))
        statement.setObject(6, id.value)
        statement.setDate(7, Date.valueOf(request.requestDate))
        statement.setDate(8, Date.valueOf(request.followUpDate))
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          if resultSet.next() then Some(readWaitingItem(resultSet)) else None
        }
      }
    }

  private val touchFollowUpSql: String =
    s"""
      |update waiting_items
      |set last_follow_up_date = ?,
      |    follow_up_date = ?,
      |    updated_at = ?
      |where id = ? and status = 'pending' and request_date <= ?
      |  and (last_follow_up_date is null or last_follow_up_date <= ?)
      |returning $columns
      |""".stripMargin

  def recordFollowUp(connection: Connection, id: WaitingItemId, followUpDate: java.time.LocalDate, nextFollowUpDate: java.time.LocalDate): IO[Option[WaitingItemRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(touchFollowUpSql))).use { statement =>
      IO.blocking {
        statement.setDate(1, Date.valueOf(followUpDate))
        statement.setDate(2, Date.valueOf(nextFollowUpDate))
        statement.setTimestamp(3, Timestamp.from(Instant.now()))
        statement.setObject(4, id.value)
        statement.setDate(5, Date.valueOf(followUpDate))
        statement.setDate(6, Date.valueOf(followUpDate))
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          if resultSet.next() then Some(readWaitingItem(resultSet))
          else None
        }
      }
    }

  private def queryList(createStatement: => java.sql.PreparedStatement)(bind: java.sql.PreparedStatement => Unit): IO[List[WaitingItemRecord]] =
    Resource.fromAutoCloseable(IO.blocking(createStatement)).use { statement =>
      IO.blocking {
        bind(statement)
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          readWaitingItems(resultSet)
        }
      }
    }

  private def readWaitingItems(resultSet: ResultSet): List[WaitingItemRecord] =
    @scala.annotation.tailrec
    def remaining(accumulated: List[WaitingItemRecord]): List[WaitingItemRecord] =
      if resultSet.next() then remaining(readWaitingItem(resultSet) :: accumulated)
      else accumulated.reverse
    remaining(Nil)

  private def readWaitingItem(resultSet: ResultSet): WaitingItemRecord =
    WaitingItemRecord(
      id = WaitingItemId(resultSet.getObject("id", classOf[UUID])),
      commitmentId = CommitmentId(resultSet.getObject("commitment_id", classOf[UUID])),
      personOrOrganization = resultSet.getString("person_or_organization"),
      expectedDescription = resultSet.getString("expected_description"),
      requestDate = resultSet.getDate("request_date").toLocalDate,
      followUpDate = resultSet.getDate("follow_up_date").toLocalDate,
      lastFollowUpDate = Option(resultSet.getDate("last_follow_up_date")).map(_.toLocalDate),
      status = WaitingStatus.fromString(resultSet.getString("status")).getOrElse(WaitingStatus.Pending),
      createdAt = resultSet.getTimestamp("created_at").toInstant,
      updatedAt = resultSet.getTimestamp("updated_at").toInstant
    )
