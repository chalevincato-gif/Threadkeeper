package services.rewards.tables.rewardchoice

import cats.effect.{IO, Resource}
import services.rewards.objects.{RewardChoiceId, RewardChoiceRecord, RewardMilestoneId}
import java.sql.{Connection, ResultSet}
import java.util.UUID
import io.circe.Json
import io.circe.parser.parse

object RewardChoiceTable:
  private val exportJsonSql = "select coalesce(jsonb_agg(to_jsonb(c) order by c.milestone_id, c.position), '[]'::jsonb)::text from reward_choices c"
  def exportJson(connection: Connection): IO[Json] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(exportJsonSql))).use(statement =>
      Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(rows =>
        IO.blocking { rows.next(); rows.getString(1) }.flatMap(value => IO.fromEither(parse(value)))))

  private val listSql = "select id, milestone_id, description, position from reward_choices where milestone_id = ? order by position"
  def list(connection: Connection, id: RewardMilestoneId): IO[List[RewardChoiceRecord]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(listSql))).use { statement =>
      IO.blocking(statement.setObject(1, id.value)) *>
        Resource.fromAutoCloseable(IO.blocking(statement.executeQuery())).use(readRows)
    }

  private val insertSql = "insert into reward_choices(id, milestone_id, description, position) values (?, ?, ?, ?)"
  def insert(connection: Connection, choice: RewardChoiceRecord): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(insertSql))).use { statement =>
      IO.blocking {
        statement.setObject(1, choice.choiceId.value)
        statement.setObject(2, choice.milestoneId.value)
        statement.setString(3, choice.description)
        statement.setInt(4, choice.position)
        statement.executeUpdate()
      }.void
    }

  private val deleteForMilestoneSql = "delete from reward_choices where milestone_id = ?"
  def deleteForMilestone(connection: Connection, id: RewardMilestoneId): IO[Unit] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(deleteForMilestoneSql))).use { statement =>
      IO.blocking { statement.setObject(1, id.value); statement.executeUpdate() }.void
    }

  private def readRows(rows: ResultSet): IO[List[RewardChoiceRecord]] =
    def remaining(acc: List[RewardChoiceRecord]): IO[List[RewardChoiceRecord]] =
      IO.blocking(rows.next()).flatMap {
        case false => IO.pure(acc.reverse)
        case true => IO.blocking(RewardChoiceRecord(
          RewardChoiceId(rows.getObject("id", classOf[UUID])),
          RewardMilestoneId(rows.getObject("milestone_id", classOf[UUID])),
          rows.getString("description"), rows.getInt("position")
        )).flatMap(choice => remaining(choice :: acc))
      }
    remaining(Nil)
