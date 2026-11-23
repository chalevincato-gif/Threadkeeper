package services.focus.tables.whatifcomparison

import cats.effect.{IO, Resource}
import cats.syntax.all.*
import services.commitments.objects.CommitmentId
import services.focus.objects.{WhatIfComparisonId, WhatIfComparisonRecord}

import java.sql.{Connection, PreparedStatement, ResultSet, Timestamp}
import java.time.Instant
import java.util.UUID

object WhatIfComparisonTable:
  private val exportJsonSql = "select coalesce(jsonb_agg(to_jsonb(t) order by to_jsonb(t)::text),'[]'::jsonb)::text from whatif_comparisons t"
  def exportJson(connection: java.sql.Connection): cats.effect.IO[io.circe.Json] =
    cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(connection.prepareStatement(exportJsonSql))).use(s =>
      cats.effect.Resource.fromAutoCloseable(cats.effect.IO.blocking(s.executeQuery())).use(r =>
        cats.effect.IO.blocking { r.next(); r.getString(1) }.flatMap(value =>
          cats.effect.IO.fromEither(io.circe.parser.parse(value)))))


  private val columns =
    "id, commitment_id, option_a, option_b, effort_a, effort_b, impact_a, impact_b, created_at"

  private val insertSql: String =
    s"""
      |insert into whatif_comparisons ($columns)
      |values (?, ?, ?, ?, ?, ?, ?, ?, ?)
      |returning $columns
      |""".stripMargin

  def insert(
    connection: Connection,
    commitmentId: Option[CommitmentId],
    optionA: String,
    optionB: String,
    effortA: Int,
    effortB: Int,
    impactA: Int,
    impactB: Int
  ): IO[WhatIfComparisonRecord] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(insertSql))).use { statement =>
      IO.blocking {
        statement.setObject(1, UUID.randomUUID())
        bindOptionalCommitment(statement, 2, commitmentId)
        statement.setString(3, optionA)
        statement.setString(4, optionB)
        statement.setInt(5, effortA)
        statement.setInt(6, effortB)
        statement.setInt(7, impactA)
        statement.setInt(8, impactB)
        statement.setTimestamp(9, Timestamp.from(Instant.now()))
      } *>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          if resultSet.next() then readComparison(resultSet)
          else throw new IllegalStateException("What-if comparison insert returned no row")
        }
      }
    }

  private val listAllSql: String =
    s"""
      |select $columns
      |from whatif_comparisons
      |order by created_at desc
      |""".stripMargin

  def listAll(connection: Connection): IO[List[WhatIfComparisonRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(listAllSql))).use { statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use { resultSet =>
        IO.blocking {
          readComparisons(resultSet)
        }
      }
    }

  private def bindOptionalCommitment(statement: PreparedStatement, index: Int, commitmentId: Option[CommitmentId]): Unit =
    commitmentId match
      case Some(id) => statement.setObject(index, id.value)
      case None => statement.setNull(index, java.sql.Types.OTHER)

  private def readComparisons(resultSet: ResultSet): List[WhatIfComparisonRecord] =
    @scala.annotation.tailrec
    def remaining(accumulated: List[WhatIfComparisonRecord]): List[WhatIfComparisonRecord] =
      if resultSet.next() then remaining(readComparison(resultSet) :: accumulated)
      else accumulated.reverse
    remaining(Nil)

  private def readComparison(resultSet: ResultSet): WhatIfComparisonRecord =
    WhatIfComparisonRecord(
      id = WhatIfComparisonId(resultSet.getObject("id", classOf[UUID])),
      commitmentId = Option(resultSet.getObject("commitment_id", classOf[UUID])).map(CommitmentId.apply),
      optionA = resultSet.getString("option_a"),
      optionB = resultSet.getString("option_b"),
      effortA = resultSet.getInt("effort_a"),
      effortB = resultSet.getInt("effort_b"),
      impactA = resultSet.getInt("impact_a"),
      impactB = resultSet.getInt("impact_b"),
      createdAt = resultSet.getTimestamp("created_at").toInstant
    )
