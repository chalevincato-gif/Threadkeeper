package services.commitments.tables.commitmentstudyevent
import cats.effect.{IO,Resource}
import io.circe.Json
import io.circe.parser.{decode,parse}
import services.commitments.objects.*
import java.sql.Connection
import java.util.UUID
object CommitmentStudyEventTable:
  private val listSql = "select id,commitment_id,source_commitment_id,before_data::text,after_data::text,recorded_at from commitment_study_events order by recorded_at,id"
  def list(connection: Connection): IO[List[CommitmentStudyEvent]] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(listSql))).use(s=>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use { rows =>
        def read: IO[List[CommitmentStudyEvent]] = IO.blocking(rows.next()).flatMap {
          case false => IO.pure(Nil)
          case true => for
            before <- IO.blocking(rows.getString("before_data")).flatMap(v=>IO.fromEither(decode[StudyTaskSnapshot](v)))
            after <- IO.blocking(rows.getString("after_data")).flatMap(v=>IO.fromEither(decode[StudyTaskSnapshot](v)))
            event <- IO.blocking(CommitmentStudyEvent(rows.getString("id"),Option(rows.getObject("commitment_id",classOf[UUID])).map(CommitmentId.apply),CommitmentId(rows.getObject("source_commitment_id",classOf[UUID])),before,after,rows.getTimestamp("recorded_at").toInstant))
            rest <- read
          yield event::rest
        }
        read
      })
  private val exportJsonSql = "select coalesce(jsonb_agg(to_jsonb(e)||jsonb_build_object('id',e.id::text) order by e.id),'[]'::jsonb)::text from commitment_study_events e"
  def exportJson(connection: Connection): IO[Json] =
    Resource.fromAutoCloseable(IO.blocking(connection.prepareStatement(exportJsonSql))).use(s=>
      Resource.fromAutoCloseable(IO.blocking(s.executeQuery())).use(r=>IO.blocking {r.next();r.getString(1)}.flatMap(v=>IO.fromEither(parse(v)))))
