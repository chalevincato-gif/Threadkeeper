package services.insights.tables.frictionobstacle

import cats.effect.{IO, Resource}
import cats.syntax.all.*
import services.commitments.objects.CommitmentId
import services.insights.objects.{FrictionCategory, FrictionImpact, FrictionObstacleId, FrictionObstacleRecord}

import java.sql.{Connection, PreparedStatement, ResultSet, Timestamp}
import java.time.Instant
import java.util.UUID

object FrictionObstacleTable:
  private val exportJsonSql = "select coalesce(jsonb_agg(to_jsonb(t) order by to_jsonb(t)::text),'[]'::jsonb)::text from friction_obstacles t"
  def exportJson(connection: java.sql.Connection): cats.effect.IO[io.circe.Json] =
    cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(connection.prepareStatement(exportJsonSql))).use(s =>
      cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(s.executeQuery())).use(r =>
        cats.effect.IO.blocking { r.next(); r.getString(1) }.flatMap(value =>
          cats.effect.IO.fromEither(io.circe.parser.parse(value)))))


  private val columns =
    "id, commitment_id, category, description, impact, resolved, created_at"

  private val insertSql: String =
    s"""
      |insert into friction_obstacles ($columns)
      |values (?, ?, ?, ?, ?, ?, ?)
      |returning $columns
      |""".stripMargin

  def insert(
    connection: Connection,
    commitmentId: Option[CommitmentId],
    category: FrictionCategory,
    description: String,
    impact: FrictionImpact
  ): IO[FrictionObstacleRecord] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(insertSql))).use { statement =>
      IO.blocking {
        statement.setObject(1, UUID.randomUUID())
        bindOptionalCommitment(statement, 2, commitmentId)
        statement.setString(3, FrictionCategory.toString(category))
        statement.setString(4, description)
        statement.setString(5, FrictionImpact.toString(impact))
        statement.setBoolean(6, false)
        statement.setTimestamp(7, Timestamp.from(Instant.now()))
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          if resultSet.next() then readObstacle(resultSet)
          else throw new IllegalStateException("Friction obstacle insert returned no row")
        }
      }
    }

  private val listAllSql: String =
    s"""
      |select $columns
      |from friction_obstacles
      |order by created_at desc
      |""".stripMargin

  def listAll(connection: Connection): IO[List[FrictionObstacleRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(listAllSql))).use { statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          readObstacles(resultSet)
        }
      }
    }

  private val listByCommitmentSql: String =
    s"""
      |select $columns
      |from friction_obstacles
      |where commitment_id = ?
      |order by created_at desc
      |""".stripMargin

  def listByCommitment(connection: Connection, commitmentId: CommitmentId): IO[List[FrictionObstacleRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(listByCommitmentSql))).use { statement =>
      IO.blocking {
        statement.setObject(1, commitmentId.value)
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          readObstacles(resultSet)
        }
      }
    }

  private val resolveSql: String =
    s"""
      |update friction_obstacles
      |set resolved = true
      |where id = ?
      |returning $columns
      |""".stripMargin

  def resolve(connection: Connection, id: FrictionObstacleId): IO[Option[FrictionObstacleRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(resolveSql))).use { statement =>
      IO.blocking {
        statement.setObject(1, id.value)
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          if resultSet.next() then Some(readObstacle(resultSet))
          else None
        }
      }
    }

  private def bindOptionalCommitment(statement: PreparedStatement, index: Int, commitmentId: Option[CommitmentId]): Unit =
    commitmentId match
      case Some(id) => statement.setObject(index, id.value)
      case None => statement.setNull(index, java.sql.Types.OTHER)

  private def readObstacles(resultSet: ResultSet): List[FrictionObstacleRecord] =
    @scala.annotation.tailrec
    def remaining(accumulated: List[FrictionObstacleRecord]): List[FrictionObstacleRecord] =
      if resultSet.next() then remaining(readObstacle(resultSet) :: accumulated)
      else accumulated.reverse
    remaining(Nil)

  private def readObstacle(resultSet: ResultSet): FrictionObstacleRecord =
    FrictionObstacleRecord(
      id = FrictionObstacleId(resultSet.getObject("id", classOf[UUID])),
      commitmentId = Option(resultSet.getObject("commitment_id", classOf[UUID])).map(CommitmentId.apply),
      category = FrictionCategory.fromString(resultSet.getString("category")).getOrElse(FrictionCategory.Environment),
      description = resultSet.getString("description"),
      impact = FrictionImpact.fromString(resultSet.getString("impact")).getOrElse(FrictionImpact.Medium),
      resolved = resultSet.getBoolean("resolved"),
      createdAt = resultSet.getTimestamp("created_at").toInstant
    )
