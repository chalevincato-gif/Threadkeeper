package services.commitments.tables.dependency

import cats.effect.{IO, Resource}
import cats.syntax.all.*
import services.commitments.objects.{CommitmentId, DependencyRecord}

import java.sql.{Connection, ResultSet, Timestamp}
import java.time.Instant

object DependencyTable:
  private val exportJsonSql = "select coalesce(jsonb_agg(to_jsonb(t) order by to_jsonb(t)::text),'[]'::jsonb)::text from dependencies t"
  def exportJson(connection: java.sql.Connection): cats.effect.IO[io.circe.Json] =
    cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(connection.prepareStatement(exportJsonSql))).use(s =>
      cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(s.executeQuery())).use(r =>
        cats.effect.IO.blocking { r.next(); r.getString(1) }.flatMap(value =>
          cats.effect.IO.fromEither(io.circe.parser.parse(value)))))


  private val insertSql: String =
    """
      |insert into tk_data.dependencies (owner_id,commitment_id, blocking_commitment_id, created_at)
      |values (tk_auth.current_user_id(),?, ?, ?)
      |on conflict (owner_id,commitment_id, blocking_commitment_id) do nothing
      |""".stripMargin

  def insert(connection: Connection, commitmentId: CommitmentId, blockingCommitmentId: CommitmentId): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(insertSql))).use { statement =>
      IO.blocking {
        statement.setObject(1, commitmentId.value)
        statement.setObject(2, blockingCommitmentId.value)
        statement.setTimestamp(3, Timestamp.from(Instant.now()))
        statement.executeUpdate()
        ()
      }
    }

  private val deleteSql: String =
    """
      |delete from dependencies
      |where commitment_id = ?
      |  and blocking_commitment_id = ?
      |""".stripMargin

  def delete(connection: Connection, commitmentId: CommitmentId, blockingCommitmentId: CommitmentId): IO[Boolean] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(deleteSql))).use { statement =>
      IO.blocking {
        statement.setObject(1, commitmentId.value)
        statement.setObject(2, blockingCommitmentId.value)
        statement.executeUpdate() == 1
      }
    }

  private val listAllSql: String =
    """
      |select commitment_id, blocking_commitment_id, created_at
      |from dependencies
      |order by created_at desc
      |""".stripMargin

  def listAll(connection: Connection): IO[List[DependencyRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(listAllSql))).use { statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          readDependencies(resultSet)
        }
      }
    }

  private val listBlockersSql: String =
    """
      |select commitment_id, blocking_commitment_id, created_at
      |from dependencies
      |where commitment_id = ?
      |""".stripMargin

  def listBlockersOf(connection: Connection, commitmentId: CommitmentId): IO[List[DependencyRecord]] =
    queryList(connection.prepareStatement(listBlockersSql)) { statement =>
      statement.setObject(1, commitmentId.value)
    }

  private val listBlockingSql: String =
    """
      |select commitment_id, blocking_commitment_id, created_at
      |from dependencies
      |where blocking_commitment_id = ?
      |""".stripMargin

  def listBlockedBy(connection: Connection, blockingCommitmentId: CommitmentId): IO[List[DependencyRecord]] =
    queryList(connection.prepareStatement(listBlockingSql)) { statement =>
      statement.setObject(1, blockingCommitmentId.value)
    }

  private def queryList(createStatement: => java.sql.PreparedStatement)(bind: java.sql.PreparedStatement => Unit): IO[List[DependencyRecord]] =
    Resource.fromAutoCloseable(IO.blocking(createStatement)).use { statement =>
      IO.blocking {
        bind(statement)
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          readDependencies(resultSet)
        }
      }
    }

  private def readDependencies(resultSet: ResultSet): List[DependencyRecord] =
    @scala.annotation.tailrec
    def remaining(accumulated: List[DependencyRecord]): List[DependencyRecord] =
      if resultSet.next() then
        val record = DependencyRecord(
          commitmentId = CommitmentId(resultSet.getObject("commitment_id", classOf[java.util.UUID])),
          blockingCommitmentId = CommitmentId(resultSet.getObject("blocking_commitment_id", classOf[java.util.UUID])),
          createdAt = resultSet.getTimestamp("created_at").toInstant
        )
        remaining(record :: accumulated)
      else accumulated.reverse
    remaining(Nil)
